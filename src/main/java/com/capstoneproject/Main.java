package com.capstoneproject;

import com.capstoneproject.exception.DataNotFoundException;
import com.capstoneproject.service.UserTaxOverviewDisplayService;
import jakarta.persistence.PersistenceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Scanner;

@Component
@Profile("console")
public class Main implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private final UserTaxOverviewDisplayService userTaxOverviewDisplayService;

    public Main(UserTaxOverviewDisplayService userTaxOverviewDisplayService) {
        this.userTaxOverviewDisplayService = userTaxOverviewDisplayService;
    }
    @Override
    public void run(String... args) {
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            System.out.print("Enter user UUID for tax overview (current calendar year): ");
            System.out.flush();
            if (!scanner.hasNextLine()) {
                log.warn("No input available; skipping tax overview CLI.");
                return;
            }
            String line = scanner.nextLine();
            runTaxOverviewCli(line);
        } catch (Exception ex) {
            log.error("Tax overview CLI failed before or while reading input", ex);
        }
    }

    /**
     * Invokes the overview service and maps known exceptions from the service / repository stack to logs.
     */
    private void runTaxOverviewCli(String line) {
        try {
            userTaxOverviewDisplayService.displayUserTaxOverviewFromInput(line);
        } catch (DataNotFoundException ex) {
            log.warn("Tax data not found: {}", ex.getMessage());
        } catch (PersistenceException ex) {
            log.error("Database / persistence error: {}", ex.getMessage(), ex);
        } catch (IllegalArgumentException ex) {
            log.warn("Invalid argument: {}", ex.getMessage());
        } catch (RuntimeException ex) {
            log.error("Service or runtime error: {}", ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error("Unexpected checked error: {}", ex.getMessage(), ex);
        }
    }
}
