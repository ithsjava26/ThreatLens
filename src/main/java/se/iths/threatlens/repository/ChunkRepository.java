package se.iths.threatlens.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.UpdateOptions;
import org.bson.Document;
import org.bson.types.ObjectId;
import se.iths.threatlens.config.MongoConnection;
import se.iths.threatlens.model.TextChunk;

import java.util.List;

public class ChunkRepository {

    private final MongoCollection<Document> collection;

    public ChunkRepository() {

        this.collection = MongoConnection.getDatabase()
                .getCollection("chunks");

        // Prevent duplicate chunks for the same document
        collection.createIndex(
                Indexes.compoundIndex(
                        Indexes.ascending("documentId"),
                        Indexes.ascending("chunkIndex")
                ),
                new IndexOptions().unique(true)
        );
    }

    // Save or update chunks belonging to a document
    public void saveChunks(ObjectId documentId,
                           List<TextChunk> chunks) {

        for (TextChunk chunk : chunks) {

            Document chunkData = new Document()
                    .append("documentId", chunk.getDocumentId())
                    .append("chunkIndex", chunk.getChunkIndex())
                    .append("content", chunk.getContent());

            collection.updateOne(
                    Filters.and(
                            Filters.eq("documentId", documentId),
                            Filters.eq("chunkIndex", chunk.getChunkIndex())
                    ),
                    new Document("$set", chunkData),
                    new UpdateOptions().upsert(true)
            );
        }

        // Remove outdated chunks if the document becomes shorter
        collection.deleteMany(
                Filters.and(
                        Filters.eq("documentId", documentId),
                        Filters.gte("chunkIndex", chunks.size())
                )
        );
    }

    // Retrieve all chunks belonging to a document
    public List<Document> findByDocumentId(ObjectId documentId) {

        return collection.find(
                        Filters.eq("documentId", documentId)
                ).sort(Indexes.ascending("chunkIndex"))
                .into(new java.util.ArrayList<>());
    }
}
