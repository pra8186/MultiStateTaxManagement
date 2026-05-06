package com.capstoneproject.entity;

import jakarta.persistence.PersistenceException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserTest extends EntityTestBase {

    @Test
    void testPersistAndRetrieveUser() {
        User user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        em.persist(user);
        em.flush();
        em.clear();

        User found = em.find(User.class, user.getUserId());
        assertNotNull(found);
        assertEquals("john@test.com", found.getEmail());
        assertEquals("hash123", found.getPasswordHash());
        assertEquals("John", found.getFirstName());
        assertEquals("Doe", found.getLastName());
        assertEquals("enc_ssn_001", found.getSsnEncrypted());
        assertNotNull(found.getCreatedAt());
    }

    @Test
    void testReadUserByPrimaryKey() {
        User user = new User("read@test.com", "hash123", "Read", "User", "enc_ssn_read");
        em.persist(user);
        em.flush();
        em.clear();

        User found = em.find(User.class, user.getUserId());
        assertNotNull(found);
        assertEquals("read@test.com", found.getEmail());
        assertEquals("Read", found.getFirstName());
    }

    @Test
    void testUpdateUserEmail() {
        User user = new User("old@test.com", "hash123", "John", "Doe", "enc_ssn_upd");
        em.persist(user);
        em.flush();

        user.setEmail("new@test.com");
        em.flush();
        em.clear();

        User found = em.find(User.class, user.getUserId());
        assertEquals("new@test.com", found.getEmail());
    }

    @Test
    void testDeleteUserWithNoChildren() {
        User user = new User("delete@test.com", "hash123", "Del", "User", "enc_ssn_del");
        em.persist(user);
        em.flush();

        em.remove(user);
        em.flush();
        em.clear();

        assertNull(em.find(User.class, user.getUserId()));
    }

    @Test
    void testEmailNullThrowsException() {
        User user = new User(null, "hash123", "John", "Doe", "enc_ssn_001");
        assertThrows(PersistenceException.class, () -> {
            em.persist(user);
            em.flush();
        });
    }

    @Test
    void testPasswordHashNullThrowsException() {
        User user = new User("john@test.com", null, "John", "Doe", "enc_ssn_001");
        assertThrows(PersistenceException.class, () -> {
            em.persist(user);
            em.flush();
        });
    }

    @Test
    void testFirstNameNullThrowsException() {
        User user = new User("john@test.com", "hash123", null, "Doe", "enc_ssn_001");
        assertThrows(PersistenceException.class, () -> {
            em.persist(user);
            em.flush();
        });
    }

    @Test
    void testLastNameNullThrowsException() {
        User user = new User("john@test.com", "hash123", "John", null, "enc_ssn_001");
        assertThrows(PersistenceException.class, () -> {
            em.persist(user);
            em.flush();
        });
    }

    @Test
    void testSsnEncryptedNullThrowsException() {
        User user = new User("john@test.com", "hash123", "John", "Doe", null);
        assertThrows(PersistenceException.class, () -> {
            em.persist(user);
            em.flush();
        });
    }

    @Test
    void testDuplicateEmailThrowsException() {
        User user1 = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        em.persist(user1);
        em.flush();

        User user2 = new User("john@test.com", "hash456", "Jane", "Doe", "enc_ssn_002");
        assertThrows(PersistenceException.class, () -> {
            em.persist(user2);
            em.flush();
        });
    }

    @Test
    void testDuplicateSsnEncryptedThrowsException() {
        User user1 = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        em.persist(user1);
        em.flush();

        User user2 = new User("jane@test.com", "hash456", "Jane", "Doe", "enc_ssn_001");
        assertThrows(PersistenceException.class, () -> {
            em.persist(user2);
            em.flush();
        });
    }

    @Test
    void testCreatedAtSetOnPersist() {
        User user = new User("john@test.com", "hash123", "John", "Doe", "enc_ssn_001");
        em.persist(user);
        em.flush();

        assertNotNull(user.getCreatedAt());
    }

    @Test
    void testInvalidEmailFormatThrowsException() {
        User user = new User("not-an-email", "hash123", "John", "Doe", "enc_ssn_invalid");
        assertThrows(ConstraintViolationException.class, () -> {
            em.persist(user);
            em.flush();
        });
    }

    @Test
    void testValidEmailFormatsAccepted() {
        User user = new User("user@example.com", "hash123", "John", "Doe", "enc_ssn_valid");
        em.persist(user);
        em.flush();
        em.clear();

        User found = em.find(User.class, user.getUserId());
        assertNotNull(found);
        assertEquals("user@example.com", found.getEmail());
    }

    @Test
    void getRole_fiveArgConstructor_defaultsToUSER() {
        User user = new User("role@test.com", "hash123", "Role", "Default", "enc_ssn_role");

        assertEquals(Role.USER, user.getRole());

        em.persist(user);
        em.flush();
        em.clear();

        User found = em.find(User.class, user.getUserId());
        assertEquals(Role.USER, found.getRole());
    }

    @Test
    void getRole_sixArgConstructorWithAdmin_persistsAdmin() {
        User user = new User("admin@test.com", "hash123", "Admin", "User", "enc_ssn_admin", Role.ADMIN);

        assertEquals(Role.ADMIN, user.getRole());

        em.persist(user);
        em.flush();
        em.clear();

        User found = em.find(User.class, user.getUserId());
        assertEquals(Role.ADMIN, found.getRole());
    }
}