package com.capstoneproject.util;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JpaUtilTest {

    @AfterEach
    void resetFactory() {
        TestJpaUtil.reset();
    }

    @Test
    void testGetEntityManagerReturnsNonNull() {
        EntityManager em = TestJpaUtil.getEntityManager();
        assertNotNull(em);
        em.close();
    }

    @Test
    void testGetEntityManagerReturnsOpenEntityManager() {
        EntityManager em = TestJpaUtil.getEntityManager();
        assertTrue(em.isOpen());
        em.close();
    }

    @Test
    void testGetEntityManagerReturnsDifferentInstances() {
        EntityManager em1 = TestJpaUtil.getEntityManager();
        EntityManager em2 = TestJpaUtil.getEntityManager();
        assertNotSame(em1, em2);
        em1.close();
        em2.close();
    }

    @Test
    void testShutdownClosesFactoryAndSubsequentCallsFail() {
        TestJpaUtil.shutdown();
        assertThrows(IllegalStateException.class, TestJpaUtil::getEntityManager);
    }
}