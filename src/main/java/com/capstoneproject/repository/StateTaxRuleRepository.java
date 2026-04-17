package com.capstoneproject.repository;

import com.capstoneproject.entity.StateTaxRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface StateTaxRuleRepository extends JpaRepository<StateTaxRule, UUID> {

    @Query("SELECT r FROM StateTaxRule r "
         + "WHERE r.state.stateCode = :stateCode "
         + "AND r.taxYear = :taxYear")
    Optional<StateTaxRule> findByStateAndYear(
            @Param("stateCode") String stateCode,
            @Param("taxYear") int taxYear);
}
