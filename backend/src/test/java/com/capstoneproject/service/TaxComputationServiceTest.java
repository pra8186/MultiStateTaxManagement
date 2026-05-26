package com.capstoneproject.service;

import com.capstoneproject.dto.FederalTaxDetail;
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
import com.capstoneproject.entity.WorkType;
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
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaxComputationServiceTest {

    @Mock
    private TaxProfileRepository taxProfileRepo;

    @Mock
    private WorkDayEntryRepository workDayEntryRepo;

    @Mock
    private FederalTaxBracketRepository federalBracketRepo;

    @Mock
    private StateTaxBracketRepository stateBracketRepo;

    @Mock
    private StateTaxRuleRepository stateTaxRuleRepo;

    @Mock
    private StateStandardDeductionRepository deductionRepo;

    @Mock
    private ReciprocityAgreementRepository reciprocityRepo;

    @Mock
    private TaxProfileRepositoryV1 taxProfileRepoV1;

    @Mock
    private UserRepository userRepository;

    private TaxComputationService service;

    private State stateVA;
    private State stateMD;
    private State stateNJ;
    private State stateNY;
    private State stateTX;
    private User testUser;
    private UUID profileId;

    @BeforeEach
    void setUp() {
        service = new TaxComputationService(
                taxProfileRepo, taxProfileRepoV1, userRepository, workDayEntryRepo,
                federalBracketRepo, stateBracketRepo, stateTaxRuleRepo, deductionRepo,
                reciprocityRepo, new SimpleMeterRegistry());

        stateVA = new State("VA", "Virginia");
        stateMD = new State("MD", "Maryland");
        stateNJ = new State("NJ", "New Jersey");
        stateNY = new State("NY", "New York");
        stateTX = new State("TX", "Texas");
        testUser = new User("test@example.com", "hash", "John", "Doe", "ssn");
        profileId = UUID.randomUUID();
    }

    private List<FederalTaxBracket> simpleFederalBrackets() {
        return List.of(
                new FederalTaxBracket(FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.10"))
        );
    }

    @Test
    void testComputeTaxSingleStateMarginal() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, 2025, FilingStatus.SINGLE);
        profile.setDependentCount(0);

        WorkDayEntry entry = new WorkDayEntry(profile, stateVA,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("50000.00"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(entry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new FederalTaxBracket(FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("11600"), new BigDecimal("0.10")),
                new FederalTaxBracket(FilingStatus.SINGLE, 2025,
                        new BigDecimal("11600"), new BigDecimal("47150"), new BigDecimal("0.12")),
                new FederalTaxBracket(FilingStatus.SINGLE, 2025,
                        new BigDecimal("47150"), new BigDecimal("100525"), new BigDecimal("0.22"))
        ));
        when(stateTaxRuleRepo.findByStateAndYear("VA", 2025))
                .thenReturn(Optional.of(new StateTaxRule(stateVA, 2025, BracketType.MARGINAL, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("VA", 2025, FilingStatus.SINGLE))
                .thenReturn(Optional.of(new StateStandardDeduction(stateVA, FilingStatus.SINGLE, 2025, new BigDecimal("8000"))));
        when(stateBracketRepo.findByStateYearAndStatus("VA", 2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateVA, FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("3000"), new BigDecimal("0.02")),
                new StateTaxBracket(stateVA, FilingStatus.SINGLE, 2025,
                        new BigDecimal("3000"), new BigDecimal("5000"), new BigDecimal("0.03")),
                new StateTaxBracket(stateVA, FilingStatus.SINGLE, 2025,
                        new BigDecimal("5000"), new BigDecimal("17000"), new BigDecimal("0.05")),
                new StateTaxBracket(stateVA, FilingStatus.SINGLE, 2025,
                        new BigDecimal("17000"), new BigDecimal("999999999"), new BigDecimal("0.0575"))
        ));

        TaxComputationResult result = service.computeTax(profileId);

        assertEquals(0, new BigDecimal("50000.00").compareTo(result.totalGrossIncome()));
        assertTrue(result.federal().totalFederalTax().compareTo(BigDecimal.ZERO) > 0);
        assertEquals(1, result.states().size());
        assertEquals("VA", result.states().get(0).stateCode());
        assertEquals(0, new BigDecimal("50000.00").compareTo(result.states().get(0).stateIncome()));
        assertTrue(result.totalTax().compareTo(BigDecimal.ZERO) > 0);
    }

    /**
     * When {@code state_tax_rules} has no row, state tax is zero and computation continues.
     */
    @Test
    void testComputeTaxReturnsZeroStateTaxWhenRuleRowMissing() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, 2025, FilingStatus.SINGLE);
        profile.setDependentCount(2);

        WorkDayEntry entry = new WorkDayEntry(profile, stateVA,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("50000.00"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(entry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(simpleFederalBrackets());
        when(stateTaxRuleRepo.findByStateAndYear("VA", 2025)).thenReturn(Optional.empty());

        TaxComputationResult result = service.computeTax(profileId);

        assertEquals(1, result.states().size());
        assertEquals("VA", result.states().get(0).stateCode());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.states().get(0).stateTaxBeforeCredits()));
        assertTrue(result.federal().totalFederalTax().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    void testComputeTaxReturnsZeroStateTaxWhenBracketsMissing() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, 2025, FilingStatus.SINGLE);
        WorkDayEntry entry = new WorkDayEntry(profile, stateVA,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30),
                new BigDecimal("50000"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(entry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(simpleFederalBrackets());
        when(stateTaxRuleRepo.findByStateAndYear("VA", 2025))
                .thenReturn(Optional.of(new StateTaxRule(stateVA, 2025, BracketType.MARGINAL, BigDecimal.ZERO)));
        when(stateBracketRepo.findByStateYearAndStatus("VA", 2025, FilingStatus.SINGLE))
                .thenReturn(Collections.emptyList());

        TaxComputationResult result = service.computeTax(profileId);

        assertEquals(1, result.states().size());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.states().get(0).stateTaxBeforeCredits()));
        assertTrue(result.federal().totalFederalTax().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    void testComputeTaxReturnsZeroStateTaxWhenThresholdPresentButBracketsMissing() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, 2025, FilingStatus.SINGLE);
        WorkDayEntry entry = new WorkDayEntry(profile, stateVA,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("50000"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(entry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(simpleFederalBrackets());
        StateTaxRule rule = new StateTaxRule(stateVA, 2025, BracketType.MARGINAL, BigDecimal.ZERO);
        rule.setFilingThresholdDays(30);
        when(stateTaxRuleRepo.findByStateAndYear("VA", 2025)).thenReturn(Optional.of(rule));
        when(stateBracketRepo.findByStateYearAndStatus("VA", 2025, FilingStatus.SINGLE))
                .thenReturn(Collections.emptyList());

        TaxComputationResult result = service.computeTax(profileId);

        assertEquals(1, result.states().size());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.states().get(0).stateTaxBeforeCredits()));
    }

    @Test
    void testComputeTaxReturnsZeroStateTaxWhenRuleRowMissingEvenWithOneDayWorked() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, 2025, FilingStatus.SINGLE);
        WorkDayEntry entry = new WorkDayEntry(profile, stateVA,
                LocalDate.of(2025, 6, 1), LocalDate.of(2025, 6, 1),
                new BigDecimal("50000"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(entry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(simpleFederalBrackets());
        when(stateTaxRuleRepo.findByStateAndYear("VA", 2025)).thenReturn(Optional.empty());

        TaxComputationResult result = service.computeTax(profileId);

        assertEquals(1, result.states().size());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.states().get(0).stateTaxBeforeCredits()));
        assertTrue(result.federal().totalFederalTax().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    void testComputeTaxThrowsForMissingProfile() {
        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.empty());

        assertThrows(TaxProfileNotFoundException.class, () -> service.computeTax(profileId));
    }

    @Test
    void testComputeTaxThrowsForNoWorkEntries() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, 2025, FilingStatus.SINGLE);
        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(Collections.emptyList());

        assertThrows(DataNotFoundException.class, () -> service.computeTax(profileId));
    }

    @Test
    void testComputeTaxReturnsZeroFederalTaxWhenBracketsMissing() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, 2025, FilingStatus.SINGLE);
        WorkDayEntry entry = new WorkDayEntry(profile, stateVA,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30),
                new BigDecimal("50000"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(entry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(Collections.emptyList());
        when(stateTaxRuleRepo.findByStateAndYear("VA", 2025)).thenReturn(Optional.empty());

        TaxComputationResult result = service.computeTax(profileId);

        assertEquals(0, BigDecimal.ZERO.compareTo(result.federal().totalFederalTax()));
        assertEquals(0, new BigDecimal("50000").compareTo(result.federal().grossIncome()));
    }

    @Test
    void testComputeTaxNoneBracketTypeReturnsZeroStateTax() {
        TaxProfile profile = new TaxProfile(testUser, stateTX, 2025, FilingStatus.SINGLE);
        WorkDayEntry entry = new WorkDayEntry(profile, stateTX,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("80000"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(entry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(simpleFederalBrackets());
        when(stateTaxRuleRepo.findByStateAndYear("TX", 2025))
                .thenReturn(Optional.of(new StateTaxRule(stateTX, 2025, BracketType.NONE, BigDecimal.ZERO)));

        TaxComputationResult result = service.computeTax(profileId);

        assertEquals(1, result.states().size());
        // Home state (TX) has NONE bracket type — local income taxed at $0
        assertEquals(0, BigDecimal.ZERO.compareTo(result.states().get(0).stateTaxBeforeCredits()));
    }

    @Test
    void testComputeTaxBelowThresholdDaysReturnsZeroStateTax() {
        // Home state = VA, only worked 10 days there, threshold = 30
        TaxProfile profile = new TaxProfile(testUser, stateVA, 2025, FilingStatus.SINGLE);
        WorkDayEntry entry = new WorkDayEntry(profile, stateVA,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 10),
                new BigDecimal("5000"), WorkType.ONSITE);

        StateTaxRule rule = new StateTaxRule(stateVA, 2025, BracketType.MARGINAL, BigDecimal.ZERO);
        rule.setFilingThresholdDays(30);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(entry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(simpleFederalBrackets());
        when(stateTaxRuleRepo.findByStateAndYear("VA", 2025)).thenReturn(Optional.of(rule));
        when(stateBracketRepo.findByStateYearAndStatus("VA", 2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateVA, FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.05"))
        ));

        TaxComputationResult result = service.computeTax(profileId);

        assertEquals(1, result.states().size());
        assertEquals("VA", result.states().get(0).stateCode());
        assertTrue(result.states().get(0).belowThreshold());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.states().get(0).stateTaxBeforeCredits()));
    }

    @Test
    void testComputeTaxNullFilingThresholdAppliesTaxForOneDayWorked() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, 2025, FilingStatus.SINGLE);
        WorkDayEntry entry = new WorkDayEntry(profile, stateVA,
                LocalDate.of(2025, 6, 1), LocalDate.of(2025, 6, 1),
                new BigDecimal("10000"), WorkType.ONSITE);

        StateTaxRule rule = new StateTaxRule(stateVA, 2025, BracketType.MARGINAL, BigDecimal.ZERO);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(entry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(simpleFederalBrackets());
        when(stateTaxRuleRepo.findByStateAndYear("VA", 2025)).thenReturn(Optional.of(rule));
        when(stateBracketRepo.findByStateYearAndStatus("VA", 2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateVA, FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.05"))
        ));
        when(deductionRepo.findByStateYearAndStatus("VA", 2025, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());

        TaxComputationResult result = service.computeTax(profileId);

        assertEquals(1, result.states().size());
        assertFalse(result.states().get(0).belowThreshold());
        assertTrue(result.states().get(0).stateTaxBeforeCredits().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    void testComputeMarginalTaxCorrectly() {
        List<StateTaxBracket> brackets = List.of(
                new StateTaxBracket(stateVA, FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("10000"), new BigDecimal("0.10")),
                new StateTaxBracket(stateVA, FilingStatus.SINGLE, 2025,
                        new BigDecimal("10000"), new BigDecimal("40000"), new BigDecimal("0.20")),
                new StateTaxBracket(stateVA, FilingStatus.SINGLE, 2025,
                        new BigDecimal("40000"), new BigDecimal("100000"), new BigDecimal("0.30"))
        );

        var details = service.computeMarginalTaxWithDetails(new BigDecimal("50000"), brackets);
        BigDecimal totalTax = details.stream()
                .map(FederalTaxDetail.BracketDetail::taxForBracket)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertEquals(0, new BigDecimal("10000.00").compareTo(totalTax));
        assertEquals(3, details.size());
    }

    @Test
    void testBuildFederalDetailReturnsZeroWhenBracketsEmpty() {
        FederalTaxDetail result = service.buildFederalDetail(new BigDecimal("50000"), Collections.emptyList());

        assertEquals(0, BigDecimal.ZERO.compareTo(result.totalFederalTax()));
        assertEquals(0, new BigDecimal("50000").compareTo(result.grossIncome()));
    }

    @Test
    void testComputeFlatTaxCorrectly() {
        BigDecimal result = service.computeFlatTax(new BigDecimal("100000"), new BigDecimal("0.05"));

        assertEquals(0, new BigDecimal("5000.00").compareTo(result));
    }

    @Test
    void testComputeDaysWorked() {
        WorkDayEntry entry1 = new WorkDayEntry(null, stateVA,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 10),
                BigDecimal.ZERO, WorkType.ONSITE);
        WorkDayEntry entry2 = new WorkDayEntry(null, stateVA,
                LocalDate.of(2025, 2, 1), LocalDate.of(2025, 2, 5),
                BigDecimal.ZERO, WorkType.REMOTE);

        long days = service.computeDaysWorked(List.of(entry1, entry2));

        assertEquals(15, days);
    }

    @Test
    void testAggregateIncome() {
        WorkDayEntry entry1 = new WorkDayEntry(null, stateVA,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30),
                new BigDecimal("60000"), WorkType.ONSITE);
        WorkDayEntry entry2 = new WorkDayEntry(null, stateMD,
                LocalDate.of(2025, 7, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("40000"), WorkType.REMOTE);

        BigDecimal total = service.aggregateIncome(List.of(entry1, entry2));

        assertEquals(0, new BigDecimal("100000").compareTo(total));
    }

    @Test
    void testNegativeTaxableIncomeFlooredToZero() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, 2025, FilingStatus.SINGLE);
        profile.setDependentCount(0);
        WorkDayEntry entry = new WorkDayEntry(profile, stateVA,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("10000"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(entry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(simpleFederalBrackets());
        when(stateTaxRuleRepo.findByStateAndYear("VA", 2025))
                .thenReturn(Optional.of(new StateTaxRule(stateVA, 2025, BracketType.MARGINAL, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("VA", 2025, FilingStatus.SINGLE))
                .thenReturn(Optional.of(new StateStandardDeduction(stateVA, FilingStatus.SINGLE, 2025, new BigDecimal("50000"))));
        when(stateBracketRepo.findByStateYearAndStatus("VA", 2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateVA, FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.05"))
        ));

        TaxComputationResult result = service.computeTax(profileId);

        assertEquals(0, BigDecimal.ZERO.compareTo(result.states().get(0).taxableIncome()));
        assertEquals(0, BigDecimal.ZERO.compareTo(result.states().get(0).stateTaxBeforeCredits()));
    }

    @Test
    void testResidentStateTaxedOnAllIncomeWithFullReciprocity() {
        // Scenario from the bug report:
        // NJ resident, single, earns $100k total — $60k in NJ, $40k in NY
        // NJ flat 5%, NY flat 6%, NJ-NY reciprocity FULL
        //
        // Correct:
        //   NY tax = $40k * 6% = $2,400 (taxed on local income)
        //   NJ tax on $60k * 5% = $3,000 (taxed on local income)
        //   NJ reciprocity credit = $2,400 (credit for tax paid to NY)
        //   NJ net = $3,000 - $2,400 = $600
        //   Total state tax = $2,400 + $600 = $3,000

        TaxProfile profile = new TaxProfile(testUser, stateNJ, 2025, FilingStatus.SINGLE);
        profile.setDependentCount(0);

        WorkDayEntry njEntry = new WorkDayEntry(profile, stateNJ,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 7, 31),
                new BigDecimal("60000.00"), WorkType.ONSITE);
        WorkDayEntry nyEntry = new WorkDayEntry(profile, stateNY,
                LocalDate.of(2025, 8, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("40000.00"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(njEntry, nyEntry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(simpleFederalBrackets());

        // NY: work state, flat 6%, no deduction
        when(stateTaxRuleRepo.findByStateAndYear("NY", 2025))
                .thenReturn(Optional.of(new StateTaxRule(stateNY, 2025, BracketType.FLAT, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("NY", 2025, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());
        when(stateBracketRepo.findByStateYearAndStatus("NY", 2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateNY, FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.06"))
        ));

        // NJ: home state, flat 5%, no deduction
        when(stateTaxRuleRepo.findByStateAndYear("NJ", 2025))
                .thenReturn(Optional.of(new StateTaxRule(stateNJ, 2025, BracketType.FLAT, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("NJ", 2025, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());
        when(stateBracketRepo.findByStateYearAndStatus("NJ", 2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateNJ, FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.05"))
        ));

        // FULL reciprocity between NJ and NY
        when(reciprocityRepo.findByStatePair("NJ", "NY"))
                .thenReturn(Optional.of(new ReciprocityAgreement(stateNJ, stateNY, CreditType.FULL)));

        TaxComputationResult result = service.computeTax(profileId);

        // NY work state: taxed on $40k * 6% = $2,400
        var nyDetail = result.states().stream()
                .filter(s -> s.stateCode().equals("NY")).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("40000.00").compareTo(nyDetail.stateIncome()));
        assertEquals(0, new BigDecimal("2400.00").compareTo(nyDetail.stateTaxBeforeCredits()));
        assertEquals(0, BigDecimal.ZERO.compareTo(nyDetail.reciprocityCredit()));
        assertEquals(0, new BigDecimal("2400.00").compareTo(nyDetail.stateTaxAfterCredits()));

        // NJ home state: taxed on $60k * 5% = $3,000, credit $2,400, net $600
        var njDetail = result.states().stream()
                .filter(s -> s.stateCode().equals("NJ")).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("60000.00").compareTo(njDetail.stateIncome()));
        assertEquals(0, new BigDecimal("3000.00").compareTo(njDetail.stateTaxBeforeCredits()));
        assertEquals(0, new BigDecimal("2400.00").compareTo(njDetail.reciprocityCredit()));
        assertEquals(0, new BigDecimal("600.00").compareTo(njDetail.stateTaxAfterCredits()));

        // Reciprocity credit detail
        assertEquals(1, result.reciprocityCredits().size());
        assertEquals("NJ", result.reciprocityCredits().get(0).homeStateCode());
        assertEquals("NY", result.reciprocityCredits().get(0).workStateCode());
        assertEquals(0, new BigDecimal("2400.00").compareTo(result.reciprocityCredits().get(0).creditAmount()));

        // Total state tax = $2,400 (NY) + $600 (NJ net) = $3,000
        assertEquals(0, new BigDecimal("3000.00").compareTo(result.totalStateTaxAfterCredits()));
    }

    @Test
    void testResidentStateTaxedOnAllIncomeWithPartialReciprocity() {
        // NJ resident, $60k NJ + $40k NY, NJ flat 5%, NY flat 6%, PARTIAL reciprocity (50%)
        //
        // NY tax = $40k * 6% = $2,400
        // NJ tax on $60k * 5% = $3,000
        // NJ credit = $2,400 * 50% = $1,200
        // NJ net = $3,000 - $1,200 = $1,800
        // Total = $2,400 + $1,800 = $4,200

        TaxProfile profile = new TaxProfile(testUser, stateNJ, 2025, FilingStatus.SINGLE);
        profile.setDependentCount(0);

        WorkDayEntry njEntry = new WorkDayEntry(profile, stateNJ,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 7, 31),
                new BigDecimal("60000.00"), WorkType.ONSITE);
        WorkDayEntry nyEntry = new WorkDayEntry(profile, stateNY,
                LocalDate.of(2025, 8, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("40000.00"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(njEntry, nyEntry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(simpleFederalBrackets());

        when(stateTaxRuleRepo.findByStateAndYear("NY", 2025))
                .thenReturn(Optional.of(new StateTaxRule(stateNY, 2025, BracketType.FLAT, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("NY", 2025, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());
        when(stateBracketRepo.findByStateYearAndStatus("NY", 2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateNY, FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.06"))
        ));

        when(stateTaxRuleRepo.findByStateAndYear("NJ", 2025))
                .thenReturn(Optional.of(new StateTaxRule(stateNJ, 2025, BracketType.FLAT, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("NJ", 2025, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());
        when(stateBracketRepo.findByStateYearAndStatus("NJ", 2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateNJ, FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.05"))
        ));

        // PARTIAL reciprocity
        when(reciprocityRepo.findByStatePair("NJ", "NY"))
                .thenReturn(Optional.of(new ReciprocityAgreement(stateNJ, stateNY, CreditType.PARTIAL)));

        TaxComputationResult result = service.computeTax(profileId);

        var njDetail = result.states().stream()
                .filter(s -> s.stateCode().equals("NJ")).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("3000.00").compareTo(njDetail.stateTaxBeforeCredits()));
        assertEquals(0, new BigDecimal("1200.00").compareTo(njDetail.reciprocityCredit()));
        assertEquals(0, new BigDecimal("1800.00").compareTo(njDetail.stateTaxAfterCredits()));

        // Total = $2,400 + $1,800 = $4,200
        assertEquals(0, new BigDecimal("4200.00").compareTo(result.totalStateTaxAfterCredits()));
    }

    @Test
    void testResidentStateCreditCappedAtHomeStateTax() {
        // Edge case: work-state tax exceeds home-state tax
        // NJ resident, $60k NJ + $40k NY, NJ flat 2%, NY flat 10%
        // NY tax = $40k * 10% = $4,000
        // NJ tax on $60k * 2% = $1,200
        // NJ credit = min($4,000, $1,200) = $1,200 (capped — can't get negative home tax)
        // NJ net = $1,200 - $1,200 = $0
        // Total = $4,000 + $0 = $4,000

        TaxProfile profile = new TaxProfile(testUser, stateNJ, 2025, FilingStatus.SINGLE);
        profile.setDependentCount(0);

        WorkDayEntry njEntry = new WorkDayEntry(profile, stateNJ,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 7, 31),
                new BigDecimal("60000.00"), WorkType.ONSITE);
        WorkDayEntry nyEntry = new WorkDayEntry(profile, stateNY,
                LocalDate.of(2025, 8, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("40000.00"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(njEntry, nyEntry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(simpleFederalBrackets());

        when(stateTaxRuleRepo.findByStateAndYear("NY", 2025))
                .thenReturn(Optional.of(new StateTaxRule(stateNY, 2025, BracketType.FLAT, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("NY", 2025, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());
        when(stateBracketRepo.findByStateYearAndStatus("NY", 2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateNY, FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.10"))
        ));

        // NJ flat 2%
        when(stateTaxRuleRepo.findByStateAndYear("NJ", 2025))
                .thenReturn(Optional.of(new StateTaxRule(stateNJ, 2025, BracketType.FLAT, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("NJ", 2025, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());
        when(stateBracketRepo.findByStateYearAndStatus("NJ", 2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateNJ, FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.02"))
        ));

        when(reciprocityRepo.findByStatePair("NJ", "NY"))
                .thenReturn(Optional.of(new ReciprocityAgreement(stateNJ, stateNY, CreditType.FULL)));

        TaxComputationResult result = service.computeTax(profileId);

        var njDetail = result.states().stream()
                .filter(s -> s.stateCode().equals("NJ")).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("1200.00").compareTo(njDetail.stateTaxBeforeCredits()));
        // Credit capped at home state tax ($1,200), not full NY tax ($4,000)
        assertEquals(0, new BigDecimal("1200.00").compareTo(njDetail.reciprocityCredit()));
        assertEquals(0, BigDecimal.ZERO.compareTo(njDetail.stateTaxAfterCredits()));

        // Total = $4,000 (NY) + $0 (NJ) = $4,000
        assertEquals(0, new BigDecimal("4000.00").compareTo(result.totalStateTaxAfterCredits()));
    }

    @Test
    void testWorkStateWithNoReciprocity() {
        // NJ resident, $60k NJ + $40k NY, no reciprocity agreement
        // NY tax = $40k * 6% = $2,400
        // NJ tax on $60k * 5% = $3,000, no credit
        // Total = $2,400 + $3,000 = $5,400

        TaxProfile profile = new TaxProfile(testUser, stateNJ, 2025, FilingStatus.SINGLE);
        profile.setDependentCount(0);

        WorkDayEntry njEntry = new WorkDayEntry(profile, stateNJ,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 7, 31),
                new BigDecimal("60000.00"), WorkType.ONSITE);
        WorkDayEntry nyEntry = new WorkDayEntry(profile, stateNY,
                LocalDate.of(2025, 8, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("40000.00"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(njEntry, nyEntry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(simpleFederalBrackets());

        when(stateTaxRuleRepo.findByStateAndYear("NY", 2025))
                .thenReturn(Optional.of(new StateTaxRule(stateNY, 2025, BracketType.FLAT, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("NY", 2025, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());
        when(stateBracketRepo.findByStateYearAndStatus("NY", 2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateNY, FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.06"))
        ));

        when(stateTaxRuleRepo.findByStateAndYear("NJ", 2025))
                .thenReturn(Optional.of(new StateTaxRule(stateNJ, 2025, BracketType.FLAT, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("NJ", 2025, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());
        when(stateBracketRepo.findByStateYearAndStatus("NJ", 2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateNJ, FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.05"))
        ));

        // No reciprocity
        when(reciprocityRepo.findByStatePair("NJ", "NY")).thenReturn(Optional.empty());

        TaxComputationResult result = service.computeTax(profileId);

        var njDetail = result.states().stream()
                .filter(s -> s.stateCode().equals("NJ")).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("3000.00").compareTo(njDetail.stateTaxBeforeCredits()));
        assertEquals(0, BigDecimal.ZERO.compareTo(njDetail.reciprocityCredit()));
        assertEquals(0, new BigDecimal("3000.00").compareTo(njDetail.stateTaxAfterCredits()));

        assertEquals(0, result.reciprocityCredits().size());
        assertEquals(0, new BigDecimal("5400.00").compareTo(result.totalStateTaxAfterCredits()));
    }

    @Test
    void testHomeStateNoneWorkStateHasTax() {
        // TX resident (NONE), works in NY (6% flat)
        // NY tax = $40k * 6% = $2,400
        // TX tax = $0 (NONE)
        // Total = $2,400

        TaxProfile profile = new TaxProfile(testUser, stateTX, 2025, FilingStatus.SINGLE);
        profile.setDependentCount(0);

        WorkDayEntry txEntry = new WorkDayEntry(profile, stateTX,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 7, 31),
                new BigDecimal("60000.00"), WorkType.ONSITE);
        WorkDayEntry nyEntry = new WorkDayEntry(profile, stateNY,
                LocalDate.of(2025, 8, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("40000.00"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(txEntry, nyEntry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(simpleFederalBrackets());

        when(stateTaxRuleRepo.findByStateAndYear("NY", 2025))
                .thenReturn(Optional.of(new StateTaxRule(stateNY, 2025, BracketType.FLAT, BigDecimal.ZERO)));
        when(deductionRepo.findByStateYearAndStatus("NY", 2025, FilingStatus.SINGLE))
                .thenReturn(Optional.empty());
        when(stateBracketRepo.findByStateYearAndStatus("NY", 2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new StateTaxBracket(stateNY, FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.06"))
        ));
        when(stateTaxRuleRepo.findByStateAndYear("TX", 2025))
                .thenReturn(Optional.of(new StateTaxRule(stateTX, 2025, BracketType.NONE, BigDecimal.ZERO)));

        TaxComputationResult result = service.computeTax(profileId);

        assertEquals(2, result.states().size());
        var txDetail = result.states().stream()
                .filter(s -> s.stateCode().equals("TX")).findFirst().orElseThrow();
        assertEquals(0, BigDecimal.ZERO.compareTo(txDetail.stateTaxBeforeCredits()));

        var nyDetail = result.states().stream()
                .filter(s -> s.stateCode().equals("NY")).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("2400.00").compareTo(nyDetail.stateTaxBeforeCredits()));

        assertEquals(0, new BigDecimal("2400.00").compareTo(result.totalStateTaxAfterCredits()));
    }
}
