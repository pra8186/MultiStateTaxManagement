package com.capstoneproject.repository;

import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.StateTaxBracket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface StateTaxBracketRepository extends JpaRepository<StateTaxBracket, UUID> {

    @Query("SELECT b FROM StateTaxBracket b "
         + "WHERE b.state.stateCode = :stateCode "
         + "AND b.taxYear = :taxYear "
         + "AND b.filingStatus = :filingStatus "
         + "ORDER BY b.incomeMin ASC")
    List<StateTaxBracket> findByStateYearAndStatus(
            @Param("stateCode") String stateCode,
            @Param("taxYear") int taxYear,
            @Param("filingStatus") FilingStatus filingStatus);
}
