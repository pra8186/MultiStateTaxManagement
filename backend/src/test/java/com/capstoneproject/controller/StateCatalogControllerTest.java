package com.capstoneproject.controller;

import com.capstoneproject.dto.StateOptionResponse;
import com.capstoneproject.service.StateCatalogService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StateCatalogController.class)
class StateCatalogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StateCatalogService stateCatalogService;

    @Test
    void listStatesReturnsOrderedRows() throws Exception {
        when(stateCatalogService.listStatesOrderedByName()).thenReturn(List.of(
                new StateOptionResponse("CA", "California"),
                new StateOptionResponse("NY", "New York")));

        mockMvc.perform(get("/api/v1/states"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stateCode").value("CA"))
                .andExpect(jsonPath("$[0].stateName").value("California"))
                .andExpect(jsonPath("$[1].stateCode").value("NY"));
    }
}
