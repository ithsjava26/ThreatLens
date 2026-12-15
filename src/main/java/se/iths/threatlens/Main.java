package se.iths.threatlens;

import se.iths.threatlens.config.MongoConnection;
import org.bson.Document;

public class Main {

    public static void main(String[] args) {

        try {
            MongoConnection.getDatabase()
                    .runCommand(new Document("ping", 1));

            System.out.println("MongoDB connection successful!");

        } catch (Exception e) {
            System.out.println("Connection failed: " + e.getMessage());

        } finally {
            MongoConnection.closeConnection();
        }
    }
}