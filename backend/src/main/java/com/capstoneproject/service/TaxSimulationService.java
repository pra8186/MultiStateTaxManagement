package com.capstoneproject.service;

import com.capstoneproject.dto.FederalTaxDetail;
import com.capstoneproject.dto.TaxSimulationResult;
import com.capstoneproject.entity.CreditType;
import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.ReciprocityAgreement;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import com.capstoneproject.entity.WorkType;
import com.capstoneproject.exception.AuthFailedException;
import com.capstoneproject.exception.TaxProfileNotFoundException;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.ReciprocityAgreementRepository;
import com.capstoneproject.repository.StateRepository;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Year;
import java.util.Optional;
import java.util.UUID;

@Service
public class TaxSimulationService {

    private static final Logger logger = LoggerFactory.getLogger(TaxSimulationService.class);
    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    private static final BigDecimal PARTIAL_CREDIT_RATE = new BigDecimal("0.50");
    private static final int NO_DEPENDENT_DEDUCTIONS = 0;

    private final TaxProfileRepositoryV1 taxProfileRepoV1;
    private final UserRepository userRepository;
    private final StateRepository stateRepository;
    private final ReciprocityAgreementRepository reciprocityRepo;
    private final TaxComputationService taxComputationService;

    public TaxSimulationService(TaxProfileRepositoryV1 taxProfileRepoV1,
                                UserRepository userRepository,
                                StateRepository stateRepository,
                                ReciprocityAgreementRepository reciprocityRepo,
                                TaxComputationService taxComputationService) {
        this.taxProfileRepoV1 = taxProfileRepoV1;
        this.userRepository = userRepository;
        this.stateRepository = stateRepository;
        this.reciprocityRepo = reciprocityRepo;
        this.taxComputationService = taxComputationService;
    }

    @Transactional(readOnly = true)
    public TaxSimulationResult simulate(UUID userId,
                                        String state,
                                        BigDecimal income,
                                        String workType,
                                        int workDays) {
        validateWorkType(workType);
        validateIncome(income);
        validateWorkDays(workDays);

        int taxYear = Year.now().getValue();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthFailedException("User not found"));

        TaxProfile profile = taxProfileRepoV1.findByUserAndTaxYear(user, taxYear)
                .orElseThrow(() -> new TaxProfileNotFoundException(
                        "No tax profile found for tax year " + taxYear + "."));

        State workState = resolveState(state);
        String workStateCode = workState.getStateCode();
        String homeStateCode = profile.getHomeState().getStateCode();
        FilingStatus filingStatus = profile.getFilingStatus();

        FederalTaxDetail federalDetail =
                taxComputationService.resolveFederalTaxDetail(income, taxYear, filingStatus);
        BigDecimal centralTaxDeducted = federalDetail.totalFederalTax();

        BigDecimal workingStateTaxDeducted;
        if (workStateCode.equals(homeStateCode)) {
            workingStateTaxDeducted = computeResidentStateTaxAfterCredits(
                    workState, homeStateCode, income, workDays, taxYear, filingStatus);
        } else {
            BigDecimal workStateTax = computeWorkStateTaxBeforeCredits(
                    workState, workStateCode, income, workDays, taxYear, filingStatus);
            BigDecimal homeStateTaxAfterCredits = computeHomeStateTaxAfterReciprocity(
                    profile.getHomeState(), homeStateCode, workStateCode,
                    income, workDays, taxYear, filingStatus, workStateTax);
            workingStateTaxDeducted = workStateTax.add(homeStateTaxAfterCredits);
        }

        BigDecimal netIncome = income
                .subtract(centralTaxDeducted)
                .subtract(workingStateTaxDeducted)
                .setScale(SCALE, ROUNDING);

        logger.info("Tax simulation complete for user {} in state {} (tax year {})",
                userId, workStateCode, taxYear);

