package se.iths.threatlens.service;

import redis.clients.jedis.RedisClient;
import se.iths.threatlens.config.RedisConnection;

public class StatisticsService {

    private final RedisClient redis = RedisConnection.getClient();

    private static final String TOTAL_SEARCHES =
            "threatlens:stats:searches";

    private static final String CACHE_HITS =
            "threatlens:stats:cache_hits";

    private static final String CACHE_MISSES =
            "threatlens:stats:cache_misses";

    private static final String IMPORTED_CHUNKS =
            "threatlens:stats:imported_chunks";

    // Increment total searches
    public void incrementSearches() {
        redis.incr(TOTAL_SEARCHES);
    }

    // Increment cache hits
    public void incrementCacheHits() {
        redis.incr(CACHE_HITS);
    }

    // Increment cache misses
    public void incrementCacheMisses() {
        redis.incr(CACHE_MISSES);
    }

    // Increment imported chunks
    public void incrementImportedChunks(int count) {
        redis.incrBy(IMPORTED_CHUNKS, count);
    }

    // Get counter value
    private long getCounter(String key) {
        String value = redis.get(key);

        return value == null ? 0 : Long.parseLong(value);
    }

    // Display application statistics
    public void printStatistics() {
        System.out.println("\n========== STATISTICS ==========");

        System.out.println("Total searches: " +
                getCounter(TOTAL_SEARCHES));

        System.out.println("Cache hits: " +
                getCounter(CACHE_HITS));

        System.out.println("Cache misses: " +
                getCounter(CACHE_MISSES));

        System.out.println("Imported chunks: " +
                getCounter(IMPORTED_CHUNKS));

        System.out.println("================================");
    }
}