package com.capstoneproject.controller;

import com.capstoneproject.dto.StateOptionResponse;
import com.capstoneproject.service.StateCatalogService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/states")
public class StateCatalogController {

    private final StateCatalogService stateCatalogService;

    public StateCatalogController(StateCatalogService stateCatalogService) {
        this.stateCatalogService = stateCatalogService;
    }

    @GetMapping
    public ResponseEntity<List<StateOptionResponse>> listStates() {
        return ResponseEntity.ok(stateCatalogService.listStatesOrderedByName());
    }
}
