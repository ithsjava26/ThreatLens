package se.iths.threatlens;

import com.mongodb.MongoException;
import org.bson.Document;
import se.iths.threatlens.config.MongoConnection;
import se.iths.threatlens.service.FileImportService;
import se.iths.threatlens.service.SearchService;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

public class Main {

    public static void main(String[] args) {

        try {
            // Verify MongoDB connection
            MongoConnection.getDatabase()
                    .runCommand(new Document("ping", 1));

            System.out.println("MongoDB connection successful!");

            // Import documents
            FileImportService fileImportService = new FileImportService();

            Path path = Path.of("test-data");

            fileImportService.importDirectory(path);

            // Perform full-text search
            SearchService searchService = new SearchService();

            String query = "ransomware";

            List<Document> results = searchService.search(query);

            System.out.println("\n========== SEARCH RESULTS ==========");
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

            System.out.println("\n====================================");

        } catch (MongoException e) {
            System.err.println("MongoDB error: " + e.getMessage());

        } catch (InvalidPathException e) {
            System.err.println("Invalid path: " + e.getMessage());

        } catch (IOException e) {
            System.err.println("File import error: " + e.getMessage());

        } catch (IllegalArgumentException e) {
            System.err.println("Invalid input: " + e.getMessage());

        } finally {
            MongoConnection.closeConnection();
        }
    }
}