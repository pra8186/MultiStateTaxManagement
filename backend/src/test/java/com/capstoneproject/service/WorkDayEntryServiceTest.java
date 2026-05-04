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
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Import(WorkDayEntryServiceTest.SupportBeans.class)
class WorkDayEntryServiceTest {

    @TestConfiguration
    static class SupportBeans {
        @Bean
        @Primary
        Clock workDayEntryTestClock() {
            // Pinned to 2024 so the existing 2024-based fixtures stay valid under
            // the new past-year rejection rule. Production behavior is unchanged.
            return Clock.fixed(Instant.parse("2024-01-01T00:00:00Z"), ZoneOffset.UTC);
        }
    }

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

    private UUID testUserId;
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

    // ========== CREATE — POSITIVE TEST CASES ==========

    @Test
    void shouldCreateWorkDayEntrySuccessfullyWithAllFields() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2024-01-15", "2024-06-30",
                new BigDecimal("75000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertNotNull(response);
        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldCreateEntriesForDifferentStates() {
        CreateWorkDayEntryRequest requestCa = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(requestCa);

        CreateWorkDayEntryRequest requestNy = buildCreateRequest(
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
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "california", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldLookupStateCaseInsensitiveUppercase() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "CALIFORNIA", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldLookupStateCaseInsensitiveMixedCase() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowIncomeOfExactlyZero() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-01-31",
                BigDecimal.ZERO, "CONFERENCE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowWorkTypeRemote() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-01-31",
                new BigDecimal("1000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowWorkTypeOnsite() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "New York", "2024-01-01", "2024-01-31",
                new BigDecimal("1000.00"), "ONSITE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowWorkTypeConference() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "Texas", "2024-01-01", "2024-01-31",
                new BigDecimal("1000.00"), "CONFERENCE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowWorkTypeRelocation() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "Florida", "2024-01-01", "2024-01-31",
                new BigDecimal("1000.00"), "RELOCATION");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowEndDateSameAsStartDate() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2024-06-15", "2024-06-15",
                new BigDecimal("500.00"), "CONFERENCE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    // ========== CREATE — NEGATIVE TEST CASES ==========

    @Test
    void shouldRejectNullProfileId() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                null, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Profile ID is required"));
    }

    @Test
    void shouldRejectNonExistentProfileId() {
        UUID fakeProfileId = UUID.randomUUID();
        CreateWorkDayEntryRequest request = buildCreateRequest(
                fakeProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Tax profile not found"));
    }

    @Test
    void shouldRejectNullStateName() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, null, "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("State name is required"));
    }

    @Test
    void shouldRejectEmptyStateName() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("State name is required"));
    }

