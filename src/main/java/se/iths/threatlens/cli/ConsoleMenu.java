package se.iths.threatlens.cli;

import com.mongodb.MongoException;
import org.bson.Document;
import redis.clients.jedis.exceptions.JedisException;
import se.iths.threatlens.service.EmbeddingIndexService;
import se.iths.threatlens.service.FileImportService;
import se.iths.threatlens.service.SearchHistoryService;
import se.iths.threatlens.service.SearchService;
import se.iths.threatlens.service.StatisticsService;
import se.iths.threatlens.service.VectorSearchService;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

public class ConsoleMenu {

    private final Scanner scanner = new Scanner(System.in);

    private final FileImportService fileImportService =
            new FileImportService();

    private final SearchService searchService =
            new SearchService();

    private final VectorSearchService vectorSearchService =
            new VectorSearchService();

    private final EmbeddingIndexService embeddingIndexService =
            new EmbeddingIndexService();

    private final SearchHistoryService searchHistoryService =
            new SearchHistoryService();

    private final StatisticsService statisticsService =
            new StatisticsService();

    private static final int VECTOR_LIMIT = 5;

    // Start the interactive menu
    public void start() {

        boolean running = true;

        while (running) {

            printMenu();

            if (!scanner.hasNextLine()) {
                break;
            }

            String choice = scanner.nextLine().trim();

            try {

                switch (choice) {

                    case "1" -> importFile();

                    case "2" -> importDirectory();

                    case "3" -> fullTextSearch();

                    case "4" -> vectorSearch();

                    case "5", "history" -> showHistory();

                    case "6", "stats" ->
                            statisticsService.printStatistics();

                    case "0", "exit" -> {
                        running = false;
                        System.out.println("Closing ThreatLens...");
                    }

                    default -> System.out.println(
                            "Invalid option. Please try again."
                    );
                }

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();
                System.err.println("Operation interrupted.");
                running = false;

            } catch (MongoException e) {

                System.err.println(
                        "MongoDB error: " + e.getMessage()
                );

            } catch (JedisException e) {

                System.err.println(
                        "Redis error: " + e.getMessage()
                );

            } catch (IOException e) {

                System.err.println(
                        "I/O error: " + e.getMessage()
                );

            } catch (IllegalArgumentException e) {

                System.err.println(
                        "Invalid input: " + e.getMessage()
                );
            }
        }
    }

    // Display the main menu
    private void printMenu() {

        System.out.println("""
                
                ========================================
                              THREATLENS
                       Cybersecurity Search Engine
                ========================================

                1. Import file
                2. Import directory
                3. Full-text search
                4. Semantic vector search
                5. Search history (history)
                6. Statistics (stats)
                0. Exit (exit)

                ========================================
                """);

        System.out.print("Choose an option: ");
    }

    // Read and validate user input
    private String readInput(String message) {

        System.out.print(message);

        if (!scanner.hasNextLine()) {
            throw new IllegalArgumentException("Input closed.");
        }

        String input = scanner.nextLine().trim();

        if (input.isBlank()) {
            throw new IllegalArgumentException(
                    "Input cannot be empty."
            );
        }

        return input;
    }

    // Import a single file
    private void importFile()
            throws IOException, InterruptedException {

        String input = readInput("Enter file path: ");

        Path path = Path.of(input);

        fileImportService.importFile(path);

        embeddingIndexService.generateMissingEmbeddings();
    }

    // Import all supported files from a directory
    private void importDirectory()
            throws IOException, InterruptedException {

        String input = readInput("Enter directory path: ");

        Path path = Path.of(input);

        fileImportService.importDirectory(path);

        embeddingIndexService.generateMissingEmbeddings();
    }

    // Perform full-text search
    private void fullTextSearch() {

        String query = readInput("Enter search query: ");

        performFullTextSearch(query);
    }

    private void performFullTextSearch(String query) {

        List<Document> results = searchService.search(query);

        System.out.println(
                "\n========== FULL-TEXT SEARCH =========="
        );

        System.out.println("Search query: " + query);
        System.out.println("Results found: " + results.size());

        if (results.isEmpty()) {
            System.out.println("No results found.");
            return;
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
                "======================================"
        );
    }

    // Perform semantic vector search
    private void vectorSearch()
            throws IOException, InterruptedException {

        String query = readInput("Enter your question: ");

        performVectorSearch(query);
    }

    private void performVectorSearch(String query)
            throws IOException, InterruptedException {

        List<Document> results =
                vectorSearchService.search(query, VECTOR_LIMIT);

        System.out.println(
                "\n========== VECTOR SEARCH =========="
        );

        System.out.println("Search query: " + query);
        System.out.println("Results returned: " + results.size());

        if (results.isEmpty()) {
            System.out.println("No results found.");
            return;
        }

        int position = 1;

        for (Document result : results) {

            String fileName = result.getString("fileName");
            String content = result.getString("content");
            int chunkIndex = result.getInteger("chunkIndex");
            double similarity = result.getDouble("score");

            String snippet = searchService.createSnippet(content);

            System.out.println("\n" + position + ". " + fileName);
            System.out.println("Chunk index: " + chunkIndex);

            System.out.printf(
                    "Similarity: %.4f%n", similarity
            );

            System.out.println("Content: " + snippet);

            position++;
        }

        System.out.println(
                "==================================="
        );
    }

    // Display and reuse previous searches
    private void showHistory()
            throws IOException, InterruptedException {

        List<String> history = searchHistoryService.getHistory();

        System.out.println(
                "\n========== SEARCH HISTORY =========="
        );

        if (history.isEmpty()) {
            System.out.println("No search history found.");
            return;
        }

        for (int i = 0; i < history.size(); i++) {

            System.out.println(
                    (i + 1) + ". " + history.get(i)
            );
        }

        System.out.println("0. Return to main menu");

        String input = readInput(
                "Select a search to run again: "
        );

        int choice = Integer.parseInt(input);

        if (choice == 0) {
            return;
        }

        if (choice < 1 || choice > history.size()) {
            System.out.println("Invalid history selection.");
            return;
        }

        String entry = history.get(choice - 1);

        String[] parts = entry.split(": ", 2);

        if (parts.length != 2) {
            System.out.println("Invalid history entry.");
            return;
        }

        String searchType = parts[0];
        String query = parts[1];

        switch (searchType) {

            case "fulltext" -> performFullTextSearch(query);

            case "vector" -> performVectorSearch(query);

            default -> System.out.println(
                    "Unknown search type."
            );
        }
    }
}
