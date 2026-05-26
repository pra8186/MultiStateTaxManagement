package com.capstoneproject.repository;

import com.capstoneproject.entity.UpdateWindow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UpdateWindowRepository extends JpaRepository<UpdateWindow, UUID> {

    Optional<UpdateWindow> findFirstByOrderByUpdateWindowIdAsc();
}
