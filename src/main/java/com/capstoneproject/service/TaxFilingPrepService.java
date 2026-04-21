package com.capstoneproject.service;

import com.capstoneproject.dto.FederalTaxDetail;
import com.capstoneproject.dto.ReciprocityCreditDetail;
import com.capstoneproject.dto.StateTaxDetail;
import com.capstoneproject.dto.TaxComputationResult;
import com.capstoneproject.dto.TaxFilingPrepFederalBracketRow;
import com.capstoneproject.dto.TaxFilingPrepProfileRow;
import com.capstoneproject.dto.TaxFilingPrepReciprocityRow;
import com.capstoneproject.dto.TaxFilingPrepSalaryAllocationRow;
import com.capstoneproject.dto.TaxFilingPrepStateTaxRow;
import com.capstoneproject.exception.DataNotFoundException;
import com.capstoneproject.repository.BaseRepository;
import com.capstoneproject.utility.Tableformatter;
import jakarta.persistence.PersistenceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.text.NumberFormat;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Produces tax-filing-preparation console reports (state-wise salary allocation and
 * tax liability summary) for a given user and the current tax year. Loads the user's
 * tax profile using native SQL via {@link BaseRepository} and delegates tax math to
 * {@link TaxComputationService}.
 */
@Service
public class TaxFilingPrepService {

    private static final Logger logger = LoggerFactory.getLogger(TaxFilingPrepService.class);

    private static final int PERCENT_SCALE = 2;
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final BigDecimal HUNDRED_PERCENT = new BigDecimal("100.00");

    /** Columns: profile_id */
    private static final String SQL_PROFILE_ID_BY_USER_YEAR = """
            SELECT profile_id
            FROM tax_profiles
            WHERE user_id = ?1 AND tax_year = ?2
            LIMIT 1
            """;

    private static final int COL_TAX_PROFILE_ID = 0;

    private final BaseRepository<?> baseRepository;
    private final TaxComputationService taxComputationService;
    private final Clock clock;

    public TaxFilingPrepService(BaseRepository<?> baseRepository,
                                TaxComputationService taxComputationService,
                                ObjectProvider<Clock> clockProvider) {
        this.baseRepository = Objects.requireNonNull(baseRepository, "baseRepository must not be null");
        this.taxComputationService = Objects.requireNonNull(taxComputationService, "taxComputationService must not be null");
        Objects.requireNonNull(clockProvider, "clockProvider must not be null");
        this.clock = clockProvider.getIfAvailable(() -> Clock.systemDefaultZone());
    }

    // ---------------------------------------------------------------------
    // Option 2: State-wise income allocation report
    // ---------------------------------------------------------------------

    /**
     * Parses {@code rawUserId} as a UUID and delegates to {@link #displayIncomeAllocationReport(UUID)}.
     * Blank or malformed values produce {@link DataNotFoundException} or {@link IllegalArgumentException}.
     */
    @Transactional(readOnly = true)
    public void displayIncomeAllocationReportFromInput(String rawUserId) {
        UUID userId = parseUserId(rawUserId);
        displayIncomeAllocationReport(userId);
    }

    /**
     * Resolves the tax year from the current date ({@link #clock}), loads the user's profile
     * for that year, invokes {@link TaxComputationService#computeTax(UUID)} and prints a
     * profile section and a state-wise salary allocation table to {@link System#out}.
     */
    @Transactional(readOnly = true)
    public void displayIncomeAllocationReport(UUID userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId must not be null");
        }
        int taxYear = LocalDate.now(clock).getYear();
        logger.info("Building income allocation report for user {} taxYear {}", userId, taxYear);

