package com.capstoneproject.service;

import com.capstoneproject.dto.TaxSimulationResult;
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
import com.capstoneproject.exception.TaxProfileNotFoundException;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.FederalTaxBracketRepository;
import com.capstoneproject.repository.ReciprocityAgreementRepository;
import com.capstoneproject.repository.StateRepository;
import com.capstoneproject.repository.StateStandardDeductionRepository;
import com.capstoneproject.repository.StateTaxBracketRepository;
import com.capstoneproject.repository.StateTaxRuleRepository;
import com.capstoneproject.repository.TaxProfileRepository;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.repository.WorkDayEntryRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaxSimulationServiceTest {

    @Mock
    private TaxProfileRepositoryV1 taxProfileRepoV1;

    @Mock
    private UserRepository userRepository;

    @Mock
    private StateRepository stateRepository;

    @Mock
    private FederalTaxBracketRepository federalBracketRepo;

    @Mock
    private StateTaxBracketRepository stateBracketRepo;

    @Mock
    private StateTaxRuleRepository stateTaxRuleRepo;

    @Mock
    private ReciprocityAgreementRepository reciprocityRepo;

    @Mock
    private TaxProfileRepository taxProfileRepo;

    @Mock
    private WorkDayEntryRepository workDayEntryRepo;

    @Mock
    private StateStandardDeductionRepository deductionRepo;

    private TaxSimulationService simulationService;
    private TaxComputationService taxComputationService;

    private State stateVA;
    private State stateNJ;
    private State stateNY;
    private User testUser;
    private UUID userId;
    private int taxYear;

    @BeforeEach
    void setUp() {
        taxComputationService = new TaxComputationService(
                taxProfileRepo, taxProfileRepoV1, userRepository, workDayEntryRepo,
                federalBracketRepo, stateBracketRepo, stateTaxRuleRepo, deductionRepo,
                reciprocityRepo, new SimpleMeterRegistry());

        simulationService = new TaxSimulationService(
                taxProfileRepoV1, userRepository, stateRepository,
                reciprocityRepo, taxComputationService);

        stateVA = new State("VA", "Virginia");
        stateNJ = new State("NJ", "New Jersey");
        stateNY = new State("NY", "New York");
        testUser = new User("test@example.com", "hash", "John", "Doe", "ssn");
        userId = UUID.randomUUID();
        taxYear = Year.now().getValue();
    }

    private List<FederalTaxBracket> flatFederalTenPercent() {
        return List.of(
                new FederalTaxBracket(FilingStatus.SINGLE, taxYear,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.10"))
        );
    }

    @Test
    void simulate_singleStateHomeState_computesFederalAndStateTax() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, taxYear, FilingStatus.SINGLE);
        profile.setDependentCount(3);

        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(taxProfileRepoV1.findByUserAndTaxYear(testUser, taxYear)).thenReturn(Optional.of(profile));
        when(stateRepository.findById("VA")).thenReturn(Optional.of(stateVA));
        when(federalBracketRepo.findByYearAndStatus(taxYear, FilingStatus.SINGLE)).thenReturn(flatFederalTenPercent());
        when(stateTaxRuleRepo.findByStateAndYear("VA", taxYear))
                .thenReturn(Optional.of(new StateTaxRule(stateVA, taxYear, BracketType.FLAT, new BigDecimal("1000"))));
        when(deductionRepo.findByStateYearAndStatus("VA", taxYear, FilingStatus.SINGLE))
                .thenReturn(Optional.of(new StateStandardDeduction(stateVA, FilingStatus.SINGLE, taxYear, new BigDecimal("8000"))));
        when(stateBracketRepo.findByStateYearAndStatus("VA", taxYear, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateVA, FilingStatus.SINGLE, taxYear,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.05"))
        ));

        TaxSimulationResult result = simulationService.simulate(
                userId, "VA", new BigDecimal("50000.00"), "ONSITE", 200);

        assertEquals(0, new BigDecimal("5000.00").compareTo(result.centralTaxDeducted()));
        // Taxable: 50000 - 8000 std deduction - 0 dependent (simulation excludes dependents) = 42000 * 5% = 2100
        assertEquals(0, new BigDecimal("2100.00").compareTo(result.workingStateTaxDeducted()));
        assertEquals(0, new BigDecimal("42900.00").compareTo(result.netIncomeAfterDeductionsAndRelaxations()));
    }

    @Test
    void simulate_crossStateWithFullReciprocity_matchesResidentStateLogic() {
        TaxProfile profile = new TaxProfile(testUser, stateNJ, taxYear, FilingStatus.SINGLE);

        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(taxProfileRepoV1.findByUserAndTaxYear(testUser, taxYear)).thenReturn(Optional.of(profile));
        when(stateRepository.findById("NY")).thenReturn(Optional.of(stateNY));
        when(federalBracketRepo.findByYearAndStatus(taxYear, FilingStatus.SINGLE)).thenReturn(flatFederalTenPercent());

        when(stateTaxRuleRepo.findByStateAndYear("NY", taxYear))
                .thenReturn(Optional.of(new StateTaxRule(stateNY, taxYear, BracketType.FLAT, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("NY", taxYear, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());
        when(stateBracketRepo.findByStateYearAndStatus("NY", taxYear, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateNY, FilingStatus.SINGLE, taxYear,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.06"))
        ));

        when(stateTaxRuleRepo.findByStateAndYear("NJ", taxYear))
                .thenReturn(Optional.of(new StateTaxRule(stateNJ, taxYear, BracketType.FLAT, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("NJ", taxYear, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());
        when(stateBracketRepo.findByStateYearAndStatus("NJ", taxYear, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateNJ, FilingStatus.SINGLE, taxYear,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.05"))
        ));

        when(reciprocityRepo.findByStatePair("NJ", "NY"))
                .thenReturn(Optional.of(new ReciprocityAgreement(stateNJ, stateNY, CreditType.FULL)));

        TaxSimulationResult result = simulationService.simulate(
                userId, "NY", new BigDecimal("100000.00"), "REMOTE", 120);

        assertEquals(0, new BigDecimal("10000.00").compareTo(result.centralTaxDeducted()));
        // NY 6000 + NJ net 0 (credit capped at NJ tax of 5000) = 6000 total state tax after reciprocity
        assertEquals(0, new BigDecimal("6000.00").compareTo(result.workingStateTaxDeducted()));
        assertEquals(0, new BigDecimal("84000.00").compareTo(result.netIncomeAfterDeductionsAndRelaxations()));
    }

    @Test
    void simulate_workStateBelowFilingThreshold_paysNoWorkStateTax() {
        TaxProfile profile = new TaxProfile(testUser, stateNJ, taxYear, FilingStatus.SINGLE);
        StateTaxRule nyRule = new StateTaxRule(stateNY, taxYear, BracketType.FLAT, BigDecimal.ZERO);
        nyRule.setFilingThresholdDays(183);

        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(taxProfileRepoV1.findByUserAndTaxYear(testUser, taxYear)).thenReturn(Optional.of(profile));
        when(stateRepository.findById("NY")).thenReturn(Optional.of(stateNY));
        when(federalBracketRepo.findByYearAndStatus(taxYear, FilingStatus.SINGLE)).thenReturn(flatFederalTenPercent());

        when(stateTaxRuleRepo.findByStateAndYear("NY", taxYear)).thenReturn(Optional.of(nyRule));
        when(stateBracketRepo.findByStateYearAndStatus("NY", taxYear, FilingStatus.SINGLE))
                .thenReturn(List.of(
                        new StateTaxBracket(stateNY, FilingStatus.SINGLE, taxYear,
                                new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.06"))
                ));
        when(stateTaxRuleRepo.findByStateAndYear("NJ", taxYear))
                .thenReturn(Optional.of(new StateTaxRule(stateNJ, taxYear, BracketType.FLAT, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("NJ", taxYear, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());
        when(stateBracketRepo.findByStateYearAndStatus("NJ", taxYear, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateNJ, FilingStatus.SINGLE, taxYear,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.05"))
        ));

        TaxSimulationResult result = simulationService.simulate(
                userId, "NY", new BigDecimal("40000.00"), "ONSITE", 30);

        assertEquals(0, new BigDecimal("4000.00").compareTo(result.centralTaxDeducted()));
        // NY below threshold (0 tax); NJ home uses same threshold rules as /compute (no NJ threshold → taxed)
        assertEquals(0, new BigDecimal("2000.00").compareTo(result.workingStateTaxDeducted()));
        assertEquals(0, new BigDecimal("34000.00").compareTo(result.netIncomeAfterDeductionsAndRelaxations()));
    }

    @Test
    void simulate_nullFilingThresholdAppliesTaxForOneWorkDay() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, taxYear, FilingStatus.SINGLE);
        StateTaxRule vaRule = new StateTaxRule(stateVA, taxYear, BracketType.MARGINAL, BigDecimal.ZERO);

        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(taxProfileRepoV1.findByUserAndTaxYear(testUser, taxYear)).thenReturn(Optional.of(profile));
        when(stateRepository.findById("VA")).thenReturn(Optional.of(stateVA));
        when(federalBracketRepo.findByYearAndStatus(taxYear, FilingStatus.SINGLE)).thenReturn(flatFederalTenPercent());
        when(stateTaxRuleRepo.findByStateAndYear("VA", taxYear)).thenReturn(Optional.of(vaRule));
        when(stateBracketRepo.findByStateYearAndStatus("VA", taxYear, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateVA, FilingStatus.SINGLE, taxYear,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.05"))
        ));
        when(deductionRepo.findByStateYearAndStatus("VA", taxYear, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());

        TaxSimulationResult result = simulationService.simulate(
                userId, "VA", new BigDecimal("10000.00"), "ONSITE", 1);

        assertTrue(result.workingStateTaxDeducted().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    void simulate_residentStateBelowFilingThreshold_paysNoStateTax() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, taxYear, FilingStatus.SINGLE);
        StateTaxRule vaRule = new StateTaxRule(stateVA, taxYear, BracketType.FLAT, BigDecimal.ZERO);
        vaRule.setFilingThresholdDays(30);

        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(taxProfileRepoV1.findByUserAndTaxYear(testUser, taxYear)).thenReturn(Optional.of(profile));
        when(stateRepository.findById("VA")).thenReturn(Optional.of(stateVA));
        when(federalBracketRepo.findByYearAndStatus(taxYear, FilingStatus.SINGLE)).thenReturn(flatFederalTenPercent());
        when(stateTaxRuleRepo.findByStateAndYear("VA", taxYear)).thenReturn(Optional.of(vaRule));
        when(stateBracketRepo.findByStateYearAndStatus("VA", taxYear, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateVA, FilingStatus.SINGLE, taxYear,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.05"))
        ));

        TaxSimulationResult result = simulationService.simulate(
                userId, "VA", new BigDecimal("40000.00"), "ONSITE", 10);

        assertEquals(0, new BigDecimal("4000.00").compareTo(result.centralTaxDeducted()));
        assertEquals(0, BigDecimal.ZERO.compareTo(result.workingStateTaxDeducted()));
        assertEquals(0, new BigDecimal("36000.00").compareTo(result.netIncomeAfterDeductionsAndRelaxations()));
    }

    @Test
    void simulate_crossStateHomeBelowFilingThreshold_paysNoHomeStateTax() {
        TaxProfile profile = new TaxProfile(testUser, stateNJ, taxYear, FilingStatus.SINGLE);
        StateTaxRule njRule = new StateTaxRule(stateNJ, taxYear, BracketType.FLAT, BigDecimal.ZERO);
        njRule.setFilingThresholdDays(183);

        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(taxProfileRepoV1.findByUserAndTaxYear(testUser, taxYear)).thenReturn(Optional.of(profile));
        when(stateRepository.findById("NY")).thenReturn(Optional.of(stateNY));
        when(federalBracketRepo.findByYearAndStatus(taxYear, FilingStatus.SINGLE)).thenReturn(flatFederalTenPercent());

        when(stateTaxRuleRepo.findByStateAndYear("NY", taxYear))
                .thenReturn(Optional.of(new StateTaxRule(stateNY, taxYear, BracketType.FLAT, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("NY", taxYear, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());
        when(stateBracketRepo.findByStateYearAndStatus("NY", taxYear, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateNY, FilingStatus.SINGLE, taxYear,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.06"))
        ));

        when(stateTaxRuleRepo.findByStateAndYear("NJ", taxYear)).thenReturn(Optional.of(njRule));
        when(stateBracketRepo.findByStateYearAndStatus("NJ", taxYear, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateNJ, FilingStatus.SINGLE, taxYear,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.05"))
        ));

        TaxSimulationResult result = simulationService.simulate(
                userId, "NY", new BigDecimal("40000.00"), "ONSITE", 30);

        assertEquals(0, new BigDecimal("4000.00").compareTo(result.centralTaxDeducted()));
        // NY 2400 + NJ home below threshold (0)
        assertEquals(0, new BigDecimal("2400.00").compareTo(result.workingStateTaxDeducted()));
        assertEquals(0, new BigDecimal("33600.00").compareTo(result.netIncomeAfterDeductionsAndRelaxations()));
    }

    @Test
    void simulate_missingTaxProfile_throwsNotFound() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(taxProfileRepoV1.findByUserAndTaxYear(testUser, taxYear)).thenReturn(Optional.empty());

        assertThrows(TaxProfileNotFoundException.class, () ->
                simulationService.simulate(userId, "VA", new BigDecimal("50000"), "ONSITE", 100));
    }

    @Test
    void simulate_invalidWorkType_throwsValidationException() {
        assertThrows(ValidationException.class, () ->
                simulationService.simulate(userId, "VA", new BigDecimal("50000"), "INVALID", 100));
    }

    @Test
    void simulate_missingStateBrackets_returnsZeroStateTaxWithoutException() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, taxYear, FilingStatus.SINGLE);

        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(taxProfileRepoV1.findByUserAndTaxYear(testUser, taxYear)).thenReturn(Optional.of(profile));
        when(stateRepository.findById("VA")).thenReturn(Optional.of(stateVA));
        when(federalBracketRepo.findByYearAndStatus(taxYear, FilingStatus.SINGLE)).thenReturn(flatFederalTenPercent());
        when(stateTaxRuleRepo.findByStateAndYear("VA", taxYear))
                .thenReturn(Optional.of(new StateTaxRule(stateVA, taxYear, BracketType.MARGINAL, BigDecimal.ZERO)));
        when(stateBracketRepo.findByStateYearAndStatus("VA", taxYear, FilingStatus.SINGLE))
                .thenReturn(List.of());

        TaxSimulationResult result = simulationService.simulate(
                userId, "VA", new BigDecimal("50000.00"), "ONSITE", 200);

        assertEquals(0, new BigDecimal("5000.00").compareTo(result.centralTaxDeducted()));
        assertEquals(0, BigDecimal.ZERO.compareTo(result.workingStateTaxDeducted()));
        assertEquals(0, new BigDecimal("45000.00").compareTo(result.netIncomeAfterDeductionsAndRelaxations()));
    }

    @Test
    void simulate_thresholdPresentButNoBrackets_returnsZeroStateTax() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, taxYear, FilingStatus.SINGLE);

        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(taxProfileRepoV1.findByUserAndTaxYear(testUser, taxYear)).thenReturn(Optional.of(profile));
        when(stateRepository.findById("VA")).thenReturn(Optional.of(stateVA));
        when(federalBracketRepo.findByYearAndStatus(taxYear, FilingStatus.SINGLE)).thenReturn(flatFederalTenPercent());
        StateTaxRule rule = new StateTaxRule(stateVA, taxYear, BracketType.MARGINAL, BigDecimal.ZERO);
        rule.setFilingThresholdDays(30);
        when(stateTaxRuleRepo.findByStateAndYear("VA", taxYear)).thenReturn(Optional.of(rule));
        when(stateBracketRepo.findByStateYearAndStatus("VA", taxYear, FilingStatus.SINGLE))
                .thenReturn(List.of());

        TaxSimulationResult result = simulationService.simulate(
                userId, "VA", new BigDecimal("50000.00"), "ONSITE", 200);

        assertEquals(0, BigDecimal.ZERO.compareTo(result.workingStateTaxDeducted()));
    }

    @Test
    void simulate_missingStateRules_returnsZeroStateTaxWithoutException() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, taxYear, FilingStatus.SINGLE);

        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(taxProfileRepoV1.findByUserAndTaxYear(testUser, taxYear)).thenReturn(Optional.of(profile));
        when(stateRepository.findById("VA")).thenReturn(Optional.of(stateVA));
        when(federalBracketRepo.findByYearAndStatus(taxYear, FilingStatus.SINGLE)).thenReturn(flatFederalTenPercent());
        when(stateTaxRuleRepo.findByStateAndYear("VA", taxYear)).thenReturn(Optional.empty());

        TaxSimulationResult result = simulationService.simulate(
                userId, "VA", new BigDecimal("50000.00"), "ONSITE", 1);

        assertEquals(0, new BigDecimal("5000.00").compareTo(result.centralTaxDeducted()));
        assertEquals(0, BigDecimal.ZERO.compareTo(result.workingStateTaxDeducted()));
    }

    @Test
    void simulate_oneDayWorkedWithNoThresholdRule_appliesStateTaxWhenRuleExists() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, taxYear, FilingStatus.SINGLE);

        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(taxProfileRepoV1.findByUserAndTaxYear(testUser, taxYear)).thenReturn(Optional.of(profile));
        when(stateRepository.findById("VA")).thenReturn(Optional.of(stateVA));
        when(federalBracketRepo.findByYearAndStatus(taxYear, FilingStatus.SINGLE)).thenReturn(flatFederalTenPercent());
        when(stateTaxRuleRepo.findByStateAndYear("VA", taxYear))
                .thenReturn(Optional.of(new StateTaxRule(stateVA, taxYear, BracketType.FLAT, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("VA", taxYear, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());
        when(stateBracketRepo.findByStateYearAndStatus("VA", taxYear, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateVA, FilingStatus.SINGLE, taxYear,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.05"))
        ));

        TaxSimulationResult result = simulationService.simulate(
                userId, "VA", new BigDecimal("50000.00"), "ONSITE", 1);

        assertTrue(result.workingStateTaxDeducted().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    void simulate_missingFederalBrackets_returnsZeroCentralTaxWithoutException() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, taxYear, FilingStatus.SINGLE);

        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(taxProfileRepoV1.findByUserAndTaxYear(testUser, taxYear)).thenReturn(Optional.of(profile));
        when(stateRepository.findById("VA")).thenReturn(Optional.of(stateVA));
        when(federalBracketRepo.findByYearAndStatus(taxYear, FilingStatus.SINGLE)).thenReturn(List.of());
        when(stateTaxRuleRepo.findByStateAndYear("VA", taxYear)).thenReturn(Optional.empty());

        TaxSimulationResult result = simulationService.simulate(
                userId, "VA", new BigDecimal("50000.00"), "ONSITE", 200);

        assertEquals(0, BigDecimal.ZERO.compareTo(result.centralTaxDeducted()));
        assertEquals(0, BigDecimal.ZERO.compareTo(result.workingStateTaxDeducted()));
        assertEquals(0, new BigDecimal("50000.00").compareTo(result.netIncomeAfterDeductionsAndRelaxations()));
    }

    @Test
    void simulate_invalidState_throwsValidationException() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, taxYear, FilingStatus.SINGLE);
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(taxProfileRepoV1.findByUserAndTaxYear(testUser, taxYear)).thenReturn(Optional.of(profile));
        when(stateRepository.findById("XX")).thenReturn(Optional.empty());
        when(stateRepository.findByStateName("XX")).thenReturn(Optional.empty());

        assertThrows(ValidationException.class, () ->
                simulationService.simulate(userId, "XX", new BigDecimal("50000"), "ONSITE", 100));
    }
}
