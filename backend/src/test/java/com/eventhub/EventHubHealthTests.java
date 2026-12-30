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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies application startup, account registration, authentication, and
 * Actuator endpoints without requiring a locally running MySQL instance.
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

    @Test
    void currentAccountEndpointReturnsAuthenticatedProfile() throws Exception {
        HttpResponse<String> response = get("/api/v1/auth/me", true);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"fullName\":\"Test User\""));
        assertTrue(response.body().contains("\"email\":\"test@example.com\""));
        assertTrue(response.body().contains("\"role\":\"ATTENDEE\""));
        assertFalse(response.body().contains("password"));
    }

    @Test
    void currentAccountEndpointRequiresAuthentication() throws Exception {
        HttpResponse<String> response = get("/api/v1/auth/me", false);

        assertEquals(401, response.statusCode());
    }

    @Test
    void registrationCreatesAttendeeAndNeverReturnsPasswordHash() throws Exception {
        HttpResponse<String> response = post("""
                {"fullName":"New Attendee","email":"NEW@EXAMPLE.COM","password":"secure-pass-123"}
                """);

        assertEquals(201, response.statusCode());
        assertTrue(response.body().contains("\"email\":\"new@example.com\""));
        assertTrue(response.body().contains("\"role\":\"ATTENDEE\""));
        assertFalse(response.body().contains("password"));

        Account account = accountRepository.findByEmailIgnoreCase("new@example.com").orElseThrow();
        assertTrue(passwordEncoder.matches("secure-pass-123", account.getPasswordHash()));
    }

    @Test
    void duplicateRegistrationReturnsConflict() throws Exception {
        HttpResponse<String> response = post("""
                {"fullName":"Another Name","email":"TEST@example.com","password":"secure-pass-123"}
                """);

        assertEquals(409, response.statusCode());
        assertTrue(response.body().contains("already registered"));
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

    private HttpResponse<String> post(String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/v1/auth/register"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
