package se.iths.threatlens.service;

import org.bson.types.ObjectId;
import se.iths.threatlens.model.TextChunk;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ChunkingService {

    private static final int CHUNK_SIZE = 280;
    private static final int OVERLAP = 35;

    // Split document content into overlapping chunks
    public List<TextChunk> createChunks(ObjectId documentId,
                                        String content) {

        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException(
                    "Document content cannot be empty."
            );
        }

        List<TextChunk> chunks = new ArrayList<>();

        String[] words = content.trim().split("\\s+");

        int chunkIndex = 0;
        int start = 0;

        while (start < words.length) {

            int end = Math.min(start + CHUNK_SIZE, words.length);

            String chunkContent = String.join(" ",
                    Arrays.copyOfRange(words, start, end));

            TextChunk chunk = new TextChunk(
                    documentId,
                    chunkIndex,
                    chunkContent
            );

            chunks.add(chunk);

            chunkIndex++;

            if (end == words.length) {
                break;
            }

            start = end - OVERLAP;
        }

        return chunks;
    }
}
