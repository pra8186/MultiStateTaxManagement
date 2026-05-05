package com.capstoneproject.repository;

import com.capstoneproject.entity.CreditType;
import com.capstoneproject.entity.ReciprocityAgreement;
import com.capstoneproject.entity.State;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
@ActiveProfiles("test")
class ReciprocityAgreementRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ReciprocityAgreementRepository repository;

    @BeforeEach
    void setUpData() {
        State va = new State("VA", "Virginia");
        State md = new State("MD", "Maryland");
        State tx = new State("TX", "Texas");
        entityManager.persist(va);
        entityManager.persist(md);
        entityManager.persist(tx);

        entityManager.persist(new ReciprocityAgreement(va, md, CreditType.FULL));

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void testFindByStatePairForwardDirection() {
        Optional<ReciprocityAgreement> result = repository.findByStatePair("VA", "MD");

        assertTrue(result.isPresent());
        assertEquals(CreditType.FULL, result.get().getCreditType());
    }

    @Test
    void testFindByStatePairReverseDirection() {
        Optional<ReciprocityAgreement> result = repository.findByStatePair("MD", "VA");

        assertTrue(result.isPresent());
        assertEquals(CreditType.FULL, result.get().getCreditType());
    }

    @Test
    void testFindByStatePairReturnsEmptyWhenNoAgreement() {
        Optional<ReciprocityAgreement> result = repository.findByStatePair("VA", "TX");

        assertTrue(result.isEmpty());
    }

    @Test
    void testFindByStatePairReturnsEmptyForUnknownStates() {
        Optional<ReciprocityAgreement> result = repository.findByStatePair("CA", "NY");

        assertTrue(result.isEmpty());
    }
}
