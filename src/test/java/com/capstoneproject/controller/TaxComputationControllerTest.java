package com.capstoneproject.controller;

import com.capstoneproject.dto.FederalTaxDetail;
import com.capstoneproject.dto.TaxComputationResult;
import com.capstoneproject.exception.DataNotFoundException;
import com.capstoneproject.exception.TaxComputationException;
import com.capstoneproject.exception.TaxProfileNotFoundException;
import com.capstoneproject.service.TaxComputationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaxComputationController.class)
class TaxComputationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaxComputationService service;

    @Test
    void testComputeTaxReturns200WithValidResult() throws Exception {
        UUID profileId = UUID.randomUUID();
        TaxComputationResult result = new TaxComputationResult(
                profileId, 2025, "SINGLE", "VA", 0,
                new BigDecimal("100000"),
                new FederalTaxDetail(new BigDecimal("100000"), new BigDecimal("15000"),
                        new BigDecimal("0.15"), Collections.emptyList()),
                Collections.emptyList(), Collections.emptyList(),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("15000"), new BigDecimal("0.15"));

        when(service.computeTax(profileId)).thenReturn(result);

        mockMvc.perform(get("/api/v1/profiles/{id}/compute", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId").value(profileId.toString()))
                .andExpect(jsonPath("$.taxYear").value(2025))
                .andExpect(jsonPath("$.federal.brackets").doesNotExist())
                .andExpect(jsonPath("$.federal.grossIncome").exists());
    }

    @Test
    void testComputeTaxReturns400ForInvalidUUID() throws Exception {
        mockMvc.perform(get("/api/v1/profiles/{id}/compute", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void testComputeTaxReturns404WhenProfileNotFound() throws Exception {
        UUID profileId = UUID.randomUUID();
        when(service.computeTax(profileId)).thenThrow(new TaxProfileNotFoundException(profileId));

        mockMvc.perform(get("/api/v1/profiles/{id}/compute", profileId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void testComputeTaxReturns404WhenDataNotFound() throws Exception {
        UUID profileId = UUID.randomUUID();
        when(service.computeTax(profileId)).thenThrow(new DataNotFoundException("missing brackets"));

        mockMvc.perform(get("/api/v1/profiles/{id}/compute", profileId))
                .andExpect(status().isNotFound());
    }

    @Test
    void testComputeTaxReturns500OnComputationError() throws Exception {
        UUID profileId = UUID.randomUUID();
        when(service.computeTax(profileId)).thenThrow(new TaxComputationException("failed"));

        mockMvc.perform(get("/api/v1/profiles/{id}/compute", profileId))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("Tax computation failed"));
    }

    @Test
    void testComputeTaxReturns500OnUnexpectedException() throws Exception {
        UUID profileId = UUID.randomUUID();
        when(service.computeTax(profileId)).thenThrow(new RuntimeException("unexpected"));

        mockMvc.perform(get("/api/v1/profiles/{id}/compute", profileId))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("Internal server error"));
    }
}
