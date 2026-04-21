package com.capstoneproject.repository;

import com.capstoneproject.entity.BracketType;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.StateTaxRule;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
class StateTaxRuleRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private StateTaxRuleRepository repository;

    @BeforeEach
    void setUpData() {
        State va = new State("VA", "Virginia");
        entityManager.persist(va);

        StateTaxRule rule = new StateTaxRule(va, 2025, BracketType.MARGINAL, new BigDecimal("930.00"));
        rule.setFilingThresholdDays(30);
        entityManager.persist(rule);

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void testFindByStateAndYearReturnsRule() {
        Optional<StateTaxRule> found = repository.findByStateAndYear("VA", 2025);

        assertTrue(found.isPresent());
        assertEquals(BracketType.MARGINAL, found.get().getBracketType());
        assertEquals(0, new BigDecimal("930.00").compareTo(found.get().getDependentExemption()));
        assertEquals(30, found.get().getFilingThresholdDays());
    }

    @Test
    void testFindByStateAndYearReturnsEmptyForMissingRule() {
        Optional<StateTaxRule> found = repository.findByStateAndYear("TX", 2025);

        assertTrue(found.isEmpty());
    }

    @Test
    void testFindByStateAndYearReturnsEmptyForWrongYear() {
        Optional<StateTaxRule> found = repository.findByStateAndYear("VA", 2099);

        assertTrue(found.isEmpty());
    }
}
