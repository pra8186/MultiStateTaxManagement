package com.capstoneproject.service;

import com.capstoneproject.dto.ReciprocityCreditDetail;
import com.capstoneproject.dto.ResolvedReportDates;
import com.capstoneproject.dto.StateTaxDetail;
import com.capstoneproject.dto.TaxComputationResult;
import com.capstoneproject.dto.TaxReportResult;
import com.capstoneproject.dto.TaxReportStateSummary;
import com.capstoneproject.dto.TaxReportWorkDayEntryDetail;
import com.capstoneproject.dto.TaxReportYearSummary;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import com.capstoneproject.entity.WorkDayEntry;
import com.capstoneproject.exception.AuthFailedException;
import com.capstoneproject.exception.DataNotFoundException;
import com.capstoneproject.exception.TaxProfileNotFoundException;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.repository.WorkDayEntryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Year;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TaxReportService {

    private static final Logger logger = LoggerFactory.getLogger(TaxReportService.class);
    private static final int INCOME_SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    private static final int MAX_REPORT_SPAN_DAYS = 365;

    private final UserRepository userRepository;
    private final TaxProfileRepositoryV1 taxProfileRepository;
    private final WorkDayEntryRepository workDayEntryRepository;
    private final TaxComputationService taxComputationService;

    public TaxReportService(UserRepository userRepository,
                            TaxProfileRepositoryV1 taxProfileRepository,
                            WorkDayEntryRepository workDayEntryRepository,
                            TaxComputationService taxComputationService) {
        this.userRepository = userRepository;
        this.taxProfileRepository = taxProfileRepository;
        this.workDayEntryRepository = workDayEntryRepository;
        this.taxComputationService = taxComputationService;
    }

    @Transactional(readOnly = true)
    public TaxReportResult generateReport(LocalDate startDate, LocalDate endDate) {
        return generateReportForUser(currentUserId(), startDate, endDate);
    }

    @Transactional(readOnly = true)
    public TaxReportResult generateReportForUser(UUID userId, LocalDate startDate, LocalDate endDate) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthFailedException("User not found"));

        ResolvedReportRange reportRange = validateAndResolveRange(user, startDate, endDate);
        LocalDate effectiveStart = reportRange.start();
        LocalDate effectiveEnd = reportRange.end();

        List<WorkDayEntry> overlappingEntries = findOverlappingEntries(user, reportRange);
        if (overlappingEntries.isEmpty()) {
            throw new DataNotFoundException(
                    "No work day entries found between " + effectiveStart + " and " + effectiveEnd + ".");
        }

        List<TaxReportWorkDayEntryDetail> workDayEntryDetails = overlappingEntries.stream()
                .filter(entry -> overlapsRange(entry, effectiveStart, effectiveEnd))
                .map(this::toWorkDayEntryDetail)
                .toList();

        List<TaxReportYearSummary> yearSummaries = new ArrayList<>();
        BigDecimal totalIncome = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;

        for (int year = reportRange.startYear(); year <= reportRange.endYear(); year++) {
            final int taxYear = year;
            if (!reportRange.profileYears().contains(taxYear)) {
                continue;
            }

            LocalDate yearRangeStart = yearSegmentStart(reportRange, taxYear);
            LocalDate yearRangeEnd = yearSegmentEnd(reportRange, taxYear);

            List<WorkDayEntry> yearEntries = new ArrayList<>();
            for (WorkDayEntry entry : overlappingEntries) {
                if (entry.getTaxProfile().getTaxYear() != taxYear) {
                    continue;
                }
                WorkDayEntry scoped = scopeEntryToRange(entry, yearRangeStart, yearRangeEnd);
                if (scoped != null) {
                    yearEntries.add(scoped);
                }
            }

            if (yearEntries.isEmpty()) {
                continue;
            }

            TaxProfile profile = taxProfileRepository.findByUserAndTaxYear(user, taxYear)
                    .orElseThrow(() -> new TaxProfileNotFoundException(
                            "No tax profile found for tax year " + taxYear + "."));

            TaxComputationResult computation = taxComputationService.computeFromWorkDayEntries(
                    profile.getProfileId(), yearEntries);

            TaxReportYearSummary yearSummary = toYearSummary(profile.getProfileId(), computation);
            yearSummaries.add(yearSummary);
            totalIncome = totalIncome.add(yearSummary.totalIncome());
            totalTax = totalTax.add(yearSummary.totalTaxDeducted());
        }

        if (yearSummaries.isEmpty()) {
            throw new DataNotFoundException(
                    "No work day entries found between " + effectiveStart + " and " + effectiveEnd + ".");
        }

        BigDecimal netIncomeAfterTax = totalIncome.subtract(totalTax);
        logger.info("Tax report generated for user {} from {} to {}", userId, effectiveStart, effectiveEnd);

        return new TaxReportResult(
                effectiveStart,
                effectiveEnd,
                workDayEntryDetails,
                totalIncome,
                totalTax,
                netIncomeAfterTax,
                yearSummaries);
    }

    @Transactional(readOnly = true)
    public ResolvedReportDates resolveReportDatesForCurrentUser(LocalDate startDate, LocalDate endDate) {
        UUID userId = currentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthFailedException("User not found"));

        ResolvedReportRange reportRange = validateAndResolveRange(user, startDate, endDate);
        List<WorkDayEntry> overlappingEntries = findOverlappingEntries(user, reportRange);
        if (overlappingEntries.isEmpty()) {
            throw new DataNotFoundException(
                    "No work day entries found between " + reportRange.start() + " and " + reportRange.end() + ".");
        }

        return new ResolvedReportDates(userId, reportRange.start(), reportRange.end());
    }

    private ResolvedReportRange validateAndResolveRange(User user, LocalDate startDate, LocalDate endDate) {
        LocalDate resolvedStart = startDate != null
                ? startDate
                : LocalDate.of(Year.now().getValue(), 1, 1);
        LocalDate resolvedEnd = endDate != null ? endDate : LocalDate.now();

        if (resolvedStart.isAfter(resolvedEnd)) {
            throw new ValidationException("start_date must be on or before end_date.");
        }

        long spanDays = ChronoUnit.DAYS.between(resolvedStart, resolvedEnd);
        if (spanDays > MAX_REPORT_SPAN_DAYS) {
            throw new ValidationException(
                    "Date range cannot exceed " + MAX_REPORT_SPAN_DAYS + " days.");
        }

        return resolveReportRange(user, resolvedStart, resolvedEnd);
    }

    /**
     * Resolves the effective report window and which tax years may be computed based on
     * which profiles exist for the user.
     */
    private ResolvedReportRange resolveReportRange(User user, LocalDate userStart, LocalDate userEnd) {
        int startYear = userStart.getYear();
        int endYear = userEnd.getYear();

        if (startYear == endYear) {
            if (!hasProfileForYear(user, startYear)) {
                throw new TaxProfileNotFoundException(
                        "No tax profile found for tax year " + startYear + ".");
            }
            return new ResolvedReportRange(userStart, userEnd, startYear, endYear, List.of(startYear), false);
        }

        boolean hasStartYearProfile = hasProfileForYear(user, startYear);
        boolean hasEndYearProfile = hasProfileForYear(user, endYear);

        if (!hasStartYearProfile && !hasEndYearProfile) {
            throw new TaxProfileNotFoundException(
                    "No tax profile found for tax years " + startYear + " or " + endYear + ".");
        }

        if (hasStartYearProfile && hasEndYearProfile) {
            return new ResolvedReportRange(
                    userStart,
                    userEnd,
                    startYear,
                    endYear,
                    List.of(startYear, endYear),
                    true);
        }

        if (hasStartYearProfile) {
            LocalDate effectiveEnd = min(userEnd, LocalDate.of(startYear, 12, 31));
            return new ResolvedReportRange(
                    LocalDate.of(startYear, 1, 1),
                    effectiveEnd,
                    startYear,
                    startYear,
                    List.of(startYear),
                    false);
        }

        // End-year profile exists; start-year profile does not — keep end date, shift start to Jan 1 of end year.
        return new ResolvedReportRange(
                LocalDate.of(endYear, 1, 1),
                userEnd,
                endYear,
                endYear,
                List.of(endYear),
                false);
    }

    private List<WorkDayEntry> findOverlappingEntries(User user, ResolvedReportRange reportRange) {
        if (reportRange.splitByCalendarYear()) {
            int startYear = reportRange.startYear();
            int endYear = reportRange.endYear();
            LocalDate userStart = reportRange.start();
            LocalDate userEnd = reportRange.end();

            List<WorkDayEntry> startYearSegment = workDayEntryRepository.findOverlappingByUserId(
                    user.getUserId(), userStart, LocalDate.of(startYear, 12, 31));
            List<WorkDayEntry> endYearSegment = workDayEntryRepository.findOverlappingByUserId(
                    user.getUserId(), LocalDate.of(endYear, 1, 1), userEnd);
            return mergeDistinctEntries(startYearSegment, endYearSegment);
        }

        return workDayEntryRepository.findOverlappingByUserId(
                user.getUserId(), reportRange.start(), reportRange.end());
    }

    private List<WorkDayEntry> mergeDistinctEntries(List<WorkDayEntry> first, List<WorkDayEntry> second) {
        List<WorkDayEntry> merged = new ArrayList<>(first);
        for (WorkDayEntry entry : second) {
            UUID entryId = entry.getEntryId();
            boolean alreadyPresent = entryId != null && merged.stream()
                    .anyMatch(existing -> entryId.equals(existing.getEntryId()));
            if (!alreadyPresent) {
                merged.add(entry);
            }
        }
        return merged;
    }

    private LocalDate yearSegmentStart(ResolvedReportRange reportRange, int taxYear) {
        if (reportRange.splitByCalendarYear() && taxYear == reportRange.startYear()) {
            return reportRange.start();
        }
        if (reportRange.splitByCalendarYear() && taxYear == reportRange.endYear()) {
            return LocalDate.of(taxYear, 1, 1);
        }
        return max(reportRange.start(), LocalDate.of(taxYear, 1, 1));
    }

    private LocalDate yearSegmentEnd(ResolvedReportRange reportRange, int taxYear) {
        if (reportRange.splitByCalendarYear() && taxYear == reportRange.startYear()) {
            return LocalDate.of(taxYear, 12, 31);
        }
        if (reportRange.splitByCalendarYear() && taxYear == reportRange.endYear()) {
            return reportRange.end();
        }
        return min(reportRange.end(), LocalDate.of(taxYear, 12, 31));
    }

    private boolean hasProfileForYear(User user, int taxYear) {
        return taxProfileRepository.findByUserAndTaxYear(user, taxYear).isPresent();
    }

    private boolean overlapsRange(WorkDayEntry entry, LocalDate rangeStart, LocalDate rangeEnd) {
        return !entry.getStartDate().isAfter(rangeEnd) && !entry.getEndDate().isBefore(rangeStart);
    }

    private record ResolvedReportRange(
            LocalDate start,
            LocalDate end,
            int startYear,
            int endYear,
            List<Integer> profileYears,
            boolean splitByCalendarYear) {}

    private TaxReportWorkDayEntryDetail toWorkDayEntryDetail(WorkDayEntry entry) {
        TaxProfile profile = entry.getTaxProfile();
        return new TaxReportWorkDayEntryDetail(
                entry.getEntryId(),
                entry.getIncome(),
                entry.getStartDate(),
                entry.getEndDate(),
                daysInclusive(entry.getStartDate(), entry.getEndDate()),
                entry.getState().getStateCode(),
                entry.getState().getStateName(),
                profile.getHomeState().getStateCode(),
                profile.getHomeState().getStateName(),
                entry.getWorkType().name(),
                profile.getTaxYear());
    }

    private TaxReportYearSummary toYearSummary(UUID profileId, TaxComputationResult computation) {
        BigDecimal totalTax = computation.totalTax();
        BigDecimal netIncome = computation.totalGrossIncome().subtract(totalTax);

        List<TaxReportStateSummary> states = computation.states().stream()
                .map(this::toStateSummary)
                .filter(this::hasAnyNonZeroStateValue)
                .toList();

        List<ReciprocityCreditDetail> reciprocityCredits = computation.reciprocityCredits().stream()
                .filter(credit -> isPositive(credit.creditAmount()))
                .toList();

        return new TaxReportYearSummary(
                computation.taxYear(),
                profileId,
                computation.totalGrossIncome(),
                totalTax,
                netIncome,
                nullIfZero(computation.federal().totalFederalTax()),
                states.isEmpty() ? null : states,
                reciprocityCredits.isEmpty() ? null : reciprocityCredits);
    }

    private TaxReportStateSummary toStateSummary(StateTaxDetail detail) {
        return new TaxReportStateSummary(
                detail.stateCode(),
                detail.stateName(),
                nullIfZero(detail.stateTaxAfterCredits()),
                nullIfZero(detail.standardDeduction()),
                nullIfZero(detail.dependentExemption()),
                nullIfZero(detail.reciprocityCredit()));
    }

    private boolean hasAnyNonZeroStateValue(TaxReportStateSummary summary) {
        return isPositive(summary.stateTaxDeducted())
                || isPositive(summary.standardDeduction())
                || isPositive(summary.dependentExemption())
                || isPositive(summary.reciprocityCredit());
    }

    private WorkDayEntry scopeEntryToRange(WorkDayEntry entry, LocalDate rangeStart, LocalDate rangeEnd) {
        LocalDate overlapStart = max(entry.getStartDate(), rangeStart);
        LocalDate overlapEnd = min(entry.getEndDate(), rangeEnd);
        if (overlapStart.isAfter(overlapEnd)) {
            return null;
        }

        long totalDays = daysInclusive(entry.getStartDate(), entry.getEndDate());
        long overlapDays = daysInclusive(overlapStart, overlapEnd);
        BigDecimal proratedIncome = entry.getIncome()
                .multiply(BigDecimal.valueOf(overlapDays))
                .divide(BigDecimal.valueOf(totalDays), INCOME_SCALE, ROUNDING);

        return new WorkDayEntry(
                entry.getTaxProfile(),
                entry.getState(),
                overlapStart,
                overlapEnd,
                proratedIncome,
                entry.getWorkType());
    }

    private long daysInclusive(LocalDate start, LocalDate end) {
        return ChronoUnit.DAYS.between(start, end) + 1;
    }

    private LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    private LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }

    private BigDecimal nullIfZero(BigDecimal value) {
        return isPositive(value) ? value : null;
    }

    private boolean isPositive(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
    }

    private UUID currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UUID userId)) {
            throw new AuthFailedException("Not authenticated");
        }
        return userId;
    }
}
