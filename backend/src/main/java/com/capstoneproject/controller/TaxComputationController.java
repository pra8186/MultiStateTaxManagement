package com.capstoneproject.controller;

import com.capstoneproject.dto.TaxComputationResult;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import com.capstoneproject.exception.TaxProfileNotFoundException;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.UserRepository;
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
    private final TaxProfileRepositoryV1 taxProfileRepositoryV1;
    private final UserRepository userRepository;

    public TaxComputationController(TaxComputationService taxComputationService,
                                    TaxProfileRepositoryV1 taxProfileRepositoryV1,
                                    UserRepository userRepository) {
        this.taxComputationService = taxComputationService;
        this.taxProfileRepositoryV1 = taxProfileRepositoryV1;
        this.userRepository = userRepository;
    }

    @GetMapping("/compute")
    public ResponseEntity<TaxComputationResult> computeTax(@RequestParam("userId") UUID userId,
                                                           @RequestParam("year") int year) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        TaxProfile profile = taxProfileRepositoryV1.findByUserAndTaxYear(user, year)
                .orElseThrow(() -> new TaxProfileNotFoundException(
                        "No tax profile found for user " + userId + " and year " + year));

        TaxComputationResult result = taxComputationService.computeTax(profile.getProfileId());
        return ResponseEntity.ok(result);
    }
}
