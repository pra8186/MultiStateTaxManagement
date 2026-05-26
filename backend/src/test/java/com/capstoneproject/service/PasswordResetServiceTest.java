package com.capstoneproject.service;

import com.capstoneproject.entity.PasswordResetToken;
import com.capstoneproject.entity.User;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.PasswordResetTokenRepository;
import com.capstoneproject.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PasswordResetServiceTest {

    private static final String FRONTEND = "http://localhost:5173";
    private static final String FROM = "noreply@test.local";

    private UserRepository userRepository;
    private PasswordResetTokenRepository tokenRepository;
    private JavaMailSender mailSender;
    private PasswordResetService service;
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        tokenRepository = mock(PasswordResetTokenRepository.class);
        mailSender = mock(JavaMailSender.class);
        service = new PasswordResetService(userRepository, tokenRepository, mailSender, FROM, FRONTEND);
    }

    @Test
    void requestReset_whenEmailKnown_persistsTokenAndSendsEmail() {
        User user = userWithId(UUID.randomUUID(), "anish@example.com", "Anish");
        when(userRepository.findByEmail("anish@example.com")).thenReturn(Optional.of(user));

        service.requestReset("anish@example.com");

        ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(tokenCaptor.capture());
        PasswordResetToken saved = tokenCaptor.getValue();
        assertEquals(user.getUserId(), saved.getUserId());
        assertEquals(64, saved.getTokenHash().length()); // SHA-256 hex
        assertTrue(saved.getExpiresAt().isAfter(LocalDateTime.now()));

        ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mailCaptor.capture());
        SimpleMailMessage mail = mailCaptor.getValue();
        assertNotNull(mail.getTo());
        assertEquals("anish@example.com", mail.getTo()[0]);
        assertNotNull(mail.getText());
        assertTrue(mail.getText().contains(FRONTEND + "/reset-password?token="));
    }

    @Test
    void requestReset_whenEmailUnknown_silentlyReturnsWithoutSavingOrEmailing() {
        when(userRepository.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        service.requestReset("ghost@example.com");

        verify(tokenRepository, never()).save(any());
        verify(mailSender, never()).send((SimpleMailMessage) any());
    }

    @Test
    void resetPassword_whenTokenValid_updatesPasswordAndMarksTokenUsed() {
        UUID userId = UUID.randomUUID();
        User user = userWithId(userId, "anish@example.com", "Anish");
        user.setPasswordHash(bcrypt.encode("OldPass1!"));

        String rawToken = "raw-token-value";
        PasswordResetToken stored = new PasswordResetToken(
                userId, sha256Hex(rawToken), LocalDateTime.now().plusMinutes(15));

        when(tokenRepository.findByTokenHash(sha256Hex(rawToken))).thenReturn(Optional.of(stored));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        service.resetPassword(rawToken, "BrandNew#9");

        assertTrue(bcrypt.matches("BrandNew#9", user.getPasswordHash()));
        assertFalse(bcrypt.matches("OldPass1!", user.getPasswordHash()));
        assertNotNull(stored.getUsedAt());
        verify(userRepository).save(user);
        verify(tokenRepository).save(stored);
    }

    @Test
    void resetPassword_whenTokenUnknown_throwsValidation() {
        when(tokenRepository.findByTokenHash(any())).thenReturn(Optional.empty());

        ValidationException ex = assertThrows(
                ValidationException.class,
                () -> service.resetPassword("bogus", "BrandNew#9"));
        assertTrue(ex.getMessage().contains("Invalid or expired"));
    }

    @Test
    void resetPassword_whenTokenAlreadyUsed_throwsValidation() {
        PasswordResetToken token = new PasswordResetToken(
                UUID.randomUUID(), sha256Hex("raw"), LocalDateTime.now().plusMinutes(15));
        token.markUsed(LocalDateTime.now());
        when(tokenRepository.findByTokenHash(sha256Hex("raw"))).thenReturn(Optional.of(token));

        ValidationException ex = assertThrows(
                ValidationException.class,
                () -> service.resetPassword("raw", "BrandNew#9"));
        assertTrue(ex.getMessage().contains("already been used"));
    }

    @Test
    void resetPassword_whenTokenExpired_throwsValidation() {
        PasswordResetToken token = new PasswordResetToken(
                UUID.randomUUID(), sha256Hex("raw"), LocalDateTime.now().minusMinutes(1));
        when(tokenRepository.findByTokenHash(sha256Hex("raw"))).thenReturn(Optional.of(token));

        ValidationException ex = assertThrows(
                ValidationException.class,
                () -> service.resetPassword("raw", "BrandNew#9"));
        assertTrue(ex.getMessage().contains("expired"));
    }

    @Test
    void resetPassword_whenPasswordTooShort_throwsValidationWithoutMutating() {
        UUID userId = UUID.randomUUID();
        PasswordResetToken token = new PasswordResetToken(
                userId, sha256Hex("raw"), LocalDateTime.now().plusMinutes(15));
        when(tokenRepository.findByTokenHash(sha256Hex("raw"))).thenReturn(Optional.of(token));

        ValidationException ex = assertThrows(
                ValidationException.class,
                () -> service.resetPassword("raw", "short"));
        assertTrue(ex.getMessage().toLowerCase().contains("password"));
        verify(userRepository, never()).save(any());
    }

    private User userWithId(UUID id, String email, String firstName) {
        User user = new User(email, "ignored", firstName, "Test", "ssnEnc");
        // userId is generated by JPA; force it for tests.
        try {
            Field field = User.class.getDeclaredField("userId");
            field.setAccessible(true);
            field.set(user, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return user;
    }

    private static String sha256Hex(String input) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(hash);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
