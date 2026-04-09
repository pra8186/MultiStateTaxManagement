package com.capstoneproject.entity;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StateTest extends EntityTestBase {

    @Test
    void testPersistAndRetrieveState() {
        State state = new State("CA", "California");
        em.persist(state);
        em.flush();
        em.clear();

        State found = em.find(State.class, "CA");
        assertNotNull(found);
        assertEquals("CA", found.getStateCode());
        assertEquals("California", found.getStateName());
    }

    @Test
    void testStateCodeNullThrowsException() {
        State state = new State(null, "California");
        assertThrows(PersistenceException.class, () -> {
            em.persist(state);
            em.flush();
        });
    }

    @Test
    void testStateNameNullThrowsException() {
        State state = new State("CA", null);
        assertThrows(PersistenceException.class, () -> {
            em.persist(state);
            em.flush();
        });
    }

    @Test
    void testDuplicateStateCodeThrowsException() {
        State state1 = new State("CA", "California");
        em.persist(state1);
        em.flush();

        State state2 = new State("CA", "California Duplicate");
        assertThrows(PersistenceException.class, () -> {
            em.persist(state2);
            em.flush();
        });
    }
}