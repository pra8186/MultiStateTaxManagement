package com.capstoneproject.repository;

import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.StateStandardDeduction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
class StateStandardDeductionRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private StateStandardDeductionRepository repository;

    @BeforeEach
    void setUpData() {
        State va = new State("VA", "Virginia");
        entityManager.persist(va);

        entityManager.persist(new StateStandardDeduction(va, FilingStatus.SINGLE, 2025, new BigDecimal("8000.00")));

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void testFindByStateYearAndStatusReturnsDeduction() {
        Optional<StateStandardDeduction> found = repository.findByStateYearAndStatus("VA", 2025, FilingStatus.SINGLE);

        assertTrue(found.isPresent());
        assertEquals(0, new BigDecimal("8000.00").compareTo(found.get().getAmount()));
    }

    @Test
    void testFindByStateYearAndStatusReturnsEmptyWhenNoneExists() {
        Optional<StateStandardDeduction> found = repository.findByStateYearAndStatus("VA", 2025, FilingStatus.MFJ);

        assertTrue(found.isEmpty());
    }

    @Test
    void testFindByStateYearAndStatusReturnsEmptyForWrongState() {
        Optional<StateStandardDeduction> found = repository.findByStateYearAndStatus("TX", 2025, FilingStatus.SINGLE);

        assertTrue(found.isEmpty());
    }
}
