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
