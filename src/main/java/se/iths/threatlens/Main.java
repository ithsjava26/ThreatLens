package se.iths.threatlens;

import se.iths.threatlens.config.MongoConnection;
import org.bson.Document;
import se.iths.threatlens.service.FileImportService;
import java.nio.file.Path;


public class Main {

    public static void main(String[] args) {

        try {
            MongoConnection.getDatabase()
                    .runCommand(new Document("ping", 1));

            System.out.println("MongoDB connection successful!");
            FileImportService fileImportService = new FileImportService();

            Path path = Path.of("test-data/phishing.txt");

            fileImportService.importFile(path);
        } catch (Exception e) {
            System.out.println("Connection failed: " + e.getMessage());

        } finally {
            MongoConnection.closeConnection();
        }
    }
}