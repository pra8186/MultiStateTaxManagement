package com.capstoneproject.service;

import com.capstoneproject.dto.CreateWorkDayEntryRequest;
import com.capstoneproject.dto.ValidationResponse;
import com.capstoneproject.dto.WorkDayEntryResponse;
import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.StateRepository;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.repository.WorkDayEntryRepositoryV1;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class WorkDayEntryServiceTest {

    @Autowired
    private WorkDayEntryService workDayEntryService;

    @Autowired
    private WorkDayEntryRepositoryV1 workDayEntryRepository;

    @Autowired
    private TaxProfileRepositoryV1 taxProfileRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StateRepository stateRepository;

    private UUID testProfileId;

    @BeforeEach
    void setUp() {
        workDayEntryRepository.deleteAll();
        taxProfileRepository.deleteAll();
        userRepository.deleteAll();
        stateRepository.deleteAll();
        seedStates();
        createTestUserAndProfile();
    }

    // ========== POSITIVE TEST CASES ==========

    @Test
    void shouldCreateWorkDayEntrySuccessfullyWithAllFields() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-01-15", "2024-06-30",
                new BigDecimal("75000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertNotNull(response);
        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldCreateEntriesForDifferentStates() {
        CreateWorkDayEntryRequest requestCa = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(requestCa);

        CreateWorkDayEntryRequest requestNy = buildRequest(
                testProfileId, "New York", "2024-04-01", "2024-06-30",
                new BigDecimal("35000.00"), "ONSITE");
        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(requestNy);

        assertNotNull(response);
        assertEquals("Work day entry registered successfully!", response.getMessage());
        assertEquals(2, workDayEntryRepository.findByTaxProfile(
                taxProfileRepository.findById(testProfileId).orElseThrow()).size());
    }

    @Test
    void shouldLookupStateCaseInsensitiveLowercase() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "california", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldLookupStateCaseInsensitiveUppercase() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "CALIFORNIA", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldLookupStateCaseInsensitiveMixedCase() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowIncomeOfExactlyZero() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-01-31",
                BigDecimal.ZERO, "CONFERENCE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowWorkTypeRemote() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-01-31",
                new BigDecimal("1000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowWorkTypeOnsite() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "New York", "2024-01-01", "2024-01-31",
                new BigDecimal("1000.00"), "ONSITE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowWorkTypeConference() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "Texas", "2024-01-01", "2024-01-31",
                new BigDecimal("1000.00"), "CONFERENCE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowWorkTypeRelocation() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "Florida", "2024-01-01", "2024-01-31",
                new BigDecimal("1000.00"), "RELOCATION");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowEndDateSameAsStartDate() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-06-15", "2024-06-15",
                new BigDecimal("500.00"), "CONFERENCE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    // ========== NEGATIVE TEST CASES ==========

    @Test
    void shouldRejectNullProfileId() {
        CreateWorkDayEntryRequest request = buildRequest(
                null, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Profile ID is required"));
    }

    @Test
    void shouldRejectNonExistentProfileId() {
        UUID fakeProfileId = UUID.randomUUID();
        CreateWorkDayEntryRequest request = buildRequest(
                fakeProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Tax profile not found"));
    }

    @Test
    void shouldRejectNullStateName() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, null, "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("State name is required"));
    }

    @Test
    void shouldRejectEmptyStateName() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("State name is required"));
    }

    @Test
    void shouldRejectInvalidStateName() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "Narnia", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Invalid state"));
    }

    @Test
    void shouldRejectWhenTenDistinctStatesAlreadyRegisteredAndAddingEleventh() {
        String[] stateNames = {
                "California", "New York", "Texas", "Florida", "New Jersey",
                "Massachusetts", "Connecticut", "Illinois", "Ohio", "Pennsylvania"
        };
        String[] startDates = {
                "2024-01-01", "2024-02-01", "2024-03-01", "2024-04-01", "2024-05-01",
                "2024-06-01", "2024-07-01", "2024-08-01", "2024-09-01", "2024-10-01"
        };
        String[] endDates = {
                "2024-01-15", "2024-02-15", "2024-03-15", "2024-04-15", "2024-05-15",
                "2024-06-15", "2024-07-15", "2024-08-15", "2024-09-15", "2024-10-15"
        };
        for (int i = 0; i < stateNames.length; i++) {
            CreateWorkDayEntryRequest req = buildRequest(
                    testProfileId, stateNames[i], startDates[i], endDates[i],
                    new BigDecimal("1000.00"), "REMOTE");
            workDayEntryService.createWorkDayEntry(req);
        }

        CreateWorkDayEntryRequest eleventhRequest = buildRequest(
                testProfileId, "Georgia", "2024-11-01", "2024-11-28",
                new BigDecimal("1000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(eleventhRequest));

        assertTrue(exception.getMessage().contains("Maximum of 10 distinct states"));
    }

    @Test
    void shouldAllowSameStateWithNonOverlappingDates() {
        CreateWorkDayEntryRequest first = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-02-29",
                new BigDecimal("20000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        CreateWorkDayEntryRequest second = buildRequest(
                testProfileId, "California", "2024-07-01", "2024-12-31",
                new BigDecimal("45000.00"), "ONSITE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(second);

        assertEquals("Work day entry registered successfully!", response.getMessage());
        assertEquals(2, workDayEntryRepository.findByTaxProfile(
                taxProfileRepository.findById(testProfileId).orElseThrow()).size());
    }

    @Test
    void shouldRejectSameStateWithOverlappingDates() {
        CreateWorkDayEntryRequest first = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        CreateWorkDayEntryRequest overlapping = buildRequest(
                testProfileId, "California", "2024-02-01", "2024-04-30",
                new BigDecimal("25000.00"), "ONSITE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(overlapping));

        assertTrue(exception.getMessage().contains("overlaps with an existing entry"));
        assertTrue(exception.getMessage().contains("2024-01-01"));
        assertTrue(exception.getMessage().contains("2024-03-31"));
    }

    @Test
    void shouldRejectDifferentStateWithOverlappingDatesForSameProfile() {
        CreateWorkDayEntryRequest first = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        CreateWorkDayEntryRequest overlapping = buildRequest(
                testProfileId, "New York", "2024-02-01", "2024-04-30",
                new BigDecimal("25000.00"), "ONSITE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(overlapping));

        assertTrue(exception.getMessage().contains("overlaps with an existing entry"));
        assertTrue(exception.getMessage().contains("2024-01-01"));
        assertTrue(exception.getMessage().contains("2024-03-31"));
    }

    @Test
    void shouldAllowSameDatesForDifferentProfiles() {
        CreateWorkDayEntryRequest first = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        UUID secondProfileId = createAdditionalProfile("second@example.com");
        CreateWorkDayEntryRequest second = buildRequest(
                secondProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("60000.00"), "ONSITE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(second);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldRejectExactSameDateRangeForSameProfile() {
        CreateWorkDayEntryRequest first = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        CreateWorkDayEntryRequest duplicate = buildRequest(
                testProfileId, "New York", "2024-01-01", "2024-06-30",
                new BigDecimal("55000.00"), "ONSITE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(duplicate));

        assertTrue(exception.getMessage().contains("overlaps with an existing entry"));
        assertTrue(exception.getMessage().contains("2024-01-01"));
        assertTrue(exception.getMessage().contains("2024-06-30"));
    }

    @Test
    void shouldRejectNullStartDate() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", null, "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Start date is required"));
    }

    @Test
    void shouldRejectInvalidStartDateFormat() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "01-15-2024", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Start date must be in YYYY-MM-DD format"));
    }

    @Test
    void shouldRejectNullEndDate() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-01-01", null,
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("End date is required"));
    }

    @Test
    void shouldRejectInvalidEndDateFormat() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-01-01", "June 30 2024",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("End date must be in YYYY-MM-DD format"));
    }

    @Test
    void shouldRejectEndDateBeforeStartDate() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-06-30", "2024-01-01",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("End date must be on or after start date"));
    }

    @Test
    void shouldRejectNullIncome() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                null, "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Income is required"));
    }

    @Test
    void shouldRejectNegativeIncome() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("-1.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Income must be greater than or equal to 0"));
    }

    @Test
    void shouldRejectNullWorkType() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), null);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Work type is required"));
    }

    @Test
    void shouldRejectInvalidWorkType() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "INVALID");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Invalid work type"));
    }

    // ========== VALIDATE-ONLY TEST CASES ==========

    @Test
    void validateShouldReturnValidTrueForValidEntry() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationResponse response = workDayEntryService.validateWorkDayEntry(request);

        assertTrue(response.isValid());
        assertEquals("Validation successful. Work day entry is ready to be created.",
                response.getMessage());
    }

    @Test
    void validateShouldNotPersistEntry() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        workDayEntryService.validateWorkDayEntry(request);

        assertEquals(0, workDayEntryRepository.findByTaxProfile(
                taxProfileRepository.findById(testProfileId).orElseThrow()).size());
    }

    @Test
    void validateShouldRejectOverlappingDateRange() {
        CreateWorkDayEntryRequest seed = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(seed);

        CreateWorkDayEntryRequest overlapping = buildRequest(
                testProfileId, "New York", "2024-02-15", "2024-04-15",
                new BigDecimal("25000.00"), "ONSITE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(overlapping));

        assertTrue(exception.getMessage().contains("overlaps with an existing entry"));
        assertTrue(exception.getMessage().contains("2024-01-01"));
        assertTrue(exception.getMessage().contains("2024-03-31"));
    }

    @Test
    void validateShouldRejectInvalidState() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "Narnia", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Invalid state"));
    }

    @Test
    void validateShouldRejectEndDateBeforeStartDate() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-06-30", "2024-01-01",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("End date must be on or after start date"));
    }

    @Test
    void validateShouldRejectInvalidStartDateFormat() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "01-15-2024", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Start date must be in YYYY-MM-DD format"));
    }

    @Test
    void validateShouldRejectNegativeIncome() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("-1.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Income must be greater than or equal to 0"));
    }

    @Test
    void validateShouldRejectInvalidWorkType() {
        CreateWorkDayEntryRequest request = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "INVALID");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Invalid work type"));
    }

    @Test
    void createShouldStillRejectOverlappingDateRange() {
        CreateWorkDayEntryRequest seed = buildRequest(
                testProfileId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(seed);

        CreateWorkDayEntryRequest overlapping = buildRequest(
                testProfileId, "New York", "2024-02-15", "2024-04-15",
                new BigDecimal("25000.00"), "ONSITE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(overlapping));

        assertTrue(exception.getMessage().contains("overlaps with an existing entry"));
    }

    // ========== HELPER METHODS ==========

    private CreateWorkDayEntryRequest buildRequest(UUID profileId, String homeState,
                                                    String startDate, String endDate,
                                                    BigDecimal income, String workType) {
        CreateWorkDayEntryRequest request = new CreateWorkDayEntryRequest();
        request.setProfileId(profileId);
        request.setHomeState(homeState);
        request.setStartDate(startDate);
        request.setEndDate(endDate);
        request.setIncome(income);
        request.setWorkType(workType);
        return request;
    }

    private void createTestUserAndProfile() {
        User user = new User("testuser@example.com", "hashedpassword123", "Test", "User", "encryptedssn123");
        user = userRepository.save(user);

        State california = stateRepository.findByStateName("California").orElseThrow();
        TaxProfile taxProfile = new TaxProfile(user, california, 2024, FilingStatus.SINGLE);
        taxProfile = taxProfileRepository.save(taxProfile);

        testProfileId = taxProfile.getProfileId();
    }

    private UUID createAdditionalProfile(String email) {
        User user = new User(email, "hashedpassword123", "Other", "User", "encryptedssn456");
        user = userRepository.save(user);

        State california = stateRepository.findByStateName("California").orElseThrow();
        TaxProfile taxProfile = new TaxProfile(user, california, 2024, FilingStatus.SINGLE);
        taxProfile = taxProfileRepository.save(taxProfile);

        return taxProfile.getProfileId();
    }

    private void seedStates() {
        stateRepository.save(new State("CA", "California"));
        stateRepository.save(new State("NY", "New York"));
        stateRepository.save(new State("TX", "Texas"));
        stateRepository.save(new State("FL", "Florida"));
        stateRepository.save(new State("NJ", "New Jersey"));
        stateRepository.save(new State("MA", "Massachusetts"));
        stateRepository.save(new State("CT", "Connecticut"));
        stateRepository.save(new State("IL", "Illinois"));
        stateRepository.save(new State("OH", "Ohio"));
        stateRepository.save(new State("PA", "Pennsylvania"));
        stateRepository.save(new State("GA", "Georgia"));
    }
}
