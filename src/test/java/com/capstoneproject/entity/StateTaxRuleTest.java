package com.capstoneproject.entity;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StateTaxRuleTest extends EntityTestBase {

    private State state;

    @BeforeEach
    void setUpDependencies() {
        state = new State("CA", "California");
        em.persist(state);
        em.flush();
    }

    @Test
    void testPersistAndRetrieveStateTaxRule() {
        StateTaxRule rule = new StateTaxRule(state, 2025, BracketType.MARGINAL, new BigDecimal("1500.00"));
        rule.setFilingThresholdDays(30);
        em.persist(rule);
        em.flush();
        em.clear();

        StateTaxRule found = em.find(StateTaxRule.class, rule.getRuleId());
        assertNotNull(found);
        assertEquals("CA", found.getState().getStateCode());
        assertEquals(2025, found.getTaxYear());
        assertEquals(BracketType.MARGINAL, found.getBracketType());
        assertEquals(30, found.getFilingThresholdDays());
        assertEquals(0, new BigDecimal("1500.00").compareTo(found.getDependentExemption()));
    }

    @Test
    void testReadStateTaxRule() {
        StateTaxRule rule = new StateTaxRule(state, 2025, BracketType.FLAT, new BigDecimal("500.00"));
        em.persist(rule);
        em.flush();
        em.clear();

        StateTaxRule found = em.find(StateTaxRule.class, rule.getRuleId());
        assertNotNull(found);
        assertEquals(BracketType.FLAT, found.getBracketType());
        assertEquals(0, new BigDecimal("500.00").compareTo(found.getDependentExemption()));
    }

    @Test
    void testUpdateDependentExemption() {
        StateTaxRule rule = new StateTaxRule(state, 2025, BracketType.MARGINAL, new BigDecimal("1000.00"));
        em.persist(rule);
        em.flush();

        rule.setDependentExemption(new BigDecimal("2000.00"));
        em.flush();
        em.clear();

        StateTaxRule found = em.find(StateTaxRule.class, rule.getRuleId());
        assertEquals(0, new BigDecimal("2000.00").compareTo(found.getDependentExemption()));
    }

    @Test
    void testDeleteRuleStateStillExists() {
        StateTaxRule rule = new StateTaxRule(state, 2025, BracketType.FLAT, BigDecimal.ZERO);
        em.persist(rule);
        em.flush();

        em.remove(rule);
        em.flush();
        em.clear();

        assertNotNull(em.find(State.class, "CA"));
    }

    @Test
    void testBracketTypeEnumMappingFlat() {
        StateTaxRule rule = new StateTaxRule(state, 2024, BracketType.FLAT, BigDecimal.ZERO);
        em.persist(rule);
        em.flush();
        em.clear();
        assertEquals(BracketType.FLAT, em.find(StateTaxRule.class, rule.getRuleId()).getBracketType());
    }

    @Test
    void testBracketTypeEnumMappingMarginal() {
        StateTaxRule rule = new StateTaxRule(state, 2025, BracketType.MARGINAL, BigDecimal.ZERO);
        em.persist(rule);
        em.flush();
        em.clear();
        assertEquals(BracketType.MARGINAL, em.find(StateTaxRule.class, rule.getRuleId()).getBracketType());
    }

    @Test
    void testBracketTypeEnumMappingNone() {
        State state2 = new State("NV", "Nevada");
        em.persist(state2);
        em.flush();
        StateTaxRule rule = new StateTaxRule(state2, 2025, BracketType.NONE, BigDecimal.ZERO);
        em.persist(rule);
        em.flush();
        em.clear();
        assertEquals(BracketType.NONE, em.find(StateTaxRule.class, rule.getRuleId()).getBracketType());
    }

    @Test
    void testFilingThresholdDaysNullAllowed() {
        StateTaxRule rule = new StateTaxRule(state, 2025, BracketType.FLAT, BigDecimal.ZERO);
        em.persist(rule);
        em.flush();
        em.clear();

        StateTaxRule found = em.find(StateTaxRule.class, rule.getRuleId());
        assertNull(found.getFilingThresholdDays());
    }

    @Test
    void testStateNullThrowsException() {
        StateTaxRule rule = new StateTaxRule(null, 2025, BracketType.MARGINAL, BigDecimal.ZERO);
        assertThrows(PersistenceException.class, () -> {
            em.persist(rule);
            em.flush();
        });
    }

    @Test
    void testBracketTypeNullThrowsException() {
        StateTaxRule rule = new StateTaxRule(state, 2025, null, BigDecimal.ZERO);
        assertThrows(PersistenceException.class, () -> {
            em.persist(rule);
            em.flush();
        });
    }

    @Test
    void testDuplicateStateAndYearThrowsException() {
        StateTaxRule rule1 = new StateTaxRule(state, 2025, BracketType.MARGINAL, BigDecimal.ZERO);
        em.persist(rule1);
        em.flush();

        StateTaxRule rule2 = new StateTaxRule(state, 2025, BracketType.FLAT, new BigDecimal("100.00"));
        assertThrows(PersistenceException.class, () -> {
            em.persist(rule2);
            em.flush();
        });
    }

    @Test
    void testSameStateDifferentYearAllowed() {
        StateTaxRule rule1 = new StateTaxRule(state, 2024, BracketType.MARGINAL, BigDecimal.ZERO);
        StateTaxRule rule2 = new StateTaxRule(state, 2025, BracketType.MARGINAL, BigDecimal.ZERO);
        em.persist(rule1);
        em.persist(rule2);
        em.flush();

        assertNotNull(rule1.getRuleId());
        assertNotNull(rule2.getRuleId());
    }

    @Test
    void testRelationshipToStateCorrect() {
        StateTaxRule rule = new StateTaxRule(state, 2025, BracketType.NONE, BigDecimal.ZERO);
        em.persist(rule);
        em.flush();
        em.clear();

        StateTaxRule found = em.find(StateTaxRule.class, rule.getRuleId());
        assertEquals("California", found.getState().getStateName());
    }
}