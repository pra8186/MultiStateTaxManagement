package com.capstoneproject.entity;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserRelationshipTest extends EntityTestBase {

    private User user;
    private User partner;

    @BeforeEach
    void setUpUsers() {
        user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        partner = new User("jane@test.com", "hash456", "Jane", "Doe", "enc_ssn_002");
        em.persist(user);
        em.persist(partner);
        em.flush();
    }

    @Test
    void testPersistAndRetrieveUserRelationship() {
        UserRelationship rel = new UserRelationship(user, partner);
        em.persist(rel);
        em.flush();
        em.clear();

        UserRelationship found = em.find(UserRelationship.class, rel.getRelationshipId());
        assertNotNull(found);
        assertEquals(user.getUserId(), found.getUser().getUserId());
        assertEquals(partner.getUserId(), found.getPartner().getUserId());
        assertNotNull(found.getCreatedAt());
    }

    @Test
    void testPartnerNullAllowed() {
        UserRelationship rel = new UserRelationship(user, null);
        em.persist(rel);
        em.flush();
        em.clear();

        UserRelationship found = em.find(UserRelationship.class, rel.getRelationshipId());
        assertNotNull(found);
        assertNull(found.getPartner());
    }

    @Test
    void testUpdatePartner() {
        User newPartner = new User("new@test.com", "hash789", "New", "Partner", "enc_ssn_003");
        em.persist(newPartner);
        em.flush();

        UserRelationship rel = new UserRelationship(user, partner);
        em.persist(rel);
        em.flush();

        rel.setPartner(newPartner);
        em.flush();
        em.clear();

        UserRelationship found = em.find(UserRelationship.class, rel.getRelationshipId());
        assertEquals(newPartner.getUserId(), found.getPartner().getUserId());
    }

    @Test
    void testDeleteRelationshipUsersStillExist() {
        UserRelationship rel = new UserRelationship(user, partner);
        em.persist(rel);
        em.flush();

        em.remove(rel);
        em.flush();
        em.clear();

        assertNotNull(em.find(User.class, user.getUserId()));
        assertNotNull(em.find(User.class, partner.getUserId()));
    }

    @Test
    void testCreatedAtAutoSet() {
        UserRelationship rel = new UserRelationship(user, partner);
        em.persist(rel);
        em.flush();
        em.clear();

        UserRelationship found = em.find(UserRelationship.class, rel.getRelationshipId());
        assertNotNull(found.getCreatedAt());
    }

    @Test
    void testUserNullThrowsException() {
        UserRelationship rel = new UserRelationship(null, partner);
        assertThrows(PersistenceException.class, () -> {
            em.persist(rel);
            em.flush();
        });
    }

    @Test
    void testRelationshipUserReferenceCorrect() {
        UserRelationship rel = new UserRelationship(user, partner);
        em.persist(rel);
        em.flush();
        em.clear();

        UserRelationship found = em.find(UserRelationship.class, rel.getRelationshipId());
        assertNotNull(found.getUser());
        assertEquals("John", found.getUser().getFirstName());
    }
}