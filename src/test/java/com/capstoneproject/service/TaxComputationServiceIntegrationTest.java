package com.capstoneproject.service;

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
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TaxComputationServiceIntegrationTest {

    @Autowired
    private TaxComputationService service;

    @Autowired
    private EntityManager em;

    private TaxProfile testProfile;

    @BeforeEach
    void setUp() {
        // States
        State va = new State("VA", "Virginia");
        State md = new State("MD", "Maryland");
        em.persist(va);
        em.persist(md);

        // User
        User user = new User("taxpayer@example.com", "hash", "Jane", "Smith", "enc-ssn-100");
        em.persist(user);

        // Tax Profile
        testProfile = new TaxProfile(user, va, 2025, FilingStatus.SINGLE);
        testProfile.setDependentCount(1);
        em.persist(testProfile);

        // Work Day Entries: VA and MD
        em.persist(new WorkDayEntry(testProfile, va,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 8, 31),
                new BigDecimal("80000.00"), WorkType.ONSITE));
        em.persist(new WorkDayEntry(testProfile, md,
                LocalDate.of(2025, 9, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("40000.00"), WorkType.REMOTE));

        // Federal brackets (SINGLE, 2025)
        em.persist(new FederalTaxBracket(FilingStatus.SINGLE, 2025,
                new BigDecimal("0"), new BigDecimal("11600"), new BigDecimal("0.10")));
        em.persist(new FederalTaxBracket(FilingStatus.SINGLE, 2025,
                new BigDecimal("11600"), new BigDecimal("47150"), new BigDecimal("0.12")));
        em.persist(new FederalTaxBracket(FilingStatus.SINGLE, 2025,
                new BigDecimal("47150"), new BigDecimal("100525"), new BigDecimal("0.22")));
        em.persist(new FederalTaxBracket(FilingStatus.SINGLE, 2025,
                new BigDecimal("100525"), new BigDecimal("191950"), new BigDecimal("0.24")));

        // VA state tax rule (MARGINAL, $930 dependent exemption)
        em.persist(new StateTaxRule(va, 2025, BracketType.MARGINAL, new BigDecimal("930.00")));

        // VA state brackets
        em.persist(new StateTaxBracket(va, FilingStatus.SINGLE, 2025,
                new BigDecimal("0"), new BigDecimal("3000"), new BigDecimal("0.02")));
        em.persist(new StateTaxBracket(va, FilingStatus.SINGLE, 2025,
                new BigDecimal("3000"), new BigDecimal("5000"), new BigDecimal("0.03")));
        em.persist(new StateTaxBracket(va, FilingStatus.SINGLE, 2025,
                new BigDecimal("5000"), new BigDecimal("17000"), new BigDecimal("0.05")));
        em.persist(new StateTaxBracket(va, FilingStatus.SINGLE, 2025,
                new BigDecimal("17000"), new BigDecimal("999999999"), new BigDecimal("0.0575")));

        // VA standard deduction
        em.persist(new StateStandardDeduction(va, FilingStatus.SINGLE, 2025, new BigDecimal("8000.00")));

        // MD state tax rule (MARGINAL, $3200 dependent exemption)
        em.persist(new StateTaxRule(md, 2025, BracketType.MARGINAL, new BigDecimal("3200.00")));

        // MD state brackets
        em.persist(new StateTaxBracket(md, FilingStatus.SINGLE, 2025,
                new BigDecimal("0"), new BigDecimal("1000"), new BigDecimal("0.02")));
        em.persist(new StateTaxBracket(md, FilingStatus.SINGLE, 2025,
                new BigDecimal("1000"), new BigDecimal("2000"), new BigDecimal("0.03")));
        em.persist(new StateTaxBracket(md, FilingStatus.SINGLE, 2025,
                new BigDecimal("2000"), new BigDecimal("3000"), new BigDecimal("0.04")));
        em.persist(new StateTaxBracket(md, FilingStatus.SINGLE, 2025,
                new BigDecimal("3000"), new BigDecimal("100000"), new BigDecimal("0.0475")));
        em.persist(new StateTaxBracket(md, FilingStatus.SINGLE, 2025,
                new BigDecimal("100000"), new BigDecimal("999999999"), new BigDecimal("0.0525")));

        // MD standard deduction
        em.persist(new StateStandardDeduction(md, FilingStatus.SINGLE, 2025, new BigDecimal("2400.00")));

        // Reciprocity: VA-MD FULL credit
        em.persist(new ReciprocityAgreement(va, md, CreditType.FULL));

        em.flush();
        em.clear();
    }

    @Test
    void testFullComputationReturnsResult() {
        TaxComputationResult result = service.computeTax(testProfile.getProfileId());

        assertNotNull(result);
        assertEquals(testProfile.getProfileId(), result.profileId());
        assertEquals(2025, result.taxYear());
        assertEquals("SINGLE", result.filingStatus());
        assertEquals("VA", result.homeStateCode());
        assertEquals(1, result.dependentCount());
    }

    @Test
    void testTotalGrossIncomeIsCorrect() {
        TaxComputationResult result = service.computeTax(testProfile.getProfileId());

        assertEquals(0, new BigDecimal("120000.00").compareTo(result.totalGrossIncome()));
    }

    @Test
    void testFederalTaxIsPositive() {
        TaxComputationResult result = service.computeTax(testProfile.getProfileId());

        assertTrue(result.federal().totalFederalTax().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(result.federal().brackets().size() >= 3);
    }

    @Test
    void testFederalMarginalBracketsAreCorrect() {
        TaxComputationResult result = service.computeTax(testProfile.getProfileId());

        BigDecimal expectedFederalTax = new BigDecimal("21842.50");
        assertEquals(0, expectedFederalTax.compareTo(result.federal().totalFederalTax()));
    }

    @Test
    void testTwoStatesReturned() {
        TaxComputationResult result = service.computeTax(testProfile.getProfileId());

        assertEquals(2, result.states().size());
    }

//    @Test
//    void testVAStateTaxComputation() {
//        TaxComputationResult result = service.computeTax(testProfile.getProfileId());
//
//        var vaDetail = result.states().stream()
//                .filter(s -> "VA".equals(s.stateCode()))
//                .findFirst()
//                .orElseThrow();
//
//        assertEquals(0, new BigDecimal("80000.00").compareTo(vaDetail.stateIncome()));
//        assertEquals(0, new BigDecimal("71070.00").compareTo(vaDetail.taxableIncome()));
//        assertTrue(vaDetail.stateTaxBeforeCredits().compareTo(BigDecimal.ZERO) > 0);
//        assertEquals(0, BigDecimal.ZERO.compareTo(vaDetail.reciprocityCredit()));
//    }

//    @Test
//    void testMDReciprocityFullCredit() {
//        TaxComputationResult result = service.computeTax(testProfile.getProfileId());
//
//        var mdDetail = result.states().stream()
//                .filter(s -> "MD".equals(s.stateCode()))
//                .findFirst()
//                .orElseThrow();
//
//        assertEquals(0, new BigDecimal("40000.00").compareTo(mdDetail.stateIncome()));
//        assertEquals(0, mdDetail.stateTaxBeforeCredits().compareTo(mdDetail.reciprocityCredit()));
//        assertEquals(0, BigDecimal.ZERO.compareTo(mdDetail.stateTaxAfterCredits()));
//    }

    @Test
    void testReciprocityCreditDetailPresent() {
        TaxComputationResult result = service.computeTax(testProfile.getProfileId());

        assertEquals(1, result.reciprocityCredits().size());
        assertEquals("VA", result.reciprocityCredits().get(0).homeStateCode());
        assertEquals("MD", result.reciprocityCredits().get(0).workStateCode());
        assertEquals("FULL", result.reciprocityCredits().get(0).creditType());
    }

    @Test
    void testTotalTaxIsConsistent() {
        TaxComputationResult result = service.computeTax(testProfile.getProfileId());

        BigDecimal expectedTotal = result.federal().totalFederalTax()
                .add(result.totalStateTaxAfterCredits());
        assertEquals(0, expectedTotal.compareTo(result.totalTax()));
    }

    @Test
    void testEffectiveRateIsReasonable() {
        TaxComputationResult result = service.computeTax(testProfile.getProfileId());

        assertTrue(result.overallEffectiveRate().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(result.overallEffectiveRate().compareTo(new BigDecimal("0.50")) < 0);
    }
}
