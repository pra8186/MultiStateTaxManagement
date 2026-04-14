package com.capstoneproject.repository;

import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class TaxProfileRepositoryTest {

    @Autowired
    private TaxProfileRepository taxProfileRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StateRepository stateRepository;

    private User savedUser;
    private State savedState;

    @BeforeEach
    void setUp() {
        taxProfileRepository.deleteAll();
        userRepository.deleteAll();
        stateRepository.deleteAll();

        savedState = stateRepository.save(new State("CA", "California"));
        stateRepository.save(new State("NY", "New York"));

        savedUser = userRepository.save(new User(
                "test@example.com", "hash_" + UUID.randomUUID(),
                "Test", "User", "ssn_" + UUID.randomUUID()));
    }

    // ========== existsByUserAndTaxYear TESTS ==========

    @Test
    void shouldReturnTrueWhenProfileExistsForUserAndTaxYear() {
        TaxProfile profile = new TaxProfile(savedUser, savedState, 2024, FilingStatus.SINGLE);
        taxProfileRepository.save(profile);

        boolean exists = taxProfileRepository.existsByUserAndTaxYear(savedUser, 2024);

        assertTrue(exists);
    }

    @Test
    void shouldReturnFalseWhenNoProfileExistsForUser() {
        boolean exists = taxProfileRepository.existsByUserAndTaxYear(savedUser, 2024);

        assertFalse(exists);
    }

    @Test
    void shouldReturnFalseWhenProfileExistsForDifferentTaxYear() {
        TaxProfile profile = new TaxProfile(savedUser, savedState, 2023, FilingStatus.SINGLE);
        taxProfileRepository.save(profile);

        boolean exists = taxProfileRepository.existsByUserAndTaxYear(savedUser, 2024);

        assertFalse(exists);
    }

    @Test
    void shouldReturnFalseForDifferentUserSameTaxYear() {
        TaxProfile profile = new TaxProfile(savedUser, savedState, 2024, FilingStatus.SINGLE);
        taxProfileRepository.save(profile);

        User otherUser = userRepository.save(new User(
                "other@example.com", "hash_" + UUID.randomUUID(),
                "Other", "User", "ssn_" + UUID.randomUUID()));

        boolean exists = taxProfileRepository.existsByUserAndTaxYear(otherUser, 2024);

        assertFalse(exists);
    }

    // ========== findByUserAndTaxYear TESTS ==========

    @Test
    void shouldFindProfileByUserAndTaxYear() {
        TaxProfile profile = new TaxProfile(savedUser, savedState, 2024, FilingStatus.MFJ);
        profile.setDependentCount(3);
        taxProfileRepository.save(profile);

        Optional<TaxProfile> result = taxProfileRepository.findByUserAndTaxYear(savedUser, 2024);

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
        TaxProfile profile = new TaxProfile(savedUser, savedState, 2023, FilingStatus.SINGLE);
        taxProfileRepository.save(profile);

        Optional<TaxProfile> result = taxProfileRepository.findByUserAndTaxYear(savedUser, 2024);

        assertFalse(result.isPresent());
    }

    @Test
    void shouldReturnEmptyWhenNoProfileExistsForUser() {
        User otherUser = userRepository.save(new User(
                "nobody@example.com", "hash_" + UUID.randomUUID(),
                "No", "Profile", "ssn_" + UUID.randomUUID()));

        Optional<TaxProfile> result = taxProfileRepository.findByUserAndTaxYear(otherUser, 2024);

        assertFalse(result.isPresent());
    }

    @Test
    void shouldFindCorrectProfileWhenUserHasMultipleYears() {
        TaxProfile profile2023 = new TaxProfile(savedUser, savedState, 2023, FilingStatus.SINGLE);
        profile2023.setDependentCount(0);
        taxProfileRepository.save(profile2023);

        State nyState = stateRepository.findById("NY").orElseThrow();
        TaxProfile profile2024 = new TaxProfile(savedUser, nyState, 2024, FilingStatus.HOH);
        profile2024.setDependentCount(2);
        taxProfileRepository.save(profile2024);

        Optional<TaxProfile> result = taxProfileRepository.findByUserAndTaxYear(savedUser, 2024);

        assertTrue(result.isPresent());
        assertEquals(2024, result.get().getTaxYear());
        assertEquals(FilingStatus.HOH, result.get().getFilingStatus());
        assertEquals("NY", result.get().getHomeState().getStateCode());
        assertEquals(2, result.get().getDependentCount());
    }
}
