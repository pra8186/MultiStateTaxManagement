package com.capstoneproject.repository;

import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import com.capstoneproject.entity.WorkDayEntry;
import com.capstoneproject.entity.WorkType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
class WorkDayEntryRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private WorkDayEntryRepository repository;

    private TaxProfile testProfile;

    @BeforeEach
    void setUpData() {
        State va = new State("VA", "Virginia");
        State md = new State("MD", "Maryland");
        entityManager.persist(va);
        entityManager.persist(md);

        User user = new User("test@example.com", "hashedpw", "John", "Doe", "enc-ssn-001");
        entityManager.persist(user);

        testProfile = new TaxProfile(user, va, 2025, FilingStatus.SINGLE);
        entityManager.persist(testProfile);

        WorkDayEntry entry1 = new WorkDayEntry(testProfile, va,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30),
                new BigDecimal("60000.00"), WorkType.ONSITE);
        WorkDayEntry entry2 = new WorkDayEntry(testProfile, md,
                LocalDate.of(2025, 7, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("40000.00"), WorkType.REMOTE);
        entityManager.persist(entry1);
        entityManager.persist(entry2);

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void testFindByProfileIdReturnsAllEntries() {
        List<WorkDayEntry> entries = repository.findByTaxProfileId(testProfile.getProfileId());

        assertEquals(2, entries.size());
    }

    @Test
    void testFindByProfileIdEagerLoadsState() {
        List<WorkDayEntry> entries = repository.findByTaxProfileId(testProfile.getProfileId());

        for (WorkDayEntry entry : entries) {
            assertNotNull(entry.getState());
            assertNotNull(entry.getState().getStateCode());
        }
    }

    @Test
    void testFindByProfileIdReturnsEmptyForUnknownProfile() {
        List<WorkDayEntry> entries = repository.findByTaxProfileId(UUID.randomUUID());

        assertTrue(entries.isEmpty());
    }
}
