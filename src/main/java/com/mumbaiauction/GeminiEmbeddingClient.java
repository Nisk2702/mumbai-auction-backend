package com.mumbaiauction;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Embeds search queries with the same model and dimensionality rag.py uses for
 * the stored listing vectors (gemini-embedding-2, 768 dims). Vectors from a
 * different model or size would not be comparable.
 */
@Component
public class GeminiEmbeddingClient {

    /** Thrown when search can't run: no API key, quota exhausted, or Gemini error. */
    public static class EmbeddingUnavailableException extends RuntimeException {
        public EmbeddingUnavailableException(String message) { super(message); }
    }

    private static final int DIMENSIONS = 768;
    private static final int CACHE_SIZE = 200;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper json = new ObjectMapper();

    // Same question asked twice costs one Gemini call, not two.
    private final Map<String, float[]> cache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, float[]> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    @Value("${gemini.api.key:}")
    private String apiKey;

    @Value("${gemini.embedding.model:gemini-embedding-2}")
    private String model;

    public float[] embed(String text) {
        String key = text.trim().toLowerCase();
        synchronized (cache) {
            float[] hit = cache.get(key);
            if (hit != null) return hit;
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new EmbeddingUnavailableException("Search is not configured (GEMINI_API_KEY is not set).");
        }

        try {
            String body = json.writeValueAsString(Map.of(
                    "model", "models/" + model,
                    "content", Map.of("parts", new Object[]{Map.of("text", text)}),
                    "outputDimensionality", DIMENSIONS));
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/"
                            + model + ":embedContent"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());

            if (resp.statusCode() == 429) {
                throw new EmbeddingUnavailableException("Search is temporarily unavailable: the Gemini quota is exhausted.");
            }
            if (resp.statusCode() != 200) {
                throw new EmbeddingUnavailableException("Search failed: Gemini returned HTTP " + resp.statusCode() + ".");
            }

            JsonNode values = json.readTree(resp.body()).path("embedding").path("values");
            if (!values.isArray() || values.size() != DIMENSIONS) {
                throw new EmbeddingUnavailableException("Search failed: unexpected embedding size " + values.size() + ".");
            }
            float[] vec = new float[DIMENSIONS];
            for (int i = 0; i < DIMENSIONS; i++) vec[i] = (float) values.get(i).asDouble();

            synchronized (cache) { cache.put(key, vec); }
            return vec;
        } catch (EmbeddingUnavailableException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new EmbeddingUnavailableException("Search was interrupted.");
        } catch (Exception e) {
            throw new EmbeddingUnavailableException("Search failed: " + e.getClass().getSimpleName() + ".");
        }
    }

    /** pgvector text literal: [0.1,0.2,...] */
    public static String toVectorLiteral(float[] vec) {
        StringBuilder sb = new StringBuilder(vec.length * 10).append('[');
        for (int i = 0; i < vec.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(vec[i]);
        }
        return sb.append(']').toString();
    }
}
