package com.capstoneproject.controller;

import com.capstoneproject.dto.TaxComputationResult;
import com.capstoneproject.service.TaxComputationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class TaxComputationController {

    private final TaxComputationService taxComputationService;

    public TaxComputationController(TaxComputationService taxComputationService) {
        this.taxComputationService = taxComputationService;
    }

    @GetMapping("/profiles/{id}/compute")
    public ResponseEntity<TaxComputationResult> computeTax(@PathVariable("id") UUID id) {
        TaxComputationResult result = taxComputationService.computeTax(id);
        return ResponseEntity.ok(result);
    }
}
