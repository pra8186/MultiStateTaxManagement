package com.capstoneproject.service;

import com.capstoneproject.dto.FederalTaxDetail;
import com.capstoneproject.dto.TaxComputationResult;
import com.capstoneproject.entity.BracketType;
import com.capstoneproject.entity.FederalTaxBracket;
import com.capstoneproject.entity.FilingStatus;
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
import com.capstoneproject.repository.WorkDayEntryRepository;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

    private TaxComputationService service;

    private State stateVA;
    private State stateMD;
    private User testUser;
    private UUID profileId;

    @BeforeEach
    void setUp() {
        service = new TaxComputationService(
                taxProfileRepo, workDayEntryRepo, federalBracketRepo,
                stateBracketRepo, stateTaxRuleRepo, deductionRepo, reciprocityRepo);

        stateVA = new State("VA", "Virginia");
        stateMD = new State("MD", "Maryland");
        testUser = new User("test@example.com", "hash", "John", "Doe", "ssn");
        profileId = UUID.randomUUID();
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
        assertTrue(result.totalTax().compareTo(BigDecimal.ZERO) > 0);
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

        assertThrows(TaxComputationException.class, () -> service.computeTax(profileId));
    }

    @Test
    void testComputeTaxThrowsForMissingFederalBrackets() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, 2025, FilingStatus.SINGLE);
        WorkDayEntry entry = new WorkDayEntry(profile, stateVA,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30),
                new BigDecimal("50000"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(entry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(Collections.emptyList());

        assertThrows(DataNotFoundException.class, () -> service.computeTax(profileId));
    }

    @Test
    void testComputeTaxNoneBracketTypeReturnsZeroStateTax() {
        State tx = new State("TX", "Texas");
        TaxProfile profile = new TaxProfile(testUser, tx, 2025, FilingStatus.SINGLE);
        WorkDayEntry entry = new WorkDayEntry(profile, tx,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("80000"), WorkType.ONSITE);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(entry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new FederalTaxBracket(FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.10"))
        ));
        when(stateTaxRuleRepo.findByStateAndYear("TX", 2025))
                .thenReturn(Optional.of(new StateTaxRule(tx, 2025, BracketType.NONE, BigDecimal.ZERO)));

        TaxComputationResult result = service.computeTax(profileId);

        assertEquals(1, result.states().size());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.states().get(0).stateTaxBeforeCredits()));
    }

    @Test
    void testComputeTaxBelowThresholdDaysReturnsZeroStateTax() {
        TaxProfile profile = new TaxProfile(testUser, stateVA, 2025, FilingStatus.SINGLE);
        WorkDayEntry entry = new WorkDayEntry(profile, stateVA,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 10),
                new BigDecimal("5000"), WorkType.ONSITE);

        StateTaxRule rule = new StateTaxRule(stateVA, 2025, BracketType.MARGINAL, BigDecimal.ZERO);
        rule.setFilingThresholdDays(30);

        when(taxProfileRepo.findByProfileId(profileId)).thenReturn(Optional.of(profile));
        when(workDayEntryRepo.findByTaxProfileId(profileId)).thenReturn(List.of(entry));
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new FederalTaxBracket(FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.10"))
        ));
        when(stateTaxRuleRepo.findByStateAndYear("VA", 2025)).thenReturn(Optional.of(rule));

        TaxComputationResult result = service.computeTax(profileId);

        assertTrue(result.states().get(0).belowThreshold());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.states().get(0).stateTaxAfterCredits()));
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
        when(federalBracketRepo.findByYearAndStatus(2025, FilingStatus.SINGLE)).thenReturn(List.of(
                new FederalTaxBracket(FilingStatus.SINGLE, 2025,
                        new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.10"))
        ));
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
}
