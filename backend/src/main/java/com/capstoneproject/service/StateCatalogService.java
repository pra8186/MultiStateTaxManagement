package com.capstoneproject.service;

import com.capstoneproject.dto.StateOptionResponse;
import com.capstoneproject.repository.StateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StateCatalogService {

    private final StateRepository stateRepository;

    public StateCatalogService(StateRepository stateRepository) {
        this.stateRepository = stateRepository;
    }

    @Transactional(readOnly = true)
    public List<StateOptionResponse> listStatesOrderedByName() {
        return stateRepository.findAllByOrderByStateNameAsc().stream()
                .map(s -> new StateOptionResponse(s.getStateCode(), s.getStateName()))
                .toList();
    }
}
