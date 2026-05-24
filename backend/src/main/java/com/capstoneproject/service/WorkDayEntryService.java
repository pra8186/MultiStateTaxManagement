package com.capstoneproject.service;

import com.capstoneproject.dto.CreateWorkDayEntryRequest;
import com.capstoneproject.dto.ValidationResponse;
import com.capstoneproject.dto.WorkDayEntryResponse;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.StateTaxRule;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import com.capstoneproject.entity.WorkDayEntry;
import com.capstoneproject.entity.WorkType;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.kafka.NotificationProducer;
import com.capstoneproject.repository.StateRepository;
import com.capstoneproject.repository.StateTaxRuleRepository;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.repository.WorkDayEntryRepositoryV1;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class WorkDayEntryService {

    private static final Logger log = LoggerFactory.getLogger(WorkDayEntryService.class);

    private static final int MAX_DISTINCT_STATES = 10;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int INCOME_SCALE = 2;

    private final WorkDayEntryRepositoryV1 workDayEntryRepository;
    private final TaxProfileRepositoryV1 taxProfileRepository;
    private final StateRepository stateRepository;
    private final UserRepository userRepository;
    private final TaxProfileService taxProfileService;
    private final StateTaxRuleRepository stateTaxRuleRepository;
    private final NotificationProducer notificationProducer;
    private final Clock clock;

    public WorkDayEntryService(WorkDayEntryRepositoryV1 workDayEntryRepository,
                               TaxProfileRepositoryV1 taxProfileRepository,
                               StateRepository stateRepository,
                               UserRepository userRepository,
                               TaxProfileService taxProfileService,
                               StateTaxRuleRepository stateTaxRuleRepository,
                               NotificationProducer notificationProducer,
                               ObjectProvider<Clock> clockProvider) {
        this.workDayEntryRepository = workDayEntryRepository;
        this.taxProfileRepository = taxProfileRepository;
        this.stateRepository = stateRepository;
        this.userRepository = userRepository;
        this.taxProfileService = taxProfileService;
        this.stateTaxRuleRepository = stateTaxRuleRepository;
        this.notificationProducer = notificationProducer;
        Objects.requireNonNull(clockProvider, "clockProvider must not be null");
        this.clock = clockProvider.getIfAvailable(() -> Clock.systemDefaultZone());
    }

    // Validate is read-only: parses dates, checks overlap against any existing
    // profiles for the user. It does NOT carry-forward — that's a write and
    // belongs in createWorkDayEntry.
    @Transactional(readOnly = true)
    public ValidationResponse validateWorkDayEntry(UUID userId, String startDateStr, String endDateStr) {
        validateUserId(userId);
        User user = lookupUser(userId);

        DateRange range = parseAndValidateDateRange(startDateStr, endDateStr);

        // Overlap check runs against whatever profiles already exist for the
        // affected years. If a profile doesn't exist yet, there can't be an
        // overlapping entry under it — skip silently.
        checkOverlapForExistingProfile(user, range.start.getYear(), range.start, range.end);
        if (range.start.getYear() != range.end.getYear()) {
            checkOverlapForExistingProfile(user, range.end.getYear(), range.start, range.end);
        }

        return new ValidationResponse(
                "Validation successful. Work day entry is ready to be created.", true);
    }

    @Transactional
    public WorkDayEntryResponse createWorkDayEntry(CreateWorkDayEntryRequest request) {
        UUID userId = request.getUserId();
        validateUserId(userId);
        User user = lookupUser(userId);

        DateRange range = parseAndValidateDateRange(request.getStartDate(), request.getEndDate());

        validateStateName(request.getHomeState());
        State state = lookupState(request.getHomeState());

        validateIncome(request.getIncome());
        validateWorkType(request.getWorkType());
        WorkType workType = WorkType.valueOf(request.getWorkType().trim().toUpperCase());

        if (range.start.getYear() == range.end.getYear()) {
            saveSingleEntry(user, state, range.start, range.end,
                    request.getIncome(), workType, /*isCrossYearSecondHalf*/ false);
            checkAndNotifyThresholdCrossing(userId, user, state, range.end.getYear());
        } else {
            saveCrossYearEntry(user, state, range, request.getIncome(), workType);
            checkAndNotifyThresholdCrossing(userId, user, state, range.start.getYear());
            checkAndNotifyThresholdCrossing(userId, user, state, range.end.getYear());
        }

        log.info("Work day entry created successfully for user: {}", userId);
        return new WorkDayEntryResponse("Work day entry registered successfully!");
    }

    private void saveCrossYearEntry(User user, State state, DateRange range,
                                     BigDecimal totalIncome, WorkType workType) {
        // Split: [start..Dec31] under start-year profile, [Jan1..end] under end-year profile.
        LocalDate firstHalfEnd = LocalDate.of(range.start.getYear(), 12, 31);
        LocalDate secondHalfStart = LocalDate.of(range.end.getYear(), 1, 1);

        long firstHalfDays = ChronoUnit.DAYS.between(range.start, firstHalfEnd) + 1;
        long totalDays = ChronoUnit.DAYS.between(range.start, range.end) + 1;

        BigDecimal firstHalfIncome = totalIncome
                .multiply(BigDecimal.valueOf(firstHalfDays))
                .divide(BigDecimal.valueOf(totalDays), INCOME_SCALE, RoundingMode.HALF_UP);
        BigDecimal secondHalfIncome = totalIncome.setScale(INCOME_SCALE, RoundingMode.HALF_UP)
                .subtract(firstHalfIncome);

        saveSingleEntry(user, state, range.start, firstHalfEnd,
                firstHalfIncome, workType, /*isCrossYearSecondHalf*/ false);
        saveSingleEntry(user, state, secondHalfStart, range.end,
                secondHalfIncome, workType, /*isCrossYearSecondHalf*/ true);
    }

    private void saveSingleEntry(User user, State state,
                                  LocalDate startDate, LocalDate endDate,
                                  BigDecimal income, WorkType workType,
                                  boolean isCrossYearSecondHalf) {
        TaxProfile taxProfile = resolveTaxProfile(user, startDate, endDate, isCrossYearSecondHalf);

        validateMaxStates(taxProfile, state);
        validateDatesMatchProfileYear(taxProfile, startDate, endDate);
        validateNoOverlappingDateRange(taxProfile, startDate, endDate);

        WorkDayEntry entry = new WorkDayEntry(taxProfile, state, startDate, endDate, income, workType);
        workDayEntryRepository.save(entry);
    }

    // Resolves the profile for an entry. Per Change 7, the lookup year is the
    // entry's end-year. Per Change 8, when carry-forward would create a NEW
    // future-year profile, gate it on the user having current-year entries —
    // unless we're saving the second half of an internal cross-year split,
    // which is allowed.
    private TaxProfile resolveTaxProfile(User user, LocalDate startDate, LocalDate endDate,
                                          boolean isCrossYearSecondHalf) {
        int targetYear = endDate.getYear();
        Optional<TaxProfile> existing = taxProfileRepository.findByUserAndTaxYear(user, targetYear);
        if (existing.isPresent()) {
            return existing.get();
        }

        // No profile exists for the target year → carry-forward will create one.
        // Apply the future-year gate before that write.
        if (!isCrossYearSecondHalf) {
            int currentYear = LocalDate.now(clock).getYear();
            if (targetYear > currentYear) {
                LocalDate yearStart = LocalDate.of(currentYear, 1, 1);
                LocalDate yearEnd = LocalDate.of(currentYear, 12, 31);
                boolean hasCurrentYearEntries =
                        workDayEntryRepository.existsByUserAndYearRange(user, yearStart, yearEnd);
                if (!hasCurrentYearEntries) {
                    throw new ValidationException(
                            "Please complete entries for the current year before adding future year entries.");
                }
            }
        }

        return taxProfileService.getOrCarryForward(user, targetYear);
    }

    private void checkAndNotifyThresholdCrossing(UUID userId, User user, State state, int taxYear) {
        StateTaxRule rule = stateTaxRuleRepository
                .findByStateAndYear(state.getStateCode(), taxYear)
                .orElse(null);

        if (rule == null || rule.getFilingThresholdDays() == null) {
            return;
        }

        int threshold = rule.getFilingThresholdDays();

        TaxProfile profile = taxProfileRepository.findByUserAndTaxYear(user, taxYear)
                .orElse(null);

        if (profile == null) {
            return;
        }

        List<WorkDayEntry> allEntries = workDayEntryRepository
                .findByTaxProfileAndState(profile, state);

        // total days after the new entry was saved
        long totalDaysNow = allEntries.stream()
                .mapToLong(e -> ChronoUnit.DAYS.between(e.getStartDate(), e.getEndDate()) + 1)
                .sum();

        // total days before the new entry — subtract the last saved entry
        WorkDayEntry lastEntry = allEntries.get(allEntries.size() - 1);
        long lastEntryDays = ChronoUnit.DAYS.between(lastEntry.getStartDate(), lastEntry.getEndDate()) + 1;
        long totalDaysBefore = totalDaysNow - lastEntryDays;

        boolean crossedNow = totalDaysBefore < threshold && totalDaysNow >= threshold;

        if (crossedNow) {
            notificationProducer.send(
                    userId,
                    "WORKDAY_THRESHOLD_CROSSED",
                    "You have worked " + totalDaysNow + " days in " + state.getStateName()
                    + " for tax year " + taxYear + ", crossing the " + threshold
                    + "-day filing threshold. Tax filing is now required for this state."
            );
        }
    }

    private void checkOverlapForExistingProfile(User user, int year,
                                                 LocalDate startDate, LocalDate endDate) {
        taxProfileRepository.findByUserAndTaxYear(user, year)
                .ifPresent(profile -> validateNoOverlappingDateRange(profile, startDate, endDate));
    }

    // Parses YYYY-MM-DD strings and ensures end >= start. Cross-year ranges
    // are now allowed — see saveCrossYearEntry for the splitting logic.
    private DateRange parseAndValidateDateRange(String startDateStr, String endDateStr) {
        validateStartDate(startDateStr);
        LocalDate start = parseDate(startDateStr, "Start date");

        validateEndDate(endDateStr);
        LocalDate end = parseDate(endDateStr, "End date");

        validateDateRange(start, end);

        return new DateRange(start, end);
    }

    private static final class DateRange {
        final LocalDate start;
        final LocalDate end;

        DateRange(LocalDate start, LocalDate end) {
            this.start = start;
            this.end = end;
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

    // Per Change 5: passes when at least one of (start, end) lies in the
    // profile's tax year. Splitting in createWorkDayEntry guarantees this for
    // single-year halves; this remains a defensive cross-check.
    private void validateDatesMatchProfileYear(TaxProfile taxProfile,
                                                LocalDate startDate, LocalDate endDate) {
        int profileYear = taxProfile.getTaxYear();
        if (startDate.getYear() != profileYear && endDate.getYear() != profileYear) {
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
