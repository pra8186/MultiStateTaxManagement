package com.capstoneproject.service;

import com.capstoneproject.entity.User;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class EmailVerificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailVerificationService.class);

    private final UserRepository userRepository;
    private final JavaMailSender mailSender;
    private final JwtUtil jwtUtil;
    private final String mailFrom;
    private final String frontendBaseUrl;

    public EmailVerificationService(
            UserRepository userRepository,
            JavaMailSender mailSender,
            JwtUtil jwtUtil,
            @Value("${app.mail.from}") String mailFrom,
            @Value("${app.frontend.base-url}") String frontendBaseUrl) {
        this.userRepository = userRepository;
        this.mailSender = mailSender;
        this.jwtUtil = jwtUtil;
        this.mailFrom = mailFrom;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    public void sendVerificationEmail(User user) {
        String token = jwtUtil.generateVerificationToken(user.getUserId());
        String verificationLink = frontendBaseUrl + "/verify-email?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(user.getEmail());
        message.setSubject("Verify your Multi-State Tax Calculator email");
        message.setText(
                "Hi " + user.getFirstName() + ",\n\n"
                        + "Thanks for signing up! Please click the link below to verify your "
                        + "email address and activate your account. This link expires in 24 hours.\n\n"
                        + verificationLink + "\n\n"
                        + "If you didn't create an account, you can safely ignore this email.\n\n"
                        + "— Multi-State Tax Calculator");
        mailSender.send(message);
        log.info("Verification email dispatched for user {}", user.getUserId());
    }

    @Transactional
    public void verifyToken(String token) {
        if (token == null || token.isBlank()) {
            throw new ValidationException("Verification token is required.");
        }

        Optional<Claims> maybeClaims = jwtUtil.parseVerificationClaims(token);
        if (maybeClaims.isEmpty()) {
            throw new ValidationException(
                    "This verification link is invalid or has expired. Please request a new one.");
        }

        UUID userId = UUID.fromString(maybeClaims.get().getSubject());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException(
                        "This verification link is invalid or has expired. Please request a new one."));

        if (user.isEmailVerified()) {
            // Idempotent: a second click on the same (or a previously-resent) link is harmless.
            log.info("Email verification skipped — already verified for user {}", userId);
            return;
        }

        user.setEmailVerified(true);
        userRepository.save(user);
        log.info("Email verified for user {}", userId);
    }

    @Transactional
    public void resendVerificationEmail(String email) {
        // Mirror the forgot-password contract: don't reveal whether the email is registered.
        // Silently no-op for unknown / already-verified accounts.
        String normalized = email == null ? "" : email.trim().toLowerCase();
        Optional<User> maybeUser = userRepository.findByEmail(normalized);
        if (maybeUser.isEmpty()) {
            log.info("Resend-verification requested for unknown email");
            return;
        }
        User user = maybeUser.get();
        if (user.isEmailVerified()) {
            log.info("Resend-verification skipped — already verified for user {}", user.getUserId());
            return;
        }
        sendVerificationEmail(user);
    }
}