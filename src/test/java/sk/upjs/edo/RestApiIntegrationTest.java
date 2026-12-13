package sk.upjs.edo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import sk.upjs.edo.support.MysqlDaoTestSupport;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RestApiIntegrationTest extends MysqlDaoTestSupport {

    static {
        System.setProperty("DB_URL", jdbcUrl());
        System.setProperty("DB_USER", "edo");
        System.setProperty("DB_PASSWORD", "edoproject");
    }

    @Value("${local.server.port}")
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void registrationIsPublicWhileOtherRoutesRequireBasicAuthentication() throws Exception {
        HttpResponse<String> registration = register("Alice", "alice", "alice@example.com", "correct-horse");

        assertEquals(201, registration.statusCode());
        assertTrue(registration.body().contains("alice@example.com"));
        assertEquals(401, request("GET", "/users/find-all", null, null).statusCode());

        HttpResponse<String> authenticated = request("GET", "/users/find-all", null,
                RestOperations.encodeBasicAuth("alice@example.com", "correct-horse"));
        assertEquals(200, authenticated.statusCode());
        assertTrue(authenticated.body().contains("alice@example.com"));
    }

    @Test
    void returnsStructuredValidationMalformedNotFoundAndConflictErrors() throws Exception {
        HttpResponse<String> validation = register("Bad User", "baduser", "bad@example.com", "short");
        assertEquals(400, validation.statusCode());
        assertTrue(validation.body().contains("\"status\":400"));
        assertTrue(validation.body().contains("\"message\""));

        HttpResponse<String> malformed = request("POST", "/users/register", "{invalid-json", null);
        assertEquals(400, malformed.statusCode());
        assertTrue(malformed.body().contains("Malformed request body"));

        HttpResponse<String> registration = register("Alice", "alice", "alice@example.com", "correct-horse");
        assertEquals(201, registration.statusCode());
        String basicAuth = RestOperations.encodeBasicAuth("alice@example.com", "correct-horse");

        HttpResponse<String> notFound = request("GET", "/users/find-by-id/9223372036854775807", null, basicAuth);
        assertEquals(404, notFound.statusCode());
        assertTrue(notFound.body().contains("\"status\":404"));

        HttpResponse<String> duplicate = register("Another Alice", "alice", "another@example.com", "correct-horse");
        assertEquals(409, duplicate.statusCode());
        assertTrue(duplicate.body().contains("database constraint"));
    }

    private HttpResponse<String> register(String name, String username, String email, String password)
            throws Exception {
        String body = """
                {"name":"%s","username":"%s","email":"%s","password":"%s"}
                """.formatted(name, username, email, password).trim();
        return request("POST", "/users/register", body, null);
    }

    private HttpResponse<String> request(String method, String path, String body, String basicAuth)
            throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (body != null) {
            builder.header("Content-Type", "application/json");
        }
        if (basicAuth != null) {
            builder.header("Authorization", basicAuth);
        }
        HttpRequest.BodyPublisher publisher = body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body);
        return httpClient.send(builder.method(method, publisher).build(), HttpResponse.BodyHandlers.ofString());
    }
}