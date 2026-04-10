package com.capstoneproject.entity;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReciprocityAgreementTest extends EntityTestBase {

    private State state1;
    private State state2;

    @BeforeEach
    void setUpDependencies() {
        state1 = new State("CA", "California");
        state2 = new State("NV", "Nevada");
        em.persist(state1);
        em.persist(state2);
        em.flush();
    }

    @Test
    void testPersistAndRetrieveReciprocityAgreement() {
        ReciprocityAgreement agreement = new ReciprocityAgreement(state1, state2, CreditType.FULL);
        em.persist(agreement);
        em.flush();
        em.clear();

        ReciprocityAgreement found = em.find(ReciprocityAgreement.class, agreement.getAgreementId());
        assertNotNull(found);
        assertEquals("CA", found.getState1().getStateCode());
        assertEquals("NV", found.getState2().getStateCode());
        assertEquals(CreditType.FULL, found.getCreditType());
    }

    @Test
    void testReadReciprocityAgreement() {
        ReciprocityAgreement agreement = new ReciprocityAgreement(state1, state2, CreditType.PARTIAL);
        em.persist(agreement);
        em.flush();
        em.clear();

        ReciprocityAgreement found = em.find(ReciprocityAgreement.class, agreement.getAgreementId());
        assertNotNull(found);
        assertEquals(CreditType.PARTIAL, found.getCreditType());
    }

    @Test
    void testUpdateCreditType() {
        ReciprocityAgreement agreement = new ReciprocityAgreement(state1, state2, CreditType.FULL);
        em.persist(agreement);
        em.flush();

        agreement.setCreditType(CreditType.PARTIAL);
        em.flush();
        em.clear();

        ReciprocityAgreement found = em.find(ReciprocityAgreement.class, agreement.getAgreementId());
        assertEquals(CreditType.PARTIAL, found.getCreditType());
    }

    @Test
    void testDeleteAgreementBothStatesStillExist() {
        ReciprocityAgreement agreement = new ReciprocityAgreement(state1, state2, CreditType.FULL);
        em.persist(agreement);
        em.flush();

        em.remove(agreement);
        em.flush();
        em.clear();

        assertNotNull(em.find(State.class, "CA"));
        assertNotNull(em.find(State.class, "NV"));
    }

    @Test
    void testCreditTypeEnumMappingFull() {
        ReciprocityAgreement agreement = new ReciprocityAgreement(state1, state2, CreditType.FULL);
        em.persist(agreement);
        em.flush();
        em.clear();
        assertEquals(CreditType.FULL, em.find(ReciprocityAgreement.class, agreement.getAgreementId()).getCreditType());
    }

    @Test
    void testCreditTypeEnumMappingPartial() {
        ReciprocityAgreement agreement = new ReciprocityAgreement(state1, state2, CreditType.PARTIAL);
        em.persist(agreement);
        em.flush();
        em.clear();
        assertEquals(CreditType.PARTIAL, em.find(ReciprocityAgreement.class, agreement.getAgreementId()).getCreditType());
    }

    @Test
    void testState1NullThrowsException() {
        ReciprocityAgreement agreement = new ReciprocityAgreement(null, state2, CreditType.FULL);
        assertThrows(PersistenceException.class, () -> {
            em.persist(agreement);
            em.flush();
        });
    }

    @Test
    void testState2NullThrowsException() {
        ReciprocityAgreement agreement = new ReciprocityAgreement(state1, null, CreditType.PARTIAL);
        assertThrows(PersistenceException.class, () -> {
            em.persist(agreement);
            em.flush();
        });
    }

    @Test
    void testCreditTypeNullThrowsException() {
        ReciprocityAgreement agreement = new ReciprocityAgreement(state1, state2, null);
        assertThrows(PersistenceException.class, () -> {
            em.persist(agreement);
            em.flush();
        });
    }

    @Test
    void testDuplicateStatePairThrowsException() {
        ReciprocityAgreement agreement1 = new ReciprocityAgreement(state1, state2, CreditType.FULL);
        em.persist(agreement1);
        em.flush();

        ReciprocityAgreement agreement2 = new ReciprocityAgreement(state1, state2, CreditType.PARTIAL);
        assertThrows(PersistenceException.class, () -> {
            em.persist(agreement2);
            em.flush();
        });
    }

    @Test
    void testReversedStatePairAllowed() {
        ReciprocityAgreement agreement1 = new ReciprocityAgreement(state1, state2, CreditType.FULL);
        ReciprocityAgreement agreement2 = new ReciprocityAgreement(state2, state1, CreditType.PARTIAL);
        em.persist(agreement1);
        em.persist(agreement2);
        em.flush();

        assertNotNull(agreement1.getAgreementId());
        assertNotNull(agreement2.getAgreementId());
    }

    @Test
    void testRelationshipToState1Correct() {
        ReciprocityAgreement agreement = new ReciprocityAgreement(state1, state2, CreditType.FULL);
        em.persist(agreement);
        em.flush();
        em.clear();

        ReciprocityAgreement found = em.find(ReciprocityAgreement.class, agreement.getAgreementId());
        assertEquals("California", found.getState1().getStateName());
    }

    @Test
    void testRelationshipToState2Correct() {
        ReciprocityAgreement agreement = new ReciprocityAgreement(state1, state2, CreditType.PARTIAL);
        em.persist(agreement);
        em.flush();
        em.clear();

        ReciprocityAgreement found = em.find(ReciprocityAgreement.class, agreement.getAgreementId());
        assertEquals("Nevada", found.getState2().getStateName());
    }
}