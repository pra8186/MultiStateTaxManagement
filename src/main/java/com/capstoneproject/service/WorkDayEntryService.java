package com.capstoneproject.service;

import com.capstoneproject.dto.CreateWorkDayEntryRequest;
import com.capstoneproject.dto.ValidationResponse;
import com.capstoneproject.dto.WorkDayEntryResponse;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.WorkDayEntry;
import com.capstoneproject.entity.WorkType;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.StateRepository;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.WorkDayEntryRepositoryV1;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

@Service
public class WorkDayEntryService {

    private static final Logger LOGGER = Logger.getLogger(WorkDayEntryService.class.getName());

    private static final int MAX_DISTINCT_STATES = 10;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final WorkDayEntryRepositoryV1 workDayEntryRepository;
    private final TaxProfileRepositoryV1 taxProfileRepository;
    private final StateRepository stateRepository;

    public WorkDayEntryService(WorkDayEntryRepositoryV1 workDayEntryRepository,
                               TaxProfileRepositoryV1 taxProfileRepository,
                               StateRepository stateRepository) {
        this.workDayEntryRepository = workDayEntryRepository;
        this.taxProfileRepository = taxProfileRepository;
        this.stateRepository = stateRepository;
    }

    @Transactional(readOnly = true)
    public ValidationResponse validateWorkDayEntry(CreateWorkDayEntryRequest request) {
        runFullValidation(request);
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

        LOGGER.log(Level.INFO, "Work day entry created successfully for profile: {0}",
                request.getProfileId());

        return new WorkDayEntryResponse("Work day entry registered successfully!");
    }

    private ValidatedWorkDayEntry runFullValidation(CreateWorkDayEntryRequest request) {
        UUID profileId = request.getProfileId();
        String homeStateName = request.getHomeState();
        String startDateStr = request.getStartDate();
        String endDateStr = request.getEndDate();
        BigDecimal income = request.getIncome();
        String workTypeStr = request.getWorkType();

        validateProfileId(profileId);
        TaxProfile taxProfile = lookupTaxProfile(profileId);

        validateStateName(homeStateName);
        State state = lookupState(homeStateName);

        validateMaxStates(taxProfile, state);

        validateStartDate(startDateStr);
        LocalDate startDate = parseDate(startDateStr, "Start date");

        validateEndDate(endDateStr);
        LocalDate endDate = parseDate(endDateStr, "End date");

        validateDateRange(startDate, endDate);
        validateNoOverlappingDateRange(taxProfile, startDate, endDate);

        validateIncome(income);
        validateWorkType(workTypeStr);

        WorkType workType = WorkType.valueOf(workTypeStr.trim().toUpperCase());
        return new ValidatedWorkDayEntry(taxProfile, state, startDate, endDate, income, workType);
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
