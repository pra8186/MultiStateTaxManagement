package com.capstoneproject.repository;

import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
class TaxProfileRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private TaxProfileRepository repository;

    private TaxProfile testProfile;

    @BeforeEach
    void setUpData() {
        State state = new State("VA", "Virginia");
        entityManager.persist(state);

        User user = new User("test@example.com", "hashedpw", "John", "Doe", "enc-ssn-001");
        entityManager.persist(user);

        testProfile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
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
}
