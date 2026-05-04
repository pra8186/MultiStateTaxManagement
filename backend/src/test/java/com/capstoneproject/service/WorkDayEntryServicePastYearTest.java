package com.capstoneproject.service;

import com.capstoneproject.dto.CreateWorkDayEntryRequest;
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

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that work day entries dated in past years are rejected.
 *
 * Lives in its own class so it can pin {@link Clock} to 2026 — the rest of the
 * service test suite uses a 2024-fixed clock so its 2024 fixtures stay valid.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(WorkDayEntryServicePastYearTest.SupportBeans.class)
class WorkDayEntryServicePastYearTest {

    @TestConfiguration
    static class SupportBeans {
        @Bean
        @Primary
        Clock pastYearTestClock() {
            return Clock.fixed(Instant.parse("2026-06-01T00:00:00Z"), ZoneOffset.UTC);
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

        stateRepository.save(new State("CA", "California"));

        User user = new User("pastyear@example.com", "hashedpassword123", "Past", "Year", "encryptedssn999");
        user = userRepository.save(user);

        State california = stateRepository.findByStateName("California").orElseThrow();
        TaxProfile taxProfile = new TaxProfile(user, california, 2025, FilingStatus.SINGLE);
        taxProfile = taxProfileRepository.save(taxProfile);

        testUserId = user.getUserId();
        testProfileId = taxProfile.getProfileId();
    }

    @Test
    void createShouldRejectPastYearStartDate() {
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2025-01-15", "2025-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));

        assertTrue(exception.getMessage().contains(
                "Work day entries for past years are not allowed"));
    }

    @Test
    void validateShouldRejectPastYearStartDate() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> workDayEntryService.validateWorkDayEntry(
                        testUserId, "2025-01-15", "2025-06-30"));

        assertTrue(exception.getMessage().contains(
                "Work day entries for past years are not allowed"));
    }

    @Test
    void createShouldAcceptCurrentYearStartDate() {
        // Current year (clock-pinned) is 2026 — 2026 dates must be accepted at
        // the past-year gate. (Other validations may still apply.)
        CreateWorkDayEntryRequest request = buildCreateRequest(
                testProfileId, "California", "2026-01-15", "2026-06-30",
                new BigDecimal("50000.00"), "REMOTE");

        // The carry-forward path will create a 2026 profile from the seeded 2025 one;
        // this assertion is only that we don't trip the past-year gate. The profile
        // here is for 2025, so we expect a different ValidationException (year mismatch),
        // not the past-year one.
        ValidationException ex = assertThrows(ValidationException.class,
                () -> workDayEntryService.createWorkDayEntry(request));
        assertTrue(!ex.getMessage().contains("past years are not allowed"),
                "Past-year rule should not trigger for current-year dates: " + ex.getMessage());
    }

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
}
