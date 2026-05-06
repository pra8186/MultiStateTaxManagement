package com.capstoneproject.service;

import com.capstoneproject.dto.CreateWorkDayEntryRequest;
import com.capstoneproject.dto.ValidationResponse;
import com.capstoneproject.dto.WorkDayEntryResponse;
import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import com.capstoneproject.entity.WorkDayEntry;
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
import java.util.List;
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
            // Pinned to 2024 — matches the seeded 2024 profile and the bulk of
            // existing date fixtures. Future-year-gate tests construct dates
            // relative to this pinned year.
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
                testUserId, "California", "2024-01-15", "2024-06-30",
                new BigDecimal("75000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertNotNull(response);
        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldCreateEntriesForDifferentStates() {
        CreateWorkDayEntryRequest requestCa = buildCreateRequest(
                testUserId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(requestCa);

        CreateWorkDayEntryRequest requestNy = buildCreateRequest(
                testUserId, "New York", "2024-04-01", "2024-06-30",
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
                testUserId, "california", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldLookupStateCaseInsensitiveUppercase() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "CALIFORNIA", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldLookupStateCaseInsensitiveMixedCase() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowIncomeOfExactlyZero() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "2024-01-01", "2024-01-31",
                BigDecimal.ZERO, "CONFERENCE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowWorkTypeRemote() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "2024-01-01", "2024-01-31",
                new BigDecimal("1000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowWorkTypeOnsite() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "New York", "2024-01-01", "2024-01-31",
                new BigDecimal("1000.00"), "ONSITE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowWorkTypeConference() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "Texas", "2024-01-01", "2024-01-31",
                new BigDecimal("1000.00"), "CONFERENCE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowWorkTypeRelocation() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "Florida", "2024-01-01", "2024-01-31",
                new BigDecimal("1000.00"), "RELOCATION");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldAllowEndDateSameAsStartDate() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "2024-06-15", "2024-06-15",
                new BigDecimal("500.00"), "CONFERENCE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    // ========== CREATE — NEGATIVE TEST CASES ==========

    @Test
    void shouldRejectNullUserId() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                null, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("User ID is required"));
    }

    @Test
    void shouldRejectNonExistentUserId() {
        UUID fakeUserId = UUID.randomUUID();
        CreateWorkDayEntryRequest request = buildCreateRequest(
                fakeUserId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("User not found"));
    }

    @Test
    void shouldRejectNullStateName() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, null, "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("State name is required"));
    }

    @Test
    void shouldRejectEmptyStateName() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("State name is required"));
    }

    @Test
    void shouldRejectInvalidStateName() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "Narnia", "2024-01-01", "2024-06-30",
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
                    testUserId, stateNames[i], startDates[i], endDates[i],
                    new BigDecimal("1000.00"), "REMOTE");
            workDayEntryService.createWorkDayEntry(req);
        }

        CreateWorkDayEntryRequest eleventhRequest = buildCreateRequest(
                testUserId, "Georgia", "2024-11-01", "2024-11-28",
                new BigDecimal("1000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(eleventhRequest));

        assertTrue(exception.getMessage().contains("Maximum of 10 distinct states"));
    }

    @Test
    void shouldAllowSameStateWithNonOverlappingDates() {
        CreateWorkDayEntryRequest first = buildCreateRequest(
                testUserId, "California", "2024-01-01", "2024-02-29",
                new BigDecimal("20000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        CreateWorkDayEntryRequest second = buildCreateRequest(
                testUserId, "California", "2024-07-01", "2024-12-31",
                new BigDecimal("45000.00"), "ONSITE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(second);

        assertEquals("Work day entry registered successfully!", response.getMessage());
        assertEquals(2, workDayEntryRepository.findByTaxProfile(
                taxProfileRepository.findById(testProfileId).orElseThrow()).size());
    }

    @Test
    void shouldRejectSameStateWithOverlappingDates() {
        CreateWorkDayEntryRequest first = buildCreateRequest(
                testUserId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        CreateWorkDayEntryRequest overlapping = buildCreateRequest(
                testUserId, "California", "2024-02-01", "2024-04-30",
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
                testUserId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        CreateWorkDayEntryRequest overlapping = buildCreateRequest(
                testUserId, "New York", "2024-02-01", "2024-04-30",
                new BigDecimal("25000.00"), "ONSITE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(overlapping));

        assertTrue(exception.getMessage().contains("overlaps with an existing entry"));
        assertTrue(exception.getMessage().contains("2024-01-01"));
        assertTrue(exception.getMessage().contains("2024-03-31"));
    }

    @Test
    void shouldAllowSameDatesForDifferentUsers() {
        CreateWorkDayEntryRequest first = buildCreateRequest(
                testUserId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        UUID secondUserId = createAdditionalUserAndProfile("second@example.com");
        CreateWorkDayEntryRequest second = buildCreateRequest(
                secondUserId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("60000.00"), "ONSITE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(second);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    @Test
    void shouldRejectExactSameDateRangeForSameUser() {
        CreateWorkDayEntryRequest first = buildCreateRequest(
                testUserId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(first);

        CreateWorkDayEntryRequest duplicate = buildCreateRequest(
                testUserId, "New York", "2024-01-01", "2024-06-30",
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
                testUserId, "California", null, "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Start date is required"));
    }

    @Test
    void shouldRejectInvalidStartDateFormat() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "01-15-2024", "2024-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Start date must be in YYYY-MM-DD format"));
    }

    @Test
    void shouldRejectNullEndDate() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "2024-01-01", null,
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("End date is required"));
    }

    @Test
    void shouldRejectInvalidEndDateFormat() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "2024-01-01", "June 30 2024",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("End date must be in YYYY-MM-DD format"));
    }

    @Test
    void shouldRejectEndDateBeforeStartDate() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "2024-06-30", "2024-01-01",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("End date must be on or after start date"));
    }

    @Test
    void shouldRejectNullIncome() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "2024-01-01", "2024-06-30",
                null, "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Income is required"));
    }

    @Test
    void shouldRejectNegativeIncome() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("-1.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Income must be greater than or equal to 0"));
    }

    @Test
    void shouldRejectNullWorkType() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), null);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Work type is required"));
    }

    @Test
    void shouldRejectInvalidWorkType() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "2024-01-01", "2024-06-30",
                new BigDecimal("50000.00"), "INVALID");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains("Invalid work type"));
    }

    // ========== CHANGE 8 — FUTURE-YEAR GATE ==========

    @Test
    void shouldRejectFutureYearEntryWhenUserHasNoCurrentYearEntries() {
        // Clock pinned at 2024 → currentYear=2024. testUser has no 2024 entries.
        // A standalone 2025 entry must be rejected by the future-year gate.
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "2025-01-15", "2025-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains(
                "Please complete entries for the current year before adding future year entries"));
    }

    @Test
    void shouldAllowFutureYearEntryWhenUserHasCurrentYearEntries() {
        // Seed a 2024 (current-year) entry first, then submit a 2025 entry.
        CreateWorkDayEntryRequest seed = buildCreateRequest(
                testUserId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(seed);

        CreateWorkDayEntryRequest future = buildCreateRequest(
                testUserId, "California", "2025-01-01", "2025-03-31",
                new BigDecimal("32000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(future);

        assertEquals("Work day entry registered successfully!", response.getMessage());
    }

    // ========== CHANGE 6 — CROSS-YEAR SPLITTING ==========

    @Test
    void shouldSplitEntryCrossingYearBoundaryIntoTwoRows() {
        // 2024-12-15 → 2025-01-15 must split into:
        //   row 1: 2024-12-15 → 2024-12-31 (17 days) under 2024 profile
        //   row 2: 2025-01-01 → 2025-01-15 (15 days) under newly-carried 2025 profile
        // Income $32,000 over 32 days → first half = 32000 * 17/32 = 17000.00
        //                              second half = 32000 - 17000 = 15000.00
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "2024-12-15", "2025-01-15",
                new BigDecimal("32000.00"), "REMOTE");

        workDayEntryService.createWorkDayEntry(request);

        User user = userRepository.findById(testUserId).orElseThrow();
        TaxProfile profile2024 = taxProfileRepository.findByUserAndTaxYear(user, 2024).orElseThrow();
        TaxProfile profile2025 = taxProfileRepository.findByUserAndTaxYear(user, 2025).orElseThrow();

        List<WorkDayEntry> entries2024 = workDayEntryRepository.findByTaxProfile(profile2024);
        List<WorkDayEntry> entries2025 = workDayEntryRepository.findByTaxProfile(profile2025);

        assertEquals(1, entries2024.size());
        assertEquals(1, entries2025.size());

        WorkDayEntry first = entries2024.get(0);
        assertEquals("2024-12-15", first.getStartDate().toString());
        assertEquals("2024-12-31", first.getEndDate().toString());
        assertEquals(0, new BigDecimal("17000.00").compareTo(first.getIncome()));

        WorkDayEntry second = entries2025.get(0);
        assertEquals("2025-01-01", second.getStartDate().toString());
        assertEquals("2025-01-15", second.getEndDate().toString());
        assertEquals(0, new BigDecimal("15000.00").compareTo(second.getIncome()));

        // Carried-forward 2025 profile inherits state, filing status, dependents.
        assertEquals("California", profile2025.getHomeState().getStateName());
        assertEquals(FilingStatus.SINGLE, profile2025.getFilingStatus());
        assertEquals(0, profile2025.getDependentCount());
    }

    @Test
    void crossYearSplitSecondHalfShouldBypassFutureYearGate() {
        // The 2025 half is a future year, but it's an internal split — the gate
        // should not fire. testUser has no 2024 entries before this call.
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testUserId, "California", "2024-12-15", "2025-01-15",
                new BigDecimal("32000.00"), "REMOTE");

        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);

        assertEquals("Work day entry registered successfully!", response.getMessage());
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
    void validateShouldNotCarryForwardProfileForFutureYear() {
        // Per Change 1, validate is read-only and must not carry-forward.
        // Submitting 2025 dates against a user with only a 2024 profile must
        // not create a 2025 profile.
        workDayEntryService.validateWorkDayEntry(testUserId, "2025-01-01", "2025-06-30");

        User user = userRepository.findById(testUserId).orElseThrow();
        assertTrue(taxProfileRepository.findByUserAndTaxYear(user, 2025).isEmpty());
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
    void validateShouldAcceptCrossYearDateRange() {
        // Per Change 4, single-year-range validation is removed. Validate must
        // accept Dec→Jan ranges (the create path will split them).
        ValidationResponse response = workDayEntryService.validateWorkDayEntry(
                testUserId, "2024-12-15", "2025-01-15");

        assertTrue(response.valid());
    }

    @Test
    void validateShouldRejectOverlappingDateRange() {
        CreateWorkDayEntryRequest seed = buildCreateRequest(
                testUserId, "California", "2024-01-01", "2024-03-31",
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
                testUserId, "California", "2024-01-01", "2024-03-31",
                new BigDecimal("30000.00"), "REMOTE");
        workDayEntryService.createWorkDayEntry(seed);

        CreateWorkDayEntryRequest overlapping = buildCreateRequest(
                testUserId, "New York", "2024-02-15", "2024-04-15",
                new BigDecimal("25000.00"), "ONSITE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(overlapping));

        assertTrue(exception.getMessage().contains("overlaps with an existing entry"));
    }

    // ========== HELPER METHODS ==========

    private CreateWorkDayEntryRequest buildCreateRequest(UUID userId, String homeState,
                                                          String startDate, String endDate,
                                                          BigDecimal income, String workType) {
        CreateWorkDayEntryRequest request = new CreateWorkDayEntryRequest();
        request.setUserId(userId);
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

    private UUID createAdditionalUserAndProfile(String email) {
        User user = new User(email, "hashedpassword123", "Other", "User", "encryptedssn456");
        user = userRepository.save(user);

        State california = stateRepository.findByStateName("California").orElseThrow();
        TaxProfile taxProfile = new TaxProfile(user, california, 2024, FilingStatus.SINGLE);
        taxProfileRepository.save(taxProfile);

        return user.getUserId();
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
