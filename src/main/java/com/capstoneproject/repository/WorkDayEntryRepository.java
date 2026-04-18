package com.capstoneproject.repository;

import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.WorkDayEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface WorkDayEntryRepository extends JpaRepository<WorkDayEntry, UUID> {

    @Query("SELECT w FROM WorkDayEntry w "
         + "JOIN FETCH w.state "
         + "WHERE w.taxProfile.profileId = :profileId")
    List<WorkDayEntry> findByTaxProfileId(@Param("profileId") UUID profileId);

    @Query("SELECT COUNT(DISTINCT w.state) FROM WorkDayEntry w WHERE w.taxProfile = :taxProfile")
    long countDistinctStateByTaxProfile(@Param("taxProfile") TaxProfile taxProfile);

    boolean existsByTaxProfileAndState(TaxProfile taxProfile, State state);

    List<WorkDayEntry> findByTaxProfile(TaxProfile taxProfile);

    List<WorkDayEntry> findByTaxProfileAndState(TaxProfile taxProfile, State state);
}
