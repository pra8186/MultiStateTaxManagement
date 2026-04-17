package com.capstoneproject.repository;

import com.capstoneproject.entity.FederalTaxBracket;
import com.capstoneproject.entity.FilingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface FederalTaxBracketRepository extends JpaRepository<FederalTaxBracket, UUID> {

    @Query("SELECT f FROM FederalTaxBracket f "
         + "WHERE f.taxYear = :taxYear "
         + "AND f.filingStatus = :filingStatus "
         + "ORDER BY f.incomeMin ASC")
    List<FederalTaxBracket> findByYearAndStatus(
            @Param("taxYear") int taxYear,
            @Param("filingStatus") FilingStatus filingStatus);
}
