package com.bitsbids;

import com.bitsbids.models.User;
import com.bitsbids.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test that verifies:
 * 1. Flyway migrations run cleanly against PostgreSQL (via Testcontainers)
 * 2. All JPA entities map correctly to the database schema
 * 3. Repository queries compile and execute
 *
 * Requires Docker to be running (Testcontainers spins up PostgreSQL).
 */
@SpringBootTest
@ActiveProfiles("test")
@EnabledIf("isDockerAvailable")
class DatabaseSetupTest {

    @Autowired
    private UserRepository userRepository;

    static boolean isDockerAvailable() {
        try {
            Process process = new ProcessBuilder("docker", "info")
                    .redirectErrorStream(true)
                    .start();
            int exitCode = process.waitFor();
            return exitCode == 0;
        } catch (Exception e) {
            return false;
        }
    }

    @Test
    void contextLoadsWithFlywayMigrationsAndEntityValidation() {
        // If we get here, it means:
        // - Testcontainers started a PostgreSQL instance
        // - Flyway ran all migrations successfully
        // - Hibernate validated all entity mappings against the schema
        // - Spring context loaded without errors
        assertNotNull(userRepository);
    }

    @Test
    void canSaveAndRetrieveUser() {
        User user = new User();
        user.setBitsEmail("test@bits-pilani.ac.in");
        user.setDisplayAlias("TestUser");

        User saved = userRepository.save(user);
        assertNotNull(saved.getId());

        User found = userRepository.findByBitsEmail("test@bits-pilani.ac.in").orElse(null);
        assertNotNull(found);
        assertEquals("TestUser", found.getDisplayAlias());
        assertEquals(saved.getId(), found.getId());
    }
}
