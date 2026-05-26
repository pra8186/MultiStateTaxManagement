package com.capstoneproject.controller;

import com.capstoneproject.dto.CreateWorkDayEntryRequest;
import com.capstoneproject.dto.ValidationResponse;
import com.capstoneproject.dto.WorkDayEntryResponse;
import com.capstoneproject.service.WorkDayEntryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/workdayentry")
public class WorkDayEntryController {

    private final WorkDayEntryService workDayEntryService;

    public WorkDayEntryController(WorkDayEntryService workDayEntryService) {
        this.workDayEntryService = workDayEntryService;
    }

    @PostMapping("/{userId}")
    public ResponseEntity<WorkDayEntryResponse> createWorkDayEntry(
            @PathVariable("userId") UUID userId,
            @RequestBody CreateWorkDayEntryRequest request) {
        // Treat the URL as the source of truth for identity.
        request.setUserId(userId);
        WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{userId}/validate")
    public ResponseEntity<ValidationResponse> validateWorkDayEntry(
            @PathVariable("userId") UUID userId,
            @RequestParam("startDate") String startDate,
            @RequestParam("endDate") String endDate) {
        ValidationResponse response = workDayEntryService.validateWorkDayEntry(
                userId, startDate, endDate);
        return ResponseEntity.ok(response);
    }
}
