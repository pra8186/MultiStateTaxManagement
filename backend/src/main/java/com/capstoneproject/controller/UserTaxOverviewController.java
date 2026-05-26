package com.capstoneproject.controller;

import com.capstoneproject.dto.UserTaxOverviewResponse;
import com.capstoneproject.service.UserTaxOverviewDisplayService;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class UserTaxOverviewController {

    private final UserTaxOverviewDisplayService userTaxOverviewDisplayService;

    public UserTaxOverviewController(UserTaxOverviewDisplayService userTaxOverviewDisplayService) {
        this.userTaxOverviewDisplayService = userTaxOverviewDisplayService;
    }

    @GetMapping("/users/{userId}/tax-overview")
    public ResponseEntity<UserTaxOverviewResponse> getUserTaxOverview(
            @PathVariable("userId") UUID userId,
            @RequestParam(value = "year", required = false) Integer year) {
        return userTaxOverviewDisplayService.displayUserTaxOverview(userId, year);
    }
}
