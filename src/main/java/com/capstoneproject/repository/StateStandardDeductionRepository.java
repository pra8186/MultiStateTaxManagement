package com.capstoneproject.repository;

import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.StateStandardDeduction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface StateStandardDeductionRepository extends JpaRepository<StateStandardDeduction, UUID> {

    @Query("SELECT d FROM StateStandardDeduction d "
         + "WHERE d.state.stateCode = :stateCode "
         + "AND d.taxYear = :taxYear "
         + "AND d.filingStatus = :filingStatus")
    Optional<StateStandardDeduction> findByStateYearAndStatus(
            @Param("stateCode") String stateCode,
            @Param("taxYear") int taxYear,
            @Param("filingStatus") FilingStatus filingStatus);
}
