package com.capstoneproject.repository;

import com.capstoneproject.entity.ReciprocityAgreement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ReciprocityAgreementRepository extends JpaRepository<ReciprocityAgreement, UUID> {

    @Query("SELECT ra FROM ReciprocityAgreement ra "
         + "WHERE (ra.state1.stateCode = :code1 AND ra.state2.stateCode = :code2) "
         + "OR (ra.state1.stateCode = :code2 AND ra.state2.stateCode = :code1)")
    Optional<ReciprocityAgreement> findByStatePair(
            @Param("code1") String stateCode1,
            @Param("code2") String stateCode2);
}
