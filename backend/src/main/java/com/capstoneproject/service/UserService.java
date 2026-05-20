package com.capstoneproject.service;

import com.capstoneproject.dto.RegisterRequest;
import com.capstoneproject.entity.User;
import com.capstoneproject.exception.DuplicateEmailException;
import com.capstoneproject.exception.DuplicateSsnException;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.util.SsnEncryptionUtil;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

@Service
public class UserService {

    private static final Logger LOGGER = Logger.getLogger(UserService.class.getName());

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern SSN_PATTERN = Pattern.compile("^\\d{9}$");
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final SsnEncryptionUtil ssnEncryptionUtil;
    private final EmailVerificationService emailVerificationService;

    // Tracks new user registrations. Failure reason split by tag so Grafana can show
    // duplicate email vs duplicate SSN vs validation errors separately.
    private final Counter registerSuccessCounter;
    private final Counter registerFailureCounter;

    public UserService(UserRepository userRepository,
                       BCryptPasswordEncoder passwordEncoder,
                       SsnEncryptionUtil ssnEncryptionUtil,
                       EmailVerificationService emailVerificationService,
                       MeterRegistry meterRegistry) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.ssnEncryptionUtil = ssnEncryptionUtil;
        this.emailVerificationService = emailVerificationService;

        this.registerSuccessCounter = Counter.builder("statetrack.auth.register")
                .tag("result", "success")
                .description("Successful user registrations")
                .register(meterRegistry);

        this.registerFailureCounter = Counter.builder("statetrack.auth.register")
                .tag("result", "failure")
                .description("Failed user registrations (duplicate email, duplicate SSN, validation)")
                .register(meterRegistry);
    }

    @Transactional
    public User findOrCreateUser(String email, String firstName, String lastName,
                                 String password, String ssn) {
        return userRepository.findByEmail(email)
                .orElseGet(() -> createUser(email, firstName, lastName, password, ssn));
    }

    @Transactional
    public User register(RegisterRequest request) {
        try {
            User user = registerInternal(
                    request.email(), request.firstName(), request.lastName(),
                    request.password(), request.ssn());
            registerSuccessCounter.increment();
            return user;
        } catch (DuplicateEmailException | DuplicateSsnException | ValidationException e) {
            registerFailureCounter.increment();
            throw e;
        }
    }

    private User registerInternal(String email, String firstName, String lastName,
                                  String password, String ssn) {
        validateFirstName(firstName);
        validateLastName(lastName);
        validateEmail(email);
        validatePassword(password);
        validateSsn(ssn);

        // Email is stored case-insensitively. Normalize at the boundary so all
        // downstream comparisons and persistence are lowercase.
        String normalizedEmail = email.trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateEmailException("Email already exists: " + normalizedEmail);
        }

        String passwordHash = passwordEncoder.encode(password);
        String ssnEncrypted = ssnEncryptionUtil.encrypt(ssn);

        // Pre-check SSN uniqueness so we surface a sane 409 rather than letting
        // the DB unique constraint fall through to a 500. Never include the SSN
        // value (raw or encrypted) in the exception message — PII rule.
        if (userRepository.existsBySsnEncrypted(ssnEncrypted)) {
            throw new DuplicateSsnException("SSN already registered");
        }

        User user = new User(normalizedEmail, passwordHash, firstName, lastName, ssnEncrypted);
        // role defaults to USER via the entity's field initializer.
        // emailVerified defaults to false — flipped to true when the user clicks the link.
        user = userRepository.save(user);
        LOGGER.log(Level.INFO, "User registered with ID: {0}", user.getUserId());

        // Email send is best-effort. If SMTP is down or rejects, the user is still
        // registered and can request a fresh link via /resend-verification. Swallowing
        // here also keeps a transient mail failure from rolling back the user insert.
        try {
            emailVerificationService.sendVerificationEmail(user);
        } catch (RuntimeException ex) {
            LOGGER.log(Level.WARNING,
                    "Verification email send failed for user " + user.getUserId()
                            + " — registration continues; user can resend.", ex);
        }
        return user;
    }

    private User createUser(String email, String firstName, String lastName,
                            String password, String ssn) {
        validateFirstName(firstName);
        validateLastName(lastName);
        validateEmail(email);
        validateEmailUnique(email);
        validatePassword(password);
        validateSsn(ssn);

        String passwordHash = passwordEncoder.encode(password);
        String ssnEncrypted = encryptSsn(ssn);

        User user = new User(email, passwordHash, firstName, lastName, ssnEncrypted);
        user = userRepository.save(user);
        LOGGER.log(Level.INFO, "New user created with ID: {0}", user.getUserId());
        return user;
    }

    private String encryptSsn(String ssn) {
        return ssnEncryptionUtil.encrypt(ssn);
    }

    public String decryptSsn(String encryptedSsn) {
        return ssnEncryptionUtil.decrypt(encryptedSsn);
    }

    private void validateFirstName(String firstName) {
        if (firstName == null || firstName.trim().isEmpty()) {
            throw new ValidationException("First name is required and cannot be empty.");
        }
    }

    private void validateLastName(String lastName) {
        if (lastName == null || lastName.trim().isEmpty()) {
            throw new ValidationException("Last name is required and cannot be empty.");
        }
    }

    private void validateEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new ValidationException("Email is required and cannot be empty.");
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ValidationException("Invalid email format: " + email);
        }
    }

    private void validateEmailUnique(String email) {
        if (userRepository.existsByEmail(email)) {
            throw new ValidationException("Email already exists: " + email);
        }
    }

    private void validatePassword(String password) {
        if (password == null || password.trim().isEmpty()) {
            throw new ValidationException("Password is required and cannot be empty.");
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters long.");
        }
    }

    private void validateSsn(String ssn) {
        if (ssn == null || ssn.trim().isEmpty()) {
            throw new ValidationException("SSN is required and cannot be empty.");
        }
        if (!SSN_PATTERN.matcher(ssn).matches()) {
            throw new ValidationException(
                    "SSN must be exactly 9 digits with no letters or special characters.");
        }
    }
}
