package com.capstoneproject.util;

import io.github.cdimascio.dotenv.Dotenv;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.util.HashMap;
import java.util.Map;

public final class JpaUtil {

    private static final EntityManagerFactory ENTITY_MANAGER_FACTORY;

    static {
        try {
            Dotenv dotenv = Dotenv.load();
            Map<String, String> overrides = new HashMap<>();
            overrides.put("jakarta.persistence.jdbc.url", dotenv.get("DB_URL"));
            overrides.put("jakarta.persistence.jdbc.user", dotenv.get("DB_USER"));
            overrides.put("jakarta.persistence.jdbc.password", dotenv.get("DB_PASSWORD"));
            ENTITY_MANAGER_FACTORY = Persistence.createEntityManagerFactory("capstoneproject", overrides);
        } catch (Exception e) {
            throw new ExceptionInInitializerError("Failed to initialize EntityManagerFactory. Check .env file: " + e.getMessage());
        }
    }

    private JpaUtil() {
    }

    public static EntityManager getEntityManager() {
        return ENTITY_MANAGER_FACTORY.createEntityManager();
    }

    public static void shutdown() {
        if (ENTITY_MANAGER_FACTORY != null && ENTITY_MANAGER_FACTORY.isOpen()) {
            ENTITY_MANAGER_FACTORY.close();
        }
    }
}