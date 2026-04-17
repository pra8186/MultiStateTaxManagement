package com.capstoneproject.repository;

import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.StateTaxBracket;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
class StateTaxBracketRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private StateTaxBracketRepository repository;

    @BeforeEach
    void setUpData() {
        State va = new State("VA", "Virginia");
        entityManager.persist(va);

        entityManager.persist(new StateTaxBracket(va, FilingStatus.SINGLE, 2025,
                new BigDecimal("0"), new BigDecimal("3000"), new BigDecimal("0.02")));
        entityManager.persist(new StateTaxBracket(va, FilingStatus.SINGLE, 2025,
                new BigDecimal("3000"), new BigDecimal("5000"), new BigDecimal("0.03")));
        entityManager.persist(new StateTaxBracket(va, FilingStatus.SINGLE, 2025,
                new BigDecimal("5000"), new BigDecimal("17000"), new BigDecimal("0.05")));
        entityManager.persist(new StateTaxBracket(va, FilingStatus.SINGLE, 2025,
                new BigDecimal("17000"), new BigDecimal("999999999"), new BigDecimal("0.0575")));

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void testFindByStateYearAndStatusReturnsSortedBrackets() {
        List<StateTaxBracket> brackets = repository.findByStateYearAndStatus("VA", 2025, FilingStatus.SINGLE);

        assertEquals(4, brackets.size());
        for (int i = 0; i < brackets.size() - 1; i++) {
            assertTrue(brackets.get(i).getIncomeMin().compareTo(brackets.get(i + 1).getIncomeMin()) < 0);
        }
    }

    @Test
    void testFindByStateYearAndStatusReturnsEmptyForWrongState() {
        List<StateTaxBracket> brackets = repository.findByStateYearAndStatus("TX", 2025, FilingStatus.SINGLE);

        assertTrue(brackets.isEmpty());
    }

    @Test
    void testFindByStateYearAndStatusReturnsEmptyForWrongYear() {
        List<StateTaxBracket> brackets = repository.findByStateYearAndStatus("VA", 2099, FilingStatus.SINGLE);

        assertTrue(brackets.isEmpty());
    }
}
