package se.iths.threatlens.service;

import org.bson.Document;
import se.iths.threatlens.repository.DocumentRepository;

import java.util.List;

public class SearchService {

    private final DocumentRepository repository = new DocumentRepository();

    // Perform full-text search
    public List<Document> search(String query) {

        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException(
                    "Search query cannot be empty."
            );
        }

        return repository.searchByText(query.trim());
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