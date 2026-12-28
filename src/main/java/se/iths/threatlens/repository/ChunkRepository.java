package se.iths.threatlens.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import org.bson.Document;
import org.bson.types.ObjectId;
import se.iths.threatlens.config.MongoConnection;
import se.iths.threatlens.model.TextChunk;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ChunkRepository {

    private final MongoCollection<Document> collection;

    public ChunkRepository() {

        this.collection = MongoConnection.getDatabase()
                .getCollection("chunks");

        // Prevent duplicate chunks within the same document version
        collection.createIndex(
                Indexes.compoundIndex(
                        Indexes.ascending("documentId"),
                        Indexes.ascending("chunkVersion"),
                        Indexes.ascending("chunkIndex")
                ),
                new IndexOptions().unique(true)
        );
    }

    // Save chunks belonging to a new document version
    public void saveChunkVersion(ObjectId documentId,
                                 ObjectId chunkVersion,
                                 List<TextChunk> chunks) {

        Objects.requireNonNull(documentId, "Document ID is required.");
        Objects.requireNonNull(chunkVersion, "Chunk version is required.");
        Objects.requireNonNull(chunks, "Chunk list is required.");

        if (chunks.isEmpty()) {
            throw new IllegalArgumentException(
                    "Chunk list cannot be empty."
            );
        }

        List<Document> documents = new ArrayList<>();

        for (int i = 0; i < chunks.size(); i++) {

            TextChunk chunk = chunks.get(i);

            // Validate document ownership and chunk order
            if (!documentId.equals(chunk.getDocumentId())
                    || chunk.getChunkIndex() != i) {

                throw new IllegalArgumentException(
                        "Invalid document ID or chunk index."
                );
            }

            Document chunkData = new Document()
                    .append("documentId", documentId)
                    .append("chunkVersion", chunkVersion)
                    .append("chunkIndex", chunk.getChunkIndex())
                    .append("content", chunk.getContent());

            documents.add(chunkData);
        }

        collection.insertMany(documents);
    }

    // Retrieve chunks belonging to a specific version
    public List<Document> findByVersion(ObjectId documentId,
                                        ObjectId chunkVersion) {

        return collection.find(
                        Filters.and(
                                Filters.eq("documentId", documentId),
                                Filters.eq("chunkVersion", chunkVersion)
                        )
                )
                .sort(Sorts.ascending("chunkIndex"))
                .into(new ArrayList<>());
    }
    // Delete a specific previous chunk version
    public void deleteChunkVersion(ObjectId documentId,
                                   ObjectId chunkVersion) {

        Objects.requireNonNull(
                documentId, "Document ID is required."
        );

        collection.deleteMany(
                Filters.and(
                        Filters.eq("documentId", documentId),
                        Filters.eq("chunkVersion", chunkVersion)
                )
        );
    }
}