        try {
            UUID profileId = resolveProfileId(userId, taxYear);
            TaxComputationResult result = taxComputationService.computeTax(profileId);
            printProfileSection(result);
            printSalaryAllocationSection(result);
        } catch (PersistenceException ex) {
            logger.error("Database error while building income allocation report for user {}", userId, ex);
            throw ex;
        }
    }

    // ---------------------------------------------------------------------
    // Option 3: Tax liability summary
    // ---------------------------------------------------------------------

    /**
     * Parses {@code rawUserId} as a UUID and delegates to {@link #displayTaxLiabilitySummary(UUID)}.
     */
    @Transactional(readOnly = true)
    public void displayTaxLiabilitySummaryFromInput(String rawUserId) {
        UUID userId = parseUserId(rawUserId);
        displayTaxLiabilitySummary(userId);
    }

    /**
     * Resolves the tax year from the current date ({@link #clock}), loads the user's profile
     * for that year, invokes {@link TaxComputationService#computeTax(UUID)} and prints the
     * tax liability summary (overview, federal bracket breakdown, per-state tax summary,
     * and reciprocity credits) to {@link System#out}.
     */
    @Transactional(readOnly = true)
    public void displayTaxLiabilitySummary(UUID userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId must not be null");
        }
        int taxYear = LocalDate.now(clock).getYear();
        logger.info("Building tax liability summary for user {} taxYear {}", userId, taxYear);

        try {
            UUID profileId = resolveProfileId(userId, taxYear);
            TaxComputationResult result = taxComputationService.computeTax(profileId);
            printLiabilityOverviewSection(result);
            printFederalBracketSection(result);
            printStateTaxSummarySection(result);
            printReciprocityCreditsSection(result);
        } catch (PersistenceException ex) {
            logger.error("Database error while building tax liability summary for user {}", userId, ex);
            throw ex;
        }
    }

    // ---------------------------------------------------------------------
    // Profile resolution
    // ---------------------------------------------------------------------

    private UUID resolveProfileId(UUID userId, int taxYear) {
        Optional<Object[]> row = baseRepository.selectNativeSingle(
                SQL_PROFILE_ID_BY_USER_YEAR,
                userId,
                taxYear);
        if (row.isEmpty()) {
            throw new DataNotFoundException(
                    "No tax profile for user " + userId + " and tax year " + taxYear);
        }
        return readUuid(row.get(), COL_TAX_PROFILE_ID);
    }

    private UUID parseUserId(String rawUserId) {
        if (rawUserId == null || rawUserId.isBlank()) {
            throw new DataNotFoundException("User id is required");
        }
        String trimmed = rawUserId.trim();
        try {
            return UUID.fromString(trimmed);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid user id; expected a UUID: " + trimmed, ex);
        }
    }

    // ---------------------------------------------------------------------
    // Printers — income allocation report
    // ---------------------------------------------------------------------

    private void printProfileSection(TaxComputationResult result) {
        System.out.println();
        System.out.println("== USER PROFILE ==");
        TaxFilingPrepProfileRow row = new TaxFilingPrepProfileRow(
                result.profileId().toString(),
                Integer.toString(result.taxYear()),
                result.filingStatus(),
                result.homeStateCode(),
                Integer.toString(result.dependentCount()));
        List<Tableformatter.Column<TaxFilingPrepProfileRow>> cols = List.of(
                new Tableformatter.Column<>("PROFILE_ID", 38, TaxFilingPrepProfileRow::profileId),
                new Tableformatter.Column<>("TAX_YEAR", 10, TaxFilingPrepProfileRow::taxYear),
                new Tableformatter.Column<>("FILING_STATUS", 16, TaxFilingPrepProfileRow::filingStatus),
                new Tableformatter.Column<>("HOME_STATE", 12, TaxFilingPrepProfileRow::homeState),
                new Tableformatter.Column<>("DEPENDENTS", 12, TaxFilingPrepProfileRow::dependentCount));
        Tableformatter.print(List.of(row), cols);
    }

    private void printSalaryAllocationSection(TaxComputationResult result) {
        System.out.println();
        System.out.println("== STATE-WISE SALARY ALLOCATION ==");
        List<TaxFilingPrepSalaryAllocationRow> rows = buildSalaryAllocationRows(result);
        List<Tableformatter.Column<TaxFilingPrepSalaryAllocationRow>> cols = List.of(
                new Tableformatter.Column<>("STATE", 6, TaxFilingPrepSalaryAllocationRow::stateCode),
                new Tableformatter.Column<>("STATE_NAME", 18, TaxFilingPrepSalaryAllocationRow::stateName),
                new Tableformatter.Column<>("DAYS", 8, TaxFilingPrepSalaryAllocationRow::days),
                new Tableformatter.Column<>("DAYS_%", 10, TaxFilingPrepSalaryAllocationRow::daysPercent),
                new Tableformatter.Column<>("ALLOCATED_INCOME", 18, TaxFilingPrepSalaryAllocationRow::allocatedIncome),
                new Tableformatter.Column<>("INCOME_%", 10, TaxFilingPrepSalaryAllocationRow::incomePercent));
        Tableformatter.print(rows, cols);
    }

    private List<TaxFilingPrepSalaryAllocationRow> buildSalaryAllocationRows(TaxComputationResult result) {
        List<StateTaxDetail> states = result.states();
        if (states == null || states.isEmpty()) {
            return List.of();
        }
        long totalDays = 0L;
        for (StateTaxDetail s : states) {
            totalDays += s.daysWorked();
        }
        BigDecimal totalIncome = result.totalGrossIncome() != null ? result.totalGrossIncome() : BigDecimal.ZERO;

        List<BigDecimal> rawDaysPct = new ArrayList<>(states.size());
        List<BigDecimal> rawIncomePct = new ArrayList<>(states.size());
        for (StateTaxDetail s : states) {
            rawDaysPct.add(totalDays > 0
                    ? BigDecimal.valueOf(s.daysWorked())
                            .multiply(ONE_HUNDRED)
                            .divide(BigDecimal.valueOf(totalDays), PERCENT_SCALE, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(PERCENT_SCALE, RoundingMode.HALF_UP));
            BigDecimal income = s.stateIncome() != null ? s.stateIncome() : BigDecimal.ZERO;
            rawIncomePct.add(totalIncome.compareTo(BigDecimal.ZERO) > 0
                    ? income.multiply(ONE_HUNDRED).divide(totalIncome, PERCENT_SCALE, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(PERCENT_SCALE, RoundingMode.HALF_UP));
        }
        List<BigDecimal> adjustedDaysPct = adjustToHundred(rawDaysPct);
        List<BigDecimal> adjustedIncomePct = adjustToHundred(rawIncomePct);

        List<TaxFilingPrepSalaryAllocationRow> rows = new ArrayList<>(states.size() + 1);
        for (int i = 0; i < states.size(); i++) {
            StateTaxDetail s = states.get(i);
            rows.add(new TaxFilingPrepSalaryAllocationRow(
                    s.stateCode(),
                    s.stateName(),
                    Long.toString(s.daysWorked()),
                    formatPercent(adjustedDaysPct.get(i)),
                    formatCurrency(s.stateIncome()),
                    formatPercent(adjustedIncomePct.get(i))));
        }
        rows.add(new TaxFilingPrepSalaryAllocationRow(
                "TOTAL",
                "",
                Long.toString(totalDays),
                formatPercent(HUNDRED_PERCENT),
                formatCurrency(totalIncome),
                formatPercent(HUNDRED_PERCENT)));
        return rows;
    }

    // ---------------------------------------------------------------------
    // Printers — tax liability summary
    // ---------------------------------------------------------------------

    private void printLiabilityOverviewSection(TaxComputationResult result) {
        System.out.println();
        System.out.println("== TAX LIABILITY — OVERVIEW ==");
        FederalTaxDetail federal = result.federal();
        BigDecimal federalTax = federal != null ? federal.totalFederalTax() : BigDecimal.ZERO;
        System.out.println("Total gross income:        " + formatCurrency(result.totalGrossIncome()));
        System.out.println("Federal tax:               " + formatCurrency(federalTax));
        System.out.println("State tax (after credits): " + formatCurrency(result.totalStateTaxAfterCredits()));
        System.out.println("Reciprocity credits:       " + formatCurrency(result.totalReciprocityCredits()));
        System.out.println("Total tax owed:            " + formatCurrency(result.totalTax()));
        System.out.println("Overall effective rate:    " + formatPercent(toPercent(result.overallEffectiveRate())));
    }

    private void printFederalBracketSection(TaxComputationResult result) {
        System.out.println();
        System.out.println("== FEDERAL TAX BREAKDOWN ==");
        FederalTaxDetail federal = result.federal();
        if (federal == null || federal.brackets() == null || federal.brackets().isEmpty()) {
            System.out.println("Federal tax: " + formatCurrency(federal != null ? federal.totalFederalTax() : BigDecimal.ZERO)
                    + " (effective rate " + formatPercent(toPercent(federal != null ? federal.effectiveRate() : BigDecimal.ZERO)) + ")");
            return;
        }
        List<TaxFilingPrepFederalBracketRow> rows = new ArrayList<>(federal.brackets().size() + 1);
        for (FederalTaxDetail.BracketDetail b : federal.brackets()) {
            rows.add(new TaxFilingPrepFederalBracketRow(
                    formatCurrency(b.rangeMin()) + " - " + formatCurrency(b.rangeMax()),
                    formatPercent(toPercent(b.rate())),
                    formatCurrency(b.taxableInBracket()),
                    formatCurrency(b.taxForBracket())));
        }
        rows.add(new TaxFilingPrepFederalBracketRow(
                "TOTAL",
                formatPercent(toPercent(federal.effectiveRate())),
                formatCurrency(federal.grossIncome()),
                formatCurrency(federal.totalFederalTax())));
        List<Tableformatter.Column<TaxFilingPrepFederalBracketRow>> cols = List.of(
                new Tableformatter.Column<>("BRACKET_RANGE", 30, TaxFilingPrepFederalBracketRow::bracketRange),
                new Tableformatter.Column<>("RATE", 10, TaxFilingPrepFederalBracketRow::rate),
                new Tableformatter.Column<>("TAXABLE_IN_BRACKET", 20, TaxFilingPrepFederalBracketRow::taxableInBracket),
                new Tableformatter.Column<>("TAX_FOR_BRACKET", 18, TaxFilingPrepFederalBracketRow::taxForBracket));
        Tableformatter.print(rows, cols);
    }

    private void printStateTaxSummarySection(TaxComputationResult result) {
        System.out.println();
        System.out.println("== STATE TAX SUMMARY ==");
        List<StateTaxDetail> states = result.states();
        if (states == null || states.isEmpty()) {
            Tableformatter.print(List.<TaxFilingPrepStateTaxRow>of(), stateTaxColumns());
            return;
        }
        List<TaxFilingPrepStateTaxRow> rows = new ArrayList<>(states.size() + 1);
        BigDecimal totalTaxable = BigDecimal.ZERO;
        for (StateTaxDetail s : states) {
            BigDecimal taxable = s.taxableIncome() != null ? s.taxableIncome() : BigDecimal.ZERO;
            totalTaxable = totalTaxable.add(taxable);
            rows.add(new TaxFilingPrepStateTaxRow(
                    s.stateCode(),
                    s.stateName(),
                    formatCurrency(taxable),
                    formatCurrency(s.stateTaxBeforeCredits()),
                    formatCurrency(s.reciprocityCredit()),
                    formatCurrency(s.stateTaxAfterCredits()),
                    formatPercent(toPercent(s.effectiveRate()))));
        }
        BigDecimal totalBefore = result.totalStateTaxBeforeCredits() != null ? result.totalStateTaxBeforeCredits() : BigDecimal.ZERO;
        BigDecimal totalCredits = result.totalReciprocityCredits() != null ? result.totalReciprocityCredits() : BigDecimal.ZERO;
        BigDecimal totalAfter = result.totalStateTaxAfterCredits() != null ? result.totalStateTaxAfterCredits() : BigDecimal.ZERO;
        BigDecimal overallStateRate = totalTaxable.compareTo(BigDecimal.ZERO) > 0
                ? totalAfter.multiply(ONE_HUNDRED).divide(totalTaxable, PERCENT_SCALE, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(PERCENT_SCALE, RoundingMode.HALF_UP);
        rows.add(new TaxFilingPrepStateTaxRow(
                "TOTAL",
                "",
                formatCurrency(totalTaxable),
                formatCurrency(totalBefore),
                formatCurrency(totalCredits),
                formatCurrency(totalAfter),
                formatPercent(overallStateRate)));
        Tableformatter.print(rows, stateTaxColumns());
    }

    private static List<Tableformatter.Column<TaxFilingPrepStateTaxRow>> stateTaxColumns() {
        return List.of(
                new Tableformatter.Column<>("STATE", 6, TaxFilingPrepStateTaxRow::stateCode),
                new Tableformatter.Column<>("STATE_NAME", 14, TaxFilingPrepStateTaxRow::stateName),
                new Tableformatter.Column<>("TAXABLE_INCOME", 16, TaxFilingPrepStateTaxRow::taxableIncome),
                new Tableformatter.Column<>("TAX_BEFORE_CREDITS", 20, TaxFilingPrepStateTaxRow::taxBeforeCredits),
                new Tableformatter.Column<>("RECIPROCITY_CREDIT", 20, TaxFilingPrepStateTaxRow::reciprocityCredit),
                new Tableformatter.Column<>("TAX_AFTER_CREDITS", 20, TaxFilingPrepStateTaxRow::taxAfterCredits),
                new Tableformatter.Column<>("EFFECTIVE_RATE", 16, TaxFilingPrepStateTaxRow::effectiveRate));
    }

    private void printReciprocityCreditsSection(TaxComputationResult result) {
        List<ReciprocityCreditDetail> credits = result.reciprocityCredits();
        if (credits == null || credits.isEmpty()) {
            return;
        }
        System.out.println();
        System.out.println("== RECIPROCITY CREDITS APPLIED ==");
        List<TaxFilingPrepReciprocityRow> rows = new ArrayList<>(credits.size());
        for (ReciprocityCreditDetail c : credits) {
            rows.add(new TaxFilingPrepReciprocityRow(
                    c.homeStateCode(),
                    c.workStateCode(),
                    c.creditType(),
                    formatCurrency(c.taxPaidToWorkState()),
                    formatCurrency(c.creditAmount())));
        }
        List<Tableformatter.Column<TaxFilingPrepReciprocityRow>> cols = List.of(
                new Tableformatter.Column<>("HOME_STATE", 12, TaxFilingPrepReciprocityRow::homeState),
                new Tableformatter.Column<>("WORK_STATE", 12, TaxFilingPrepReciprocityRow::workState),
                new Tableformatter.Column<>("CREDIT_TYPE", 14, TaxFilingPrepReciprocityRow::creditType),
                new Tableformatter.Column<>("TAX_PAID_TO_WORK_STATE", 24, TaxFilingPrepReciprocityRow::taxPaidToWorkState),
                new Tableformatter.Column<>("CREDIT_AMOUNT", 18, TaxFilingPrepReciprocityRow::creditAmount));
        Tableformatter.print(rows, cols);
    }

    // ---------------------------------------------------------------------
    // Formatting helpers
    // ---------------------------------------------------------------------

    static String formatCurrency(BigDecimal amount) {
        BigDecimal value = amount != null ? amount : BigDecimal.ZERO;
        return NumberFormat.getCurrencyInstance(Locale.US).format(value);
    }

    static String formatPercent(BigDecimal percentValue) {
        BigDecimal value = percentValue != null ? percentValue : BigDecimal.ZERO;
        return value.setScale(PERCENT_SCALE, RoundingMode.HALF_UP).toPlainString() + "%";
    }

    static BigDecimal toPercent(BigDecimal fraction) {
        if (fraction == null) {
            return BigDecimal.ZERO.setScale(PERCENT_SCALE, RoundingMode.HALF_UP);
        }
        return fraction.multiply(ONE_HUNDRED).setScale(PERCENT_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Adjusts the last non-zero value so rounded percentages sum to exactly 100.00.
     * Inputs are expected to already be scaled to {@link #PERCENT_SCALE}.
     */
    static List<BigDecimal> adjustToHundred(List<BigDecimal> values) {
        List<BigDecimal> copy = new ArrayList<>(values.size());
        BigDecimal sum = BigDecimal.ZERO.setScale(PERCENT_SCALE, RoundingMode.HALF_UP);
        for (BigDecimal v : values) {
            BigDecimal scaled = (v != null ? v : BigDecimal.ZERO).setScale(PERCENT_SCALE, RoundingMode.HALF_UP);
            copy.add(scaled);
            sum = sum.add(scaled);
        }
        BigDecimal diff = HUNDRED_PERCENT.subtract(sum);
        if (diff.compareTo(BigDecimal.ZERO) == 0 || copy.isEmpty()) {
            return copy;
        }
        int adjustIndex = -1;
        BigDecimal largest = BigDecimal.valueOf(-1);
        for (int i = 0; i < copy.size(); i++) {
            if (copy.get(i).compareTo(largest) > 0) {
                largest = copy.get(i);
                adjustIndex = i;
            }
        }
        if (adjustIndex >= 0) {
            copy.set(adjustIndex, copy.get(adjustIndex).add(diff));
        }
        return copy;
    }

    private static UUID readUuid(Object[] row, int index) {
        if (row == null) {
            throw new IllegalArgumentException("result row must not be null");
        }
        if (index < 0 || index >= row.length) {
            throw new IllegalArgumentException("column index out of bounds: " + index);
        }
        Object value = row[index];
        if (value == null) {
            throw new IllegalArgumentException("UUID column " + index + " is null");
        }
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof String s) {
            return UUID.fromString(s);
        }
        if (value instanceof byte[] bytes) {
            ByteBuffer bb = ByteBuffer.wrap(bytes);
            return new UUID(bb.getLong(), bb.getLong());
        }
        throw new IllegalArgumentException(
                "Cannot map column " + index + " to UUID; got " + value.getClass().getName());
    }
}