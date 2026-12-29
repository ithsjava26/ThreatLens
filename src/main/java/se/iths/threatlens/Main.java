package se.iths.threatlens;

import com.mongodb.MongoException;
import org.bson.Document;
import se.iths.threatlens.config.MongoConnection;
import se.iths.threatlens.service.EmbeddingIndexService;
import se.iths.threatlens.service.FileImportService;
import se.iths.threatlens.service.SearchService;
import se.iths.threatlens.service.VectorSearchService;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import se.iths.threatlens.config.RedisConnection;
import redis.clients.jedis.exceptions.JedisException;
import se.iths.threatlens.service.StatisticsService;
import se.iths.threatlens.service.SearchHistoryService;

public class Main {

    public static void main(String[] args) {

        try {
            // Verify MongoDB connection
            MongoConnection.getDatabase()
                    .runCommand(new Document("ping", 1));

            System.out.println("MongoDB connection successful!");
            // Verify Redis connection
            String redisResponse = RedisConnection.ping();

            System.out.println("Redis response: " + redisResponse);

            // Initialize services
            FileImportService fileImportService =
                    new FileImportService();

            SearchService searchService =
                    new SearchService();

            EmbeddingIndexService embeddingIndexService =
                    new EmbeddingIndexService();

            VectorSearchService vectorSearchService =
                    new VectorSearchService();
            StatisticsService statisticsService =
                    new StatisticsService();
            SearchHistoryService searchHistoryService =
                    new SearchHistoryService();

            // Import documents
            Path path = Path.of("test-data");

            fileImportService.importDirectory(path);

            // Generate missing embeddings
            System.out.println(
                    "\n========== EMBEDDING INDEXING =========="
            );

            embeddingIndexService.generateMissingEmbeddings();

            System.out.println(
                    "========================================\n"
            );

            // Perform full-text search
            String query = "ransomware";

            List<Document> results = searchService.search(query);

            System.out.println(
                    "\n========== FULL-TEXT SEARCH RESULTS =========="
            );

            System.out.println("Search query: " + query);
            System.out.println("Results found: " + results.size());

            if (results.isEmpty()) {
                System.out.println("No results found.");
            }

            int position = 1;

            for (Document document : results) {

                String fileName = document.getString("fileName");
                String content = document.getString("content");
                double score = document.getDouble("score");

                String snippet = searchService.createSnippet(content);

                System.out.println("\n" + position + ". " + fileName);
                System.out.printf("Score: %.4f%n", score);
                System.out.println("Content: " + snippet);

                position++;
            }

            System.out.println(
                    "\n============================================="
            );

            // Perform semantic vector search
            String vectorQuery =
                    "How can I prevent unauthorized access to my computer network?";

            List<Document> vectorResults =
                    vectorSearchService.search(vectorQuery, 5);

            System.out.println(
                    "\n========== VECTOR SEARCH RESULTS =========="
            );

            System.out.println("Search query: " + vectorQuery);
            System.out.println("Results returned: " + vectorResults.size());

            if (vectorResults.isEmpty()) {
                System.out.println("No results found.");
            }

            int vectorPosition = 1;

            for (Document result : vectorResults) {

                String fileName = result.getString("fileName");
                String content = result.getString("content");
                int chunkIndex = result.getInteger("chunkIndex");
                double similarity = result.getDouble("score");

                String snippet = searchService.createSnippet(content);

                System.out.println(
                        "\n" + vectorPosition + ". " + fileName
                );

                System.out.println("Chunk index: " + chunkIndex);

                System.out.printf(
                        "Similarity: %.4f%n", similarity
                );

                System.out.println("Content: " + snippet);

                vectorPosition++;
            }

            System.out.println(
                    "\n==========================================="
            );

// Display Redis statistics
            statisticsService.printStatistics();
            // Display search history
            searchHistoryService.printHistory();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Embedding request interrupted.");
        } catch (MongoException e) {
            System.err.println("MongoDB error: " + e.getMessage());

        } catch (JedisException e) {
            System.err.println("Redis error: " + e.getMessage());

        } catch (InvalidPathException e) {
            System.err.println("Invalid path: " + e.getMessage());

        } catch (IOException e) {
            System.err.println("I/O error: " + e.getMessage());

        } catch (IllegalArgumentException e) {
            System.err.println("Invalid input: " + e.getMessage());

        } finally {
            MongoConnection.closeConnection();
            RedisConnection.closeConnection();
        }
    }
}