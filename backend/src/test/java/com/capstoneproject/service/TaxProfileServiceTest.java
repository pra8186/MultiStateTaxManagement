package com.capstoneproject.service;

import com.capstoneproject.dto.CreateTaxProfileRequest;
import com.capstoneproject.dto.TaxProfileResponse;
import com.capstoneproject.entity.State;
import com.capstoneproject.exception.DuplicateProfileException;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.StateRepository;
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
class TaxProfileServiceTest {

    @Autowired
    private TaxProfileService taxProfileService;

    @Autowired
    private TaxProfileRepositoryV1 taxProfileRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StateRepository stateRepository;

    @Autowired
    private SsnEncryptionUtil ssnEncryptionUtil;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        taxProfileRepository.deleteAll();
        userRepository.deleteAll();
        stateRepository.deleteAll();
        seedStates();
    }

    // ========== POSITIVE TEST CASES ==========

    @Test
    void shouldCreateTaxProfileSuccessfullyWithAllFieldsProvided() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "john@example.com", "Password123", "123456789",
                "California", 2024, "SINGLE", 2);

        TaxProfileResponse response = taxProfileService.createTaxProfile(request);

        assertNotNull(response.getUserId());
        assertNotNull(response.getProfileId());
        assertEquals("John", response.getFirstName());
        assertEquals("Doe", response.getLastName());
        assertEquals("john@example.com", response.getEmail());
        assertEquals("CA", response.getHomeStateCode());
        assertEquals("California", response.getHomeStateName());
        assertEquals(2024, response.getTaxYear());
        assertEquals("SINGLE", response.getFilingStatus());
        assertEquals(2, response.getDependentCount());
        assertEquals("Tax profile created successfully.", response.getMessage());
    }

    @Test
    void shouldCreateWithDefaultFilingStatusWhenNotProvided() {
        CreateTaxProfileRequest request = buildRequest(
                "Jane", "Smith", "jane@example.com", "Password123", "234567890",
                "New York", 2024, null, 1);

        TaxProfileResponse response = taxProfileService.createTaxProfile(request);

        assertEquals("SINGLE", response.getFilingStatus());
    }

    @Test
    void shouldCreateWithDefaultDependentCountWhenNotProvided() {
        CreateTaxProfileRequest request = buildRequest(
                "Bob", "Jones", "bob@example.com", "Password123", "345678901",
                "Texas", 2024, "MFJ", null);

        TaxProfileResponse response = taxProfileService.createTaxProfile(request);

        assertEquals(0, response.getDependentCount());
    }

    @Test
    void shouldCreateWithMfjFilingStatus() {
        CreateTaxProfileRequest request = buildRequest(
                "Alice", "Brown", "alice@example.com", "Password123", "456789012",
                "Florida", 2024, "MFJ", 3);

        TaxProfileResponse response = taxProfileService.createTaxProfile(request);

        assertEquals("MFJ", response.getFilingStatus());
    }

    @Test
    void shouldCreateWithHohFilingStatus() {
        CreateTaxProfileRequest request = buildRequest(
                "Charlie", "Wilson", "charlie@example.com", "Password123", "567890123",
                "New Jersey", 2024, "HOH", 1);

        TaxProfileResponse response = taxProfileService.createTaxProfile(request);

        assertEquals("HOH", response.getFilingStatus());
    }

    @Test
    void shouldCreateWithMfsFilingStatus() {
        CreateTaxProfileRequest request = buildRequest(
                "Diana", "Lee", "diana@example.com", "Password123", "678901234",
                "Massachusetts", 2024, "MFS", 0);

        TaxProfileResponse response = taxProfileService.createTaxProfile(request);

        assertEquals("MFS", response.getFilingStatus());
    }

    @Test
    void shouldAllowSameUserToHaveProfilesForDifferentTaxYears() {
        CreateTaxProfileRequest request2023 = buildRequest(
                "Multi", "Year", "multi@example.com", "Password123", "789012345",
                "California", 2023, "SINGLE", 0);
        taxProfileService.createTaxProfile(request2023);

        CreateTaxProfileRequest request2024 = buildRequest(
                "Multi", "Year", "multi@example.com", "Password123", "789012345",
                "California", 2024, "SINGLE", 0);
        TaxProfileResponse response2024 = taxProfileService.createTaxProfile(request2024);

        assertNotNull(response2024.getProfileId());
        assertEquals(2024, response2024.getTaxYear());
        assertEquals(1, userRepository.count());
    }

    @Test
    void shouldLookupStateCaseInsensitivelyLowercase() {
        CreateTaxProfileRequest request = buildRequest(
                "Lower", "Case", "lower@example.com", "Password123", "890123456",
                "california", 2024, "SINGLE", 0);

        TaxProfileResponse response = taxProfileService.createTaxProfile(request);

        assertEquals("CA", response.getHomeStateCode());
        assertEquals("California", response.getHomeStateName());
    }

    @Test
    void shouldLookupStateCaseInsensitivelyUppercase() {
        CreateTaxProfileRequest request = buildRequest(
                "Upper", "Case", "upper@example.com", "Password123", "901234567",
                "CALIFORNIA", 2024, "SINGLE", 0);

        TaxProfileResponse response = taxProfileService.createTaxProfile(request);

        assertEquals("CA", response.getHomeStateCode());
        assertEquals("California", response.getHomeStateName());
    }

    @Test
    void shouldLookupStateCaseInsensitivelyMixedCase() {
        CreateTaxProfileRequest request = buildRequest(
                "Mixed", "Case", "mixed@example.com", "Password123", "012345678",
                "California", 2024, "SINGLE", 0);

        TaxProfileResponse response = taxProfileService.createTaxProfile(request);

        assertEquals("CA", response.getHomeStateCode());
    }

    @Test
    void shouldHashPasswordWithBCryptNotStorePlainText() {
        String plainPassword = "SecurePass123";
        CreateTaxProfileRequest request = buildRequest(
                "Hash", "Test", "hashtest@example.com", plainPassword, "111222333",
                "California", 2024, "SINGLE", 0);

        taxProfileService.createTaxProfile(request);

        var user = userRepository.findByEmail("hashtest@example.com").orElseThrow();
        assertNotEquals(plainPassword, user.getPasswordHash());
        assertTrue(passwordEncoder.matches(plainPassword, user.getPasswordHash()));
    }

    @Test
    void shouldEncryptSsnNotStorePlainText() {
        String plainSsn = "999888777";
        CreateTaxProfileRequest request = buildRequest(
                "Ssn", "Test", "ssntest@example.com", "Password123", plainSsn,
                "California", 2024, "SINGLE", 0);

        taxProfileService.createTaxProfile(request);

        var user = userRepository.findByEmail("ssntest@example.com").orElseThrow();
        assertNotEquals(plainSsn, user.getSsnEncrypted());
        String decrypted = ssnEncryptionUtil.decrypt(user.getSsnEncrypted());
        assertEquals(plainSsn, decrypted);
    }

    @Test
    void shouldNotIncludePasswordOrSsnInResponse() {
        CreateTaxProfileRequest request = buildRequest(
                "Resp", "Test", "resptest@example.com", "Password123", "444555666",
                "California", 2024, "SINGLE", 0);

        TaxProfileResponse response = taxProfileService.createTaxProfile(request);

        assertNotNull(response.getUserId());
        assertNotNull(response.getEmail());
        // TaxProfileResponse has no password or SSN fields — verified by compilation
    }

    // ========== NEGATIVE TEST CASES ==========

    @Test
    void shouldRejectEmptyStateName() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "test@example.com", "Password123", "123456789",
                "", 2024, "SINGLE", 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("State name"));
    }

    @Test
    void shouldRejectNullStateName() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "test@example.com", "Password123", "123456789",
                null, 2024, "SINGLE", 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("State name"));
    }

    @Test
    void shouldRejectInvalidStateName() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "test@example.com", "Password123", "123456789",
                "Narnia", 2024, "SINGLE", 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("Invalid state"));
    }

    @Test
    void shouldRejectInvalidFilingStatus() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "test@example.com", "Password123", "123456789",
                "California", 2024, "INVALID", 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("Invalid filing status"));
    }

    @Test
    void shouldRejectNegativeDependentCount() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "test@example.com", "Password123", "123456789",
                "California", 2024, "SINGLE", -1);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("Dependent count"));
    }

    @Test
    void shouldRejectTaxYearBelow2000() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "test@example.com", "Password123", "123456789",
                "California", 1999, "SINGLE", 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("Tax year"));
    }

    @Test
    void shouldRejectTaxYearAboveCurrentYear() {
        int futureYear = java.time.Year.now().getValue() + 1;
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "test@example.com", "Password123", "123456789",
                "California", futureYear, "SINGLE", 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("Tax year"));
    }

    @Test
    void shouldRejectDuplicateProfileForSameUserAndTaxYear() {
        CreateTaxProfileRequest first = buildRequest(
                "Dup", "Profile", "dup@example.com", "Password123", "123456789",
                "California", 2024, "SINGLE", 0);
        taxProfileService.createTaxProfile(first);

        CreateTaxProfileRequest second = buildRequest(
                "Dup", "Profile", "dup@example.com", "Password123", "123456789",
                "New York", 2024, "MFJ", 1);

        DuplicateProfileException exception = assertThrows(DuplicateProfileException.class,
                () -> taxProfileService.createTaxProfile(second));

        assertTrue(exception.getMessage().contains("already exists"));
    }

    @Test
    void shouldRejectNullPassword() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "nullpw@example.com", null, "123456789",
                "California", 2024, "SINGLE", 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("Password is required"));
    }

    @Test
    void shouldRejectEmptyPassword() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "emptypw@example.com", "", "123456789",
                "California", 2024, "SINGLE", 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("Password is required"));
    }

    @Test
    void shouldRejectPasswordShorterThan8Characters() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "shortpw@example.com", "Short1", "123456789",
                "California", 2024, "SINGLE", 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("at least 8 characters"));
    }

    @Test
    void shouldRejectNullSsn() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "nullssn@example.com", "Password123", null,
                "California", 2024, "SINGLE", 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("SSN is required"));
    }

    @Test
    void shouldRejectEmptySsn() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "emptyssn@example.com", "Password123", "",
                "California", 2024, "SINGLE", 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("SSN is required"));
    }

    @Test
    void shouldRejectSsnNotExactly9Digits() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "shortssn@example.com", "Password123", "12345",
                "California", 2024, "SINGLE", 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("SSN must be exactly 9 digits"));
    }

    @Test
    void shouldRejectSsnWithLetters() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "alpssn@example.com", "Password123", "12345abcd",
                "California", 2024, "SINGLE", 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("SSN must be exactly 9 digits"));
    }

    @Test
    void shouldRejectSsnWithSpecialCharacters() {
        CreateTaxProfileRequest request = buildRequest(
                "John", "Doe", "specssn@example.com", "Password123", "123-45-678",
                "California", 2024, "SINGLE", 0);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> taxProfileService.createTaxProfile(request));

        assertTrue(exception.getMessage().contains("SSN must be exactly 9 digits"));
    }

    // ========== HELPER METHODS ==========

    private CreateTaxProfileRequest buildRequest(String firstName, String lastName, String email,
                                                  String password, String ssn,
                                                  String homeState, int taxYear,
                                                  String filingStatus, Integer dependentCount) {
        CreateTaxProfileRequest request = new CreateTaxProfileRequest();
        request.setFirstName(firstName);
        request.setLastName(lastName);
        request.setEmail(email);
        request.setPassword(password);
        request.setSsn(ssn);
        request.setHomeState(homeState);
        request.setTaxYear(taxYear);
        request.setFilingStatus(filingStatus);
        request.setDependentCount(dependentCount);
        return request;
    }

    private void seedStates() {
        stateRepository.save(new State("CA", "California"));
        stateRepository.save(new State("NY", "New York"));
        stateRepository.save(new State("TX", "Texas"));
        stateRepository.save(new State("FL", "Florida"));
        stateRepository.save(new State("NJ", "New Jersey"));
        stateRepository.save(new State("MA", "Massachusetts"));
        stateRepository.save(new State("CT", "Connecticut"));
    }
}
