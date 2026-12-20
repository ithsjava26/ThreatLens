package se.iths.threatlens;

import com.mongodb.MongoException;
import org.bson.Document;
import se.iths.threatlens.config.MongoConnection;
import se.iths.threatlens.service.FileImportService;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public class Main {

    public static void main(String[] args) {

        try {
            // Verify MongoDB connection
            MongoConnection.getDatabase()
                    .runCommand(new Document("ping", 1));

            System.out.println("MongoDB connection successful!");

            FileImportService fileImportService = new FileImportService();

            Path path = Path.of("test-data");

            fileImportService.importDirectory(path);

        } catch (MongoException e) {
            System.err.println("MongoDB error: " + e.getMessage());

        } catch (InvalidPathException e) {
            System.err.println("Invalid path: " + e.getMessage());

        } catch (IOException e) {
            System.err.println("File import error: " + e.getMessage());

        } finally {
            MongoConnection.closeConnection();
        }
    }
}