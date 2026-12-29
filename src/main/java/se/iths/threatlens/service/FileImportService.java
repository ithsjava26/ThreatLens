package se.iths.threatlens.service;

import com.mongodb.MongoException;
import org.bson.Document;
import org.bson.types.ObjectId;
import redis.clients.jedis.exceptions.JedisException;
import se.iths.threatlens.model.TextChunk;
import se.iths.threatlens.model.TextDocument;
import se.iths.threatlens.repository.ChunkRepository;
import se.iths.threatlens.repository.DocumentRepository;
import se.iths.threatlens.util.HashUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public class FileImportService {

    private final DocumentRepository repository =
            new DocumentRepository();

    private final ChunkingService chunkingService =
            new ChunkingService();

    private final StatisticsService statisticsService =
            new StatisticsService();

    private final CacheService cacheService =
            new CacheService();

    private ChunkRepository chunkRepository;

    // Initialize chunk storage only when needed
    private ChunkRepository getChunkRepository() {

        if (chunkRepository == null) {
            chunkRepository = new ChunkRepository();
        }

        return chunkRepository;
    }

    // Check whether the file format is supported
    private boolean isSupportedFile(Path path) {

        String fileName = path.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT);

        return fileName.endsWith(".txt") ||
                fileName.endsWith(".md");
    }

    // Validate and read file content
    public String readFile(Path path) throws IOException {

        if (!Files.exists(path)) {
            throw new IOException(
                    "File does not exist: " + path
            );
        }

        if (!Files.isRegularFile(path)) {
            throw new IOException(
                    "Invalid file: " + path
            );
        }

        if (!isSupportedFile(path)) {
            throw new IOException(
                    "Unsupported file format: " + path
            );
        }

        String content = Files.readString(path);

        if (content.isBlank()) {
            throw new IOException(
                    "File is empty: " + path
            );
        }

        return content;
    }

    // Import a single file into MongoDB
    public void importFile(Path path) throws IOException {

        Path absolutePath = path.toAbsolutePath().normalize();

        String content = readFile(absolutePath);

        String filePath = absolutePath.toString();
        String fileName = absolutePath.getFileName().toString();

        String contentHash = HashUtil.sha256(content);

        Document existingDocument =
                repository.findByFilePath(filePath);

        ObjectId documentId = existingDocument == null
                ? new ObjectId()
                : existingDocument.getObjectId("_id");

        ObjectId currentVersion = existingDocument == null
                ? null
                : existingDocument.getObjectId("chunkVersion");

        String existingHash = existingDocument == null
                ? null
                : existingDocument.getString("contentHash");

        // Generate the expected chunks in memory
        List<TextChunk> chunks = chunkingService.createChunks(
                documentId,
                content
        );

        // Skip unchanged documents with complete chunks
        if (existingDocument != null &&
                contentHash.equals(existingHash)) {

            if (areChunksComplete(
                    documentId, currentVersion, chunks)) {

                System.out.println(
                        "Document unchanged, skipping: " + fileName
                );

                return;
            }

            System.out.println(
                    "Missing or inconsistent chunks: " + fileName
            );
        }

        // Create a new independent chunk version
        ObjectId newVersion = new ObjectId();

        // Store and verify chunks before publishing the document
        try {

            getChunkRepository().saveChunkVersion(
                    documentId,
                    newVersion,
                    chunks
            );

            if (!areChunksComplete(
                    documentId, newVersion, chunks)) {

                throw new IOException(
                        "Chunk verification failed: " + fileName
                );
            }

        } catch (MongoException | IOException e) {

            cleanupUnpublishedVersion(documentId, newVersion);

            throw e;
        }

        TextDocument textDocument = new TextDocument(
                documentId,
                fileName,
                filePath,
                content,
                contentHash,
                Instant.now()
        );

        boolean published;

        // Publish the new document or update its active version
        if (existingDocument == null) {

            published = repository.save(
                    textDocument,
                    newVersion
            );

        } else {

            published = repository.publishVersion(
                    textDocument,
                    existingHash,
                    currentVersion,
                    newVersion
            );
        }

        // Prevent overwriting a concurrent document update
        if (!published) {

            cleanupUnpublishedVersion(documentId, newVersion);

            throw new IOException(
                    "Document changed during import. Retry: "
                            + fileName
            );
        }

        // Update Redis after successful publication
        try {

            // Invalidate cached search results
            cacheService.invalidateCache();

            // Update imported chunks counter
            statisticsService.incrementImportedChunks(
                    chunks.size()
            );

        } catch (JedisException e) {

            System.err.println(
                    "MongoDB published " + fileName
                            + " but Redis updates failed."
                            + " Cached results or statistics may be stale: "
                            + e.getMessage()
            );

            throw e;

        } finally {

            // Remove the previous version after publication
            if (existingDocument != null) {

                cleanupPreviousVersion(
                        documentId,
                        currentVersion,
                        fileName
                );
            }
        }

        if (existingDocument == null) {

            System.out.println(
                    "Document imported: " + fileName
            );

        } else if (contentHash.equals(existingHash)) {

            System.out.println(
                    "Document chunks repaired: " + fileName
            );

        } else {

            System.out.println(
                    "Document updated: " + fileName
            );
        }

        System.out.println(
                "Chunks saved: " + chunks.size()
                        + " for " + fileName
        );
    }

    // Import all supported files from a directory
    public void importDirectory(Path directory)
            throws IOException {

        if (!Files.exists(directory)) {

            throw new IOException(
                    "Directory does not exist: " + directory
            );
        }

        if (!Files.isDirectory(directory)) {

            throw new IOException(
                    "Invalid directory: " + directory
            );
        }

        try (Stream<Path> paths = Files.list(directory)) {

            List<Path> files = paths
                    .filter(Files::isRegularFile)
                    .toList();

            if (files.isEmpty()) {

                System.out.println(
                        "No files found in: " + directory
                );

                return;
            }

            for (Path path : files) {

                if (!isSupportedFile(path)) {

                    System.out.println(
                            "Unsupported file format, skipping: "
                                    + path.getFileName()
                    );

                    continue;
                }

                try {

                    importFile(path);

                } catch (IOException | MongoException e) {

                    System.err.println(
                            "Import failed for "
                                    + path.getFileName()
                                    + ": " + e.getMessage()
                    );
                }
            }
        }
    }

    // Remove the previous active chunk version
    private void cleanupPreviousVersion(
            ObjectId documentId,
            ObjectId currentVersion,
            String fileName) {

        try {

            getChunkRepository().deleteChunkVersion(
                    documentId,
                    currentVersion
            );

        } catch (MongoException e) {

            System.err.println(
                    "Previous chunk cleanup failed for "
                            + fileName + ": " + e.getMessage()
            );
        }
    }

    // Verify chunk count, order and content
    private boolean areChunksComplete(
            ObjectId documentId,
            ObjectId chunkVersion,
            List<TextChunk> expectedChunks) {

        List<Document> storedChunks =
                getChunkRepository().findByVersion(
                        documentId,
                        chunkVersion
                );

        if (expectedChunks.isEmpty() ||
                storedChunks.size() != expectedChunks.size()) {

            return false;
        }

        for (int i = 0; i < expectedChunks.size(); i++) {

            TextChunk expected = expectedChunks.get(i);
            Document stored = storedChunks.get(i);

            if (!Integer.valueOf(expected.getChunkIndex())
                    .equals(stored.get("chunkIndex"))) {

                return false;
            }

            if (!expected.getContent()
                    .equals(stored.getString("content"))) {

                return false;
            }
        }

        return true;
    }

    // Remove an unpublished chunk version after a failed import
    private void cleanupUnpublishedVersion(
            ObjectId documentId,
            ObjectId chunkVersion) {

        try {

            getChunkRepository().deleteChunkVersion(
                    documentId,
                    chunkVersion
            );

        } catch (MongoException e) {

            System.err.println(
                    "Chunk cleanup failed: " + e.getMessage()
            );
        }
    }
}