package se.iths.threatlens.config;

import redis.clients.jedis.RedisClient;

public final class RedisConnection {

    private static final String REDIS_URL =
            "redis://127.0.0.1:6379";

    private static final RedisClient client =
            RedisClient.create(REDIS_URL);

    private RedisConnection() {
    }

    // Retrieve the shared Redis client
    public static RedisClient getClient() {
        return client;
    }

    // Verify Redis connection
    public static String ping() {
        return client.ping();
    }

    // Close Redis connection
    public static void closeConnection() {
        client.close();
    }
}