package com.capstoneproject.repository;

import com.capstoneproject.entity.TaxProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TaxProfileRepository extends JpaRepository<TaxProfile, UUID> {
    Optional<TaxProfile> findByProfileId(UUID profileId);

    Optional<TaxProfile> findFirstByUser_UserIdOrderByCreatedAtDesc(UUID userId);

    /**
     * Returns the user's tax profile with the highest tax year that is less than or
     * equal to {@code maxTaxYear} (typically the current calendar year).
     */
    Optional<TaxProfile> findFirstByUser_UserIdAndTaxYearLessThanEqualOrderByTaxYearDesc(
            UUID userId, int maxTaxYear);
}
