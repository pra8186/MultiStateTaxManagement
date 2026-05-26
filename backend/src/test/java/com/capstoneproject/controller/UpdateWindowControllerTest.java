package com.capstoneproject.controller;

import com.capstoneproject.dto.UpdateWindowResponse;
import com.capstoneproject.exception.AuthFailedException;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.filter.JwtAuthenticationFilter;
import com.capstoneproject.service.UpdateWindowService;
import com.capstoneproject.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.Year;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UpdateWindowController.class)
@AutoConfigureMockMvc(addFilters = false)
class UpdateWindowControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UpdateWindowService updateWindowService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void updateWindow_returns200WithResolvedDates() throws Exception {
        int year = Year.now().getValue();
        LocalDate start = LocalDate.of(year, 12, 20);
        LocalDate end = LocalDate.of(year, 12, 31);

        when(updateWindowService.updateWindow(eq(start), eq(end)))
                .thenReturn(new UpdateWindowResponse(start, end));

        mockMvc.perform(get("/api/v1/update_window")
                        .param("start_date", start.toString())
                        .param("end_date", end.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").value(start.toString()))
                .andExpect(jsonPath("$.endDate").value(end.toString()));
    }

    @Test
    void updateWindow_missingStartDate_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/update_window"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateWindow_nonAdmin_returns401() throws Exception {
        int year = Year.now().getValue();
        LocalDate start = LocalDate.of(year, 12, 20);

        when(updateWindowService.updateWindow(eq(start), isNull()))
                .thenThrow(new AuthFailedException("Unauthorized to perform this action"));

        mockMvc.perform(get("/api/v1/update_window")
                        .param("start_date", start.toString()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized to perform this action"));
    }

    @Test
    void updateWindow_invalidWindow_returns400() throws Exception {
        int year = Year.now().getValue();
        LocalDate start = LocalDate.of(year, 12, 1);
        LocalDate end = LocalDate.of(year, 12, 20);

        when(updateWindowService.updateWindow(eq(start), eq(end)))
                .thenThrow(new ValidationException("The update window cannot span more than 15 days."));

        mockMvc.perform(get("/api/v1/update_window")
                        .param("start_date", start.toString())
                        .param("end_date", end.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The update window cannot span more than 15 days."));
    }
}
