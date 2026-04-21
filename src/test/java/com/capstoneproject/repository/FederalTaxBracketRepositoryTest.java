package com.capstoneproject.repository;

import com.capstoneproject.entity.FederalTaxBracket;
import com.capstoneproject.entity.FilingStatus;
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
class FederalTaxBracketRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private FederalTaxBracketRepository repository;

    @BeforeEach
    void setUpData() {
        entityManager.persist(new FederalTaxBracket(FilingStatus.SINGLE, 2025,
                new BigDecimal("0"), new BigDecimal("11600"), new BigDecimal("0.10")));
        entityManager.persist(new FederalTaxBracket(FilingStatus.SINGLE, 2025,
                new BigDecimal("11600"), new BigDecimal("47150"), new BigDecimal("0.12")));
        entityManager.persist(new FederalTaxBracket(FilingStatus.SINGLE, 2025,
                new BigDecimal("47150"), new BigDecimal("100525"), new BigDecimal("0.22")));

        entityManager.persist(new FederalTaxBracket(FilingStatus.MFJ, 2025,
                new BigDecimal("0"), new BigDecimal("23200"), new BigDecimal("0.10")));

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void testFindByYearAndStatusReturnsSortedBrackets() {
        List<FederalTaxBracket> brackets = repository.findByYearAndStatus(2025, FilingStatus.SINGLE);

        assertEquals(3, brackets.size());
        assertTrue(brackets.get(0).getIncomeMin().compareTo(brackets.get(1).getIncomeMin()) < 0);
        assertTrue(brackets.get(1).getIncomeMin().compareTo(brackets.get(2).getIncomeMin()) < 0);
    }

    @Test
    void testFindByYearAndStatusFiltersCorrectly() {
        List<FederalTaxBracket> brackets = repository.findByYearAndStatus(2025, FilingStatus.MFJ);

        assertEquals(1, brackets.size());
        assertEquals(FilingStatus.MFJ, brackets.get(0).getFilingStatus());
    }

    @Test
    void testFindByYearAndStatusReturnsEmptyForNonexistentYear() {
        List<FederalTaxBracket> brackets = repository.findByYearAndStatus(2099, FilingStatus.SINGLE);

        assertTrue(brackets.isEmpty());
    }
}
