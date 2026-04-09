package com.capstoneproject.entity;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
        StateTaxRule rule = new StateTaxRule(state, 2025, BracketType.MARGINAL, 1500.0f);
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
        assertEquals(1500.0f, found.getDependentExemption(), 0.01f);
    }

    @Test
    void testFilingThresholdDaysNullAllowed() {
        StateTaxRule rule = new StateTaxRule(state, 2025, BracketType.FLAT, 0f);
        em.persist(rule);
        em.flush();
        em.clear();

        StateTaxRule found = em.find(StateTaxRule.class, rule.getRuleId());
        assertNull(found.getFilingThresholdDays());
    }

    @Test
    void testStateNullThrowsException() {
        StateTaxRule rule = new StateTaxRule(null, 2025, BracketType.MARGINAL, 0f);
        assertThrows(PersistenceException.class, () -> {
            em.persist(rule);
            em.flush();
        });
    }

    @Test
    void testBracketTypeNullThrowsException() {
        StateTaxRule rule = new StateTaxRule(state, 2025, null, 0f);
        assertThrows(PersistenceException.class, () -> {
            em.persist(rule);
            em.flush();
        });
    }

    @Test
    void testDuplicateStateAndYearThrowsException() {
        StateTaxRule rule1 = new StateTaxRule(state, 2025, BracketType.MARGINAL, 0f);
        em.persist(rule1);
        em.flush();

        StateTaxRule rule2 = new StateTaxRule(state, 2025, BracketType.FLAT, 100f);
        assertThrows(PersistenceException.class, () -> {
            em.persist(rule2);
            em.flush();
        });
    }

    @Test
    void testSameStateDifferentYearAllowed() {
        StateTaxRule rule1 = new StateTaxRule(state, 2024, BracketType.MARGINAL, 0f);
        StateTaxRule rule2 = new StateTaxRule(state, 2025, BracketType.MARGINAL, 0f);
        em.persist(rule1);
        em.persist(rule2);
        em.flush();

        assertNotNull(rule1.getRuleId());
        assertNotNull(rule2.getRuleId());
    }

    @Test
    void testRelationshipToStateCorrect() {
        StateTaxRule rule = new StateTaxRule(state, 2025, BracketType.NONE, 0f);
        em.persist(rule);
        em.flush();
        em.clear();

        StateTaxRule found = em.find(StateTaxRule.class, rule.getRuleId());
        assertEquals("California", found.getState().getStateName());
    }
}