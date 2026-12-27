package se.iths.threatlens.service;

import org.bson.Document;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class EmbeddingService {

    private static final String OLLAMA_URL =
            "http://localhost:11434/api/embed";

    private static final String MODEL = "nomic-embed-text";

    private static final int DIMENSIONS = 768;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    // Generate an embedding for document content
    public List<Double> generateDocumentEmbedding(String content)
            throws IOException, InterruptedException {

        return generateEmbedding(content, "search_document: ");
    }

    // Generate an embedding for a search query
    public List<Double> generateQueryEmbedding(String query)
            throws IOException, InterruptedException {

        return generateEmbedding(query, "search_query: ");
    }

    // Send text to Ollama and retrieve its embedding vector
    private List<Double> generateEmbedding(String text, String prefix)
            throws IOException, InterruptedException {

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(
                    "Embedding input cannot be empty."
            );
        }

        // Create JSON request body
        Document requestBody = new Document()
                .append("model", MODEL)
                .append("input", prefix + text)
                .append("truncate", false);

        // Build HTTP request
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(OLLAMA_URL))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(120))
                .POST(HttpRequest.BodyPublishers.ofString(
                        requestBody.toJson()
                ))
                .build();

        // Send request to Ollama
        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        // Validate HTTP response
        if (response.statusCode() != 200) {
            throw new IOException(
                    "Ollama request failed: "
                            + response.statusCode()
                            + " - " + response.body()
            );
        }

        // Convert JSON response into a Java object
        Document responseBody = Document.parse(response.body());

        Object embeddings = responseBody.get("embeddings");

        if (!(embeddings instanceof List<?> vectors)
                || vectors.isEmpty()
                || !(vectors.get(0) instanceof List<?> values)) {

            throw new IOException("Invalid embedding response.");
        }

        List<Double> embedding = new ArrayList<>();

        // Convert numeric values to Double
        for (Object value : values) {

            if (!(value instanceof Number number)
                    || !Double.isFinite(number.doubleValue())) {
                throw new IOException("Invalid embedding value.");
            }

            embedding.add(number.doubleValue());
        }

        // Verify vector dimensions
        if (embedding.size() != DIMENSIONS) {
            throw new IOException(
                    "Unexpected embedding dimensions: "
                            + embedding.size()
            );
        }

        return embedding;
    }
}
