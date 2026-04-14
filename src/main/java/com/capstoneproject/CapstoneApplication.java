package com.capstoneproject;

import com.capstoneproject.entity.State;
import com.capstoneproject.repository.StateRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import java.util.logging.Level;
import java.util.logging.Logger;

@SpringBootApplication
@EntityScan("com.capstoneproject.entity")
@EnableJpaRepositories("com.capstoneproject.repository")
public class CapstoneApplication {

    private static final Logger LOGGER = Logger.getLogger(CapstoneApplication.class.getName());

    public static void main(String[] args) {
        SpringApplication.run(CapstoneApplication.class, args);
    }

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
