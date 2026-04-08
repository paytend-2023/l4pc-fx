package com.paytend.l4pc.fx.cli;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * Lightweight HTTP client for calling FX backend REST API.
 * No Spring dependency — uses java.net.http.HttpClient.
 */
public class FxApiClient {

    private final String baseUrl;
    private final String apiKey;
    private final HttpClient http;
    private final ObjectMapper json;

    public FxApiClient(String baseUrl, String apiKey) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.json = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    public ObjectMapper json() { return json; }

    // ── GET ──────────────────────────────────────────────────────────────

    public String get(String path) throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .GET()
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10));
        if (apiKey != null && !apiKey.isBlank()) {
            builder.header("X-API-Key", apiKey);
        }
        HttpRequest req = builder.build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        checkStatus(resp);
        return resp.body();
    }

    public <T> T get(String path, Class<T> type) throws IOException, InterruptedException {
        return json.readValue(get(path), type);
    }

    public <T> T get(String path, TypeReference<T> type) throws IOException, InterruptedException {
        return json.readValue(get(path), type);
    }

    // ── POST ─────────────────────────────────────────────────────────────

    public String post(String path, Object body) throws IOException, InterruptedException {
        String bodyStr = body instanceof String ? (String) body : json.writeValueAsString(body);
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .POST(HttpRequest.BodyPublishers.ofString(bodyStr))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10));
        if (apiKey != null && !apiKey.isBlank()) {
            builder.header("X-API-Key", apiKey);
        }
        HttpRequest req = builder.build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        checkStatus(resp);
        return resp.body();
    }

    public <T> T post(String path, Object body, Class<T> type) throws IOException, InterruptedException {
        return json.readValue(post(path, body), type);
    }

    public String put(String path, Object body) throws IOException, InterruptedException {
        String bodyStr = body instanceof String ? (String) body : json.writeValueAsString(body);
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .PUT(HttpRequest.BodyPublishers.ofString(bodyStr))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10));
        if (apiKey != null && !apiKey.isBlank()) {
            builder.header("X-API-Key", apiKey);
        }
        HttpRequest req = builder.build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        checkStatus(resp);
        return resp.body();
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private void checkStatus(HttpResponse<String> resp) throws IOException {
        if (resp.statusCode() >= 400) {
            String msg;
            try {
                Map<?, ?> err = json.readValue(resp.body(), Map.class);
                msg = err.getOrDefault("code", "") + ": " + err.getOrDefault("message", resp.body());
            } catch (Exception e) {
                msg = resp.body();
            }
            throw new IOException("HTTP " + resp.statusCode() + " — " + msg);
        }
    }
}
