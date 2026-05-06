package com.capstoneproject.entity;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TaxProfileTest extends EntityTestBase {

    private User user;
    private State state;

    @BeforeEach
    void setUpDependencies() {
        user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        state = new State("CA", "California");
        em.persist(user);
        em.persist(state);
        em.flush();
    }

    @Test
    void testPersistAndRetrieveTaxProfile() {
        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        profile.setDependentCount(2);
        em.persist(profile);
        em.flush();
        em.clear();

        TaxProfile found = em.find(TaxProfile.class, profile.getProfileId());
        assertNotNull(found);
        assertEquals(user.getUserId(), found.getUser().getUserId());
        assertEquals("CA", found.getHomeState().getStateCode());
        assertEquals(2025, found.getTaxYear());
        assertEquals(FilingStatus.SINGLE, found.getFilingStatus());
        assertEquals(2, found.getDependentCount());
        assertNotNull(found.getCreatedAt());
    }

    @Test
    void testReadTaxProfile() {
        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile);
        em.flush();
        em.clear();

        TaxProfile found = em.find(TaxProfile.class, profile.getProfileId());
        assertNotNull(found);
        assertEquals("john@test.com", found.getUser().getEmail());
        assertEquals("CA", found.getHomeState().getStateCode());
        assertEquals(2025, found.getTaxYear());
        assertEquals(FilingStatus.SINGLE, found.getFilingStatus());
    }

    @Test
    void testUpdateDependentCount() {
        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile);
        em.flush();

        profile.setDependentCount(3);
        em.flush();
        em.clear();

        TaxProfile found = em.find(TaxProfile.class, profile.getProfileId());
        assertEquals(3, found.getDependentCount());
    }

    @Test
    void testDeleteTaxProfileUserAndStateStillExist() {
        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile);
        em.flush();

        em.remove(profile);
        em.flush();
        em.clear();

        assertNotNull(em.find(User.class, user.getUserId()));
        assertNotNull(em.find(State.class, "CA"));
    }

    @Test
    void testFilingStatusEnumMappingSingle() {
        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile);
        em.flush();
        em.clear();

        TaxProfile found = em.find(TaxProfile.class, profile.getProfileId());
        assertEquals(FilingStatus.SINGLE, found.getFilingStatus());
    }

    @Test
    void testFilingStatusEnumMappingMfj() {
        TaxProfile profile = new TaxProfile(user, state, 2024, FilingStatus.MFJ);
        em.persist(profile);
        em.flush();
        em.clear();

        TaxProfile found = em.find(TaxProfile.class, profile.getProfileId());
        assertEquals(FilingStatus.MFJ, found.getFilingStatus());
    }

    @Test
    void testFilingStatusEnumMappingMfs() {
        State state2 = new State("NY", "New York");
        em.persist(state2);
        em.flush();

        TaxProfile profile = new TaxProfile(user, state2, 2025, FilingStatus.MFS);
        em.persist(profile);
        em.flush();
        em.clear();

        TaxProfile found = em.find(TaxProfile.class, profile.getProfileId());
        assertEquals(FilingStatus.MFS, found.getFilingStatus());
    }

    @Test
    void testFilingStatusEnumMappingHoh() {
        State state2 = new State("TX", "Texas");
        em.persist(state2);
        em.flush();

        TaxProfile profile = new TaxProfile(user, state2, 2025, FilingStatus.HOH);
        em.persist(profile);
        em.flush();
        em.clear();

        TaxProfile found = em.find(TaxProfile.class, profile.getProfileId());
        assertEquals(FilingStatus.HOH, found.getFilingStatus());
    }

    @Test
    void testDefaultDependentCountIsZero() {
        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.MFJ);
        em.persist(profile);
        em.flush();

        assertEquals(0, profile.getDependentCount());
    }

    @Test
    void testUserNullThrowsException() {
        TaxProfile profile = new TaxProfile(null, state, 2025, FilingStatus.SINGLE);
        assertThrows(PersistenceException.class, () -> {
            em.persist(profile);
            em.flush();
        });
    }

    @Test
    void testHomeStateNullThrowsException() {
        TaxProfile profile = new TaxProfile(user, null, 2025, FilingStatus.SINGLE);
        assertThrows(PersistenceException.class, () -> {
            em.persist(profile);
            em.flush();
        });
    }

    @Test
    void testFilingStatusNullThrowsException() {
        TaxProfile profile = new TaxProfile(user, state, 2025, null);
        assertThrows(PersistenceException.class, () -> {
            em.persist(profile);
            em.flush();
        });
    }

    @Test
    void testDuplicateUserAndTaxYearThrowsException() {
        TaxProfile profile1 = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile1);
        em.flush();

        TaxProfile profile2 = new TaxProfile(user, state, 2025, FilingStatus.MFJ);
        assertThrows(PersistenceException.class, () -> {
            em.persist(profile2);
            em.flush();
        });
    }

    @Test
    void testSameUserDifferentYearAllowed() {
        TaxProfile profile1 = new TaxProfile(user, state, 2024, FilingStatus.SINGLE);
        TaxProfile profile2 = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(profile1);
        em.persist(profile2);
        em.flush();

        assertNotNull(profile1.getProfileId());
        assertNotNull(profile2.getProfileId());
    }

    @Test
    void testRelationshipToUserCorrect() {
        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.HOH);
        em.persist(profile);
        em.flush();
        em.clear();

        TaxProfile found = em.find(TaxProfile.class, profile.getProfileId());
        assertEquals("john@test.com", found.getUser().getEmail());
    }

    @Test
    void testRelationshipToStateCorrect() {
        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.MFS);
        em.persist(profile);
        em.flush();
        em.clear();

        TaxProfile found = em.find(TaxProfile.class, profile.getProfileId());
        assertEquals("California", found.getHomeState().getStateName());
    }

    @Test
    void isEditable_defaultConstructor_returnsFalse() {
        TaxProfile profile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);

        assertEquals(false, profile.isEditable());

        em.persist(profile);
        em.flush();
        em.clear();

        TaxProfile found = em.find(TaxProfile.class, profile.getProfileId());
        assertEquals(false, found.isEditable());
    }
}