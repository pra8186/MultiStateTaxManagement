package com.capstoneproject.entity;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;


import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DeletionBehaviorTest extends EntityTestBase {

    @Test
    void testDeleteUserBlockedByTaxProfile() {
        State state = new State("CA", "California");
        User user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        em.persist(state);
        em.persist(user);
        em.flush();

        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile);
        em.flush();

        assertThrows(PersistenceException.class, () -> {
            em.remove(user);
            em.flush();
        });
    }

    @Test
    void testDeleteUserBlockedByUserRelationship() {
        User user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        User partner = new User("jane@test.com", "hash456", "Jane", "Doe", "enc_ssn_002");
        em.persist(user);
        em.persist(partner);
        em.flush();

        UserRelationship rel = new UserRelationship(user, partner);
        em.persist(rel);
        em.flush();

        assertThrows(PersistenceException.class, () -> {
            em.remove(user);
            em.flush();
        });
    }

    @Test
    void testDeleteTaxProfileBlockedByWorkDayEntry() {
        State state = new State("CA", "California");
        User user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        em.persist(state);
        em.persist(user);
        em.flush();

        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile);
        em.flush();

        WorkDayEntry entry = new WorkDayEntry(profile, state,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31),
                new BigDecimal("5000.00"), WorkType.REMOTE);
        em.persist(entry);
        em.flush();

        assertThrows(PersistenceException.class, () -> {
            em.remove(profile);
            em.flush();
        });
    }

    @Test
    void testDeleteStateBlockedByTaxProfile() {
        State state = new State("CA", "California");
        User user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        em.persist(state);
        em.persist(user);
        em.flush();

        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile);
        em.flush();

        assertThrows(PersistenceException.class, () -> {
            em.remove(state);
            em.flush();
        });
    }

    @Test
    void testDeleteStateBlockedByWorkDayEntry() {
        State state = new State("CA", "California");
        User user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        em.persist(state);
        em.persist(user);
        em.flush();

        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile);
        em.flush();

        WorkDayEntry entry = new WorkDayEntry(profile, state,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31),
                new BigDecimal("5000.00"), WorkType.REMOTE);
        em.persist(entry);
        em.flush();

        assertThrows(PersistenceException.class, () -> {
            em.remove(state);
            em.flush();
        });
    }

    @Test
    void testDeleteStateBlockedByStateTaxRule() {
        State state = new State("CA", "California");
        em.persist(state);
        em.flush();

        StateTaxRule rule = new StateTaxRule(state, 2025, BracketType.MARGINAL, BigDecimal.ZERO);
        em.persist(rule);
        em.flush();

        assertThrows(PersistenceException.class, () -> {
            em.remove(state);
            em.flush();
        });
    }

    @Test
    void testDeleteStateBlockedByStateTaxBracket() {
        State state = new State("CA", "California");
        em.persist(state);
        em.flush();

        StateTaxBracket bracket = new StateTaxBracket(state, FilingStatus.SINGLE, 2025,
                BigDecimal.ZERO, new BigDecimal("10000.00"), new BigDecimal("0.04"));
        em.persist(bracket);
        em.flush();

        assertThrows(PersistenceException.class, () -> {
            em.remove(state);
            em.flush();
        });
    }

    @Test
    void testDeleteStateBlockedByStateStandardDeduction() {
        State state = new State("CA", "California");
        em.persist(state);
        em.flush();

        StateStandardDeduction deduction = new StateStandardDeduction(
                state, FilingStatus.SINGLE, 2025, new BigDecimal("5202.00"));
        em.persist(deduction);
        em.flush();

        assertThrows(PersistenceException.class, () -> {
            em.remove(state);
            em.flush();
        });
    }

    @Test
    void testDeleteStateBlockedByReciprocityAgreement() {
        State state1 = new State("CA", "California");
        State state2 = new State("NV", "Nevada");
        em.persist(state1);
        em.persist(state2);
        em.flush();

        ReciprocityAgreement agreement = new ReciprocityAgreement(state1, state2, CreditType.FULL);
        em.persist(agreement);
        em.flush();

        assertThrows(PersistenceException.class, () -> {
            em.remove(state1);
            em.flush();
        });
    }

    @Test
    void testDeleteUserWithNoChildrenSucceeds() {
        User user = new User("lonely@test.com", "hash123", "Lonely", "User", "enc_ssn_lonely");
        em.persist(user);
        em.flush();

        em.remove(user);
        em.flush();
        em.clear();

        assertNull(em.find(User.class, user.getUserId()));
    }

    @Test
    void testDeleteStateWithNoChildrenSucceeds() {
        State state = new State("ZZ", "TestState");
        em.persist(state);
        em.flush();

        em.remove(state);
        em.flush();
        em.clear();

        assertNull(em.find(State.class, "ZZ"));
    }

    @Test
    void testDeleteTaxProfileWithNoChildrenSucceeds() {
        State state = new State("CA", "California");
        User user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        em.persist(state);
        em.persist(user);
        em.flush();

        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile);
        em.flush();

        em.remove(profile);
        em.flush();
        em.clear();

        assertNull(em.find(TaxProfile.class, profile.getProfileId()));
        assertNotNull(em.find(User.class, user.getUserId()));
        assertNotNull(em.find(State.class, "CA"));
    }
}