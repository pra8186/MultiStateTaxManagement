package com.capstoneproject.entity;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FederalTaxBracketTest extends EntityTestBase {

    @Test
    void testPersistAndRetrieveFederalTaxBracket() {
        FederalTaxBracket bracket = new FederalTaxBracket(
                FilingStatus.SINGLE, 2025,
                BigDecimal.ZERO, new BigDecimal("11000.00"), new BigDecimal("0.10"));
        em.persist(bracket);
        em.flush();
        em.clear();

        FederalTaxBracket found = em.find(FederalTaxBracket.class, bracket.getBracketId());
        assertNotNull(found);
        assertEquals(FilingStatus.SINGLE, found.getFilingStatus());
        assertEquals(2025, found.getTaxYear());
        assertEquals(0, BigDecimal.ZERO.compareTo(found.getIncomeMin()));
        assertEquals(0, new BigDecimal("11000.00").compareTo(found.getIncomeMax()));
        assertEquals(0, new BigDecimal("0.10").compareTo(found.getRate()));
    }

    @Test
    void testFilingStatusNullThrowsException() {
        FederalTaxBracket bracket = new FederalTaxBracket(
                null, 2025,
                BigDecimal.ZERO, new BigDecimal("11000.00"), new BigDecimal("0.10"));
        assertThrows(PersistenceException.class, () -> {
            em.persist(bracket);
            em.flush();
        });
    }

    @Test
    void testIncomeMinNullThrowsException() {
        FederalTaxBracket bracket = new FederalTaxBracket(
                FilingStatus.SINGLE, 2025,
                null, new BigDecimal("11000.00"), new BigDecimal("0.10"));
        assertThrows(PersistenceException.class, () -> {
            em.persist(bracket);
            em.flush();
        });
    }

    @Test
    void testIncomeMaxNullThrowsException() {
        FederalTaxBracket bracket = new FederalTaxBracket(
                FilingStatus.SINGLE, 2025,
                BigDecimal.ZERO, null, new BigDecimal("0.10"));
        assertThrows(PersistenceException.class, () -> {
            em.persist(bracket);
            em.flush();
        });
    }

    @Test
    void testRateNullThrowsException() {
        FederalTaxBracket bracket = new FederalTaxBracket(
                FilingStatus.SINGLE, 2025,
                BigDecimal.ZERO, new BigDecimal("11000.00"), null);
        assertThrows(PersistenceException.class, () -> {
            em.persist(bracket);
            em.flush();
        });
    }
}