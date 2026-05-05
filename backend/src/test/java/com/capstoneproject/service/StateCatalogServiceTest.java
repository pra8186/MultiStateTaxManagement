package com.capstoneproject.service;

import com.capstoneproject.dto.StateOptionResponse;
import com.capstoneproject.entity.State;
import com.capstoneproject.repository.StateRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StateCatalogServiceTest {

    @Mock
    private StateRepository stateRepository;

    @InjectMocks
    private StateCatalogService stateCatalogService;

    @Test
    void listStatesOrderedByName_mapsEntitiesToDtos() {
        when(stateRepository.findAllByOrderByStateNameAsc()).thenReturn(List.of(
                new State("NY", "New York"),
                new State("CA", "California")));

        List<StateOptionResponse> result = stateCatalogService.listStatesOrderedByName();

        assertThat(result).extracting(StateOptionResponse::stateCode).containsExactly("NY", "CA");
        assertThat(result).extracting(StateOptionResponse::stateName).containsExactly("New York", "California");
    }
}
