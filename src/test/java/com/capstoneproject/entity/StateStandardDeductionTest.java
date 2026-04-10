package com.capstoneproject.entity;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StateStandardDeductionTest extends EntityTestBase {

    private State state;

    @BeforeEach
    void setUpDependencies() {
        state = new State("CA", "California");
        em.persist(state);
        em.flush();
    }

    @Test
    void testPersistAndRetrieveStateStandardDeduction() {
        StateStandardDeduction deduction = new StateStandardDeduction(
                state, FilingStatus.SINGLE, 2025, new BigDecimal("5202.00"));
        em.persist(deduction);
        em.flush();
        em.clear();

        StateStandardDeduction found = em.find(StateStandardDeduction.class, deduction.getDeductionId());
        assertNotNull(found);
        assertEquals("CA", found.getState().getStateCode());
        assertEquals(FilingStatus.SINGLE, found.getFilingStatus());
        assertEquals(2025, found.getTaxYear());
        assertEquals(0, new BigDecimal("5202.00").compareTo(found.getAmount()));
    }

    @Test
    void testReadStateStandardDeduction() {
        StateStandardDeduction deduction = new StateStandardDeduction(
                state, FilingStatus.MFJ, 2025, new BigDecimal("10404.00"));
        em.persist(deduction);
        em.flush();
        em.clear();

        StateStandardDeduction found = em.find(StateStandardDeduction.class, deduction.getDeductionId());
        assertNotNull(found);
        assertEquals(FilingStatus.MFJ, found.getFilingStatus());
        assertEquals(0, new BigDecimal("10404.00").compareTo(found.getAmount()));
    }

    @Test
    void testUpdateAmount() {
        StateStandardDeduction deduction = new StateStandardDeduction(
                state, FilingStatus.SINGLE, 2025, new BigDecimal("5202.00"));
        em.persist(deduction);
        em.flush();

        deduction.setAmount(new BigDecimal("5500.00"));
        em.flush();
        em.clear();

        StateStandardDeduction found = em.find(StateStandardDeduction.class, deduction.getDeductionId());
        assertEquals(0, new BigDecimal("5500.00").compareTo(found.getAmount()));
    }

    @Test
    void testDeleteDeductionStateStillExists() {
        StateStandardDeduction deduction = new StateStandardDeduction(
                state, FilingStatus.SINGLE, 2025, new BigDecimal("5202.00"));
        em.persist(deduction);
        em.flush();

        em.remove(deduction);
        em.flush();
        em.clear();

        assertNotNull(em.find(State.class, "CA"));
    }

    @Test
    void testStateNullThrowsException() {
        StateStandardDeduction deduction = new StateStandardDeduction(
                null, FilingStatus.SINGLE, 2025, new BigDecimal("5202.00"));
        assertThrows(PersistenceException.class, () -> {
            em.persist(deduction);
            em.flush();
        });
    }

    @Test
    void testFilingStatusNullThrowsException() {
        StateStandardDeduction deduction = new StateStandardDeduction(
                state, null, 2025, new BigDecimal("5202.00"));
        assertThrows(PersistenceException.class, () -> {
            em.persist(deduction);
            em.flush();
        });
    }

    @Test
    void testAmountNullThrowsException() {
        StateStandardDeduction deduction = new StateStandardDeduction(
                state, FilingStatus.SINGLE, 2025, null);
        assertThrows(PersistenceException.class, () -> {
            em.persist(deduction);
            em.flush();
        });
    }

    @Test
    void testDuplicateStateYearStatusThrowsException() {
        StateStandardDeduction ded1 = new StateStandardDeduction(
                state, FilingStatus.SINGLE, 2025, new BigDecimal("5202.00"));
        em.persist(ded1);
        em.flush();

        StateStandardDeduction ded2 = new StateStandardDeduction(
                state, FilingStatus.SINGLE, 2025, new BigDecimal("6000.00"));
        assertThrows(PersistenceException.class, () -> {
            em.persist(ded2);
            em.flush();
        });
    }

    @Test
    void testSameStateYearDifferentStatusAllowed() {
        StateStandardDeduction ded1 = new StateStandardDeduction(
                state, FilingStatus.SINGLE, 2025, new BigDecimal("5202.00"));
        StateStandardDeduction ded2 = new StateStandardDeduction(
                state, FilingStatus.MFJ, 2025, new BigDecimal("10404.00"));
        em.persist(ded1);
        em.persist(ded2);
        em.flush();

        assertNotNull(ded1.getDeductionId());
        assertNotNull(ded2.getDeductionId());
    }

    @Test
    void testRelationshipToStateCorrect() {
        StateStandardDeduction deduction = new StateStandardDeduction(
                state, FilingStatus.HOH, 2025, new BigDecimal("7500.00"));
        em.persist(deduction);
        em.flush();
        em.clear();

        StateStandardDeduction found = em.find(StateStandardDeduction.class, deduction.getDeductionId());
        assertEquals("California", found.getState().getStateName());
    }
}