package se.iths.threatlens.service;

import redis.clients.jedis.RedisClient;
import se.iths.threatlens.config.RedisConnection;

import java.util.List;

public class SearchHistoryService {

    private static final String HISTORY_KEY =
            "threatlens:recent:queries";

    private static final int MAX_HISTORY = 10;

    private final RedisClient redis =
            RedisConnection.getClient();

    // Save a search query in Redis
    public void addSearch(String searchType, String query) {

        String entry = searchType + ": " + query.trim();

        redis.lpush(HISTORY_KEY, entry);

        // Keep only the 10 most recent searches
        redis.ltrim(HISTORY_KEY, 0, MAX_HISTORY - 1);
    }

    // Retrieve search history
    public List<String> getHistory() {

        return redis.lrange(HISTORY_KEY, 0, MAX_HISTORY - 1);
    }

    // Display search history
    public void printHistory() {

        List<String> history = getHistory();

        System.out.println(
                "\n========== SEARCH HISTORY =========="
        );

        if (history.isEmpty()) {
            System.out.println("No search history found.");
        }

        int position = 1;

        for (String entry : history) {
            System.out.println(position + ". " + entry);
            position++;
        }

        System.out.println(
                "===================================="
        );
    }
}
