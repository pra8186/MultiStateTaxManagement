package com.capstoneproject.service;

import com.capstoneproject.dto.CreateMyTaxProfileRequest;
import com.capstoneproject.dto.CreateTaxProfileRequest;
import com.capstoneproject.dto.TaxProfileResponse;
import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.util.Collections;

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
        SecurityContextHolder.clearContext();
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

    // ========== CARRY-FORWARD TEST CASES ==========

    @Test
    void getOrCarryForwardShouldReturnExistingProfileWhenPresent() {
        CreateTaxProfileRequest request = buildRequest(
                "Carry", "Forward", "existing@example.com", "Password123", "111111111",
                "California", 2024, "SINGLE", 0);
        TaxProfileResponse created = taxProfileService.createTaxProfile(request);

        User user = userRepository.findById(created.getUserId()).orElseThrow();
        TaxProfile result = taxProfileService.getOrCarryForward(user, 2024);

        assertEquals(created.getProfileId(), result.getProfileId());
    }

    @Test
    void getOrCarryForwardShouldCreateNewProfileCopyingPriorYearDetails() {
        CreateTaxProfileRequest request = buildRequest(
                "Carry", "Forward", "newyear@example.com", "Password123", "222222222",
                "New York", 2024, "MFJ", 2);
        TaxProfileResponse created = taxProfileService.createTaxProfile(request);

        User user = userRepository.findById(created.getUserId()).orElseThrow();
        TaxProfile result = taxProfileService.getOrCarryForward(user, 2025);

        assertNotEquals(created.getProfileId(), result.getProfileId());
        assertEquals(2025, result.getTaxYear());
        assertEquals("New York", result.getHomeState().getStateName());
        assertEquals(FilingStatus.MFJ, result.getFilingStatus());
        assertEquals(2, result.getDependentCount());

        // Persisted, not just transient.
        assertTrue(taxProfileRepository.findByUserAndTaxYear(user, 2025).isPresent());
    }

    @Test
    void getOrCarryForwardShouldSkipNonContiguousYearsAndCopyMostRecentPrior() {
        // Register a 2023 profile, never use 2024 or 2025, then ask for 2026.
        // Should carry forward from 2023 (the most recent prior).
        CreateTaxProfileRequest request = buildRequest(
                "Skip", "Years", "skipper@example.com", "Password123", "333333333",
                "Texas", 2023, "SINGLE", 0);
        TaxProfileResponse created = taxProfileService.createTaxProfile(request);

        User user = userRepository.findById(created.getUserId()).orElseThrow();
        TaxProfile result = taxProfileService.getOrCarryForward(user, 2026);

        assertEquals(2026, result.getTaxYear());
        assertEquals("Texas", result.getHomeState().getStateName());
        assertEquals(FilingStatus.SINGLE, result.getFilingStatus());
    }

    @Test
    void getOrCarryForward_carriedProfile_isEditableFalse() {
        CreateTaxProfileRequest request = buildRequest(
                "Editable", "Check", "editable@example.com", "Password123", "555555555",
                "California", 2024, "SINGLE", 0);
        TaxProfileResponse created = taxProfileService.createTaxProfile(request);

        User user = userRepository.findById(created.getUserId()).orElseThrow();
        TaxProfile carried = taxProfileService.getOrCarryForward(user, 2025);

        assertFalse(carried.isEditable());
    }

    @Test
    void getOrCarryForwardShouldThrowWhenUserHasNoPriorProfile() {
        // Create a user without any tax profile by registering with year 2025
        // and then asking for an *earlier* year (2024). Carry-forward looks
        // strictly *prior*, so it has nothing to copy.
        CreateTaxProfileRequest request = buildRequest(
                "No", "Prior", "noprior@example.com", "Password123", "444444444",
                "California", 2025, "SINGLE", 0);
        TaxProfileResponse created = taxProfileService.createTaxProfile(request);

        User user = userRepository.findById(created.getUserId()).orElseThrow();

        ValidationException ex = assertThrows(ValidationException.class,
                () -> taxProfileService.getOrCarryForward(user, 2024));
        assertTrue(ex.getMessage().contains("No prior tax profile"));
    }

    // ========== NEW: findLatestForUser / userHasAnyProfile / createForUser ==========

    @Test
    void findLatestForUser_userHasMultipleProfiles_returnsMostRecent() {
        // Create two profiles for the same user across different years.
        CreateTaxProfileRequest req2023 = buildRequest(
                "Latest", "User", "latest@example.com", "Password123", "111000111",
                "California", 2023, "SINGLE", 0);
        TaxProfileResponse first = taxProfileService.createTaxProfile(req2023);

        CreateTaxProfileRequest req2024 = buildRequest(
                "Latest", "User", "latest@example.com", "Password123", "111000111",
                "California", 2024, "MFJ", 1);
        TaxProfileResponse second = taxProfileService.createTaxProfile(req2024);

        var latest = taxProfileService.findLatestForUser(first.getUserId());
        assertTrue(latest.isPresent());
        // Highest tax year up to the current calendar year (2024 here).
        assertEquals(second.getProfileId(), latest.get().getProfileId());
        assertEquals(2024, latest.get().getTaxYear());
    }

    @Test
    void findLatestForUser_userHasNoProfiles_returnsEmpty() {
        var latest = taxProfileService.findLatestForUser(java.util.UUID.randomUUID());
        assertFalse(latest.isPresent());
    }

    @Test
    void userHasAnyProfile_userHasProfile_returnsTrue() {
        CreateTaxProfileRequest req = buildRequest(
                "Has", "Profile", "has@example.com", "Password123", "222000222",
                "California", 2024, "SINGLE", 0);
        TaxProfileResponse created = taxProfileService.createTaxProfile(req);

        assertTrue(taxProfileService.userHasAnyProfile(created.getUserId()));
    }

    @Test
    void userHasAnyProfile_userHasNoProfile_returnsFalse() {
        assertFalse(taxProfileService.userHasAnyProfile(java.util.UUID.randomUUID()));
    }

    @Test
    void createForUser_validRequest_persistsProfileWithCurrentYearAndIsEditableFalse() {
        // Need an authenticated-style user to exist first.
        User user = userRepository.save(new com.capstoneproject.entity.User(
                "newuser@example.com", "$2a$10$abc", "New", "User", "ENC_SSN_NEW"));

        CreateMyTaxProfileRequest req = new CreateMyTaxProfileRequest("CA", "SINGLE", 0);
        TaxProfile profile = taxProfileService.createForUser(user.getUserId(), req);

        assertEquals(java.time.Year.now().getValue(), profile.getTaxYear());
        assertFalse(profile.isEditable());
        assertEquals(FilingStatus.SINGLE, profile.getFilingStatus());
        assertEquals("CA", profile.getHomeState().getStateCode());
    }

    @Test
    void createForUser_unknownStateCode_throwsValidationException() {
        User user = userRepository.save(new com.capstoneproject.entity.User(
                "noState@example.com", "$2a$10$abc", "No", "State", "ENC_SSN_NS"));

        CreateMyTaxProfileRequest req = new CreateMyTaxProfileRequest("ZZ", "SINGLE", 0);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> taxProfileService.createForUser(user.getUserId(), req));
        assertTrue(ex.getMessage().contains("Unknown home state code"));
    }

    @Test
    void createForUser_invalidFilingStatus_throwsValidationException() {
        User user = userRepository.save(new com.capstoneproject.entity.User(
                "badFiling@example.com", "$2a$10$abc", "Bad", "Filing", "ENC_SSN_BF"));

        // Bypass record-level @Pattern (which only fires via @Valid in the controller),
        // so we can isolate service-level validation.
        CreateMyTaxProfileRequest req = new CreateMyTaxProfileRequest("CA", "WIDOW", 0);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> taxProfileService.createForUser(user.getUserId(), req));
        assertTrue(ex.getMessage().contains("Invalid filing status"));
    }

    @Test
    void createForUser_userAlreadyHasProfileForCurrentYear_throwsDuplicateProfileException() {
        User user = userRepository.save(new com.capstoneproject.entity.User(
                "dupYear@example.com", "$2a$10$abc", "Dup", "Year", "ENC_SSN_DY"));

        CreateMyTaxProfileRequest req = new CreateMyTaxProfileRequest("CA", "SINGLE", 0);
        taxProfileService.createForUser(user.getUserId(), req);

        DuplicateProfileException ex = assertThrows(DuplicateProfileException.class,
                () -> taxProfileService.createForUser(user.getUserId(), req));
        assertTrue(ex.getMessage().contains("already exists"));
    }

    @Test
    void updateProfileForCurrentUser_onlyCurrentYearProfile_createsNextYearProfile() {
        User user = userRepository.save(new User(
                "nextYearCreate@example.com", "$2a$10$abc", "Next", "Year", "ENC_SSN_NY"));
        setAuthenticatedUser(user.getUserId());

        State ca = stateRepository.findById("CA").orElseThrow();
        taxProfileRepository.save(new TaxProfile(
                user, ca, java.time.Year.now().getValue(), FilingStatus.SINGLE));

        CreateMyTaxProfileRequest req = new CreateMyTaxProfileRequest("NY", "MFJ", 2);
        TaxProfile profile = taxProfileService.updateProfileForCurrentUser(req);

        assertEquals(java.time.Year.now().getValue() + 1, profile.getTaxYear());
        assertEquals(FilingStatus.MFJ, profile.getFilingStatus());
        assertEquals("NY", profile.getHomeState().getStateCode());
        assertEquals(2, profile.getDependentCount());
    }

    @Test
    void updateProfileForCurrentUser_nextYearProfileExists_updatesExistingProfile() {
        User user = userRepository.save(new User(
                "nextYearUpdate@example.com", "$2a$10$abc", "Update", "Year", "ENC_SSN_UY"));
        setAuthenticatedUser(user.getUserId());

        State ca = stateRepository.findById("CA").orElseThrow();
        int nextYear = java.time.Year.now().getValue() + 1;
        TaxProfile existing = taxProfileRepository.save(new TaxProfile(
                user, ca, nextYear, FilingStatus.SINGLE));
        existing.setDependentCount(0);

        CreateMyTaxProfileRequest req = new CreateMyTaxProfileRequest("TX", "HOH", 3);
        TaxProfile profile = taxProfileService.updateProfileForCurrentUser(req);

        assertEquals(existing.getProfileId(), profile.getProfileId());
        assertEquals(nextYear, profile.getTaxYear());
        assertEquals(FilingStatus.HOH, profile.getFilingStatus());
        assertEquals("TX", profile.getHomeState().getStateCode());
        assertEquals(3, profile.getDependentCount());
    }

    @Test
    void updateProfileForCurrentUser_noExistingProfile_createsNextYearProfile() {
        User user = userRepository.save(new User(
                "noPrior@example.com", "$2a$10$abc", "No", "Prior", "ENC_SSN_NP"));
        setAuthenticatedUser(user.getUserId());

        CreateMyTaxProfileRequest req = new CreateMyTaxProfileRequest("FL", "MFS", 1);
        TaxProfile profile = taxProfileService.updateProfileForCurrentUser(req);

        assertEquals(java.time.Year.now().getValue() + 1, profile.getTaxYear());
        assertEquals(FilingStatus.MFS, profile.getFilingStatus());
        assertEquals("FL", profile.getHomeState().getStateCode());
        assertEquals(1, profile.getDependentCount());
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

    private void setAuthenticatedUser(java.util.UUID userId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList()));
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
