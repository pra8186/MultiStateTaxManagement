package com.capstoneproject.config;

import com.capstoneproject.entity.State;
import com.capstoneproject.repository.StateRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.logging.Level;
import java.util.logging.Logger;

@Configuration
@Profile("1test")
public class StateSeedConfig {

    private static final Logger LOGGER = Logger.getLogger(StateSeedConfig.class.getName());

    @Bean
    CommandLineRunner seedStates(StateRepository stateRepository) {
        return args -> {
            try {
                if (stateRepository.count() == 0) {
                    LOGGER.log(Level.INFO, "Seeding states table...");
                    stateRepository.save(new State("CA", "California"));
                    stateRepository.save(new State("NY", "New York"));
                    stateRepository.save(new State("TX", "Texas"));
                    stateRepository.save(new State("FL", "Florida"));
                    stateRepository.save(new State("NJ", "New Jersey"));
                    stateRepository.save(new State("MA", "Massachusetts"));
                    stateRepository.save(new State("CT", "Connecticut"));
                    LOGGER.log(Level.INFO, "States seeded successfully.");
                }
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Failed to seed states: " + e.getMessage(), e);
                throw e;
            }
        };
    }
}
