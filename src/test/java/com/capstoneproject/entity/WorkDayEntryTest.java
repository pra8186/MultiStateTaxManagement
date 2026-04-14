package com.capstoneproject.entity;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WorkDayEntryTest extends EntityTestBase {

    private TaxProfile taxProfile;
    private State state;

    @BeforeEach
    void setUpDependencies() {
        User user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        state = new State("CA", "California");
        em.persist(user);
        em.persist(state);
        em.flush();

        taxProfile = new TaxProfile(user, state, 2025, FilingStatus.SINGLE);
        em.persist(taxProfile);
        em.flush();
    }

    @Test
    void testPersistAndRetrieveWorkDayEntry() {
        WorkDayEntry entry = new WorkDayEntry(
                taxProfile, state,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31),
                new BigDecimal("5000.00"), WorkType.REMOTE);
        em.persist(entry);
        em.flush();
        em.clear();

        WorkDayEntry found = em.find(WorkDayEntry.class, entry.getEntryId());
        assertNotNull(found);
        assertEquals(taxProfile.getProfileId(), found.getTaxProfile().getProfileId());
        assertEquals("CA", found.getState().getStateCode());
        assertEquals(LocalDate.of(2025, 1, 1), found.getStartDate());
        assertEquals(LocalDate.of(2025, 1, 31), found.getEndDate());
        assertEquals(0, new BigDecimal("5000.00").compareTo(found.getIncome()));
        assertEquals(WorkType.REMOTE, found.getWorkType());
        assertNotNull(found.getCreatedAt());
    }

    @Test
    void testReadWorkDayEntry() {
        WorkDayEntry entry = new WorkDayEntry(
                taxProfile, state,
                LocalDate.of(2025, 2, 1), LocalDate.of(2025, 2, 28),
                new BigDecimal("4000.00"), WorkType.ONSITE);
        em.persist(entry);
        em.flush();
        em.clear();

        WorkDayEntry found = em.find(WorkDayEntry.class, entry.getEntryId());
        assertNotNull(found);
        assertEquals(LocalDate.of(2025, 2, 1), found.getStartDate());
        assertEquals(WorkType.ONSITE, found.getWorkType());
    }

    @Test
    void testUpdateIncome() {
        WorkDayEntry entry = new WorkDayEntry(
                taxProfile, state,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31),
                new BigDecimal("5000.00"), WorkType.REMOTE);
        em.persist(entry);
        em.flush();

        entry.setIncome(new BigDecimal("7500.00"));
        em.flush();
        em.clear();

        WorkDayEntry found = em.find(WorkDayEntry.class, entry.getEntryId());
        assertEquals(0, new BigDecimal("7500.00").compareTo(found.getIncome()));
    }

    @Test
    void testDeleteEntryTaxProfileAndStateStillExist() {
        WorkDayEntry entry = new WorkDayEntry(
                taxProfile, state,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31),
                new BigDecimal("5000.00"), WorkType.REMOTE);
        em.persist(entry);
        em.flush();

        em.remove(entry);
        em.flush();
        em.clear();

        assertNotNull(em.find(TaxProfile.class, taxProfile.getProfileId()));
        assertNotNull(em.find(State.class, "CA"));
    }

    @Test
    void testWorkTypeEnumMappingRemote() {
        WorkDayEntry entry = new WorkDayEntry(taxProfile, state,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 5),
                new BigDecimal("1000.00"), WorkType.REMOTE);
        em.persist(entry);
        em.flush();
        em.clear();
        assertEquals(WorkType.REMOTE, em.find(WorkDayEntry.class, entry.getEntryId()).getWorkType());
    }

    @Test
    void testWorkTypeEnumMappingOnsite() {
        WorkDayEntry entry = new WorkDayEntry(taxProfile, state,
                LocalDate.of(2025, 2, 1), LocalDate.of(2025, 2, 5),
                new BigDecimal("1000.00"), WorkType.ONSITE);
        em.persist(entry);
        em.flush();
        em.clear();
        assertEquals(WorkType.ONSITE, em.find(WorkDayEntry.class, entry.getEntryId()).getWorkType());
    }

    @Test
    void testWorkTypeEnumMappingConference() {
        WorkDayEntry entry = new WorkDayEntry(taxProfile, state,
                LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 5),
                new BigDecimal("1000.00"), WorkType.CONFERENCE);
        em.persist(entry);
        em.flush();
        em.clear();
        assertEquals(WorkType.CONFERENCE, em.find(WorkDayEntry.class, entry.getEntryId()).getWorkType());
    }

    @Test
    void testWorkTypeEnumMappingRelocation() {
        WorkDayEntry entry = new WorkDayEntry(taxProfile, state,
                LocalDate.of(2025, 4, 1), LocalDate.of(2025, 4, 5),
                new BigDecimal("1000.00"), WorkType.RELOCATION);
        em.persist(entry);
        em.flush();
        em.clear();
        assertEquals(WorkType.RELOCATION, em.find(WorkDayEntry.class, entry.getEntryId()).getWorkType());
    }

    @Test
    void testTaxProfileNullThrowsException() {
        WorkDayEntry entry = new WorkDayEntry(
                null, state,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31),
                new BigDecimal("5000.00"), WorkType.ONSITE);
        assertThrows(PersistenceException.class, () -> {
            em.persist(entry);
            em.flush();
        });
    }

    @Test
    void testStateNullThrowsException() {
        WorkDayEntry entry = new WorkDayEntry(
                taxProfile, null,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31),
                new BigDecimal("5000.00"), WorkType.ONSITE);
        assertThrows(PersistenceException.class, () -> {
            em.persist(entry);
            em.flush();
        });
    }

    @Test
    void testStartDateNullThrowsException() {
        WorkDayEntry entry = new WorkDayEntry(
                taxProfile, state,
                null, LocalDate.of(2025, 1, 31),
                new BigDecimal("5000.00"), WorkType.REMOTE);
        assertThrows(PersistenceException.class, () -> {
            em.persist(entry);
            em.flush();
        });
    }

    @Test
    void testEndDateNullThrowsException() {
        WorkDayEntry entry = new WorkDayEntry(
                taxProfile, state,
                LocalDate.of(2025, 1, 1), null,
                new BigDecimal("5000.00"), WorkType.REMOTE);
        assertThrows(PersistenceException.class, () -> {
            em.persist(entry);
            em.flush();
        });
    }

    @Test
    void testIncomeNullThrowsException() {
        WorkDayEntry entry = new WorkDayEntry(
                taxProfile, state,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31),
                null, WorkType.REMOTE);
        assertThrows(PersistenceException.class, () -> {
            em.persist(entry);
            em.flush();
        });
    }

    @Test
    void testWorkTypeNullThrowsException() {
        WorkDayEntry entry = new WorkDayEntry(
                taxProfile, state,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31),
                new BigDecimal("5000.00"), null);
        assertThrows(PersistenceException.class, () -> {
            em.persist(entry);
            em.flush();
        });
    }

    @Test
    void testRelationshipToTaxProfileCorrect() {
        WorkDayEntry entry = new WorkDayEntry(
                taxProfile, state,
                LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 15),
                new BigDecimal("3000.00"), WorkType.CONFERENCE);
        em.persist(entry);
        em.flush();
        em.clear();

        WorkDayEntry found = em.find(WorkDayEntry.class, entry.getEntryId());
        assertEquals(2025, found.getTaxProfile().getTaxYear());
    }

    @Test
    void testRelationshipToStateCorrect() {
        WorkDayEntry entry = new WorkDayEntry(
                taxProfile, state,
                LocalDate.of(2025, 6, 1), LocalDate.of(2025, 6, 30),
                new BigDecimal("8000.00"), WorkType.RELOCATION);
        em.persist(entry);
        em.flush();
        em.clear();

        WorkDayEntry found = em.find(WorkDayEntry.class, entry.getEntryId());
        assertEquals("California", found.getState().getStateName());
    }
}