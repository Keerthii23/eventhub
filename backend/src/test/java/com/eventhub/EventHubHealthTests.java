package com.eventhub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.boot.actuate.health.Status;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies that the application starts and its health indicator is available
 * without requiring a locally running MySQL instance.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:eventhub-test;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class EventHubHealthTests {

    @Autowired
    private HealthEndpoint healthEndpoint;

    @Test
    void applicationContextLoads() {
        // The Spring test context must start successfully.
    }

    @Test
    void healthEndpointReportsApplicationAsUp() {
        assertEquals(Status.UP, healthEndpoint.health().getStatus());
    }
}
