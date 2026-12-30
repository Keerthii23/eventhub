package com.eventhub;

import com.eventhub.account.domain.Account;
import com.eventhub.account.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies application startup and Actuator endpoints without requiring
 * a locally running MySQL instance.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:eventhub-test;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class EventHubHealthTests {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @BeforeEach
    void createAuthenticatedTestAccount() {
        accountRepository.deleteAll();
        accountRepository.save(new Account(
                "Test User", "test@example.com", passwordEncoder.encode("test-password")));
    }

    @Test
    void applicationContextLoads() {
        // The Spring test context must start successfully.
    }

    @Test
    void healthEndpointReportsApplicationAsUp() throws Exception {
        HttpResponse<String> response = get("/actuator/health", false);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"status\":\"UP\""));
    }

    @Test
    void infoEndpointExposesNonSensitiveApplicationMetadata() throws Exception {
        HttpResponse<String> response = get("/actuator/info", true);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("EventHub API"));
        assertTrue(response.body().contains("0.1.0"));
    }

    private HttpResponse<String> get(String path, boolean authenticated) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .GET();

        if (authenticated) {
            String credentials = Base64.getEncoder()
                    .encodeToString("test@example.com:test-password".getBytes());
            request.header("Authorization", "Basic " + credentials);
        }

        return httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
