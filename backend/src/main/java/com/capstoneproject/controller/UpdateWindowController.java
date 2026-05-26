package com.capstoneproject.controller;

import com.capstoneproject.dto.UpdateWindowResponse;
import com.capstoneproject.service.UpdateWindowService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1")
public class UpdateWindowController {

    private final UpdateWindowService updateWindowService;

    public UpdateWindowController(UpdateWindowService updateWindowService) {
        this.updateWindowService = updateWindowService;
    }

    @GetMapping("/update_window")
    public ResponseEntity<UpdateWindowResponse> updateWindow(
            @RequestParam("start_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "end_date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(updateWindowService.updateWindow(startDate, endDate));
    }
}
