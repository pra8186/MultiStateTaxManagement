package com.capstoneproject.service;

import com.capstoneproject.dto.FederalTaxDetail;
import com.capstoneproject.dto.ReciprocityCreditDetail;
import com.capstoneproject.dto.StateTaxDetail;
import com.capstoneproject.dto.TaxComputationResult;
import com.capstoneproject.exception.DataNotFoundException;
import com.capstoneproject.exception.TaxProfileNotFoundException;
import com.capstoneproject.repository.BaseRepository;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaxFilingPrepServiceTest {

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PROFILE_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final int FIXED_YEAR = 2026;

    @Mock
    private BaseRepository<?> baseRepository;

    @Mock
    private TaxComputationService taxComputationService;

    @Mock
    private ObjectProvider<Clock> clockProvider;

    private TaxFilingPrepService service;
    private ByteArrayOutputStream capturedOut;
    private PrintStream originalOut;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-06-15T00:00:00Z"), ZoneOffset.UTC);
        when(clockProvider.getIfAvailable(any())).thenReturn(fixedClock);
        service = new TaxFilingPrepService(baseRepository, taxComputationService, clockProvider);

        originalOut = System.out;
        capturedOut = new ByteArrayOutputStream();
        System.setOut(new PrintStream(capturedOut, true, StandardCharsets.UTF_8));
    }

    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
    }

    private String output() {
        return capturedOut.toString(StandardCharsets.UTF_8);
    }

    // --- Input validation ---------------------------------------------------

    @Test
    void testIncomeAllocationFromInputThrowsOnNullUserId() {
        assertThrows(DataNotFoundException.class,
                () -> service.displayIncomeAllocationReportFromInput(null));
    }

    @Test
    void testIncomeAllocationFromInputThrowsOnBlankUserId() {
        assertThrows(DataNotFoundException.class,
                () -> service.displayIncomeAllocationReportFromInput("   "));
    }

    @Test
    void testIncomeAllocationFromInputThrowsOnMalformedUuid() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.displayIncomeAllocationReportFromInput("not-a-uuid"));
        assertTrue(ex.getMessage().contains("not-a-uuid"));
    }

    @Test
    void testTaxLiabilityFromInputThrowsOnBlankUserId() {
        assertThrows(DataNotFoundException.class,
                () -> service.displayTaxLiabilitySummaryFromInput(""));
    }

    @Test
    void testTaxLiabilityFromInputThrowsOnMalformedUuid() {
        assertThrows(IllegalArgumentException.class,
                () -> service.displayTaxLiabilitySummaryFromInput("zzz"));
    }

    @Test
    void testDisplayIncomeAllocationReportThrowsOnNullUserId() {
        assertThrows(IllegalArgumentException.class,
                () -> service.displayIncomeAllocationReport(null));
    }

    @Test
    void testDisplayTaxLiabilitySummaryThrowsOnNullUserId() {
        assertThrows(IllegalArgumentException.class,
                () -> service.displayTaxLiabilitySummary(null));
    }

    // --- Profile resolution -------------------------------------------------

    @Test
    void testIncomeAllocationThrowsWhenNoProfileForUserAndYear() {
        when(baseRepository.selectNativeSingle(any(String.class), eq(USER_ID), eq(FIXED_YEAR)))
                .thenReturn(Optional.empty());

        DataNotFoundException ex = assertThrows(DataNotFoundException.class,
                () -> service.displayIncomeAllocationReport(USER_ID));
        assertTrue(ex.getMessage().contains(USER_ID.toString()));
        assertTrue(ex.getMessage().contains(Integer.toString(FIXED_YEAR)));
    }

    @Test
    void testTaxLiabilitySummaryThrowsWhenNoProfileForUserAndYear() {
        when(baseRepository.selectNativeSingle(any(String.class), eq(USER_ID), eq(FIXED_YEAR)))
                .thenReturn(Optional.empty());

        assertThrows(DataNotFoundException.class,
                () -> service.displayTaxLiabilitySummary(USER_ID));
    }

    @Test
    void testIncomeAllocationPropagatesTaxComputationServiceException() {
        when(baseRepository.selectNativeSingle(any(String.class), eq(USER_ID), eq(FIXED_YEAR)))
                .thenReturn(Optional.of(new Object[]{PROFILE_ID}));
        when(taxComputationService.computeTax(PROFILE_ID))
                .thenThrow(new TaxProfileNotFoundException(PROFILE_ID));

        assertThrows(TaxProfileNotFoundException.class,
                () -> service.displayIncomeAllocationReport(USER_ID));
    }

    @Test
    void testIncomeAllocationRethrowsPersistenceException() {
        when(baseRepository.selectNativeSingle(any(String.class), eq(USER_ID), eq(FIXED_YEAR)))
                .thenThrow(new PersistenceException("db down"));

        assertThrows(PersistenceException.class,
                () -> service.displayIncomeAllocationReport(USER_ID));
    }

    // --- Income allocation report output ------------------------------------

    @Test
    void testIncomeAllocationPrintsProfileSectionHeaderAndFields() {
        stubTwoStateResult();

        service.displayIncomeAllocationReport(USER_ID);

        String out = output();
        assertTrue(out.contains("== USER PROFILE =="), out);
        assertTrue(out.contains(PROFILE_ID.toString()), out);
        assertTrue(out.contains("2025"), out);
        assertTrue(out.contains("SINGLE"), out);
        assertTrue(out.contains("VA"), out);
    }

    @Test
    void testIncomeAllocationPrintsAllocationSectionHeader() {
        stubTwoStateResult();

        service.displayIncomeAllocationReport(USER_ID);

        assertTrue(output().contains("== STATE-WISE SALARY ALLOCATION =="));
    }

    @Test
    void testIncomeAllocationPrintsPerStateRowsAndTotals() {
        stubTwoStateResult();

        service.displayIncomeAllocationReport(USER_ID);

        String out = output();
        assertTrue(out.contains("VA"), out);
        assertTrue(out.contains("Virginia"), out);
        assertTrue(out.contains("MD"), out);
        assertTrue(out.contains("Maryland"), out);
        assertTrue(out.contains("$80,000.00"), out);
        assertTrue(out.contains("$40,000.00"), out);
        assertTrue(out.contains("$120,000.00"), out);
        assertTrue(out.contains("TOTAL"), out);
        assertTrue(out.contains("100.00%"), out);
    }

    @Test
    void testIncomeAllocationHandlesSingleStateProfile() {
        TaxComputationResult result = singleStateResult();
        stubProfileAndComputation(result);

        service.displayIncomeAllocationReport(USER_ID);

        String out = output();
        assertTrue(out.contains("VA"), out);
        assertTrue(out.contains("$80,000.00"), out);
        assertTrue(out.contains("100.00%"), out);
    }

    @Test
    void testIncomeAllocationHandlesEmptyStatesList() {
        TaxComputationResult result = new TaxComputationResult(
                PROFILE_ID, 2025, "SINGLE", "VA", 0,
                BigDecimal.ZERO,
                new FederalTaxDetail(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, List.of()),
                List.of(),
                List.of(),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        stubProfileAndComputation(result);

        service.displayIncomeAllocationReport(USER_ID);

        String out = output();
        assertTrue(out.contains("== STATE-WISE SALARY ALLOCATION =="), out);
        assertTrue(out.contains("(no records)"), out);
    }

    // --- Tax liability summary output ---------------------------------------

    @Test
    void testTaxLiabilitySummaryPrintsOverviewHeadline() {
        stubTwoStateResult();

        service.displayTaxLiabilitySummary(USER_ID);

        String out = output();
        assertTrue(out.contains("== TAX LIABILITY — OVERVIEW =="), out);
        assertTrue(out.contains("Total gross income"), out);
        assertTrue(out.contains("$120,000.00"), out);
        assertTrue(out.contains("$21,842.50"), out);
        assertTrue(out.contains("$3,829.03"), out);
        assertTrue(out.contains("$1,581.50"), out);
        assertTrue(out.contains("$25,671.53"), out);
        assertTrue(out.contains("21.39%"), out);
    }

    @Test
    void testTaxLiabilitySummaryPrintsFederalBracketTable() {
        stubTwoStateResult();

        service.displayTaxLiabilitySummary(USER_ID);

        String out = output();
        assertTrue(out.contains("== FEDERAL TAX BREAKDOWN =="), out);
        assertTrue(out.contains("BRACKET_RANGE"), out);
        assertTrue(out.contains("10.00%"), out);
        assertTrue(out.contains("22.00%"), out);
        assertTrue(out.contains("$1,160.00"), out);
        assertTrue(out.contains("$11,742.50"), out);
        assertTrue(out.contains("TOTAL"), out);
    }

    @Test
    void testTaxLiabilitySummaryPrintsStateTaxTable() {
        stubTwoStateResult();

        service.displayTaxLiabilitySummary(USER_ID);

        String out = output();
        assertTrue(out.contains("== STATE TAX SUMMARY =="), out);
        assertTrue(out.contains("TAXABLE_INCOME"), out);
        assertTrue(out.contains("TAX_BEFORE_CREDITS"), out);
        assertTrue(out.contains("RECIPROCITY_CREDIT"), out);
        assertTrue(out.contains("TAX_AFTER_CREDITS"), out);
        assertTrue(out.contains("$71,070.00"), out);
        assertTrue(out.contains("$34,400.00"), out);
        assertTrue(out.contains("$3,829.03"), out);
    }

    @Test
    void testTaxLiabilitySummaryPrintsReciprocitySectionWhenPresent() {
        stubTwoStateResult();

        service.displayTaxLiabilitySummary(USER_ID);

        String out = output();
        assertTrue(out.contains("== RECIPROCITY CREDITS APPLIED =="), out);
        assertTrue(out.contains("FULL"), out);
        assertTrue(out.contains("HOME_STATE"), out);
        assertTrue(out.contains("WORK_STATE"), out);
    }

    @Test
    void testTaxLiabilitySummaryOmitsReciprocitySectionWhenEmpty() {
        TaxComputationResult result = noReciprocityResult();
        stubProfileAndComputation(result);

        service.displayTaxLiabilitySummary(USER_ID);

        assertFalse(output().contains("== RECIPROCITY CREDITS APPLIED =="));
    }

    @Test
    void testTaxLiabilitySummaryHandlesEmptyFederalBrackets() {
        TaxComputationResult result = new TaxComputationResult(
                PROFILE_ID, 2025, "SINGLE", "VA", 0,
                new BigDecimal("50000.00"),
                new FederalTaxDetail(new BigDecimal("50000.00"), new BigDecimal("5000.00"),
                        new BigDecimal("0.1000"), List.of()),
                List.of(),
                List.of(),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("5000.00"), new BigDecimal("0.1000"));
        stubProfileAndComputation(result);

        service.displayTaxLiabilitySummary(USER_ID);

        String out = output();
        assertTrue(out.contains("== FEDERAL TAX BREAKDOWN =="), out);
        assertTrue(out.contains("$5,000.00"), out);
        assertTrue(out.contains("10.00%"), out);
        assertFalse(out.contains("BRACKET_RANGE"));
    }

    // --- Formatting helpers -------------------------------------------------

    @Test
    void testFormatCurrencyHandlesNull() {
        assertEquals("$0.00", TaxFilingPrepService.formatCurrency(null));
    }

    @Test
    void testFormatCurrencyFormatsWithGroupingAndTwoDecimals() {
        assertEquals("$80,000.00", TaxFilingPrepService.formatCurrency(new BigDecimal("80000")));
    }

    @Test
    void testFormatPercentAppendsPercent() {
        assertEquals("18.20%", TaxFilingPrepService.formatPercent(new BigDecimal("18.20")));
    }

    @Test
    void testFormatPercentHandlesNull() {
        assertEquals("0.00%", TaxFilingPrepService.formatPercent(null));
    }

    @Test
    void testToPercentConvertsFractionToScaledPercent() {
        assertEquals(0, new BigDecimal("18.20").compareTo(TaxFilingPrepService.toPercent(new BigDecimal("0.1820"))));
    }

    @Test
    void testToPercentHandlesNull() {
        assertEquals(0, BigDecimal.ZERO.compareTo(TaxFilingPrepService.toPercent(null)));
    }

    @Test
    void testAdjustToHundredBumpsLargestToFillTo100() {
        List<BigDecimal> adjusted = TaxFilingPrepService.adjustToHundred(List.of(
                new BigDecimal("33.33"), new BigDecimal("33.33"), new BigDecimal("33.33")));
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal v : adjusted) {
            sum = sum.add(v);
        }
        assertEquals(0, new BigDecimal("100.00").compareTo(sum));
    }

    @Test
    void testAdjustToHundredLeavesExactHundredAlone() {
        List<BigDecimal> adjusted = TaxFilingPrepService.adjustToHundred(List.of(
                new BigDecimal("66.67"), new BigDecimal("33.33")));
        assertEquals(0, new BigDecimal("66.67").compareTo(adjusted.get(0)));
        assertEquals(0, new BigDecimal("33.33").compareTo(adjusted.get(1)));
    }

    // --- Fixtures -----------------------------------------------------------

    private void stubTwoStateResult() {
        stubProfileAndComputation(twoStateResult());
    }

    private void stubProfileAndComputation(TaxComputationResult result) {
        when(baseRepository.selectNativeSingle(any(String.class), eq(USER_ID), eq(FIXED_YEAR)))
                .thenReturn(Optional.of(new Object[]{PROFILE_ID}));
        when(taxComputationService.computeTax(PROFILE_ID)).thenReturn(result);
    }

    private static TaxComputationResult twoStateResult() {
        FederalTaxDetail federal = new FederalTaxDetail(
                new BigDecimal("120000.00"),
                new BigDecimal("21842.50"),
                new BigDecimal("0.1820"),
                List.of(
                        new FederalTaxDetail.BracketDetail(
                                new BigDecimal("0"), new BigDecimal("11600"),
                                new BigDecimal("0.10"), new BigDecimal("11600"),
                                new BigDecimal("1160.00")),
                        new FederalTaxDetail.BracketDetail(
                                new BigDecimal("11600"), new BigDecimal("47150"),
                                new BigDecimal("0.12"), new BigDecimal("35550"),
                                new BigDecimal("4266.00")),
                        new FederalTaxDetail.BracketDetail(
                                new BigDecimal("47150"), new BigDecimal("100525"),
                                new BigDecimal("0.22"), new BigDecimal("53375"),
                                new BigDecimal("11742.50")),
                        new FederalTaxDetail.BracketDetail(
                                new BigDecimal("100525"), new BigDecimal("191950"),
                                new BigDecimal("0.24"), new BigDecimal("19475.00"),
                                new BigDecimal("4674.00"))));

        StateTaxDetail va = new StateTaxDetail(
                "VA", "Virginia",
                new BigDecimal("80000.00"), 243L,
                "MARGINAL",
                new BigDecimal("8000.00"), new BigDecimal("930.00"),
                new BigDecimal("71070.00"),
                new BigDecimal("3829.03"), BigDecimal.ZERO, new BigDecimal("3829.03"),
                new BigDecimal("0.0479"), false, List.of());

        StateTaxDetail md = new StateTaxDetail(
                "MD", "Maryland",
                new BigDecimal("40000.00"), 122L,
                "MARGINAL",
                new BigDecimal("2400.00"), new BigDecimal("3200.00"),
                new BigDecimal("34400.00"),
                new BigDecimal("1581.50"), new BigDecimal("1581.50"), new BigDecimal("0.00"),
                new BigDecimal("0.0000"), false, List.of());

        ReciprocityCreditDetail credit = new ReciprocityCreditDetail(
                "VA", "MD", "FULL",
                new BigDecimal("1581.50"), new BigDecimal("1581.50"));

        return new TaxComputationResult(
                PROFILE_ID, 2025, "SINGLE", "VA", 1,
                new BigDecimal("120000.00"),
                federal,
                List.of(va, md),
                List.of(credit),
                new BigDecimal("5410.53"),
                new BigDecimal("1581.50"),
                new BigDecimal("3829.03"),
                new BigDecimal("25671.53"),
                new BigDecimal("0.2139"));
    }

    private static TaxComputationResult singleStateResult() {
        FederalTaxDetail federal = new FederalTaxDetail(
                new BigDecimal("80000.00"),
                new BigDecimal("9000.00"),
                new BigDecimal("0.1125"),
                List.of(new FederalTaxDetail.BracketDetail(
                        BigDecimal.ZERO, new BigDecimal("200000"),
                        new BigDecimal("0.1125"), new BigDecimal("80000.00"),
                        new BigDecimal("9000.00"))));

        StateTaxDetail va = new StateTaxDetail(
                "VA", "Virginia",
                new BigDecimal("80000.00"), 365L,
                "MARGINAL",
                new BigDecimal("8000.00"), BigDecimal.ZERO,
                new BigDecimal("72000.00"),
                new BigDecimal("3900.00"), BigDecimal.ZERO, new BigDecimal("3900.00"),
                new BigDecimal("0.0488"), false, List.of());

        return new TaxComputationResult(
                PROFILE_ID, 2025, "SINGLE", "VA", 0,
                new BigDecimal("80000.00"),
                federal,
                List.of(va),
                Collections.emptyList(),
                new BigDecimal("3900.00"),
                BigDecimal.ZERO,
                new BigDecimal("3900.00"),
                new BigDecimal("12900.00"),
                new BigDecimal("0.1613"));
    }

    private static TaxComputationResult noReciprocityResult() {
        TaxComputationResult base = twoStateResult();
        return new TaxComputationResult(
                base.profileId(), base.taxYear(), base.filingStatus(), base.homeStateCode(),
                base.dependentCount(), base.totalGrossIncome(), base.federal(),
                base.states(),
                Collections.emptyList(),
                base.totalStateTaxBeforeCredits(),
                BigDecimal.ZERO,
                base.totalStateTaxBeforeCredits(),
                base.federal().totalFederalTax().add(base.totalStateTaxBeforeCredits()),
                base.overallEffectiveRate());
    }

    @Test
    void testIncomeAllocationCallsTaxComputationServiceWithResolvedProfileId() {
        stubTwoStateResult();
        service.displayIncomeAllocationReport(USER_ID);
        verify(taxComputationService).computeTax(PROFILE_ID);
    }
}
