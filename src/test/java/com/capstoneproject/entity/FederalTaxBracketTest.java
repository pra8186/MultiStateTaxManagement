package com.capstoneproject.entity;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
    void testReadFederalTaxBracket() {
        FederalTaxBracket bracket = new FederalTaxBracket(
                FilingStatus.MFJ, 2025,
                new BigDecimal("22000.00"), new BigDecimal("89450.00"), new BigDecimal("0.22"));
        em.persist(bracket);
        em.flush();
        em.clear();

        FederalTaxBracket found = em.find(FederalTaxBracket.class, bracket.getBracketId());
        assertNotNull(found);
        assertEquals(FilingStatus.MFJ, found.getFilingStatus());
        assertEquals(0, new BigDecimal("0.22").compareTo(found.getRate()));
    }

    @Test
    void testUpdateRate() {
        FederalTaxBracket bracket = new FederalTaxBracket(
                FilingStatus.SINGLE, 2025,
                BigDecimal.ZERO, new BigDecimal("11000.00"), new BigDecimal("0.10"));
        em.persist(bracket);
        em.flush();

        bracket.setRate(new BigDecimal("0.12"));
        em.flush();
        em.clear();

        FederalTaxBracket found = em.find(FederalTaxBracket.class, bracket.getBracketId());
        assertEquals(0, new BigDecimal("0.12").compareTo(found.getRate()));
    }

    @Test
    void testDeleteFederalTaxBracket() {
        FederalTaxBracket bracket = new FederalTaxBracket(
                FilingStatus.SINGLE, 2025,
                BigDecimal.ZERO, new BigDecimal("11000.00"), new BigDecimal("0.10"));
        em.persist(bracket);
        em.flush();

        em.remove(bracket);
        em.flush();
        em.clear();

        assertNull(em.find(FederalTaxBracket.class, bracket.getBracketId()));
    }

    @Test
    void testFilingStatusEnumMapping() {
        for (FilingStatus status : FilingStatus.values()) {
            FederalTaxBracket bracket = new FederalTaxBracket(
                    status, 2025,
                    BigDecimal.ZERO, new BigDecimal("11000.00"), new BigDecimal("0.10"));
            em.persist(bracket);
        }
        em.flush();
        em.clear();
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