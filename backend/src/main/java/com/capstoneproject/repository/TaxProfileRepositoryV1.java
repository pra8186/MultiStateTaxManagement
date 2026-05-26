package com.capstoneproject.repository;

import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TaxProfileRepositoryV1 extends JpaRepository<TaxProfile, UUID> {
    boolean existsByUserAndTaxYear(User user, int taxYear);
    Optional<TaxProfile> findByUserAndTaxYear(User user, int taxYear);

    // Finds the user's most recent profile strictly before the given tax year.
    // Used by carry-forward to clone the user's last known profile into a new
    // year on demand. May skip non-contiguous years (e.g. user registers in
    // 2025, returns in 2027 — this returns the 2025 row).
    Optional<TaxProfile> findFirstByUserAndTaxYearLessThanOrderByTaxYearDesc(
            User user, int taxYear);
}
