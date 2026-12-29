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

    // Perform semantic vector search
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

        // Generate embedding for the search query
        List<Double> queryEmbedding =
                embeddingService.generateQueryEmbedding(query.trim());

        // Retrieve stored embeddings from MongoDB
        List<Document> chunks =
                chunkRepository.findChunksWithEmbeddings();

        List<Document> results = new ArrayList<>();

        // Compare the query with each stored chunk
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

        // Return the best matching chunks
        return results.stream()
                .limit(limit)
                .toList();
    }
}
