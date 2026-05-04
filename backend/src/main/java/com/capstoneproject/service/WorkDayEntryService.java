package com.capstoneproject.service;

import com.capstoneproject.dto.CreateWorkDayEntryRequest;
import com.capstoneproject.dto.ValidationResponse;
import com.capstoneproject.dto.WorkDayEntryResponse;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import com.capstoneproject.entity.WorkDayEntry;
import com.capstoneproject.entity.WorkType;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.StateRepository;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.repository.WorkDayEntryRepositoryV1;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class WorkDayEntryService {

    private static final Logger log = LoggerFactory.getLogger(WorkDayEntryService.class);

    private static final int MAX_DISTINCT_STATES = 10;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final WorkDayEntryRepositoryV1 workDayEntryRepository;
    private final TaxProfileRepositoryV1 taxProfileRepository;
    private final StateRepository stateRepository;
    private final UserRepository userRepository;
    private final TaxProfileService taxProfileService;
    private final Clock clock;

    public WorkDayEntryService(WorkDayEntryRepositoryV1 workDayEntryRepository,
                               TaxProfileRepositoryV1 taxProfileRepository,
                               StateRepository stateRepository,
                               UserRepository userRepository,
                               TaxProfileService taxProfileService,
                               ObjectProvider<Clock> clockProvider) {
        this.workDayEntryRepository = workDayEntryRepository;
        this.taxProfileRepository = taxProfileRepository;
        this.stateRepository = stateRepository;
        this.userRepository = userRepository;
        this.taxProfileService = taxProfileService;
        Objects.requireNonNull(clockProvider, "clockProvider must not be null");
        this.clock = clockProvider.getIfAvailable(() -> Clock.systemDefaultZone());
    }

    // Not @Transactional(readOnly = true) — carry-forward may insert a new
    // tax_profiles row, so the transaction must be writable.
    @Transactional
    public ValidationResponse validateWorkDayEntry(UUID userId, String startDateStr, String endDateStr) {
        validateUserId(userId);
        User user = lookupUser(userId);

        DateRange range = parseAndValidateDateRange(startDateStr, endDateStr);

        TaxProfile taxProfile = taxProfileService.getOrCarryForward(user, range.start.getYear());
        validateNoOverlappingDateRange(taxProfile, range.start, range.end);

        return new ValidationResponse(
                "Validation successful. Work day entry is ready to be created.", true);
    }

    @Transactional
    public WorkDayEntryResponse createWorkDayEntry(CreateWorkDayEntryRequest request) {
        ValidatedWorkDayEntry validated = runFullValidation(request);

        WorkDayEntry entry = new WorkDayEntry(
                validated.taxProfile, validated.state,
                validated.startDate, validated.endDate,
                validated.income, validated.workType);
        workDayEntryRepository.save(entry);

        log.info("Work day entry created successfully for profile: {}", request.getProfileId());

        return new WorkDayEntryResponse("Work day entry registered successfully!");
    }

    private ValidatedWorkDayEntry runFullValidation(CreateWorkDayEntryRequest request) {
        UUID profileId = request.getProfileId();
        String homeStateName = request.getHomeState();
        BigDecimal income = request.getIncome();
        String workTypeStr = request.getWorkType();

        validateProfileId(profileId);
        TaxProfile taxProfile = lookupTaxProfile(profileId);

        validateStateName(homeStateName);
        State state = lookupState(homeStateName);

        validateMaxStates(taxProfile, state);

        DateRange range = parseAndValidateDateRange(request.getStartDate(), request.getEndDate());
        validateDatesMatchProfileYear(taxProfile, range.start, range.end);
        validateNoOverlappingDateRange(taxProfile, range.start, range.end);

        validateIncome(income);
        validateWorkType(workTypeStr);

        WorkType workType = WorkType.valueOf(workTypeStr.trim().toUpperCase());
        return new ValidatedWorkDayEntry(taxProfile, state, range.start, range.end, income, workType);
    }

    // Shared by validate and create paths. Parses the YYYY-MM-DD strings,
    // ensures end >= start, and rejects ranges that span more than one tax
    // year (tax periods don't overlap years; the user must split the entry).
    private DateRange parseAndValidateDateRange(String startDateStr, String endDateStr) {
        validateStartDate(startDateStr);
        LocalDate start = parseDate(startDateStr, "Start date");

        validateEndDate(endDateStr);
        LocalDate end = parseDate(endDateStr, "End date");

        validateDateRange(start, end);
        validateSingleYearRange(start, end);
        validateNotPastYear(start);

        return new DateRange(start, end);
    }

    private void validateNotPastYear(LocalDate startDate) {
        int currentYear = LocalDate.now(clock).getYear();
        if (startDate.getYear() < currentYear) {
            throw new ValidationException(
                    "Work day entries for past years are not allowed. Please enter dates for the current year or later.");
        }
    }

    private static final class DateRange {
        final LocalDate start;
        final LocalDate end;

        DateRange(LocalDate start, LocalDate end) {
            this.start = start;
            this.end = end;
        }
    }

    private static final class ValidatedWorkDayEntry {
        final TaxProfile taxProfile;
        final State state;
        final LocalDate startDate;
        final LocalDate endDate;
        final BigDecimal income;
        final WorkType workType;

        ValidatedWorkDayEntry(TaxProfile taxProfile, State state, LocalDate startDate,
                              LocalDate endDate, BigDecimal income, WorkType workType) {
            this.taxProfile = taxProfile;
            this.state = state;
            this.startDate = startDate;
            this.endDate = endDate;
            this.income = income;
            this.workType = workType;
        }
    }

    private void validateUserId(UUID userId) {
        if (userId == null) {
            throw new ValidationException("User ID is required.");
        }
    }

    private User lookupUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException("User not found for ID: " + userId));
    }

    private void validateProfileId(UUID profileId) {
        if (profileId == null) {
            throw new ValidationException("Profile ID is required.");
        }
    }

    private TaxProfile lookupTaxProfile(UUID profileId) {
        return taxProfileRepository.findById(profileId)
                .orElseThrow(() -> new ValidationException(
                        "Tax profile not found for ID: " + profileId));
    }

    private void validateStateName(String stateName) {
        if (stateName == null || stateName.trim().isEmpty()) {
            throw new ValidationException("State name is required and cannot be empty.");
        }
    }

    private State lookupState(String stateName) {
        return stateRepository.findByStateName(stateName)
                .orElseThrow(() -> new ValidationException(
                        "Invalid state: " + stateName + ". Please enter a valid state name like California, New York, Texas."));
    }

    private void validateNoOverlappingDateRange(TaxProfile taxProfile, LocalDate startDate, LocalDate endDate) {
        List<WorkDayEntry> overlapping = workDayEntryRepository.findOverlappingEntries(taxProfile, startDate, endDate);
        if (!overlapping.isEmpty()) {
            WorkDayEntry conflict = overlapping.get(0);
            throw new ValidationException(
                    "Work day entry overlaps with an existing entry from "
                            + conflict.getStartDate().format(DATE_FORMAT)
                            + " to "
                            + conflict.getEndDate().format(DATE_FORMAT) + ".");
        }
    }

    private void validateMaxStates(TaxProfile taxProfile, State state) {
        boolean stateAlreadyRegistered = workDayEntryRepository.existsByTaxProfileAndState(taxProfile, state);
        if (!stateAlreadyRegistered) {
            long distinctStateCount = workDayEntryRepository.countDistinctStateByTaxProfile(taxProfile);
            if (distinctStateCount >= MAX_DISTINCT_STATES) {
                throw new ValidationException(
                        "Maximum of " + MAX_DISTINCT_STATES + " distinct states allowed per profile. Cannot add another state.");
            }
        }
    }

    private void validateStartDate(String startDate) {
        if (startDate == null || startDate.trim().isEmpty()) {
            throw new ValidationException("Start date is required.");
        }
    }

    private void validateEndDate(String endDate) {
        if (endDate == null || endDate.trim().isEmpty()) {
            throw new ValidationException("End date is required.");
        }
    }

    private LocalDate parseDate(String dateStr, String fieldName) {
        try {
            return LocalDate.parse(dateStr.trim(), DATE_FORMAT);
        } catch (DateTimeParseException e) {
            throw new ValidationException(
                    fieldName + " must be in YYYY-MM-DD format. Invalid value: " + dateStr);
        }
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new ValidationException("End date must be on or after start date.");
        }
    }

    private void validateSingleYearRange(LocalDate startDate, LocalDate endDate) {
        if (startDate.getYear() != endDate.getYear()) {
            throw new ValidationException(
                    "Work day entry cannot span multiple tax years. Please split into separate entries: "
                            + "one ending " + startDate.getYear() + "-12-31 and one starting "
                            + endDate.getYear() + "-01-01.");
        }
    }

    private void validateDatesMatchProfileYear(TaxProfile taxProfile,
                                                LocalDate startDate, LocalDate endDate) {
        int profileYear = taxProfile.getTaxYear();
        if (startDate.getYear() != profileYear || endDate.getYear() != profileYear) {
            throw new ValidationException(
                    "Work day entry dates must fall within the profile's tax year ("
                            + profileYear + ").");
        }
    }

    private void validateIncome(BigDecimal income) {
        if (income == null) {
            throw new ValidationException("Income is required.");
        }
        if (income.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("Income must be greater than or equal to 0.");
        }
    }

    private void validateWorkType(String workType) {
        if (workType == null || workType.trim().isEmpty()) {
            throw new ValidationException("Work type is required.");
        }
        try {
            WorkType.valueOf(workType.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException(
                    "Invalid work type: " + workType + ". Valid values are: REMOTE, ONSITE, CONFERENCE, RELOCATION.");
        }
    }
}