        return new TaxSimulationResult(netIncome, workingStateTaxDeducted, centralTaxDeducted);
    }

    private BigDecimal computeWorkStateTaxBeforeCredits(State workState,
                                                        String workStateCode,
                                                        BigDecimal income,
                                                        int workDays,
                                                        int taxYear,
                                                        FilingStatus filingStatus) {
        return taxComputationService.resolveAndComputeStateTax(
                workStateCode, workState.getStateName(), workState, income, workDays, taxYear,
                filingStatus, NO_DEPENDENT_DEDUCTIONS, true).stateTaxBeforeCredits();
    }

    private BigDecimal computeResidentStateTaxAfterCredits(State state,
                                                           String stateCode,
                                                           BigDecimal income,
                                                           int workDays,
                                                           int taxYear,
                                                           FilingStatus filingStatus) {
        return taxComputationService.resolveAndComputeStateTax(
                stateCode, state.getStateName(), state, income, workDays, taxYear,
                filingStatus, NO_DEPENDENT_DEDUCTIONS, true).stateTaxAfterCredits();
    }

    private BigDecimal computeHomeStateTaxAfterReciprocity(State homeState,
                                                           String homeStateCode,
                                                           String workStateCode,
                                                           BigDecimal income,
                                                           int workDays,
                                                           int taxYear,
                                                           FilingStatus filingStatus,
                                                           BigDecimal workStateTaxBeforeCredits) {
        var homeDetailBeforeCredit = taxComputationService.resolveAndComputeStateTax(
                homeStateCode, homeState.getStateName(), homeState, income, workDays, taxYear,
                filingStatus, NO_DEPENDENT_DEDUCTIONS, true);

        if ("NONE".equals(homeDetailBeforeCredit.bracketType())) {
            return homeDetailBeforeCredit.stateTaxAfterCredits();
        }

        BigDecimal homeStateTaxBeforeCredits = homeDetailBeforeCredit.stateTaxBeforeCredits();
        BigDecimal reciprocityCredit = BigDecimal.ZERO;

        if (workStateTaxBeforeCredits.compareTo(BigDecimal.ZERO) > 0) {
            Optional<ReciprocityAgreement> agreement =
                    reciprocityRepo.findByStatePair(homeStateCode, workStateCode);
            if (agreement.isPresent()) {
                CreditType creditType = agreement.get().getCreditType();
                BigDecimal creditAmount;
                if (creditType == CreditType.FULL) {
                    creditAmount = workStateTaxBeforeCredits;
                } else {
                    creditAmount = workStateTaxBeforeCredits
                            .multiply(PARTIAL_CREDIT_RATE)
                            .setScale(SCALE, ROUNDING);
                }
                reciprocityCredit = creditAmount.min(homeStateTaxBeforeCredits);
                logger.debug("Reciprocity credit on home state {} for work state {}: {} ({})",
                        homeStateCode, workStateCode, reciprocityCredit, creditType);
            }
        }

        return homeStateTaxBeforeCredits.subtract(reciprocityCredit).max(BigDecimal.ZERO);
    }

    private State resolveState(String state) {
        if (state == null || state.trim().isEmpty()) {
            throw new ValidationException("State is required and cannot be empty.");
        }
        String trimmed = state.trim();
        return stateRepository.findById(trimmed.toUpperCase())
                .or(() -> stateRepository.findByStateName(trimmed))
                .orElseThrow(() -> new ValidationException(
                        "Invalid state: " + state + ". Provide a valid state code or name."));
    }

    private void validateWorkType(String workType) {
        if (workType == null || workType.trim().isEmpty()) {
            throw new ValidationException("Work type is required.");
        }
        try {
            WorkType.valueOf(workType.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(
                    "Invalid work type: " + workType
                            + ". Valid values are: REMOTE, ONSITE, CONFERENCE, RELOCATION.");
        }
    }

    private void validateIncome(BigDecimal income) {
        if (income == null) {
            throw new ValidationException("Income is required.");
        }
        if (income.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("Income cannot be negative.");
        }
    }

    private void validateWorkDays(int workDays) {
        if (workDays < 0) {
            throw new ValidationException("Work days cannot be negative.");
        }
    }
}
