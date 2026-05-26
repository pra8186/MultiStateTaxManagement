package com.capstoneproject.service;

import com.capstoneproject.entity.User;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.util.SsnEncryptionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class UserServiceTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TaxProfileRepositoryV1 taxProfileRepository;

    @Autowired
    private SsnEncryptionUtil ssnEncryptionUtil;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        taxProfileRepository.deleteAll();
        userRepository.deleteAll();
    }

    // ========== POSITIVE TEST CASES ==========

    @Test
    void shouldCreateNewUserWhenEmailDoesNotExist() {
        User user = userService.findOrCreateUser(
                "new@example.com", "John", "Doe", "Password123", "123456789");

        assertNotNull(user.getUserId());
        assertEquals("new@example.com", user.getEmail());
        assertEquals("John", user.getFirstName());
        assertEquals("Doe", user.getLastName());
    }

    @Test
    void shouldReturnExistingUserWhenEmailAlreadyExists() {
        User firstCall = userService.findOrCreateUser(
                "existing@example.com", "Jane", "Smith", "Password123", "123456789");

        User secondCall = userService.findOrCreateUser(
                "existing@example.com", "Jane", "Smith", "Password123", "123456789");

        assertEquals(firstCall.getUserId(), secondCall.getUserId());
        assertEquals(1, userRepository.count());
    }

    @Test
    void shouldReturnExistingUserEvenWithDifferentNameFields() {
        User firstCall = userService.findOrCreateUser(
                "same@example.com", "Original", "Name", "Password123", "123456789");

        User secondCall = userService.findOrCreateUser(
                "same@example.com", "Different", "Name", "Password123", "987654321");

        assertEquals(firstCall.getUserId(), secondCall.getUserId());
        assertEquals("Original", secondCall.getFirstName());
    }

    @Test
    void shouldHashPasswordWithBCrypt() {
        String plainPassword = "SecurePass123";
        User user = userService.findOrCreateUser(
                "hash@example.com", "Hash", "Test", plainPassword, "111222333");

        assertNotEquals(plainPassword, user.getPasswordHash());
        assertTrue(passwordEncoder.matches(plainPassword, user.getPasswordHash()));
    }

    @Test
    void shouldEncryptSsnNotStorePlainText() {
        String plainSsn = "123456789";
        User user = userService.findOrCreateUser(
                "ssn@example.com", "Ssn", "Test", "Password123", plainSsn);

        assertNotEquals(plainSsn, user.getSsnEncrypted());
        String decrypted = ssnEncryptionUtil.decrypt(user.getSsnEncrypted());
        assertEquals(plainSsn, decrypted);
    }

    // ========== NEGATIVE TEST CASES ==========

    @Test
    void shouldRejectEmptyFirstName() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "test@example.com", "", "Doe", "Password123", "123456789"));

        assertTrue(exception.getMessage().contains("First name"));
    }

    @Test
    void shouldRejectNullFirstName() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "test@example.com", null, "Doe", "Password123", "123456789"));

        assertTrue(exception.getMessage().contains("First name"));
    }

    @Test
    void shouldRejectEmptyLastName() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "test@example.com", "John", "", "Password123", "123456789"));

        assertTrue(exception.getMessage().contains("Last name"));
    }

    @Test
    void shouldRejectNullLastName() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "test@example.com", "John", null, "Password123", "123456789"));

        assertTrue(exception.getMessage().contains("Last name"));
    }

    @Test
    void shouldRejectEmptyEmail() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "", "John", "Doe", "Password123", "123456789"));

        assertTrue(exception.getMessage().contains("Email"));
    }

    @Test
    void shouldRejectNullEmail() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        null, "John", "Doe", "Password123", "123456789"));

        assertTrue(exception.getMessage().contains("Email"));
    }

    @Test
    void shouldRejectInvalidEmailFormatNoAtSymbol() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "invalidemail", "John", "Doe", "Password123", "123456789"));

        assertTrue(exception.getMessage().contains("Invalid email format"));
    }

    @Test
    void shouldRejectInvalidEmailFormatNoDomain() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "user@", "John", "Doe", "Password123", "123456789"));

        assertTrue(exception.getMessage().contains("Invalid email format"));
    }

    @Test
    void shouldRejectNullPassword() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "test@example.com", "John", "Doe", null, "123456789"));

        assertTrue(exception.getMessage().contains("Password is required"));
    }

    @Test
    void shouldRejectEmptyPassword() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "test@example.com", "John", "Doe", "", "123456789"));

        assertTrue(exception.getMessage().contains("Password is required"));
    }

    @Test
    void shouldRejectPasswordShorterThan8Characters() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "test@example.com", "John", "Doe", "Short1", "123456789"));

        assertTrue(exception.getMessage().contains("at least 8 characters"));
    }

    @Test
    void shouldRejectNullSsn() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "test@example.com", "John", "Doe", "Password123", null));

        assertTrue(exception.getMessage().contains("SSN is required"));
    }

    @Test
    void shouldRejectEmptySsn() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "test@example.com", "John", "Doe", "Password123", ""));

        assertTrue(exception.getMessage().contains("SSN is required"));
    }

    @Test
    void shouldRejectSsnNotExactly9Digits() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "test@example.com", "John", "Doe", "Password123", "12345"));

        assertTrue(exception.getMessage().contains("SSN must be exactly 9 digits"));
    }

    @Test
    void shouldRejectSsnWithLetters() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "test@example.com", "John", "Doe", "Password123", "12345abcd"));

        assertTrue(exception.getMessage().contains("SSN must be exactly 9 digits"));
    }

    @Test
    void shouldRejectSsnWithSpecialCharacters() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.findOrCreateUser(
                        "test@example.com", "John", "Doe", "Password123", "123-45-678"));

        assertTrue(exception.getMessage().contains("SSN must be exactly 9 digits"));
    }
}
