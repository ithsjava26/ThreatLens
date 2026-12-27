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
import com.mongodb.client.model.Updates;
import java.util.ArrayList;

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
                    new Document("$set", chunkData)
                            .append("$unset", new Document()
                                    .append("embedding", "")
                                    .append("embeddingModel", "")),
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
    // Retrieve chunks without embeddings
    public List<Document> findChunksWithoutEmbedding() {

        return collection.find(
                Filters.exists("embedding", false)
        ).into(new ArrayList<>());
    }

    // Save an embedding for an existing chunk
    public void saveEmbedding(ObjectId chunkId,
                              List<Double> embedding) {

        collection.updateOne(
                Filters.eq("_id", chunkId),
                Updates.combine(
                        Updates.set("embedding", embedding),
                        Updates.set("embeddingModel", "nomic-embed-text")
                )
        );
    }
    // Retrieve chunks with embeddings and their source documents
    public List<Document> findChunksWithEmbeddings() {

        return collection.aggregate(List.of(

                new Document("$match", new Document()
                        .append("embedding", new Document("$size", 768))
                        .append("embeddingModel", "nomic-embed-text")),

                new Document("$lookup", new Document()
                        .append("from", "documents")
                        .append("localField", "documentId")
                        .append("foreignField", "_id")
                        .append("as", "source")),

                new Document("$unwind", "$source"),

                new Document("$project", new Document()
                        .append("documentId", 1)
                        .append("chunkIndex", 1)
                        .append("content", 1)
                        .append("embedding", 1)
                        .append("fileName", "$source.fileName"))

        )).into(new ArrayList<>());
    }
}
