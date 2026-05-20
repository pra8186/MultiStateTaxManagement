package com.capstoneproject.service;

import com.capstoneproject.entity.User;
import com.capstoneproject.exception.AuthFailedException;
import com.capstoneproject.exception.EmailNotVerifiedException;
import com.capstoneproject.repository.UserRepository;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final GoogleIdTokenVerifier googleVerifier;

    // Login counters split by method (email vs google) and result (success vs failure).
    // A spike in email login failures can indicate a brute-force attempt.
    // A spike in google failures can indicate token expiry or client-id misconfiguration.
    private final Counter emailLoginSuccessCounter;
    private final Counter emailLoginFailureCounter;
    private final Counter googleLoginSuccessCounter;
    private final Counter googleLoginFailureCounter;

    public AuthService(UserRepository userRepository,
                       BCryptPasswordEncoder passwordEncoder,
                       @Value("${google.client-id}") String googleClientId,
                       MeterRegistry meterRegistry) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.googleVerifier = new GoogleIdTokenVerifier.Builder(
                new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(Collections.singletonList(googleClientId))
                .build();

        this.emailLoginSuccessCounter = Counter.builder("statetrack.auth.login")
                .tag("method", "email")
                .tag("result", "success")
                .description("Successful email/password login attempts")
                .register(meterRegistry);

        this.emailLoginFailureCounter = Counter.builder("statetrack.auth.login")
                .tag("method", "email")
                .tag("result", "failure")
                .description("Failed email/password login attempts")
                .register(meterRegistry);

        this.googleLoginSuccessCounter = Counter.builder("statetrack.auth.login")
                .tag("method", "google")
                .tag("result", "success")
                .description("Successful Google OAuth login attempts")
                .register(meterRegistry);

        this.googleLoginFailureCounter = Counter.builder("statetrack.auth.login")
                .tag("method", "google")
                .tag("result", "failure")
                .description("Failed Google OAuth login attempts")
                .register(meterRegistry);
    }

    @Transactional(readOnly = true)
    public User authenticateWithEmail(String email, String password) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    emailLoginFailureCounter.increment();
                    return new AuthFailedException("Invalid email or password");
                });

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            emailLoginFailureCounter.increment();
            throw new AuthFailedException("Invalid email or password");
        }

        if (!user.isEmailVerified()) {
            throw new EmailNotVerifiedException(
                    "Please verify your email address before logging in.");
        }

        emailLoginSuccessCounter.increment();
        return user;
    }

    @Transactional(readOnly = true)
    public User authenticateWithGoogle(String idTokenString) {
        try {
            GoogleIdToken idToken = verifyGoogleToken(idTokenString);
            GoogleIdToken.Payload payload = idToken.getPayload();
            String email = payload.getEmail();

            if (email == null || email.isBlank()) {
                googleLoginFailureCounter.increment();
                throw new AuthFailedException("Google account has no email");
            }

            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> {
                        googleLoginFailureCounter.increment();
                        return new AuthFailedException(
                                "No account found for this email. Please register first.");
                    });

            googleLoginSuccessCounter.increment();
            return user;
        } catch (AuthFailedException e) {
            throw e;
        } catch (RuntimeException e) {
            googleLoginFailureCounter.increment();
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public User getUserById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new AuthFailedException("User not found"));
    }

    private GoogleIdToken verifyGoogleToken(String idTokenString) {
        try {
            GoogleIdToken idToken = googleVerifier.verify(idTokenString);
            if (idToken == null) {
                throw new AuthFailedException("Invalid Google ID token");
            }
            return idToken;
        } catch (GeneralSecurityException | IOException e) {
            logger.error("Google token verification failed", e);
            throw new AuthFailedException("Google token verification failed", e);
        }
    }
}
