package com.capstoneproject.entity;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StateTaxBracketTest extends EntityTestBase {

    private State state;

    @BeforeEach
    void setUpDependencies() {
        state = new State("CA", "California");
        em.persist(state);
        em.flush();
    }

    @Test
    void testPersistAndRetrieveStateTaxBracket() {
        StateTaxBracket bracket = new StateTaxBracket(
                state, FilingStatus.SINGLE, 2025,
                BigDecimal.ZERO, new BigDecimal("10000.00"), new BigDecimal("0.04"));
        em.persist(bracket);
        em.flush();
        em.clear();

        StateTaxBracket found = em.find(StateTaxBracket.class, bracket.getBracketId());
        assertNotNull(found);
        assertEquals("CA", found.getState().getStateCode());
        assertEquals(FilingStatus.SINGLE, found.getFilingStatus());
        assertEquals(2025, found.getTaxYear());
        assertEquals(0, BigDecimal.ZERO.compareTo(found.getIncomeMin()));
        assertEquals(0, new BigDecimal("10000.00").compareTo(found.getIncomeMax()));
        assertEquals(0, new BigDecimal("0.04").compareTo(found.getRate()));
    }

    @Test
    void testReadStateTaxBracket() {
        StateTaxBracket bracket = new StateTaxBracket(
                state, FilingStatus.MFJ, 2025,
                new BigDecimal("10000.00"), new BigDecimal("50000.00"), new BigDecimal("0.06"));
        em.persist(bracket);
        em.flush();
        em.clear();

        StateTaxBracket found = em.find(StateTaxBracket.class, bracket.getBracketId());
        assertNotNull(found);
        assertEquals(FilingStatus.MFJ, found.getFilingStatus());
        assertEquals(0, new BigDecimal("0.06").compareTo(found.getRate()));
    }

    @Test
    void testUpdateRate() {
        StateTaxBracket bracket = new StateTaxBracket(
                state, FilingStatus.SINGLE, 2025,
                BigDecimal.ZERO, new BigDecimal("10000.00"), new BigDecimal("0.04"));
        em.persist(bracket);
        em.flush();

        bracket.setRate(new BigDecimal("0.05"));
        em.flush();
        em.clear();

        StateTaxBracket found = em.find(StateTaxBracket.class, bracket.getBracketId());
        assertEquals(0, new BigDecimal("0.05").compareTo(found.getRate()));
    }

    @Test
    void testDeleteBracketStateStillExists() {
        StateTaxBracket bracket = new StateTaxBracket(
                state, FilingStatus.SINGLE, 2025,
                BigDecimal.ZERO, new BigDecimal("10000.00"), new BigDecimal("0.04"));
        em.persist(bracket);
        em.flush();

        em.remove(bracket);
        em.flush();
        em.clear();

        assertNotNull(em.find(State.class, "CA"));
    }

    @Test
    void testFilingStatusEnumMapping() {
        for (FilingStatus status : FilingStatus.values()) {
            StateTaxBracket bracket = new StateTaxBracket(
                    state, status, 2025,
                    BigDecimal.ZERO, new BigDecimal("10000.00"), new BigDecimal("0.04"));
            em.persist(bracket);
        }
        em.flush();
        em.clear();
    }

    @Test
    void testStateNullThrowsException() {
        StateTaxBracket bracket = new StateTaxBracket(
                null, FilingStatus.SINGLE, 2025,
                BigDecimal.ZERO, new BigDecimal("10000.00"), new BigDecimal("0.04"));
        assertThrows(PersistenceException.class, () -> {
            em.persist(bracket);
            em.flush();
        });
    }

    @Test
    void testFilingStatusNullThrowsException() {
        StateTaxBracket bracket = new StateTaxBracket(
                state, null, 2025,
                BigDecimal.ZERO, new BigDecimal("10000.00"), new BigDecimal("0.04"));
        assertThrows(PersistenceException.class, () -> {
            em.persist(bracket);
            em.flush();
        });
    }

    @Test
    void testIncomeMinNullThrowsException() {
        StateTaxBracket bracket = new StateTaxBracket(
                state, FilingStatus.SINGLE, 2025,
                null, new BigDecimal("10000.00"), new BigDecimal("0.04"));
        assertThrows(PersistenceException.class, () -> {
            em.persist(bracket);
            em.flush();
        });
    }

    @Test
    void testIncomeMaxNullThrowsException() {
        StateTaxBracket bracket = new StateTaxBracket(
                state, FilingStatus.SINGLE, 2025,
                BigDecimal.ZERO, null, new BigDecimal("0.04"));
        assertThrows(PersistenceException.class, () -> {
            em.persist(bracket);
            em.flush();
        });
    }

    @Test
    void testRateNullThrowsException() {
        StateTaxBracket bracket = new StateTaxBracket(
                state, FilingStatus.SINGLE, 2025,
                BigDecimal.ZERO, new BigDecimal("10000.00"), null);
        assertThrows(PersistenceException.class, () -> {
            em.persist(bracket);
            em.flush();
        });
    }

    @Test
    void testRelationshipToStateCorrect() {
        StateTaxBracket bracket = new StateTaxBracket(
                state, FilingStatus.MFJ, 2025,
                BigDecimal.ZERO, new BigDecimal("20000.00"), new BigDecimal("0.06"));
        em.persist(bracket);
        em.flush();
        em.clear();

        StateTaxBracket found = em.find(StateTaxBracket.class, bracket.getBracketId());
        assertEquals("California", found.getState().getStateName());
    }
}