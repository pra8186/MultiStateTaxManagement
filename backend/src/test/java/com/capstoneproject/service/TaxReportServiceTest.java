package com.capstoneproject.service;

import com.capstoneproject.dto.FederalTaxDetail;
import com.capstoneproject.dto.TaxComputationResult;
import com.capstoneproject.dto.TaxReportResult;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import com.capstoneproject.entity.WorkDayEntry;
import com.capstoneproject.entity.WorkType;
import com.capstoneproject.exception.DataNotFoundException;
import com.capstoneproject.exception.TaxProfileNotFoundException;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.repository.WorkDayEntryRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaxReportServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TaxProfileRepositoryV1 taxProfileRepository;

    @Mock
    private WorkDayEntryRepository workDayEntryRepository;

    @Mock
    private TaxComputationService taxComputationService;

    private TaxReportService service;
    private User user;
    private UUID userId;
    private State stateVA;
    private TaxProfile profile2025;
    private TaxProfile profile2026;

    @BeforeEach
    void setUp() {
        service = new TaxReportService(
                userRepository, taxProfileRepository, workDayEntryRepository, taxComputationService);
        userId = UUID.randomUUID();
        user = new User("test@example.com", "hash", "John", "Doe", "ssn");
        stateVA = new State("VA", "Virginia");
        profile2025 = new TaxProfile(user, stateVA, 2025, com.capstoneproject.entity.FilingStatus.SINGLE);
        profile2026 = new TaxProfile(user, stateVA, 2026, com.capstoneproject.entity.FilingStatus.SINGLE);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void generateReport_usesDefaultDatesAndReturnsReport() {
        int currentYear = Year.now().getValue();
        TaxProfile currentProfile = new TaxProfile(user, stateVA, currentYear,
                com.capstoneproject.entity.FilingStatus.SINGLE);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        WorkDayEntry entry = new WorkDayEntry(
                currentProfile, stateVA,
                LocalDate.of(currentYear, 3, 1), LocalDate.of(currentYear, 3, 31),
                new BigDecimal("3100.00"), WorkType.ONSITE);
        when(workDayEntryRepository.findOverlappingByUserId(any(), any(), any()))
                .thenReturn(List.of(entry));
        when(taxProfileRepository.findByUserAndTaxYear(user, currentYear)).thenReturn(Optional.of(currentProfile));

        stubComputation(currentYear, "3100.00", "310.00");

        TaxReportResult result = service.generateReport(null, null);

        assertNotNull(result);
        assertEquals(1, result.workDayEntries().size());
        assertEquals(new BigDecimal("3100.00"), result.totalIncome());
        assertEquals(new BigDecimal("310.00"), result.totalTaxDeducted());
        assertEquals(new BigDecimal("2790.00"), result.netIncomeAfterTax());
        assertEquals(1, result.yearSummaries().size());
        verify(taxComputationService).computeFromWorkDayEntries(any(), any());
    }

    @Test
    void generateReport_whenStartAfterEnd_throwsValidationException() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        assertThrows(ValidationException.class,
                () -> service.generateReport(LocalDate.of(2025, 6, 1), LocalDate.of(2025, 1, 1)));
    }

    @Test
    void generateReport_whenSpanExceeds365Days_throwsValidationException() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        assertThrows(ValidationException.class,
                () -> service.generateReport(LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 2)));
    }

    @Test
    void generateReport_whenNoEntries_throwsDataNotFoundException() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(taxProfileRepository.findByUserAndTaxYear(user, 2025)).thenReturn(Optional.of(profile2025));
        when(workDayEntryRepository.findOverlappingByUserId(any(), any(), any()))
                .thenReturn(Collections.emptyList());

        assertThrows(DataNotFoundException.class,
                () -> service.generateReport(LocalDate.of(2025, 3, 1), LocalDate.of(2025, 6, 1)));
    }

    @Test
    void generateReport_singleYear_whenProfileMissing_throwsTaxProfileNotFoundException() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(taxProfileRepository.findByUserAndTaxYear(user, 2025)).thenReturn(Optional.empty());

        assertThrows(TaxProfileNotFoundException.class,
                () -> service.generateReport(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31)));
    }

    @Test
    void generateReport_crossYear_whenBothProfilesMissing_throwsTaxProfileNotFoundException() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(taxProfileRepository.findByUserAndTaxYear(user, 2025)).thenReturn(Optional.empty());
        when(taxProfileRepository.findByUserAndTaxYear(user, 2026)).thenReturn(Optional.empty());

        assertThrows(TaxProfileNotFoundException.class,
                () -> service.generateReport(LocalDate.of(2025, 12, 1), LocalDate.of(2026, 2, 1)));
    }

    @Test
    void generateReport_crossYear_whenOnlyEndYearProfileExists_adjustsStartToEndYearJan1() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(taxProfileRepository.findByUserAndTaxYear(user, 2025)).thenReturn(Optional.empty());
        when(taxProfileRepository.findByUserAndTaxYear(user, 2026)).thenReturn(Optional.of(profile2026));

        WorkDayEntry entry = new WorkDayEntry(
                profile2026, stateVA,
                LocalDate.of(2026, 1, 15), LocalDate.of(2026, 2, 1),
                new BigDecimal("2000.00"), WorkType.ONSITE);
        when(workDayEntryRepository.findOverlappingByUserId(any(), any(), any()))
                .thenReturn(List.of(entry));
        stubComputation(2026, "2000.00", "200.00");

        TaxReportResult result = service.generateReport(
                LocalDate.of(2025, 12, 1), LocalDate.of(2026, 2, 1));

        assertEquals(LocalDate.of(2026, 1, 1), result.startDate());
        assertEquals(LocalDate.of(2026, 2, 1), result.endDate());
        assertEquals(1, result.yearSummaries().size());
        assertEquals(2026, result.yearSummaries().get(0).taxYear());
    }

    @Test
    void generateReport_crossYear_whenOnlyStartYearProfileExists_truncatesEndToDec31StartYear() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(taxProfileRepository.findByUserAndTaxYear(user, 2025)).thenReturn(Optional.of(profile2025));
        when(taxProfileRepository.findByUserAndTaxYear(user, 2026)).thenReturn(Optional.empty());

        WorkDayEntry entry = new WorkDayEntry(
                profile2025, stateVA,
                LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("3000.00"), WorkType.ONSITE);
        when(workDayEntryRepository.findOverlappingByUserId(any(), any(), any()))
                .thenReturn(List.of(entry));
        stubComputation(2025, "3000.00", "300.00");

        TaxReportResult result = service.generateReport(
                LocalDate.of(2025, 12, 1), LocalDate.of(2026, 2, 1));

        assertEquals(LocalDate.of(2025, 1, 1), result.startDate());
        assertEquals(LocalDate.of(2025, 12, 31), result.endDate());
        assertEquals(1, result.yearSummaries().size());
        assertEquals(2025, result.yearSummaries().get(0).taxYear());
    }

    @Test
    void generateReport_crossYear_whenBothProfilesExist_keepsUserDatesAndSplitsByYear() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(taxProfileRepository.findByUserAndTaxYear(user, 2025)).thenReturn(Optional.of(profile2025));
        when(taxProfileRepository.findByUserAndTaxYear(user, 2026)).thenReturn(Optional.of(profile2026));

        WorkDayEntry entry2025 = new WorkDayEntry(
                profile2025, stateVA,
                LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("3000.00"), WorkType.ONSITE);
        WorkDayEntry entry2026 = new WorkDayEntry(
                profile2026, stateVA,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31),
                new BigDecimal("2500.00"), WorkType.ONSITE);

        when(workDayEntryRepository.findOverlappingByUserId(
                any(), eq(LocalDate.of(2025, 12, 1)), eq(LocalDate.of(2025, 12, 31))))
                .thenReturn(List.of(entry2025));
        when(workDayEntryRepository.findOverlappingByUserId(
                any(), eq(LocalDate.of(2026, 1, 1)), eq(LocalDate.of(2026, 1, 31))))
                .thenReturn(List.of(entry2026));
        when(taxComputationService.computeFromWorkDayEntries(any(), any()))
                .thenReturn(computationFor(2025, "3000.00", "300.00"))
                .thenReturn(computationFor(2026, "2500.00", "250.00"));

        TaxReportResult result = service.generateReport(
                LocalDate.of(2025, 12, 1), LocalDate.of(2026, 1, 31));

        assertEquals(LocalDate.of(2025, 12, 1), result.startDate());
        assertEquals(LocalDate.of(2026, 1, 31), result.endDate());
        assertEquals(2, result.yearSummaries().size());
    }

    private void stubComputation(int year, String income, String tax) {
        when(taxComputationService.computeFromWorkDayEntries(any(), any()))
                .thenReturn(computationFor(year, income, tax));
    }

    private TaxComputationResult computationFor(int year, String income, String tax) {
        return new TaxComputationResult(
                UUID.randomUUID(), year, "SINGLE", "VA", 0,
                new BigDecimal(income),
                new FederalTaxDetail(new BigDecimal(income), new BigDecimal(tax),
                        new BigDecimal("0.10"), Collections.emptyList()),
                Collections.emptyList(), Collections.emptyList(),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal(tax), new BigDecimal("0.10"));
    }
}
