package com.capstoneproject.service;

import com.capstoneproject.dto.RegisterRequest;
import com.capstoneproject.entity.Role;
import com.capstoneproject.entity.User;
import com.capstoneproject.exception.DuplicateEmailException;
import com.capstoneproject.exception.DuplicateSsnException;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.util.SsnEncryptionUtil;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceRegistrationTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private SsnEncryptionUtil ssnEncryptionUtil;

    @Mock
    private EmailVerificationService emailVerificationService;

    @InjectMocks
    private UserService userService;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

    private static final String VALID_EMAIL = "alice@example.com";
    private static final String VALID_PASSWORD = "Password123";
    private static final String VALID_FIRST_NAME = "Alice";
    private static final String VALID_LAST_NAME = "Doe";
    private static final String VALID_SSN = "123456789";

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, passwordEncoder, ssnEncryptionUtil,
                emailVerificationService, meterRegistry);
    }

    @Test
    void register_validRequest_savesUserWithRoleUSER() {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL, VALID_PASSWORD, VALID_FIRST_NAME, VALID_LAST_NAME, VALID_SSN);

        when(userRepository.existsByEmail(VALID_EMAIL)).thenReturn(false);
        when(ssnEncryptionUtil.encrypt(VALID_SSN)).thenReturn("ENC_SSN");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User result = userService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertEquals(VALID_EMAIL, saved.getEmail());
        assertEquals(VALID_FIRST_NAME, saved.getFirstName());
        assertEquals(VALID_LAST_NAME, saved.getLastName());
        assertEquals(Role.USER, saved.getRole());

        // Password is BCrypt-hashed, not plaintext.
        assertNotEquals(VALID_PASSWORD, saved.getPasswordHash());
        assertTrue(passwordEncoder.matches(VALID_PASSWORD, saved.getPasswordHash()));

        // SSN is encrypted (we mocked encryption to return "ENC_SSN").
        assertEquals("ENC_SSN", saved.getSsnEncrypted());
        assertNotEquals(VALID_SSN, saved.getSsnEncrypted());

        assertEquals(saved, result);
    }

    @Test
    void register_duplicateEmail_throwsDuplicateEmailException() {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL, VALID_PASSWORD, VALID_FIRST_NAME, VALID_LAST_NAME, VALID_SSN);

        when(userRepository.existsByEmail(VALID_EMAIL)).thenReturn(true);

        DuplicateEmailException ex = assertThrows(DuplicateEmailException.class,
                () -> userService.register(request));
        assertTrue(ex.getMessage().contains("Email already exists"));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_blankEmail_throwsValidationException() {
        RegisterRequest request = new RegisterRequest(
                "", VALID_PASSWORD, VALID_FIRST_NAME, VALID_LAST_NAME, VALID_SSN);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> userService.register(request));
        assertTrue(ex.getMessage().contains("Email"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_invalidEmailFormat_throwsValidationException() {
        RegisterRequest request = new RegisterRequest(
                "not-an-email", VALID_PASSWORD, VALID_FIRST_NAME, VALID_LAST_NAME, VALID_SSN);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> userService.register(request));
        assertTrue(ex.getMessage().contains("Invalid email format"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_passwordTooShort_throwsValidationException() {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL, "Short1", VALID_FIRST_NAME, VALID_LAST_NAME, VALID_SSN);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> userService.register(request));
        assertTrue(ex.getMessage().contains("at least 8 characters"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_invalidSsnFormat_throwsValidationException() {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL, VALID_PASSWORD, VALID_FIRST_NAME, VALID_LAST_NAME, "12345");

        ValidationException ex = assertThrows(ValidationException.class,
                () -> userService.register(request));
        assertTrue(ex.getMessage().contains("SSN must be exactly 9 digits"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_blankFirstName_throwsValidationException() {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL, VALID_PASSWORD, "", VALID_LAST_NAME, VALID_SSN);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> userService.register(request));
        assertTrue(ex.getMessage().contains("First name"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_blankLastName_throwsValidationException() {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL, VALID_PASSWORD, VALID_FIRST_NAME, "", VALID_SSN);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> userService.register(request));
        assertTrue(ex.getMessage().contains("Last name"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_duplicateSsn_throwsDuplicateSsnException() {
        RegisterRequest request = new RegisterRequest(
                VALID_EMAIL, VALID_PASSWORD, VALID_FIRST_NAME, VALID_LAST_NAME, VALID_SSN);

        when(userRepository.existsByEmail(VALID_EMAIL)).thenReturn(false);
        when(ssnEncryptionUtil.encrypt(VALID_SSN)).thenReturn("ENC_SSN");
        when(userRepository.existsBySsnEncrypted("ENC_SSN")).thenReturn(true);

        DuplicateSsnException ex = assertThrows(DuplicateSsnException.class,
                () -> userService.register(request));

        // The message must NOT include the SSN (raw or encrypted) — PII rule.
        assertTrue(!ex.getMessage().contains(VALID_SSN));
        assertTrue(!ex.getMessage().contains("ENC_SSN"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_emailWithMixedCase_normalizesToLowercaseBeforeDuplicateCheck() {
        String mixedCaseEmail = "Alice@Example.COM";
        String normalizedEmail = "alice@example.com";

        RegisterRequest request = new RegisterRequest(
                mixedCaseEmail, VALID_PASSWORD, VALID_FIRST_NAME, VALID_LAST_NAME, VALID_SSN);

        when(userRepository.existsByEmail(normalizedEmail)).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> userService.register(request));

        // Duplicate check must be against the normalized form, never the raw mixed-case input.
        verify(userRepository).existsByEmail(normalizedEmail);
        verify(userRepository, never()).existsByEmail(mixedCaseEmail);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_emailWithMixedCase_storesAsLowercase() {
        RegisterRequest request = new RegisterRequest(
                "Alice@Example.COM", VALID_PASSWORD, VALID_FIRST_NAME, VALID_LAST_NAME, VALID_SSN);

        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(ssnEncryptionUtil.encrypt(VALID_SSN)).thenReturn("ENC_SSN");
        when(userRepository.existsBySsnEncrypted("ENC_SSN")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        userService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("alice@example.com", captor.getValue().getEmail());
    }

    // NOTE: A leading/trailing whitespace test was specified but cannot run
    // without modifying the existing private validateEmail method (which is
    // off-limits per the task's hard constraints). The trim() in
    // registerInternal is still in place for defense-in-depth — if a future
    // change relaxes validateEmail to allow padded input, the trim will
    // already do the right thing.
}