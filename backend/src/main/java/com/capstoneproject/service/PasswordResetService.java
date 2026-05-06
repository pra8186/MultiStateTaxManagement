package com.capstoneproject.service;

import com.capstoneproject.entity.PasswordResetToken;
import com.capstoneproject.entity.User;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.PasswordResetTokenRepository;
import com.capstoneproject.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    private static final Duration TOKEN_TTL = Duration.ofMinutes(15);
    private static final int TOKEN_BYTES = 32;
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final JavaMailSender mailSender;
    private final BCryptPasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom;
    private final String mailFrom;
    private final String frontendBaseUrl;

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            JavaMailSender mailSender,
            @Value("${app.mail.from}") String mailFrom,
            @Value("${app.frontend.base-url}") String frontendBaseUrl) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.mailSender = mailSender;
        this.passwordEncoder = new BCryptPasswordEncoder();
        this.secureRandom = new SecureRandom();
        this.mailFrom = mailFrom;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    @Transactional
    public void requestReset(String email) {
        // Match the registration flow which stores emails lowercase, so a request
        // for "Anish@Gmail.com" finds a row stored as "anish@gmail.com".
        String normalized = email == null ? "" : email.trim().toLowerCase();
        Optional<User> maybeUser = userRepository.findByEmail(normalized);
        if (maybeUser.isEmpty()) {
            // Don't reveal whether the email is registered. Return silently.
            log.info("Forgot-password requested for unknown email");
            return;
        }
        User user = maybeUser.get();

        String rawToken = generateRawToken();
        String tokenHash = sha256(rawToken);
        LocalDateTime expiresAt = LocalDateTime.now().plus(TOKEN_TTL);

        tokenRepository.save(new PasswordResetToken(user.getUserId(), tokenHash, expiresAt));

        String resetLink = frontendBaseUrl + "/reset-password?token=" + rawToken;
        sendResetEmail(user, resetLink);
        log.info("Password reset email dispatched for user {}", user.getUserId());
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        String tokenHash = sha256(rawToken);
        PasswordResetToken token = tokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ValidationException("Invalid or expired reset link."));

        LocalDateTime now = LocalDateTime.now();
        if (token.isUsed()) {
            throw new ValidationException("This reset link has already been used.");
        }
        if (token.isExpired(now)) {
            throw new ValidationException("This reset link has expired. Please request a new one.");
        }

        validatePasswordStrength(newPassword);

        User user = userRepository.findById(token.getUserId())
                .orElseThrow(() -> new ValidationException("Invalid or expired reset link."));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        token.markUsed(now);
        tokenRepository.save(token);
        log.info("Password reset completed for user {}", user.getUserId());
    }

    private void sendResetEmail(User user, String resetLink) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(user.getEmail());
        message.setSubject("Reset your Multi-State Tax Calculator password");
        message.setText(
                "Hi " + user.getFirstName() + ",\n\n"
                        + "We received a request to reset your password. Click the link below to choose a new one. "
                        + "This link expires in 15 minutes.\n\n"
                        + resetLink + "\n\n"
                        + "If you didn't request this, you can safely ignore this email.\n\n"
                        + "— Multi-State Tax Calculator");
        mailSender.send(message);
    }

    private String generateRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }

    private void validatePasswordStrength(String password) {
        // Match the registration flow's policy: length-only, no character-class rules.
        // The frontend's PasswordStrengthMeter is advisory; the meter is shared across
        // signup and reset for visual consistency.
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters long.");
        }
    }
}
