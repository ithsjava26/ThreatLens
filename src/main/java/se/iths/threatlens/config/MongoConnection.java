package se.iths.threatlens.config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

public class MongoConnection {

    private static final String URI = "mongodb://localhost:27017";
    private static final String DATABASE_NAME = "threatlens";

    private static MongoClient mongoClient;
    private static MongoDatabase mongoDatabase;

    public static MongoDatabase getDatabase() {
        if (mongoDatabase == null) {
            mongoClient = MongoClients.create(URI);
            mongoDatabase = mongoClient.getDatabase(DATABASE_NAME);
        }
        return mongoDatabase;
    }

    public static void closeConnection() {
        if (mongoClient != null) {
            mongoClient.close();
            mongoClient = null;
            mongoDatabase = null;
        }
    }
}