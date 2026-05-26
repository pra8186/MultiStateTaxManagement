package com.capstoneproject.controller;

import com.capstoneproject.dto.StateTaxRateThresholdRow;
import com.capstoneproject.dto.UserTaxOverviewResponse;
import com.capstoneproject.dto.UserTaxOverviewSummaryRow;
import com.capstoneproject.exception.DataNotFoundException;
import com.capstoneproject.filter.JwtAuthenticationFilter;
import com.capstoneproject.service.UserTaxOverviewDisplayService;
import com.capstoneproject.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserTaxOverviewController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserTaxOverviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserTaxOverviewDisplayService service;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void test_getUserTaxOverview_returns_200_with_body() throws Exception {
        UUID userId = UUID.randomUUID();
        UserTaxOverviewResponse body = new UserTaxOverviewResponse(
                new UserTaxOverviewSummaryRow(
                        "Jane Smith",
                        "VA — Virginia",
                        "SINGLE",
                        "VA, MD",
                        2025,
                        2),
                List.of(new StateTaxRateThresholdRow(
                        "VA", "Virginia", "45", "MARGINAL",
                        null, null, null)));
        when(service.displayUserTaxOverview(eq(userId), isNull())).thenReturn(ResponseEntity.ok(body));

        mockMvc.perform(get("/api/v1/users/{userId}/tax-overview", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.fullName").value("Jane Smith"))
                .andExpect(jsonPath("$.summary.taxYear").value(2025))
                .andExpect(jsonPath("$.summary.statesWorkedCount").value(2))
                .andExpect(jsonPath("$.perStateRatesAndThresholds[0].stateCode").value("VA"));
    }

    @Test
    void test_getUserTaxOverview_passes_year_query_param() throws Exception {
        UUID userId = UUID.randomUUID();
        UserTaxOverviewResponse body = new UserTaxOverviewResponse(
                new UserTaxOverviewSummaryRow(
                        "Jane Smith",
                        "VA — Virginia",
                        "SINGLE",
                        "MD",
                        2024,
                        1),
                List.of());
        when(service.displayUserTaxOverview(userId, 2024)).thenReturn(ResponseEntity.ok(body));

        mockMvc.perform(get("/api/v1/users/{userId}/tax-overview", userId).param("year", "2024"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.taxYear").value(2024))
                .andExpect(jsonPath("$.summary.statesWorkedCount").value(1))
                .andExpect(jsonPath("$.summary.workStates").value("MD"));
    }

    @Test
    void test_getUserTaxOverview_returns_400_for_invalid_uuid_path() throws Exception {
        mockMvc.perform(get("/api/v1/users/{userId}/tax-overview", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void test_getUserTaxOverview_returns_404_when_data_missing() throws Exception {
        UUID userId = UUID.randomUUID();
        when(service.displayUserTaxOverview(userId, null))
                .thenThrow(new DataNotFoundException("No tax profile for user " + userId + " and tax year 2025"));

        mockMvc.perform(get("/api/v1/users/{userId}/tax-overview", userId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }
}
