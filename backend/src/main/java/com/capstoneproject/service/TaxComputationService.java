package com.capstoneproject.service;

import com.capstoneproject.dto.FederalTaxDetail;
import com.capstoneproject.dto.FederalTaxDetail.BracketDetail;
import com.capstoneproject.dto.ReciprocityCreditDetail;
import com.capstoneproject.dto.StateTaxDetail;
import com.capstoneproject.dto.TaxComputationResult;
import com.capstoneproject.entity.BracketType;
import com.capstoneproject.entity.CreditType;
import com.capstoneproject.entity.FederalTaxBracket;
import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.ReciprocityAgreement;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.StateStandardDeduction;
import com.capstoneproject.entity.StateTaxBracket;
import com.capstoneproject.entity.StateTaxRule;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import com.capstoneproject.entity.WorkDayEntry;
import com.capstoneproject.exception.AuthFailedException;
import com.capstoneproject.exception.DataNotFoundException;
import com.capstoneproject.exception.TaxComputationException;
import com.capstoneproject.exception.TaxProfileNotFoundException;
import com.capstoneproject.repository.FederalTaxBracketRepository;
import com.capstoneproject.repository.ReciprocityAgreementRepository;
import com.capstoneproject.repository.StateStandardDeductionRepository;
import com.capstoneproject.repository.StateTaxBracketRepository;
import com.capstoneproject.repository.StateTaxRuleRepository;
import com.capstoneproject.repository.TaxProfileRepository;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.repository.WorkDayEntryRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class TaxComputationService {

    private static final Logger logger = LoggerFactory.getLogger(TaxComputationService.class);
    private static final int SCALE = 2;
    private static final int RATE_SCALE = 4;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    private static final BigDecimal PARTIAL_CREDIT_RATE = new BigDecimal("0.50");

    private final TaxProfileRepository taxProfileRepo;
    private final TaxProfileRepositoryV1 taxProfileRepoV1;
    private final UserRepository userRepository;
    private final WorkDayEntryRepository workDayEntryRepo;
    private final FederalTaxBracketRepository federalBracketRepo;
    private final StateTaxBracketRepository stateBracketRepo;
    private final StateTaxRuleRepository stateTaxRuleRepo;
    private final StateStandardDeductionRepository deductionRepo;
    private final ReciprocityAgreementRepository reciprocityRepo;

    // Tracks total number of completed tax computations. Visible in Grafana as
    // statetrack_tax_compute_total — used to see usage volume over time.
    private final Counter computeSuccessCounter;

    // Tracks computations that failed due to known business errors (missing profile,
    // missing work entries, missing brackets). Helps detect data quality issues.
    private final Counter computeFailureCounter;

    // Measures end-to-end time of computeTax(). ADOT ships this to AMP and Grafana
    // shows p95/p99 latency — the primary SLO metric for the compute endpoint.
    private final Timer computeTimer;

    public TaxComputationService(TaxProfileRepository taxProfileRepo,
                                 TaxProfileRepositoryV1 taxProfileRepoV1,
                                 UserRepository userRepository,
                                 WorkDayEntryRepository workDayEntryRepo,
                                 FederalTaxBracketRepository federalBracketRepo,
                                 StateTaxBracketRepository stateBracketRepo,
                                 StateTaxRuleRepository stateTaxRuleRepo,
                                 StateStandardDeductionRepository deductionRepo,
                                 ReciprocityAgreementRepository reciprocityRepo,
                                 MeterRegistry meterRegistry) {
        this.taxProfileRepo = taxProfileRepo;
        this.taxProfileRepoV1 = taxProfileRepoV1;
        this.userRepository = userRepository;
        this.workDayEntryRepo = workDayEntryRepo;
        this.federalBracketRepo = federalBracketRepo;
        this.stateBracketRepo = stateBracketRepo;
        this.stateTaxRuleRepo = stateTaxRuleRepo;
        this.deductionRepo = deductionRepo;
        this.reciprocityRepo = reciprocityRepo;

        this.computeSuccessCounter = Counter.builder("statetrack.tax.compute")
                .tag("result", "success")
                .description("Number of successfully completed tax computations")
                .register(meterRegistry);

        this.computeFailureCounter = Counter.builder("statetrack.tax.compute")
                .tag("result", "failure")
                .description("Number of tax computations that failed with a business error")
                .register(meterRegistry);

        this.computeTimer = Timer.builder("statetrack.tax.compute.duration")
                .description("End-to-end duration of the tax computation")
                .register(meterRegistry);
    }

    @Transactional(readOnly = true)
    public TaxComputationResult computeForUser(UUID userId, int year) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthFailedException("User not found"));

        TaxProfile profile = taxProfileRepoV1.findByUserAndTaxYear(user, year)
                .orElseThrow(() -> new TaxProfileNotFoundException(
                        "No tax profile found for tax year " + year + "."));

        if (workDayEntryRepo.findByTaxProfileId(profile.getProfileId()).isEmpty()) {
            throw new DataNotFoundException(
                    "No work day entries logged for tax year " + year
                            + ". Add work days to see your tax computation.");
        }

        return computeTax(profile.getProfileId());
    }

    @Transactional(readOnly = true)
    public TaxComputationResult computeTax(UUID profileId) {
        logger.info("Starting tax computation for profile: {}", profileId);
        // Timer.record wraps the entire method body. The duration is published to
        // /actuator/prometheus as statetrack_tax_compute_duration_seconds and then
        // shipped to AMP by the ADOT sidecar for p95/p99 latency dashboards.
        return computeTimer.record(() -> computeTaxInternal(profileId));
    }

    private TaxComputationResult computeTaxInternal(UUID profileId) {
        try {
            // Step 1: Load profile
            TaxProfile profile = taxProfileRepo.findByProfileId(profileId)
                    .orElseThrow(() -> new TaxProfileNotFoundException(profileId));
            int taxYear = profile.getTaxYear();
            FilingStatus filingStatus = profile.getFilingStatus();
            String homeStateCode = profile.getHomeState().getStateCode();
            int dependentCount = profile.getDependentCount() != null ? profile.getDependentCount() : 0;

            // Step 2: Load and group work day entries by state
            List<WorkDayEntry> allEntries = workDayEntryRepo.findByTaxProfileId(profileId);
            if (allEntries.isEmpty()) {
                throw new DataNotFoundException(
                        "No work day entries logged for this tax profile. "
                                + "Add work days to see your tax computation.");
            }
            Map<String, List<WorkDayEntry>> entriesByState = groupEntriesByState(allEntries);

            // Step 3: Compute total gross income
            BigDecimal totalGrossIncome = aggregateIncome(allEntries);
            logger.debug("Total gross income: {}", totalGrossIncome);

            // Step 4: Compute federal tax
            List<FederalTaxBracket> federalBrackets = federalBracketRepo.findByYearAndStatus(taxYear, filingStatus);
            if (federalBrackets.isEmpty()) {
                logger.error("Missing federal tax brackets for year {} and filing status {}",
                        taxYear, filingStatus);
                throw new TaxComputationException(
                        "Tax data is unavailable for tax year " + taxYear
                                + ". Please contact support.");
            }
            FederalTaxDetail federalDetail = buildFederalDetail(totalGrossIncome, federalBrackets);

            // Step 5: Compute state taxes
            // Resident-state tax law: home state taxes ALL income, work states tax only local income.
            // Home state then gets a credit for taxes paid to other states (reciprocity).
            List<StateTaxDetail> stateDetails = new ArrayList<>();
            List<ReciprocityCreditDetail> reciprocityCredits = new ArrayList<>();

            // 5a: Process NON-HOME (work) states first — taxed only on income earned in that state
            BigDecimal totalWorkStateTaxPaid = BigDecimal.ZERO;

            for (Map.Entry<String, List<WorkDayEntry>> entry : entriesByState.entrySet()) {
                String stateCode = entry.getKey();
                if (stateCode.equals(homeStateCode)) {
                    continue;
                }

                List<WorkDayEntry> stateEntries = entry.getValue();
                BigDecimal stateIncome = aggregateIncome(stateEntries);
                long daysWorked = computeDaysWorked(stateEntries);
                String stateName = stateEntries.get(0).getState().getStateName();

                State stateEntity = stateEntries.get(0).getState();
                StateTaxRule rule = resolveStateTaxRule(stateCode, taxYear, filingStatus, stateEntity);

                if (rule.getBracketType() == BracketType.NONE) {
                    stateDetails.add(buildZeroTaxStateDetail(
                            stateCode, stateName, stateIncome, daysWorked, "NONE", false));
                    continue;
                }

                if (rule.getFilingThresholdDays() != null && daysWorked < rule.getFilingThresholdDays()) {
                    logger.debug("State {} below threshold: {} days worked < {} threshold",
                            stateCode, daysWorked, rule.getFilingThresholdDays());
                    stateDetails.add(buildZeroTaxStateDetail(
                            stateCode, stateName, stateIncome, daysWorked,
                            rule.getBracketType().name(), true));
                    continue;
                }

                StateTaxDetail workStateDetail = computeStateTax(
                        stateCode, stateName, stateIncome, daysWorked, taxYear,
                        filingStatus, dependentCount, rule);

                totalWorkStateTaxPaid = totalWorkStateTaxPaid.add(workStateDetail.stateTaxBeforeCredits());
                stateDetails.add(workStateDetail);
            }

            // 5b: Process HOME (resident) state — taxed on ALL income, credit for work-state taxes
            List<WorkDayEntry> homeEntries = entriesByState.get(homeStateCode);
            long homeDaysWorked = homeEntries != null ? computeDaysWorked(homeEntries) : 0;
            BigDecimal homeStateLocalIncome = homeEntries != null ? aggregateIncome(homeEntries) : BigDecimal.ZERO;
            String homeStateName = "";
            if (homeEntries != null && !homeEntries.isEmpty()) {
                homeStateName = homeEntries.get(0).getState().getStateName();
            } else {
                homeStateName = profile.getHomeState().getStateName();
            }

            State homeStateEntity = profile.getHomeState();
            StateTaxRule homeRule = resolveStateTaxRule(homeStateCode, taxYear, filingStatus, homeStateEntity);

            if (homeRule.getBracketType() == BracketType.NONE) {
                stateDetails.add(0, buildZeroTaxStateDetail(
                        homeStateCode, homeStateName, totalGrossIncome, homeDaysWorked, "NONE", false));
            } else {
                // Home state is taxed on totalGrossIncome (all income from all states)
                StateTaxDetail homeDetailBeforeCredit = computeStateTax(
                        homeStateCode, homeStateName, totalGrossIncome, homeDaysWorked, taxYear,
                        filingStatus, dependentCount, homeRule);

                // Compute reciprocity credit: home state gives credit for taxes paid to work states
                BigDecimal homeStateTaxBeforeCredits = homeDetailBeforeCredit.stateTaxBeforeCredits();
                BigDecimal totalReciprocityCredit = BigDecimal.ZERO;

                for (StateTaxDetail workDetail : stateDetails) {
                    if (workDetail.stateTaxBeforeCredits().compareTo(BigDecimal.ZERO) <= 0) {
                        continue;
                    }
                    Optional<ReciprocityAgreement> agreement = reciprocityRepo.findByStatePair(
                            homeStateCode, workDetail.stateCode());
                    if (agreement.isPresent()) {
                        CreditType creditType = agreement.get().getCreditType();
                        BigDecimal creditAmount;
                        if (creditType == CreditType.FULL) {
                            creditAmount = workDetail.stateTaxBeforeCredits();
                        } else {
                            creditAmount = workDetail.stateTaxBeforeCredits()
                                    .multiply(PARTIAL_CREDIT_RATE)
                                    .setScale(SCALE, ROUNDING);
                        }
                        // Credit cannot exceed the home state tax
                        creditAmount = creditAmount.min(
                                homeStateTaxBeforeCredits.subtract(totalReciprocityCredit));
                        totalReciprocityCredit = totalReciprocityCredit.add(creditAmount);

                        reciprocityCredits.add(new ReciprocityCreditDetail(
                                homeStateCode, workDetail.stateCode(), creditType.name(),
                                workDetail.stateTaxBeforeCredits(), creditAmount));
                        logger.debug("Reciprocity credit on home state {} for work state {}: {} ({})",
                                homeStateCode, workDetail.stateCode(), creditAmount, creditType);
                    }
                }

                BigDecimal homeStateTaxAfterCredits = homeStateTaxBeforeCredits
                        .subtract(totalReciprocityCredit).max(BigDecimal.ZERO);
                BigDecimal homeEffectiveRate = totalGrossIncome.compareTo(BigDecimal.ZERO) > 0
                        ? homeStateTaxAfterCredits.divide(totalGrossIncome, RATE_SCALE, ROUNDING)
                        : BigDecimal.ZERO;

                stateDetails.add(0, new StateTaxDetail(
                        homeStateCode, homeStateName, totalGrossIncome, homeDaysWorked,
                        homeDetailBeforeCredit.bracketType(),
                        homeDetailBeforeCredit.standardDeduction(),
                        homeDetailBeforeCredit.dependentExemption(),
                        homeDetailBeforeCredit.taxableIncome(),
                        homeStateTaxBeforeCredits, totalReciprocityCredit,
                        homeStateTaxAfterCredits, homeEffectiveRate,
                        false, homeDetailBeforeCredit.brackets()));
            }

            // Step 6: Compute totals
            BigDecimal totalStateTaxBeforeCredits = stateDetails.stream()
                    .map(StateTaxDetail::stateTaxBeforeCredits)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal totalReciprocityCredits = reciprocityCredits.stream()
                    .map(ReciprocityCreditDetail::creditAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal totalStateTaxAfterCredits = totalStateTaxBeforeCredits.subtract(totalReciprocityCredits);

            BigDecimal totalTax = federalDetail.totalFederalTax().add(totalStateTaxAfterCredits);

            BigDecimal overallEffectiveRate = totalGrossIncome.compareTo(BigDecimal.ZERO) > 0
                    ? totalTax.divide(totalGrossIncome, RATE_SCALE, ROUNDING)
                    : BigDecimal.ZERO;

            logger.info("Tax computation complete for profile: {}. Total tax: {}", profileId, totalTax);
            computeSuccessCounter.increment();

            return new TaxComputationResult(
                    profileId, taxYear, filingStatus.name(), homeStateCode, dependentCount,
                    totalGrossIncome, federalDetail, stateDetails, reciprocityCredits,
                    totalStateTaxBeforeCredits, totalReciprocityCredits,
                    totalStateTaxAfterCredits, totalTax, overallEffectiveRate);

        } catch (TaxProfileNotFoundException | DataNotFoundException | TaxComputationException e) {
            // Known business errors — data missing or computation impossible.
            // Counted separately so alerts can fire when failure rate rises.
            computeFailureCounter.increment();
            throw e;
        } catch (RuntimeException e) {
            logger.error("Unexpected error during tax computation for profile: {}", profileId, e);
            computeFailureCounter.increment();
            throw new TaxComputationException("Tax computation failed for profile: " + profileId, e);
        }
    }

    FederalTaxDetail buildFederalDetail(BigDecimal grossIncome, List<FederalTaxBracket> brackets) {
        List<BracketDetail> bracketDetails = new ArrayList<>();
        BigDecimal totalTax = BigDecimal.ZERO;

        for (FederalTaxBracket bracket : brackets) {
            if (grossIncome.compareTo(bracket.getIncomeMin()) <= 0) {
                break;
            }
            BigDecimal upper = grossIncome.min(bracket.getIncomeMax());
            BigDecimal taxableInBracket = upper.subtract(bracket.getIncomeMin()).max(BigDecimal.ZERO);
            BigDecimal taxForBracket = taxableInBracket.multiply(bracket.getRate()).setScale(SCALE, ROUNDING);
            totalTax = totalTax.add(taxForBracket);

            bracketDetails.add(new BracketDetail(
                    bracket.getIncomeMin(), bracket.getIncomeMax(),
                    bracket.getRate(), taxableInBracket, taxForBracket));
        }

        BigDecimal effectiveRate = grossIncome.compareTo(BigDecimal.ZERO) > 0
                ? totalTax.divide(grossIncome, RATE_SCALE, ROUNDING)
                : BigDecimal.ZERO;

        return new FederalTaxDetail(grossIncome, totalTax, effectiveRate, bracketDetails);
    }

    List<BracketDetail> computeMarginalTaxWithDetails(BigDecimal taxableIncome, List<StateTaxBracket> brackets) {
        List<BracketDetail> details = new ArrayList<>();

        for (StateTaxBracket bracket : brackets) {
            if (taxableIncome.compareTo(bracket.getIncomeMin()) <= 0) {
                break;
            }
            BigDecimal upper = taxableIncome.min(bracket.getIncomeMax());
            BigDecimal taxableInBracket = upper.subtract(bracket.getIncomeMin()).max(BigDecimal.ZERO);
            BigDecimal taxForBracket = taxableInBracket.multiply(bracket.getRate()).setScale(SCALE, ROUNDING);

            details.add(new BracketDetail(
                    bracket.getIncomeMin(), bracket.getIncomeMax(),
                    bracket.getRate(), taxableInBracket, taxForBracket));
        }

        return details;
    }

    StateTaxDetail computeStateTax(String stateCode, String stateName, BigDecimal incomeToTax,
                                    long daysWorked, int taxYear, FilingStatus filingStatus,
                                    int dependentCount, StateTaxRule rule) {
        StateStandardDeduction deduction = deductionRepo.findByStateYearAndStatus(
                stateCode, taxYear, filingStatus).orElse(null);
        BigDecimal deductionAmount = deduction != null ? deduction.getAmount() : BigDecimal.ZERO;

        BigDecimal dependentExemptionTotal = rule.getDependentExemption()
                .multiply(BigDecimal.valueOf(dependentCount))
                .setScale(SCALE, ROUNDING);
        BigDecimal taxableIncome = incomeToTax
                .subtract(deductionAmount)
                .subtract(dependentExemptionTotal)
                .max(BigDecimal.ZERO);

        List<StateTaxBracket> stateBrackets = stateBracketRepo.findByStateYearAndStatus(
                stateCode, taxYear, filingStatus);
        if (stateBrackets.isEmpty()) {
            throw new DataNotFoundException(
                    "No state tax brackets found for state: " + stateCode
                            + ", year: " + taxYear + ", status: " + filingStatus);
        }

        BigDecimal stateTaxBeforeCredits;
        List<BracketDetail> bracketDetails;

        if (rule.getBracketType() == BracketType.MARGINAL) {
            bracketDetails = computeMarginalTaxWithDetails(taxableIncome, stateBrackets);
            stateTaxBeforeCredits = bracketDetails.stream()
                    .map(BracketDetail::taxForBracket)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        } else {
            if (stateBrackets.size() > 1) {
                logger.warn("FLAT tax state {} has {} brackets; using first rate only",
                        stateCode, stateBrackets.size());
            }
            BigDecimal flatRate = stateBrackets.get(0).getRate();
            stateTaxBeforeCredits = computeFlatTax(taxableIncome, flatRate);
            bracketDetails = List.of(new BracketDetail(
                    BigDecimal.ZERO, taxableIncome, flatRate, taxableIncome, stateTaxBeforeCredits));
        }

        BigDecimal effectiveRate = incomeToTax.compareTo(BigDecimal.ZERO) > 0
                ? stateTaxBeforeCredits.divide(incomeToTax, RATE_SCALE, ROUNDING)
                : BigDecimal.ZERO;

        return new StateTaxDetail(
                stateCode, stateName, incomeToTax, daysWorked,
                rule.getBracketType().name(), deductionAmount, dependentExemptionTotal,
                taxableIncome, stateTaxBeforeCredits, BigDecimal.ZERO,
                stateTaxBeforeCredits, effectiveRate, false, bracketDetails);
    }

    BigDecimal computeFlatTax(BigDecimal taxableIncome, BigDecimal rate) {
        return taxableIncome.multiply(rate).setScale(SCALE, ROUNDING);
    }

    long computeDaysWorked(List<WorkDayEntry> entries) {
        long totalDays = 0;
        for (WorkDayEntry entry : entries) {
            totalDays += ChronoUnit.DAYS.between(entry.getStartDate(), entry.getEndDate()) + 1;
        }
        return totalDays;
    }

    Map<String, List<WorkDayEntry>> groupEntriesByState(List<WorkDayEntry> entries) {
        Map<String, List<WorkDayEntry>> grouped = new LinkedHashMap<>();
        for (WorkDayEntry entry : entries) {
            String stateCode = entry.getState().getStateCode();
            grouped.computeIfAbsent(stateCode, k -> new ArrayList<>()).add(entry);
        }
        return grouped;
    }

    BigDecimal aggregateIncome(List<WorkDayEntry> entries) {
        BigDecimal total = BigDecimal.ZERO;
        for (WorkDayEntry entry : entries) {
            total = total.add(entry.getIncome());
        }
        return total;
    }

    private StateTaxDetail buildZeroTaxStateDetail(String stateCode, String stateName,
                                                    BigDecimal stateIncome, long daysWorked,
                                                    String bracketType, boolean belowThreshold) {
        return new StateTaxDetail(
                stateCode, stateName, stateIncome, daysWorked, bracketType,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, belowThreshold, Collections.emptyList());
    }

    /**
     * Returns the persisted {@code state_tax_rules} row for (stateCode, taxYear), or a synthetic
     * in-memory rule when none exists: {@code filingThresholdDays = 0} (tax applies from the first
     * day worked), {@code dependentExemption = 0}, and {@link BracketType} inferred from
     * {@code state_tax_brackets} (one bracket → FLAT, more than one → MARGINAL).
     *
     * @throws DataNotFoundException if brackets are also missing for that state/year/status
     */
    private StateTaxRule resolveStateTaxRule(String stateCode, int taxYear, FilingStatus filingStatus, State state) {
        Optional<StateTaxRule> stored = stateTaxRuleRepo.findByStateAndYear(stateCode, taxYear);
        if (stored.isPresent()) {
            return stored.get();
        }
        return buildSyntheticStateTaxRule(stateCode, taxYear, filingStatus, state);
    }

    private StateTaxRule buildSyntheticStateTaxRule(
            String stateCode, int taxYear, FilingStatus filingStatus, State state) {
        List<StateTaxBracket> brackets =
                stateBracketRepo.findByStateYearAndStatus(stateCode, taxYear, filingStatus);
        if (brackets.isEmpty()) {
            throw new DataNotFoundException(
                    "No state tax data found for state: " + stateCode + ", year: " + taxYear
                            + ", status: " + filingStatus
                            + " (missing both state_tax_rules and state_tax_brackets)");
        }
        BracketType inferred = brackets.size() > 1 ? BracketType.MARGINAL : BracketType.FLAT;
        StateTaxRule synthetic = new StateTaxRule(state, taxYear, inferred, BigDecimal.ZERO);
        synthetic.setFilingThresholdDays(0);
        logger.warn(
                "No state_tax_rules row for {} {} — using synthetic rule (filingThresholdDays=0, "
                        + "dependentExemption=0, bracketType={})",
                stateCode,
                taxYear,
                inferred);
        return synthetic;
    }
}
