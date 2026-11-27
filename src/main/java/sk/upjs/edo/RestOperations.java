package sk.upjs.edo;

import org.springframework.web.client.RestClientException;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class RestOperations {

    private final ObjectMapper json;
    private final URI baseUri;
    private final HttpClient httpClient;

    public RestOperations(ObjectMapper json, URI baseUri, HttpClient httpClient) {
        this.json = json;
        this.baseUri = baseUri;
        this.httpClient = httpClient;
    }

    public <T> RestResponse<T> GETRequest(String path, Class<T> type) {
        var request = HttpRequest.newBuilder(this.baseUri.resolve(path)).GET().build();
        return executeRequest(request, type);
    }

    public <T> RestListResponse<T> GETListRequest(String path, Class<T> type) {
        var request = HttpRequest.newBuilder(this.baseUri.resolve(path)).GET().build();
        return executeListRequest(request, type);
    }

    public <T> RestResponse<T> POSTRequest(String path, T body, Class<T> type) {
        var request = HttpRequest.newBuilder(this.baseUri.resolve(path))
                .header("Content-Type", "application/json")
                .method("POST", HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                .build();
        return executeRequest(request, type);
    }

    public <T> RestResponse<T> PUTRequest(String path, T body, Class<T> type) {
        var request = HttpRequest.newBuilder(this.baseUri.resolve(path))
                .header("Content-Type", "application/json")
                .method("PUT", HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                .build();
        return executeRequest(request, type);
    }

    private <T> RestResponse<T> executeRequest(HttpRequest request, Class<T> type) {
        HttpResponse<String> response = null;
        try {
            response = this.httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RestClientException("REST request interrupted", e);
        } catch (Exception e) {
            throw new RestClientException("REST request failed", e);
        }
        return new RestResponse<>(response.statusCode(), json.readValue(response.body(), type));
    }

}
