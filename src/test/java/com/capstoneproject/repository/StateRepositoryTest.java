package com.capstoneproject.repository;

import com.capstoneproject.entity.State;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class StateRepositoryTest {

    @Autowired
    private StateRepository stateRepository;

    @BeforeEach
    void setUp() {
        stateRepository.deleteAll();
        stateRepository.save(new State("CA", "California"));
        stateRepository.save(new State("NY", "New York"));
        stateRepository.save(new State("TX", "Texas"));
    }

    @Test
    void shouldFindStateByExactName() {
        Optional<State> result = stateRepository.findByStateName("California");

        assertTrue(result.isPresent());
        assertEquals("CA", result.get().getStateCode());
        assertEquals("California", result.get().getStateName());
    }

    @Test
    void shouldFindStateByLowercaseName() {
        Optional<State> result = stateRepository.findByStateName("california");

        assertTrue(result.isPresent());
        assertEquals("CA", result.get().getStateCode());
    }

    @Test
    void shouldFindStateByUppercaseName() {
        Optional<State> result = stateRepository.findByStateName("CALIFORNIA");

        assertTrue(result.isPresent());
        assertEquals("CA", result.get().getStateCode());
    }

    @Test
    void shouldFindStateByMixedCaseName() {
        Optional<State> result = stateRepository.findByStateName("cAlIfOrNiA");

        assertTrue(result.isPresent());
        assertEquals("CA", result.get().getStateCode());
    }

    @Test
    void shouldFindMultiWordStateCaseInsensitively() {
        Optional<State> result = stateRepository.findByStateName("new york");

        assertTrue(result.isPresent());
        assertEquals("NY", result.get().getStateCode());
        assertEquals("New York", result.get().getStateName());
    }

    @Test
    void shouldFindMultiWordStateUppercase() {
        Optional<State> result = stateRepository.findByStateName("NEW YORK");

        assertTrue(result.isPresent());
        assertEquals("NY", result.get().getStateCode());
    }

    @Test
    void shouldReturnEmptyForNonExistentState() {
        Optional<State> result = stateRepository.findByStateName("Narnia");

        assertFalse(result.isPresent());
    }

    @Test
    void shouldReturnEmptyForEmptyString() {
        Optional<State> result = stateRepository.findByStateName("");

        assertFalse(result.isPresent());
    }

    @Test
    void shouldReturnEmptyForPartialStateName() {
        Optional<State> result = stateRepository.findByStateName("Calif");

        assertFalse(result.isPresent());
    }
}
