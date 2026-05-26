package com.capstoneproject.repository;

import com.capstoneproject.entity.WorkDayEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface WorkDayEntryRepository extends JpaRepository<WorkDayEntry, UUID> {
    @Query("SELECT w FROM WorkDayEntry w "
         + "JOIN FETCH w.state "
         + "WHERE w.taxProfile.profileId = :profileId")
    List<WorkDayEntry> findByTaxProfileId(@Param("profileId") UUID profileId);

    @Query("SELECT w FROM WorkDayEntry w "
         + "JOIN FETCH w.state "
         + "JOIN FETCH w.taxProfile tp "
         + "JOIN FETCH tp.homeState "
         + "WHERE tp.user.userId = :userId "
         + "AND w.startDate <= :endDate AND w.endDate >= :startDate "
         + "ORDER BY w.startDate ASC, w.entryId ASC")
    List<WorkDayEntry> findOverlappingByUserId(@Param("userId") UUID userId,
                                               @Param("startDate") LocalDate startDate,
                                               @Param("endDate") LocalDate endDate);
}
