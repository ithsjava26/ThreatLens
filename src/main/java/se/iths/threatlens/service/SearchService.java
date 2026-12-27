package se.iths.threatlens.service;

import org.bson.Document;
import se.iths.threatlens.repository.DocumentRepository;

import java.util.List;

public class SearchService {

    private final DocumentRepository repository =
            new DocumentRepository();

    private final CacheService cacheService =
            new CacheService();

    private static final String SEARCH_TYPE = "fulltext";
    private static final int LIMIT = 10;

    // Perform full-text search with Redis caching
    public List<Document> search(String query) {

        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException(
                    "Search query cannot be empty."
            );
        }

        // Check Redis cache
        List<Document> cachedResults =
                cacheService.getCachedResults(
                        SEARCH_TYPE, query, LIMIT
                );

        if (cachedResults != null) {
            return cachedResults;
        }

        // Search MongoDB on cache miss
        List<Document> results =
                repository.searchByText(query.trim());

        // Store results in Redis
        cacheService.cacheResults(
                SEARCH_TYPE, query, LIMIT, results
        );

        return results;
    }

    // Generate a short preview of the document content
    public String createSnippet(String content) {

        if (content == null || content.isBlank()) {
            return "No content available.";
        }

        String cleanedContent = content
                .replaceAll("\\s+", " ")
                .trim();

        if (cleanedContent.length() <= 150) {
            return cleanedContent;
        }

        return cleanedContent.substring(0, 150) + "...";
    }
}