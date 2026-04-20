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
}
