package com.capstoneproject.controller;

import com.capstoneproject.dto.FederalTaxDetail;
import com.capstoneproject.dto.TaxComputationResult;
import com.capstoneproject.dto.TaxReportResult;
import com.capstoneproject.dto.TaxSimulationResult;
import com.capstoneproject.exception.DataNotFoundException;
import com.capstoneproject.exception.TaxComputationException;
import com.capstoneproject.exception.TaxProfileNotFoundException;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.filter.JwtAuthenticationFilter;
import com.capstoneproject.service.TaxComputationService;
import com.capstoneproject.service.TaxReportDownloadService;
import com.capstoneproject.service.TaxReportService;
import com.capstoneproject.service.TaxSimulationService;
import com.capstoneproject.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.UUID;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaxComputationController.class)
@AutoConfigureMockMvc(addFilters = false)
class TaxComputationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaxComputationService service;

    @MockitoBean
    private TaxSimulationService simulationService;

    @MockitoBean
    private TaxReportService reportService;

    @MockitoBean
    private TaxReportDownloadService reportDownloadService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void testComputeTaxReturns200WithValidResult() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID profileId = UUID.randomUUID();
        int year = 2025;

        TaxComputationResult result = new TaxComputationResult(
                profileId, year, "SINGLE", "VA", 0,
                new BigDecimal("100000"),
                new FederalTaxDetail(new BigDecimal("100000"), new BigDecimal("15000"),
                        new BigDecimal("0.15"), Collections.emptyList()),
                Collections.emptyList(), Collections.emptyList(),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("15000"), new BigDecimal("0.15"));

        when(service.computeForUser(userId, year)).thenReturn(result);

        mockMvc.perform(get("/api/v1/compute")
                        .param("userId", userId.toString())
                        .param("year", String.valueOf(year)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId").value(profileId.toString()))
                .andExpect(jsonPath("$.taxYear").value(2025));
    }

    @Test
    void testComputeTaxReturns400ForInvalidUUID() throws Exception {
        mockMvc.perform(get("/api/v1/compute")
                        .param("userId", "not-a-uuid")
                        .param("year", "2025"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testComputeTaxReturns404WhenProfileNotFound() throws Exception {
        UUID userId = UUID.randomUUID();
        int year = 2025;
        when(service.computeForUser(userId, year))
                .thenThrow(new TaxProfileNotFoundException("No tax profile found for year " + year));

        mockMvc.perform(get("/api/v1/compute")
                        .param("userId", userId.toString())
                        .param("year", String.valueOf(year)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void testComputeTaxReturns404WhenDataNotFound() throws Exception {
        UUID userId = UUID.randomUUID();
        int year = 2025;
        when(service.computeForUser(userId, year))
                .thenThrow(new DataNotFoundException("missing brackets"));

        mockMvc.perform(get("/api/v1/compute")
                        .param("userId", userId.toString())
                        .param("year", String.valueOf(year)))
                .andExpect(status().isNotFound());
    }

    @Test
    void testComputeTaxReturns500OnComputationError() throws Exception {
        UUID userId = UUID.randomUUID();
        int year = 2025;
        when(service.computeForUser(userId, year))
                .thenThrow(new TaxComputationException("failed"));

        mockMvc.perform(get("/api/v1/compute")
                        .param("userId", userId.toString())
                        .param("year", String.valueOf(year)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("Tax computation failed"));
    }

    @Test
    void testComputeTaxReturns500OnUnexpectedException() throws Exception {
        UUID userId = UUID.randomUUID();
        int year = 2025;
        when(service.computeForUser(userId, year))
                .thenThrow(new RuntimeException("unexpected"));

        mockMvc.perform(get("/api/v1/compute")
                        .param("userId", userId.toString())
                        .param("year", String.valueOf(year)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("Internal server error"));
    }

    @Test
    void testSimulateTaxReturns200WithValidResult() throws Exception {
        UUID userId = UUID.randomUUID();
        TaxSimulationResult result = new TaxSimulationResult(
                new BigDecimal("42900.00"),
                new BigDecimal("2100.00"),
                new BigDecimal("5000.00"));

        when(simulationService.simulate(
                userId, "VA", new BigDecimal("50000.00"), "ONSITE", 200)).thenReturn(result);

        mockMvc.perform(get("/api/v1/simulation")
                        .param("userId", userId.toString())
                        .param("state", "VA")
                        .param("income", "50000.00")
                        .param("workType", "ONSITE")
                        .param("workDays", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.netIncomeAfterDeductionsAndRelaxations").value(42900.00))
                .andExpect(jsonPath("$.workingStateTaxDeducted").value(2100.00))
                .andExpect(jsonPath("$.centralTaxDeducted").value(5000.00));
    }

    @Test
    void testSimulateTaxReturns400ForInvalidWorkType() throws Exception {
        UUID userId = UUID.randomUUID();
        when(simulationService.simulate(
                userId, "VA", new BigDecimal("50000.00"), "BAD", 200))
                .thenThrow(new ValidationException("Invalid work type: BAD. Valid values are: REMOTE, ONSITE, CONFERENCE, RELOCATION."));

        mockMvc.perform(get("/api/v1/simulation")
                        .param("userId", userId.toString())
                        .param("state", "VA")
                        .param("income", "50000.00")
                        .param("workType", "BAD")
                        .param("workDays", "200"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testSimulateTaxReturns404WhenProfileNotFound() throws Exception {
        UUID userId = UUID.randomUUID();
        when(simulationService.simulate(
                userId, "VA", new BigDecimal("50000.00"), "ONSITE", 200))
                .thenThrow(new TaxProfileNotFoundException("No tax profile found"));

        mockMvc.perform(get("/api/v1/simulation")
                        .param("userId", userId.toString())
                        .param("state", "VA")
                        .param("income", "50000.00")
                        .param("workType", "ONSITE")
                        .param("workDays", "200"))
                .andExpect(status().isNotFound());
    }

    @Test
    void testTaxReportReturns200WithValidResult() throws Exception {
        LocalDate start = LocalDate.of(2025, 1, 1);
        LocalDate end = LocalDate.of(2025, 6, 30);
        TaxReportResult result = new TaxReportResult(
                start, end, Collections.emptyList(),
                new BigDecimal("50000.00"), new BigDecimal("8000.00"), new BigDecimal("42000.00"),
                Collections.emptyList());

        when(reportService.generateReport(start, end)).thenReturn(result);

        mockMvc.perform(get("/api/v1/report")
                        .param("start_date", start.toString())
                        .param("end_date", end.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(50000.00))
                .andExpect(jsonPath("$.totalTaxDeducted").value(8000.00))
                .andExpect(jsonPath("$.netIncomeAfterTax").value(42000.00));
    }

    @Test
    void testTaxReportReturns404WhenProfileNotFound() throws Exception {
        when(reportService.generateReport(null, null))
                .thenThrow(new TaxProfileNotFoundException("No tax profile found for tax year 2025."));

        mockMvc.perform(get("/api/v1/report"))
                .andExpect(status().isNotFound());
    }

    @Test
    void testTaxReportReturns404WhenNoWorkEntries() throws Exception {
        when(reportService.generateReport(null, null))
                .thenThrow(new DataNotFoundException("No work day entries found"));

        mockMvc.perform(get("/api/v1/report"))
                .andExpect(status().isNotFound());
    }

    @Test
    void testTaxReportReturns400WhenDateRangeInvalid() throws Exception {
        when(reportService.generateReport(
                LocalDate.of(2025, 12, 31), LocalDate.of(2025, 1, 1)))
                .thenThrow(new ValidationException("start_date must be on or before end_date."));

        mockMvc.perform(get("/api/v1/report")
                        .param("start_date", "2025-12-31")
                        .param("end_date", "2025-01-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testDownloadTaxReportReturns202WhenAccepted() throws Exception {
        LocalDate start = LocalDate.of(2025, 1, 1);
        LocalDate end = LocalDate.of(2025, 6, 30);

        mockMvc.perform(get("/api/v1/download")
                        .param("start_date", start.toString())
                        .param("end_date", end.toString()))
                .andExpect(status().isAccepted());
    }

    @Test
    void testDownloadTaxReportReturns404WhenProfileNotFound() throws Exception {
        doThrow(new TaxProfileNotFoundException("No tax profile found for tax year 2025."))
                .when(reportDownloadService).requestReportDownload(null, null);

        mockMvc.perform(get("/api/v1/download"))
                .andExpect(status().isNotFound());
    }
}