    @Test
    void shouldRejectInvalidStateName() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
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
            CreateWorkDayEntryRequest req = buildCreateRequest(
                    testProfileId, stateNames[i], startDates[i], endDates[i],
                    new BigDecimal("1000.00"), "REMOTE");
            workDayEntryService.createWorkDayEntry(req);
        }

        CreateWorkDayEntryRequest eleventhRequest = buildCreateRequest(
                testProfileId, "Georgia", "2024-11-01", "2024-11-28",
                new BigDecimal("1000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(eleventhRequest));

        assertTrue(exception.getMessage().contains("Maximum of 10 distinct states"));
    }

    @Test
    void shouldAllowSameStateWithNonOverlappingDates() {
        CreateWorkDayEntryRequest first = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-02-29",
                new BigDecimal("20000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        CreateWorkDayEntryRequest second = buildCreateRequest(
                testProfileId, "California", "2024-07-01", "2024-12-31",
                new BigDecimal("45000.00"), "ONSITE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(second);

        assertEquals("Work day entry registered successfully!", response.getMessage());
        assertEquals(2, workDayEntryRepository.findByTaxProfile(
                taxProfileRepository.findById(testProfileId).orElseThrow()).size());
    }

    @Test
    void shouldRejectSameStateWithOverlappingDates() {
        CreateWorkDayEntryRequest first = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        CreateWorkDayEntryRequest overlapping = buildCreateRequest(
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
        CreateWorkDayEntryRequest first = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        CreateWorkDayEntryRequest overlapping = buildCreateRequest(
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
        CreateWorkDayEntryRequest first = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        UUID secondProfileId = createAdditionalProfile("second@example.com");
        CreateWorkDayEntryRequest second = buildCreateRequest(
                secondProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("60000.00"), "ONSITE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(second);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldRejectExactSameDateRangeForSameProfile() {
        CreateWorkDayEntryRequest first = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        CreateWorkDayEntryRequest duplicate = buildCreateRequest(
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
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", null, "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Start date is required"));
    }

    @Test
    void shouldRejectInvalidStartDateFormat() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "01-15-2024", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Start date must be in YYYY-MM-DD format"));
    }

    @Test
    void shouldRejectNullEndDate() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2024-01-01", null,
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("End date is required"));
    }

    @Test
    void shouldRejectInvalidEndDateFormat() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "June 30 2024",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("End date must be in YYYY-MM-DD format"));
    }

    @Test
    void shouldRejectEndDateBeforeStartDate() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2024-06-30", "2024-01-01",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("End date must be on or after start date"));
    }

    @Test
    void shouldRejectNullIncome() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                null, "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Income is required"));
    }

    @Test
    void shouldRejectNegativeIncome() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("-1.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Income must be greater than or equal to 0"));
    }

    @Test
    void shouldRejectNullWorkType() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), null);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Work type is required"));
    }

    @Test
    void shouldRejectDatesOutsideProfileTaxYear() {
        // testProfile is for tax year 2024. Submitting dates in 2025 should
        // be rejected so entries can't be filed against a wrong-year profile.
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2025-01-01", "2025-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("must fall within the profile's tax year"));
        assertTrue(exception.getMessage().contains("2024"));
    }

    @Test
    void shouldRejectStartAndEndDateInDifferentYears() {
        // Edge case: start in 2024, end in 2025. Multi-year ranges are rejected
        // before the profile-year check fires; tax periods don't span years.
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2024-12-15", "2025-01-15",
                new BigDecimal("5000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("cannot span multiple tax years"));
    }

    @Test
    void shouldRejectInvalidWorkType() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "INVALID");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Invalid work type"));
    }

    // ========== VALIDATE — userId + startDate + endDate ONLY ==========

    @Test
    void validateShouldReturnValidTrueForValidDateRange() {
        ValidationResponse response = workDayEntryService.validateWorkDayEntry(
                testUserId, "2024-01-01", "2024-06-30");

        assertTrue(response.valid());
        assertEquals("Validation successful. Work day entry is ready to be created.",
                response.message());
    }

    @Test
    void validateShouldNotPersistEntry() {
        workDayEntryService.validateWorkDayEntry(testUserId, "2024-01-01", "2024-06-30");

        assertEquals(0, workDayEntryRepository.findByTaxProfile(
                taxProfileRepository.findById(testProfileId).orElseThrow()).size());
    }

    @Test
    void validateShouldRejectNullUserId() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(null, "2024-01-01", "2024-06-30"));

        assertTrue(exception.getMessage().contains("User ID is required"));
    }

    @Test
    void validateShouldRejectNonExistentUserId() {
        UUID fakeUserId = UUID.randomUUID();

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(fakeUserId, "2024-01-01", "2024-06-30"));

        assertTrue(exception.getMessage().contains("User not found"));
    }

    @Test
    void validateShouldRejectDateRangeSpanningMultipleYears() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(
                        testUserId, "2024-12-15", "2025-01-15"));

        assertTrue(exception.getMessage().contains("cannot span multiple tax years"));
    }

    @Test
    void validateShouldCarryForwardProfileWhenTargetYearMissing() {
        // testUser has a 2024 profile. Validating dates in 2025 should succeed
        // by carry-forwarding the 2024 profile to 2025 transparently.
        ValidationResponse response = workDayEntryService.validateWorkDayEntry(
                testUserId, "2025-01-01", "2025-06-30");

        assertTrue(response.valid());

        User user = userRepository.findById(testUserId).orElseThrow();
        TaxProfile carriedForward = taxProfileRepository.findByUserAndTaxYear(user, 2025).orElseThrow();
        assertEquals("California", carriedForward.getHomeState().getStateName());
        assertEquals(FilingStatus.SINGLE, carriedForward.getFilingStatus());
        assertEquals(0, carriedForward.getDependentCount());
    }

    @Test
    void validateShouldRejectOverlappingDateRange() {
        CreateWorkDayEntryRequest seed = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(seed);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(testUserId, "2024-02-15", "2024-04-15"));

        assertTrue(exception.getMessage().contains("overlaps with an existing entry"));
        assertTrue(exception.getMessage().contains("2024-01-01"));
        assertTrue(exception.getMessage().contains("2024-03-31"));
    }

    @Test
    void validateShouldRejectEndDateBeforeStartDate() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(testUserId, "2024-06-30", "2024-01-01"));

        assertTrue(exception.getMessage().contains("End date must be on or after start date"));
    }

    @Test
    void validateShouldRejectInvalidStartDateFormat() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(testUserId, "01-15-2024", "2024-06-30"));

        assertTrue(exception.getMessage().contains("Start date must be in YYYY-MM-DD format"));
    }

    @Test
    void validateShouldRejectNullStartDate() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(testUserId, null, "2024-06-30"));

        assertTrue(exception.getMessage().contains("Start date is required"));
    }

    @Test
    void validateShouldRejectNullEndDate() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(testUserId, "2024-01-01", null));

        assertTrue(exception.getMessage().contains("End date is required"));
    }

    @Test
    void createShouldStillRejectOverlappingDateRange() {
        CreateWorkDayEntryRequest seed = buildCreateRequest(
                testProfileId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(seed);

        CreateWorkDayEntryRequest overlapping = buildCreateRequest(
                testProfileId, "New York", "2024-02-15", "2024-04-15",
                new BigDecimal("25000.00"), "ONSITE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(overlapping));

        assertTrue(exception.getMessage().contains("overlaps with an existing entry"));
    }

    // ========== HELPER METHODS ==========

    private CreateWorkDayEntryRequest buildCreateRequest(UUID profileId, String homeState,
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

        testUserId = user.getUserId();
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
