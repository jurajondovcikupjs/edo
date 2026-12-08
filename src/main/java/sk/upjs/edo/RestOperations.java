package sk.upjs.edo;

import org.springframework.web.client.RestClientException;
import tools.jackson.databind.ObjectMapper;
import sk.upjs.edo.users.User;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

public class RestOperations {

    private final ObjectMapper json;
    private final URI baseUri;
    private final HttpClient httpClient;
    private volatile String authHeader;

    public RestOperations(ObjectMapper json, URI baseUri, HttpClient httpClient) {
        this.json = json;
        this.baseUri = baseUri;
        this.httpClient = httpClient;
    }

    public <T> RestResponse<T> GETRequest(String path, Class<T> type) {
        var request = requestBuilder(path).GET().build();
        return executeRequest(request, type);
    }

    public <T> RestListResponse<T> GETListRequest(String path, Class<T> type) {
        var request = requestBuilder(path).GET().build();
        return executeListRequest(request, type);
    }

    public <T> RestResponse<T> POSTRequest(String path, T body, Class<T> type) {
        var request = requestBuilder(path)
                .header("Content-Type", "application/json")
                .method("POST", HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                .build();
        return executeRequest(request, type);
    }

    public <T> RestResponse<T> PUTRequest(String path, T body, Class<T> type) {
        var request = requestBuilder(path)
                .header("Content-Type", "application/json")
                .method("PUT", HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                .build();
        return executeRequest(request, type);
    }

    public boolean login(String email, String password) {
        String previousHeader = this.authHeader;
        setCredentials(email, password);
        try {
            var response = POSTRequest("users/login", null, User.class);
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                this.authHeader = previousHeader;
                return false;
            }
            return true;
        } catch (RuntimeException e) {
            this.authHeader = previousHeader;
            throw e;
        }
    }

    public void setCredentials(String email, String password) {
        this.authHeader = encodeBasicAuth(email, password);
    }

    public void clearCredentials() {
        this.authHeader = null;
    }

    public static String encodeBasicAuth(String email, String password) {
        String credentials = email + ":" + password;
        String encodedCredentials = Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        return "Basic " + encodedCredentials;
    }

    private HttpRequest.Builder requestBuilder(String path) {
        var builder = HttpRequest.newBuilder(this.baseUri.resolve(path));
        if (this.authHeader != null) {
            builder.header("Authorization", this.authHeader);
        }
        return builder;
    }

    private <T> RestResponse<T> executeRequest(HttpRequest request, Class<T> type) {
        HttpResponse<String> response = send(request);
        T body = response.body().isBlank() ? null : json.readValue(response.body(), type);
        return new RestResponse<>(response.statusCode(), body);
    }

    private <T> RestListResponse<T> executeListRequest(HttpRequest request, Class<T> type) {
        HttpResponse<String> response = send(request);
        List<T> body = response.body().isBlank()
                ? List.of()
                : json.readerForListOf(type).readValue(response.body());
        return new RestListResponse<>(response.statusCode(), body);
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return this.httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RestClientException("REST request interrupted", e);
        } catch (Exception e) {
            throw new RestClientException("REST request failed", e);
        }
    }

}
