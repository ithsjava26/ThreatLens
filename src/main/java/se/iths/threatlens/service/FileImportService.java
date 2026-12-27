package se.iths.threatlens.service;

import org.bson.Document;
import org.bson.types.ObjectId;
import se.iths.threatlens.model.TextDocument;
import se.iths.threatlens.repository.DocumentRepository;
import se.iths.threatlens.util.HashUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Locale;
import java.util.stream.Stream;
import se.iths.threatlens.model.TextChunk;
import se.iths.threatlens.repository.ChunkRepository;
import java.util.List;

public class FileImportService {

    private final DocumentRepository repository = new DocumentRepository();
    private final ChunkingService chunkingService = new ChunkingService();
    private final ChunkRepository chunkRepository = new ChunkRepository();

    private final StatisticsService statisticsService =
            new StatisticsService();
    private final CacheService cacheService =
            new CacheService();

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
            throw new IOException("File does not exist: " + path);
        }

        if (!Files.isRegularFile(path)) {
            throw new IOException("Invalid file: " + path);
        }

        if (!isSupportedFile(path)) {
            throw new IOException("Unsupported file format: " + path);
        }

        String content = Files.readString(path);

        if (content.isBlank()) {
            throw new IOException("File is empty: " + path);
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

        Document existingDocument = repository.findByFilePath(filePath);

        // Save new document
        if (existingDocument == null) {

            TextDocument textDocument = new TextDocument(
                    new ObjectId(),
                    fileName,
                    filePath,
                    content,
                    contentHash,
                    Instant.now()
            );

            boolean inserted = repository.save(textDocument);

            if (inserted) {

                System.out.println("Document imported: " + fileName);

                processChunks(
                        textDocument.getId(),
                        content,
                        fileName
                );

            } else {
                System.out.println("Document already exists: " + fileName);
            }

            return;
        }

        ObjectId documentId = existingDocument.getObjectId("_id");

        String existingHash = existingDocument.getString("contentHash");

        // Check unchanged documents
        if (contentHash.equals(existingHash)) {

            if (chunkRepository.findByDocumentId(documentId).isEmpty()) {

                System.out.println("Missing chunks: " + fileName);

                processChunks(documentId, content, fileName);

            } else {

                System.out.println(
                        "Document unchanged, skipping: " + fileName
                );
            }

            return;
        }

        // Update modified document
        TextDocument updatedDocument = new TextDocument(
                documentId,
                fileName,
                filePath,
                content,
                contentHash,
                Instant.now()
        );

        repository.update(updatedDocument);

        System.out.println("Document updated: " + fileName);

        // Regenerate chunks for updated content
        processChunks(documentId, content, fileName);
    }

    // Import all supported files from a directory
    public void importDirectory(Path directory) throws IOException {

        if (!Files.exists(directory)) {
            throw new IOException("Directory does not exist: " + directory);
        }

        if (!Files.isDirectory(directory)) {
            throw new IOException("Invalid directory: " + directory);
        }

        try (Stream<Path> paths = Files.list(directory)) {

            var files = paths
                    .filter(Files::isRegularFile)
                    .toList();

            if (files.isEmpty()) {
                System.out.println("No files found in: " + directory);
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

                } catch (IOException e) {
                    System.err.println(
                            "Import failed: " + e.getMessage()
                    );
                }
            }
        }
    }
    // Generate and store chunks for a document
    private void processChunks(ObjectId documentId,
                               String content,
                               String fileName) {

        List<TextChunk> chunks = chunkingService.createChunks(
                documentId,
                content
        );
        chunkRepository.saveChunks(documentId, chunks);

// Invalidate cached search results
        cacheService.invalidateCache();

// Update imported chunks counter in Redis
        statisticsService.incrementImportedChunks(chunks.size());
    }
}