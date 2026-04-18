package com.capstoneproject.repository;

import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TaxProfileRepository extends JpaRepository<TaxProfile, UUID> {

    Optional<TaxProfile> findByProfileId(UUID profileId);

    boolean existsByUserAndTaxYear(User user, int taxYear);

    Optional<TaxProfile> findByUserAndTaxYear(User user, int taxYear);
}
