package com.capstoneproject.repository;

import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.ANY)
@ActiveProfiles("test")
class TaxProfileRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private TaxProfileRepository repository;

    private TaxProfile testProfile;
    private User savedUser;
    private State vaState;
    private State caState;

    @BeforeEach
    void setUpData() {
        vaState = new State("VA", "Virginia");
        caState = new State("CA", "California");
        State nyState = new State("NY", "New York");
        entityManager.persist(vaState);
        entityManager.persist(caState);
        entityManager.persist(nyState);

        savedUser = new User("test@example.com", "hashedpw", "John", "Doe", "enc-ssn-001");
        entityManager.persist(savedUser);

        testProfile = new TaxProfile(savedUser, vaState, 2025, FilingStatus.SINGLE);
        entityManager.persistAndFlush(testProfile);
        entityManager.clear();
    }

    @Test
    void testFindByProfileIdReturnsProfile() {
        Optional<TaxProfile> found = repository.findByProfileId(testProfile.getProfileId());

        assertTrue(found.isPresent());
        assertEquals(testProfile.getProfileId(), found.get().getProfileId());
        assertEquals(2025, found.get().getTaxYear());
        assertEquals(FilingStatus.SINGLE, found.get().getFilingStatus());
    }

    @Test
    void testFindByProfileIdEagerLoadsUserAndState() {
        Optional<TaxProfile> found = repository.findByProfileId(testProfile.getProfileId());

        assertTrue(found.isPresent());
        assertNotNull(found.get().getUser());
        assertEquals("test@example.com", found.get().getUser().getEmail());
        assertNotNull(found.get().getHomeState());
        assertEquals("VA", found.get().getHomeState().getStateCode());
    }

    @Test
    void testFindByProfileIdReturnsEmptyForUnknownId() {
        Optional<TaxProfile> found = repository.findByProfileId(UUID.randomUUID());

        assertTrue(found.isEmpty());
    }

    @Test
    void shouldReturnTrueWhenProfileExistsForUserAndTaxYear() {
        TaxProfile profile = new TaxProfile(savedUser, caState, 2024, FilingStatus.SINGLE);
        entityManager.persistAndFlush(profile);

        boolean exists = repository.existsByUserAndTaxYear(savedUser, 2024);

        assertTrue(exists);
    }

    @Test
    void shouldReturnFalseWhenNoProfileExistsForUser() {
        boolean exists = repository.existsByUserAndTaxYear(savedUser, 2024);

        assertFalse(exists);
    }

    @Test
    void shouldReturnFalseWhenProfileExistsForDifferentTaxYear() {
        TaxProfile profile = new TaxProfile(savedUser, caState, 2023, FilingStatus.SINGLE);
        entityManager.persistAndFlush(profile);

        boolean exists = repository.existsByUserAndTaxYear(savedUser, 2024);

        assertFalse(exists);
    }

    @Test
    void shouldReturnFalseForDifferentUserSameTaxYear() {
        TaxProfile profile = new TaxProfile(savedUser, caState, 2024, FilingStatus.SINGLE);
        entityManager.persistAndFlush(profile);

        User otherUser = new User("other@example.com", "hash_" + UUID.randomUUID(),
                "Other", "User", "ssn_" + UUID.randomUUID());
        entityManager.persistAndFlush(otherUser);

        boolean exists = repository.existsByUserAndTaxYear(otherUser, 2024);

        assertFalse(exists);
    }

    @Test
    void shouldFindProfileByUserAndTaxYear() {
        TaxProfile profile = new TaxProfile(savedUser, caState, 2024, FilingStatus.MFJ);
        profile.setDependentCount(3);
        entityManager.persistAndFlush(profile);
        entityManager.clear();

        Optional<TaxProfile> result = repository.findByUserAndTaxYear(savedUser, 2024);

        assertTrue(result.isPresent());
        TaxProfile found = result.get();
        assertNotNull(found.getProfileId());
        assertEquals(savedUser.getUserId(), found.getUser().getUserId());
        assertEquals("CA", found.getHomeState().getStateCode());
        assertEquals(2024, found.getTaxYear());
        assertEquals(FilingStatus.MFJ, found.getFilingStatus());
        assertEquals(3, found.getDependentCount());
    }

    @Test
    void shouldReturnEmptyWhenProfileNotFoundForTaxYear() {
        TaxProfile profile = new TaxProfile(savedUser, caState, 2023, FilingStatus.SINGLE);
        entityManager.persistAndFlush(profile);

        Optional<TaxProfile> result = repository.findByUserAndTaxYear(savedUser, 2024);

        assertFalse(result.isPresent());
    }

    @Test
    void shouldReturnEmptyWhenNoProfileExistsForUser() {
        User otherUser = new User("nobody@example.com", "hash_" + UUID.randomUUID(),
                "No", "Profile", "ssn_" + UUID.randomUUID());
        entityManager.persistAndFlush(otherUser);

        Optional<TaxProfile> result = repository.findByUserAndTaxYear(otherUser, 2024);

        assertFalse(result.isPresent());
    }

    @Test
    void shouldFindCorrectProfileWhenUserHasMultipleYears() {
        TaxProfile profile2023 = new TaxProfile(savedUser, caState, 2023, FilingStatus.SINGLE);
        profile2023.setDependentCount(0);
        entityManager.persist(profile2023);

        State nyState = entityManager.find(State.class, "NY");
        TaxProfile profile2024 = new TaxProfile(savedUser, nyState, 2024, FilingStatus.HOH);
        profile2024.setDependentCount(2);
        entityManager.persistAndFlush(profile2024);
        entityManager.clear();

        Optional<TaxProfile> result = repository.findByUserAndTaxYear(savedUser, 2024);

        assertTrue(result.isPresent());
        assertEquals(2024, result.get().getTaxYear());
        assertEquals(FilingStatus.HOH, result.get().getFilingStatus());
        assertEquals("NY", result.get().getHomeState().getStateCode());
        assertEquals(2, result.get().getDependentCount());
    }
}
