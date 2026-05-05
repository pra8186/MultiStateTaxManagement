package com.capstoneproject.repository;

import com.capstoneproject.entity.State;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StateRepository extends JpaRepository<State, String> {

    @Query("SELECT s FROM State s WHERE LOWER(s.stateName) = LOWER(:stateName)")
    Optional<State> findByStateName(@Param("stateName") String stateName);

    List<State> findAllByOrderByStateNameAsc();
}
