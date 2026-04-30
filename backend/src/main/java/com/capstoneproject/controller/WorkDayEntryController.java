package com.capstoneproject.controller;

import com.capstoneproject.dto.CreateWorkDayEntryRequest;
import com.capstoneproject.dto.ApiErrorResponse;
import com.capstoneproject.dto.ValidationResponse;
import com.capstoneproject.dto.WorkDayEntryResponse;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.service.WorkDayEntryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workdayentry")
public class WorkDayEntryController {

    private static final Logger log = LoggerFactory.getLogger(WorkDayEntryController.class);

    private final WorkDayEntryService workDayEntryService;

    public WorkDayEntryController(WorkDayEntryService workDayEntryService) {
        this.workDayEntryService = workDayEntryService;
    }

    @PostMapping
    public ResponseEntity<?> createWorkDayEntry(
            @RequestBody CreateWorkDayEntryRequest request) {
        try {
            WorkDayEntryResponse response = workDayEntryService.createWorkDayEntry(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (ValidationException e) {
            log.warn("Validation error creating work day entry: {}", e.getMessage());
            ApiErrorResponse errorResponse = new ApiErrorResponse(
                    HttpStatus.BAD_REQUEST.value(), "Validation Error", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            log.error("Error creating work day entry", e);
            ApiErrorResponse errorResponse = new ApiErrorResponse(
                    HttpStatus.INTERNAL_SERVER_ERROR.value(), "Internal Server Error",
                    "An unexpected error occurred. Please try again later.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    @PostMapping("/validate")
    public ResponseEntity<?> validateWorkDayEntry(
            @RequestBody CreateWorkDayEntryRequest request) {
        try {
            ValidationResponse response = workDayEntryService.validateWorkDayEntry(request);
            return ResponseEntity.status(HttpStatus.OK).body(response);
        } catch (ValidationException e) {
            log.warn("Validation error for work day entry: {}", e.getMessage());
            ApiErrorResponse errorResponse = new ApiErrorResponse(
                    HttpStatus.BAD_REQUEST.value(), "Validation Error", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            log.error("Error validating work day entry", e);
            ApiErrorResponse errorResponse = new ApiErrorResponse(
                    HttpStatus.INTERNAL_SERVER_ERROR.value(), "Internal Server Error",
                    "An unexpected error occurred. Please try again later.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }
}
