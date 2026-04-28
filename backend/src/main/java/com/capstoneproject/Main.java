package com.capstoneproject;

import com.capstoneproject.exception.DataNotFoundException;
import com.capstoneproject.service.TaxFilingPrepService;
import com.capstoneproject.service.UserTaxOverviewDisplayService;
import jakarta.persistence.PersistenceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Scanner;

@Component
@Profile("console")
public class Main implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private static final String USER_ID_PROMPT = "Please enter the User UUID to generate the report: ";

    private final UserTaxOverviewDisplayService userTaxOverviewDisplayService;
    private final TaxFilingPrepService taxFilingPrepService;
    private final Clock clock;

    public Main(UserTaxOverviewDisplayService userTaxOverviewDisplayService,
                TaxFilingPrepService taxFilingPrepService,
                ObjectProvider<Clock> clockProvider) {
        this.userTaxOverviewDisplayService = userTaxOverviewDisplayService;
        this.taxFilingPrepService = taxFilingPrepService;
        this.clock = clockProvider.getIfAvailable(() -> Clock.systemDefaultZone());
    }

    @Override
    public void run(String... args) {
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            printHeader();
            while (true) {
                printMenu();
                System.out.print("Enter choice: ");
                System.out.flush();
                if (!scanner.hasNextLine()) {
                    log.warn("No input available; exiting console CLI.");
                    return;
                }
                String choice = scanner.nextLine().trim();
                switch (choice) {
                    case "1" -> runTaxOverviewCli(scanner);
                    case "2" -> runIncomeAllocationReportCli(scanner);
                    case "3" -> runTaxLiabilitySummaryCli(scanner);
                    case "4", "q", "Q", "exit", "quit" -> {
                        System.out.println("Goodbye.");
                        return;
                    }
                    default -> log.warn("Unknown option: {}", choice);
                }
                System.out.println();
            }
        } catch (Exception ex) {
            log.error("Console CLI failed before or while reading input", ex);
        }
    }

    private void printHeader() {
        int taxYear = LocalDate.now(clock).getYear();
        System.out.println("================================================================");
        System.out.println("            FIVEFOLD TAX ASSISTANT — Console Reports            ");
        System.out.println("================================================================");
        System.out.println("  Tax year: " + taxYear);
        System.out.println("  Generate tax reports for a registered user.");
        System.out.println("================================================================");
    }

    private void printMenu() {
        System.out.println("Select an option:");
        System.out.println("  1) Tax profile overview");
        System.out.println("  2) State-wise income allocation report (current tax year)");
        System.out.println("  3) Tax liability summary (current tax year)");
        System.out.println("  4) Exit");
    }

    /**
     * Invokes the overview service and maps known exceptions from the service / repository stack to logs.
     */
    private void runTaxOverviewCli(Scanner scanner) {
        String rawUserId = readUserId(scanner, "tax overview");
        if (rawUserId == null) {
            return;
        }
        try {
            userTaxOverviewDisplayService.displayUserTaxOverviewFromInput(rawUserId);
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

    private void runIncomeAllocationReportCli(Scanner scanner) {
        String rawUserId = readUserId(scanner, "income allocation report");
        if (rawUserId == null) {
            return;
        }
        try {
            taxFilingPrepService.displayIncomeAllocationReportFromInput(rawUserId);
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

    private void runTaxLiabilitySummaryCli(Scanner scanner) {
        String rawUserId = readUserId(scanner, "tax liability summary");
        if (rawUserId == null) {
            return;
        }
        try {
            taxFilingPrepService.displayTaxLiabilitySummaryFromInput(rawUserId);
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

    private String readUserId(Scanner scanner, String contextLabel) {
        System.out.print(USER_ID_PROMPT);
        System.out.flush();
        if (!scanner.hasNextLine()) {
            log.warn("No user id provided; skipping {}.", contextLabel);
            return null;
        }
        return scanner.nextLine();
    }
}