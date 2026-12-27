package se.iths.threatlens.service;

import org.bson.Document;
import se.iths.threatlens.repository.ChunkRepository;
import se.iths.threatlens.util.VectorUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class VectorSearchService {

    private final ChunkRepository chunkRepository =
            new ChunkRepository();

    private final EmbeddingService embeddingService =
            new EmbeddingService();

    private final CacheService cacheService =
            new CacheService();

    private static final String SEARCH_TYPE = "vector";

    // Perform semantic vector search with Redis caching
    public List<Document> search(String query, int limit)
            throws IOException, InterruptedException {

        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException(
                    "Search query cannot be empty."
            );
        }

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Limit must be greater than zero."
            );
        }

        // Check Redis cache
        List<Document> cachedResults =
                cacheService.getCachedResults(
                        SEARCH_TYPE, query, limit
                );

        if (cachedResults != null) {
            return cachedResults;
        }

        // Generate embedding for the search query
        List<Double> queryEmbedding =
                embeddingService.generateQueryEmbedding(query.trim());

        // Retrieve stored embeddings from MongoDB
        List<Document> chunks =
                chunkRepository.findChunksWithEmbeddings();

        List<Document> results = new ArrayList<>();

        // Compare query with each stored chunk
        for (Document chunk : chunks) {

            List<Double> chunkEmbedding =
                    chunk.getList("embedding", Double.class);

            double similarity = VectorUtil.cosineSimilarity(
                    queryEmbedding,
                    chunkEmbedding
            );

            Document result = new Document()
                    .append("documentId", chunk.getObjectId("documentId"))
                    .append("fileName", chunk.getString("fileName"))
                    .append("chunkIndex", chunk.getInteger("chunkIndex"))
                    .append("content", chunk.getString("content"))
                    .append("score", similarity);

            results.add(result);
        }

        // Sort results by highest similarity
        results.sort(
                Comparator.comparingDouble(
                        (Document result) -> result.getDouble("score")
                ).reversed()
        );

        // Select the best matching chunks
        List<Document> topResults = results.stream()
                .limit(limit)
                .toList();

        // Store results in Redis
        cacheService.cacheResults(
                SEARCH_TYPE, query, limit, topResults
        );

        return topResults;
    }
}