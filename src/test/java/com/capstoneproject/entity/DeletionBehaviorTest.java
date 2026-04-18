package com.capstoneproject.entity;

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

        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile);
        em.flush();
        em.clear();

        User user2 = em.find(User.class, user.getUserId());
        assertThrows(PersistenceException.class, () -> {
            em.remove(user2);
            em.flush();
        });
    }

    @Test
    void testDeleteUserBlockedByUserRelationship() {
        User user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        User partner = new User("jane@test.com", "hash456", "Jane", "Doe", "enc_ssn_002");
        em.persist(user);
        em.persist(partner);

        UserRelationship rel = new UserRelationship(user, partner);
        em.persist(rel);
        em.flush();
        em.clear();

        User user2 = em.find(User.class, user.getUserId());
        assertThrows(PersistenceException.class, () -> {
            em.remove(user2);
            em.flush();
        });
    }

    @Test
    void testDeleteTaxProfileBlockedByWorkDayEntry() {
        State state = new State("CA", "California");
        User user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        em.persist(state);
        em.persist(user);

        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile);

        WorkDayEntry entry = new WorkDayEntry(profile, state,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31),
                new BigDecimal("5000.00"), WorkType.REMOTE);
        em.persist(entry);
        em.flush();
        em.clear();

        TaxProfile profile2 = em.find(TaxProfile.class, profile.getProfileId());
        assertThrows(PersistenceException.class, () -> {
            em.remove(profile2);
            em.flush();
        });
    }

    @Test
    void testDeleteStateBlockedByTaxProfile() {
        State state = new State("CA", "California");
        User user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        em.persist(state);
        em.persist(user);

        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile);
        em.flush();
        em.clear();

        State state2 = em.find(State.class, state.getStateCode());
        assertThrows(PersistenceException.class, () -> {
            em.remove(state2);
            em.flush();
        });
    }

    @Test
    void testDeleteStateBlockedByWorkDayEntry() {
        State state = new State("CA", "California");
        User user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        em.persist(state);
        em.persist(user);

        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile);

        WorkDayEntry entry = new WorkDayEntry(profile, state,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31),
                new BigDecimal("5000.00"), WorkType.REMOTE);
        em.persist(entry);
        em.flush();
        em.clear();

        State state2 = em.find(State.class, state.getStateCode());
        assertThrows(PersistenceException.class, () -> {
            em.remove(state2);
            em.flush();
        });
    }

    @Test
    void testDeleteStateBlockedByStateTaxRule() {
        State state = new State("CA", "California");
        em.persist(state);

        StateTaxRule rule = new StateTaxRule(state, 2025, BracketType.MARGINAL, BigDecimal.ZERO);
        em.persist(rule);
        em.flush();
        em.clear();

        State state2 = em.find(State.class, state.getStateCode());
        assertThrows(PersistenceException.class, () -> {
            em.remove(state2);
            em.flush();
        });
    }

    @Test
    void testDeleteStateBlockedByStateTaxBracket() {
        State state = new State("CA", "California");
        em.persist(state);

        StateTaxBracket bracket = new StateTaxBracket(state, FilingStatus.SINGLE, 2025,
                BigDecimal.ZERO, new BigDecimal("10000.00"), new BigDecimal("0.04"));
        em.persist(bracket);
        em.flush();
        em.clear();

        State state2 = em.find(State.class, state.getStateCode());
        assertThrows(PersistenceException.class, () -> {
            em.remove(state2);
            em.flush();
        });
    }

    @Test
    void testDeleteStateBlockedByStateStandardDeduction() {
        State state = new State("CA", "California");
        em.persist(state);

        StateStandardDeduction deduction = new StateStandardDeduction(
                state, FilingStatus.SINGLE, 2025, new BigDecimal("5202.00"));
        em.persist(deduction);
        em.flush();
        em.clear();

        State state2 = em.find(State.class, state.getStateCode());
        assertThrows(PersistenceException.class, () -> {
            em.remove(state2);
            em.flush();
        });
    }

    @Test
    void testDeleteStateBlockedByReciprocityAgreement() {
        State homeState = new State("CA", "California");
        State partnerState = new State("NV", "Nevada");
        em.persist(homeState);
        em.persist(partnerState);

        ReciprocityAgreement agreement = new ReciprocityAgreement(homeState, partnerState, CreditType.FULL);
        em.persist(agreement);
        em.flush();
        em.clear();

        State refetchedState = em.find(State.class, homeState.getStateCode());
        assertThrows(PersistenceException.class, () -> {
            em.remove(refetchedState);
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

        assertNull(em.find(State.class, state.getStateCode()));
    }

    @Test
    void testDeleteTaxProfileWithNoChildrenSucceeds() {
        State state = new State("CA", "California");
        User user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        em.persist(state);
        em.persist(user);

        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile);
        em.flush();

        em.remove(profile);
        em.flush();
        em.clear();

        assertNull(em.find(TaxProfile.class, profile.getProfileId()));
        assertNotNull(em.find(User.class, user.getUserId()));
        assertNotNull(em.find(State.class, state.getStateCode()));
    }
}
