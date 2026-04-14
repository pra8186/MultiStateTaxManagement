package com.capstoneproject.entity;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

public abstract class EntityTestBase {

    protected static EntityManagerFactory emf;
    protected EntityManager em;

    @BeforeAll
    static void setUpFactory() {
        emf = Persistence.createEntityManagerFactory("capstoneproject-test");
    }

    @BeforeEach
    void setUp() {
        em = emf.createEntityManager();
        em.getTransaction().begin();
    }

    @AfterEach
    void tearDown() {
        if (em.getTransaction().isActive()) {
            em.getTransaction().rollback();
        }
        if (em.isOpen()) {
            em.close();
        }
    }

    @AfterAll
    static void tearDownFactory() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
    }
}