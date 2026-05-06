package com.capstoneproject.controller;

import com.capstoneproject.dto.TaxComputationResult;
import com.capstoneproject.service.TaxComputationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class TaxComputationController {

    private final TaxComputationService taxComputationService;

    public TaxComputationController(TaxComputationService taxComputationService) {
        this.taxComputationService = taxComputationService;
    }

    @GetMapping("/compute")
    public ResponseEntity<TaxComputationResult> computeTax(@RequestParam("userId") UUID userId,
                                                           @RequestParam("year") int year) {
        TaxComputationResult result = taxComputationService.computeForUser(userId, year);
        return ResponseEntity.ok(result);
    }
}
