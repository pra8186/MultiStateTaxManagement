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
import com.capstoneproject.entity.StateStandardDeduction;
import com.capstoneproject.entity.StateTaxBracket;
import com.capstoneproject.entity.StateTaxRule;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.WorkDayEntry;
import com.capstoneproject.exception.DataNotFoundException;
import com.capstoneproject.exception.TaxComputationException;
import com.capstoneproject.exception.TaxProfileNotFoundException;
import com.capstoneproject.repository.FederalTaxBracketRepository;
import com.capstoneproject.repository.ReciprocityAgreementRepository;
import com.capstoneproject.repository.StateStandardDeductionRepository;
import com.capstoneproject.repository.StateTaxBracketRepository;
import com.capstoneproject.repository.StateTaxRuleRepository;
import com.capstoneproject.repository.TaxProfileRepository;
import com.capstoneproject.repository.WorkDayEntryRepository;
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
    private final WorkDayEntryRepository workDayEntryRepo;
    private final FederalTaxBracketRepository federalBracketRepo;
    private final StateTaxBracketRepository stateBracketRepo;
    private final StateTaxRuleRepository stateTaxRuleRepo;
    private final StateStandardDeductionRepository deductionRepo;
    private final ReciprocityAgreementRepository reciprocityRepo;

    public TaxComputationService(TaxProfileRepository taxProfileRepo,
                                 WorkDayEntryRepository workDayEntryRepo,
                                 FederalTaxBracketRepository federalBracketRepo,
                                 StateTaxBracketRepository stateBracketRepo,
                                 StateTaxRuleRepository stateTaxRuleRepo,
                                 StateStandardDeductionRepository deductionRepo,
                                 ReciprocityAgreementRepository reciprocityRepo) {
        this.taxProfileRepo = taxProfileRepo;
        this.workDayEntryRepo = workDayEntryRepo;
        this.federalBracketRepo = federalBracketRepo;
        this.stateBracketRepo = stateBracketRepo;
        this.stateTaxRuleRepo = stateTaxRuleRepo;
        this.deductionRepo = deductionRepo;
        this.reciprocityRepo = reciprocityRepo;
    }

    @Transactional(readOnly = true)
    public TaxComputationResult computeTax(UUID profileId) {
        logger.info("Starting tax computation for profile: {}", profileId);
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
                throw new TaxComputationException("No work day entries found for profile: " + profileId);
            }
            Map<String, List<WorkDayEntry>> entriesByState = groupEntriesByState(allEntries);

            // Step 3: Compute total gross income
            BigDecimal totalGrossIncome = aggregateIncome(allEntries);
            logger.debug("Total gross income: {}", totalGrossIncome);

            // Step 4: Compute federal tax
            List<FederalTaxBracket> federalBrackets = federalBracketRepo.findByYearAndStatus(taxYear, filingStatus);
            if (federalBrackets.isEmpty()) {
                throw new DataNotFoundException(
                        "No federal tax brackets found for year: " + taxYear + ", status: " + filingStatus);
            }
            FederalTaxDetail federalDetail = buildFederalDetail(totalGrossIncome, federalBrackets);

            // Step 5: Compute state taxes
            List<StateTaxDetail> stateDetails = new ArrayList<>();
            List<ReciprocityCreditDetail> reciprocityCredits = new ArrayList<>();

            for (Map.Entry<String, List<WorkDayEntry>> entry : entriesByState.entrySet()) {
                String stateCode = entry.getKey();
                List<WorkDayEntry> stateEntries = entry.getValue();
                BigDecimal stateIncome = aggregateIncome(stateEntries);
                long daysWorked = computeDaysWorked(stateEntries);
                String stateName = stateEntries.get(0).getState().getStateName();

                StateTaxRule rule = stateTaxRuleRepo.findByStateAndYear(stateCode, taxYear)
                        .orElseThrow(() -> new DataNotFoundException(
                                "No tax rule found for state: " + stateCode + ", year: " + taxYear));

                // 5a: NONE bracket type — no state income tax
                if (rule.getBracketType() == BracketType.NONE) {
                    stateDetails.add(buildZeroTaxStateDetail(
                            stateCode, stateName, stateIncome, daysWorked, "NONE", false));
                    continue;
                }

                // 5b: Check filing threshold days
                if (rule.getFilingThresholdDays() != null && daysWorked < rule.getFilingThresholdDays()) {
                    logger.debug("State {} below threshold: {} days worked < {} threshold",
                            stateCode, daysWorked, rule.getFilingThresholdDays());
                    stateDetails.add(buildZeroTaxStateDetail(
                            stateCode, stateName, stateIncome, daysWorked,
                            rule.getBracketType().name(), true));
                    continue;
                }

                // 5c: Get standard deduction
                StateStandardDeduction deduction = deductionRepo.findByStateYearAndStatus(
                        stateCode, taxYear, filingStatus).orElse(null);
                BigDecimal deductionAmount = deduction != null ? deduction.getAmount() : BigDecimal.ZERO;

                // 5d: Compute taxable income
                BigDecimal dependentExemptionTotal = rule.getDependentExemption()
                        .multiply(BigDecimal.valueOf(dependentCount))
                        .setScale(SCALE, ROUNDING);
                BigDecimal taxableIncome = stateIncome
                        .subtract(deductionAmount)
                        .subtract(dependentExemptionTotal)
                        .max(BigDecimal.ZERO);

                // 5e/5f: Compute state tax based on bracket type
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

                // 5g: Reciprocity check (non-home states only)
                BigDecimal reciprocityCredit = BigDecimal.ZERO;
                if (!stateCode.equals(homeStateCode)) {
                    Optional<ReciprocityAgreement> agreement = reciprocityRepo.findByStatePair(
                            homeStateCode, stateCode);
                    if (agreement.isPresent()) {
                        CreditType creditType = agreement.get().getCreditType();
                        if (creditType == CreditType.FULL) {
                            reciprocityCredit = stateTaxBeforeCredits;
                        } else {
                            reciprocityCredit = stateTaxBeforeCredits
                                    .multiply(PARTIAL_CREDIT_RATE)
                                    .setScale(SCALE, ROUNDING);
                        }
                        reciprocityCredits.add(new ReciprocityCreditDetail(
                                homeStateCode, stateCode, creditType.name(),
                                stateTaxBeforeCredits, reciprocityCredit));
                        logger.debug("Reciprocity credit for state {}: {} ({})",
                                stateCode, reciprocityCredit, creditType);
                    }
                }

                BigDecimal stateTaxAfterCredits = stateTaxBeforeCredits.subtract(reciprocityCredit);
                BigDecimal effectiveRate = stateIncome.compareTo(BigDecimal.ZERO) > 0
                        ? stateTaxAfterCredits.divide(stateIncome, RATE_SCALE, ROUNDING)
                        : BigDecimal.ZERO;

                stateDetails.add(new StateTaxDetail(
                        stateCode, stateName, stateIncome, daysWorked,
                        rule.getBracketType().name(), deductionAmount, dependentExemptionTotal,
                        taxableIncome, stateTaxBeforeCredits, reciprocityCredit,
                        stateTaxAfterCredits, effectiveRate, false, bracketDetails));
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

            return new TaxComputationResult(
                    profileId, taxYear, filingStatus.name(), homeStateCode, dependentCount,
                    totalGrossIncome, federalDetail, stateDetails, reciprocityCredits,
                    totalStateTaxBeforeCredits, totalReciprocityCredits,
                    totalStateTaxAfterCredits, totalTax, overallEffectiveRate);

        } catch (TaxProfileNotFoundException | DataNotFoundException | TaxComputationException e) {
            throw e;
        } catch (RuntimeException e) {
            logger.error("Unexpected error during tax computation for profile: {}", profileId, e);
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
}
