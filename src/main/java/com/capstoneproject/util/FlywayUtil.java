package com.capstoneproject.util;

import io.github.cdimascio.dotenv.Dotenv;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfoService;

public final class FlywayUtil {

    private FlywayUtil() {
    }

    public static void migrate() {
        try {
            Dotenv dotenv = Dotenv.load();
            Flyway flyway = Flyway.configure()
                    .dataSource(
                            dotenv.get("DB_URL"),
                            dotenv.get("DB_USER"),
                            dotenv.get("DB_PASSWORD"))
                    .locations("classpath:db/migration")
                    .load();
            flyway.migrate();
        } catch (Exception e) {
            throw new RuntimeException("Flyway migration failed: " + e.getMessage(), e);
        }
    }

    public static void clean() {
        try {
            Dotenv dotenv = Dotenv.load();
            Flyway flyway = Flyway.configure()
                    .dataSource(
                            dotenv.get("DB_URL"),
                            dotenv.get("DB_USER"),
                            dotenv.get("DB_PASSWORD"))
                    .locations("classpath:db/migration")
                    .cleanDisabled(false)
                    .load();
            flyway.clean();
        } catch (Exception e) {
            throw new RuntimeException("Flyway clean failed: " + e.getMessage(), e);
        }
    }

    public static MigrationInfoService info() {
        try {
            Dotenv dotenv = Dotenv.load();
            Flyway flyway = Flyway.configure()
                    .dataSource(
                            dotenv.get("DB_URL"),
                            dotenv.get("DB_USER"),
                            dotenv.get("DB_PASSWORD"))
                    .locations("classpath:db/migration")
                    .load();
            return flyway.info();
        } catch (Exception e) {
            throw new RuntimeException("Flyway info failed: " + e.getMessage(), e);
        }
    }
}