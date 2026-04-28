package com.capstoneproject.repository;

import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.WorkDayEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface WorkDayEntryRepositoryV1 extends JpaRepository<WorkDayEntry, UUID> {
    @Query("SELECT COUNT(DISTINCT w.state) FROM WorkDayEntry w WHERE w.taxProfile = :taxProfile")
    long countDistinctStateByTaxProfile(@Param("taxProfile") TaxProfile taxProfile);

    boolean existsByTaxProfileAndState(TaxProfile taxProfile, State state);

    List<WorkDayEntry> findByTaxProfile(TaxProfile taxProfile);

    List<WorkDayEntry> findByTaxProfileAndState(TaxProfile taxProfile, State state);

    @Query("SELECT w FROM WorkDayEntry w WHERE w.taxProfile = :taxProfile "
            + "AND w.startDate <= :endDate AND w.endDate >= :startDate")
    List<WorkDayEntry> findOverlappingEntries(@Param("taxProfile") TaxProfile taxProfile,
                                              @Param("startDate") LocalDate startDate,
                                              @Param("endDate") LocalDate endDate);
}
