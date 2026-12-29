package se.iths.threatlens.service;

import org.bson.Document;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.params.SetParams;
import se.iths.threatlens.config.RedisConnection;
import se.iths.threatlens.util.HashUtil;

import java.util.List;

public class CacheService {

    private static final int TTL_SECONDS = 300;
    private static final String CACHE_VERSION_KEY =
            "threatlens:cache_version";

    private final RedisClient redis = RedisConnection.getClient();
    private final StatisticsService statisticsService =
            new StatisticsService();
    private final SearchHistoryService searchHistoryService =
            new SearchHistoryService();

    // Create a versioned cache key
    private String createCacheKey(String searchType,
                                  String query,
                                  int limit) {

        String version = getCacheVersion();

        return "threatlens:cache:v" + version
                + ":" + searchType
                + ":" + limit
                + ":" + HashUtil.sha256(query.trim());
    }

    // Retrieve search results from Redis
    public List<Document> getCachedResults(String searchType,
                                           String query,
                                           int limit) {

        String key = createCacheKey(searchType, query, limit);

        String cachedData = redis.get(key);

        // Count total searches
        statisticsService.incrementSearches();
        // Save search query in Redis history
        searchHistoryService.addSearch(searchType, query);

        if (cachedData == null) {

            statisticsService.incrementCacheMisses();

            System.out.println("[CACHE MISS] Searching database...");
            return null;
        }

        statisticsService.incrementCacheHits();

        System.out.println("[CACHE HIT] Results loaded from Redis.");

        Document document = Document.parse(cachedData);

        return document.getList("results", Document.class);
    }
    // Store search results with an expiration time
    public void cacheResults(String searchType,
                             String query,
                             int limit,
                             List<Document> results) {

        String key = createCacheKey(searchType, query, limit);

        Document document = new Document("results", results);

        redis.set(
                key,
                document.toJson(),
                SetParams.setParams().ex(TTL_SECONDS)
        );

        System.out.println(
                "Results cached for " + TTL_SECONDS + " seconds."
        );
    }

    // Retrieve remaining cache lifetime
    public long getRemainingTTL(String searchType,
                                String query,
                                int limit) {

        String key = createCacheKey(searchType, query, limit);

        return redis.ttl(key);
    }
    // Get the current cache version
    private String getCacheVersion() {

        String version = redis.get(CACHE_VERSION_KEY);

        return version == null ? "0" : version;
    }

    // Invalidate cached search results
    public void invalidateCache() {

        long newVersion = redis.incr(CACHE_VERSION_KEY);

        System.out.println(
                "[CACHE INVALIDATED] New version: " + newVersion
        );
    }
}
