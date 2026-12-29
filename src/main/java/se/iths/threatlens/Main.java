package se.iths.threatlens;

import com.mongodb.MongoException;
import org.bson.Document;
import redis.clients.jedis.exceptions.JedisException;
import se.iths.threatlens.cli.ConsoleMenu;
import se.iths.threatlens.config.MongoConnection;
import se.iths.threatlens.config.RedisConnection;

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

            // Start the interactive menu
            ConsoleMenu consoleMenu = new ConsoleMenu();

            consoleMenu.start();

        } catch (MongoException e) {

            System.err.println("MongoDB error: " + e.getMessage());

        } catch (JedisException e) {

            System.err.println("Redis error: " + e.getMessage());

        } finally {

            MongoConnection.closeConnection();
            RedisConnection.closeConnection();

            System.out.println("Connections closed.");
        }
    }
}