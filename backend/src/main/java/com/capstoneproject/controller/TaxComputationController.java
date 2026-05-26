package com.capstoneproject.controller;

import com.capstoneproject.dto.TaxComputationResult;
import com.capstoneproject.dto.TaxReportResult;
import com.capstoneproject.dto.TaxSimulationResult;
import com.capstoneproject.service.TaxReportDownloadService;
import com.capstoneproject.service.TaxReportService;
import com.capstoneproject.service.TaxComputationService;
import com.capstoneproject.service.TaxSimulationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class TaxComputationController {

    private final TaxComputationService taxComputationService;
    private final TaxSimulationService taxSimulationService;
    private final TaxReportService taxReportService;
    private final TaxReportDownloadService taxReportDownloadService;

    public TaxComputationController(TaxComputationService taxComputationService,
                                    TaxSimulationService taxSimulationService,
                                    TaxReportService taxReportService,
                                    TaxReportDownloadService taxReportDownloadService) {
        this.taxComputationService = taxComputationService;
        this.taxSimulationService = taxSimulationService;
        this.taxReportService = taxReportService;
        this.taxReportDownloadService = taxReportDownloadService;
    }

    @GetMapping("/compute")
    public ResponseEntity<TaxComputationResult> computeTax(@RequestParam("userId") UUID userId,
                                                           @RequestParam("year") int year) {
        TaxComputationResult result = taxComputationService.computeForUser(userId, year);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/simulation")
    public ResponseEntity<TaxSimulationResult> simulateTax(@RequestParam("userId") UUID userId,
                                                         @RequestParam("state") String state,
                                                         @RequestParam("income") BigDecimal income,
                                                         @RequestParam("workType") String workType,
                                                         @RequestParam("workDays") int workDays) {
        TaxSimulationResult result = taxSimulationService.simulate(
                userId, state, income, workType, workDays);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/report")
    public ResponseEntity<TaxReportResult> taxReport(
            @RequestParam(value = "start_date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "end_date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        TaxReportResult result = taxReportService.generateReport(startDate, endDate);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/download")
    public ResponseEntity<Void> downloadTaxReport(
            @RequestParam(value = "start_date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "end_date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        taxReportDownloadService.requestReportDownload(startDate, endDate);
        return ResponseEntity.accepted().build();
    }
}
