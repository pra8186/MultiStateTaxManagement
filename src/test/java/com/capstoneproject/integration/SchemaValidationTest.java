//package com.capstoneproject.integration;
//
//import com.capstoneproject.util.FlywayUtil;
//import io.github.cdimascio.dotenv.Dotenv;
//import jakarta.persistence.EntityManager;
//import jakarta.persistence.EntityManagerFactory;
//import jakarta.persistence.Persistence;
//import org.junit.jupiter.api.AfterAll;
//import org.junit.jupiter.api.BeforeAll;
//import org.junit.jupiter.api.Tag;
//import org.junit.jupiter.api.Test;
//
//import java.util.HashMap;
//import java.util.Map;
//
//import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
//import static org.junit.jupiter.api.Assertions.assertNotNull;
//import static org.junit.jupiter.api.Assertions.assertTrue;
//
//@Tag("integration")
//class SchemaValidationTest {
//
//    private static Dotenv dotenv;
//
//    @BeforeAll
//    static void setUp() {
//        dotenv = Dotenv.load();
//        FlywayUtil.clean();
//        FlywayUtil.migrate();
//    }
//
//    @AfterAll
//    static void tearDown() {
//        FlywayUtil.clean();
//    }
//
//    private Map<String, String> buildOverrides() {
//        Map<String, String> overrides = new HashMap<>();
//        overrides.put("jakarta.persistence.jdbc.url", dotenv.get("DB_URL"));
//        overrides.put("jakarta.persistence.jdbc.user", dotenv.get("DB_USER"));
//        overrides.put("jakarta.persistence.jdbc.password", dotenv.get("DB_PASSWORD"));
//        return overrides;
//    }
//
//    @Test
//    void testFlywayMigrationSucceeds() {
//        assertDoesNotThrow(FlywayUtil::migrate, "Flyway migration should succeed without exceptions");
//    }
//
//    @Test
//    void testHibernateSchemaValidation() {
//        EntityManagerFactory emf = null;
//        try {
//            emf = Persistence.createEntityManagerFactory("capstoneproject", buildOverrides());
//            assertNotNull(emf, "EntityManagerFactory should be created successfully, proving all entities match the database schema");
//        } finally {
//            if (emf != null && emf.isOpen()) {
//                emf.close();
//            }
//        }
//    }
//
//    @Test
//    void testHikariCPConnectionPool() {
//        EntityManagerFactory emf = null;
//        EntityManager em = null;
//        try {
//            emf = Persistence.createEntityManagerFactory("capstoneproject", buildOverrides());
//            em = emf.createEntityManager();
//            Object result = em.createNativeQuery("SELECT 1").getSingleResult();
//            assertNotNull(result, "HikariCP connection pool should execute queries successfully");
//        } finally {
//            if (em != null && em.isOpen()) {
//                em.close();
//            }
//            if (emf != null && emf.isOpen()) {
//                emf.close();
//            }
//        }
//    }
//
//    @Test
//    void testAllEntitiesQueryable() {
//        EntityManagerFactory emf = null;
//        EntityManager em = null;
//        try {
//            emf = Persistence.createEntityManagerFactory("capstoneproject", buildOverrides());
//            em = emf.createEntityManager();
//            final EntityManager entityManager = em;
//
//            assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(s) FROM State s").getSingleResult(),
//                    "State entity should map to states table");
//            assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(u) FROM User u").getSingleResult(),
//                    "User entity should map to users table");
//            assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(ur) FROM UserRelationship ur").getSingleResult(),
//                    "UserRelationship entity should map to user_relationships table");
//            assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(tp) FROM TaxProfile tp").getSingleResult(),
//                    "TaxProfile entity should map to tax_profiles table");
//            assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(w) FROM WorkDayEntry w").getSingleResult(),
//                    "WorkDayEntry entity should map to work_day_entries table");
//            assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(r) FROM StateTaxRule r").getSingleResult(),
//                    "StateTaxRule entity should map to state_tax_rules table");
//            assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(b) FROM StateTaxBracket b").getSingleResult(),
//                    "StateTaxBracket entity should map to state_tax_brackets table");
//            assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(d) FROM StateStandardDeduction d").getSingleResult(),
//                    "StateStandardDeduction entity should map to state_standard_deductions table");
//            assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(ra) FROM ReciprocityAgreement ra").getSingleResult(),
//                    "ReciprocityAgreement entity should map to reciprocity_agreements table");
//            assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(f) FROM FederalTaxBracket f").getSingleResult(),
//                    "FederalTaxBracket entity should map to federal_tax_brackets table");
//        } finally {
//            if (em != null && em.isOpen()) {
//                em.close();
//            }
//            if (emf != null && emf.isOpen()) {
//                emf.close();
//            }
//        }
//    }
//
//    @Test
//    void testConnectionPoolProperties() {
//        EntityManagerFactory emf = null;
//        EntityManager em = null;
//        try {
//            emf = Persistence.createEntityManagerFactory("capstoneproject", buildOverrides());
//            em = emf.createEntityManager();
//            Object result = em.createNativeQuery(
//                    "SELECT COUNT(*) FROM pg_stat_activity WHERE datname = current_database()")
//                    .getSingleResult();
//            assertNotNull(result, "Should be able to query connection pool activity");
//            assertTrue(((Number) result).longValue() > 0,
//                    "There should be at least one active connection from HikariCP pool");
//        } finally {
//            if (em != null && em.isOpen()) {
//                em.close();
//            }
//            if (emf != null && emf.isOpen()) {
//                emf.close();
//            }
//        }
//    }
//}
package com.capstoneproject.integration;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "app.tax-overview-cli.enabled=false")
@Tag("integration")
class SchemaValidationTest {

    @Autowired
    private EntityManager entityManager;

    @Test
    void testHibernateSchemaValidation() {
        assertNotNull(entityManager,
                "EntityManager should be created successfully, proving all entities match the database schema");
    }

    @Test
    void testAllEntitiesQueryable() {
        assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(s) FROM State s").getSingleResult(),
                "State entity should map to states table");
        assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(u) FROM User u").getSingleResult(),
                "User entity should map to users table");
        assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(ur) FROM UserRelationship ur").getSingleResult(),
                "UserRelationship entity should map to user_relationships table");
        assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(tp) FROM TaxProfile tp").getSingleResult(),
                "TaxProfile entity should map to tax_profiles table");
        assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(w) FROM WorkDayEntry w").getSingleResult(),
                "WorkDayEntry entity should map to work_day_entries table");
        assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(r) FROM StateTaxRule r").getSingleResult(),
                "StateTaxRule entity should map to state_tax_rules table");
        assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(b) FROM StateTaxBracket b").getSingleResult(),
                "StateTaxBracket entity should map to state_tax_brackets table");
        assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(d) FROM StateStandardDeduction d").getSingleResult(),
                "StateStandardDeduction entity should map to state_standard_deductions table");
        assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(ra) FROM ReciprocityAgreement ra").getSingleResult(),
                "ReciprocityAgreement entity should map to reciprocity_agreements table");
        assertDoesNotThrow(() -> entityManager.createQuery("SELECT COUNT(f) FROM FederalTaxBracket f").getSingleResult(),
                "FederalTaxBracket entity should map to federal_tax_brackets table");
    }

    @Test
    void testConnectionPoolIsActive() {
        Object result = entityManager.createNativeQuery("SELECT 1").getSingleResult();
        assertNotNull(result, "Connection pool should execute queries successfully");
    }
}
