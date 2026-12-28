package se.iths.threatlens.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.UpdateResult;
import org.bson.Document;
import se.iths.threatlens.config.MongoConnection;
import se.iths.threatlens.model.TextDocument;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;
import java.util.ArrayList;
import java.util.List;
import java.util.Date;
import org.bson.types.ObjectId;

public class DocumentRepository {

    private final MongoCollection<Document> collection;

    public DocumentRepository() {

        this.collection = MongoConnection.getDatabase()
                .getCollection("documents");

        // Prevent duplicate file paths
        collection.createIndex(
                Indexes.ascending("filePath"),
                new IndexOptions().unique(true)
        );
        // Enable full-text search on document content
        collection.createIndex(
                Indexes.text("content")
        );
    }

    // Insert a document only if it does not already exist
    public boolean save(TextDocument textDocument,
                        ObjectId chunkVersion) {

        Document document = new Document()
                .append("_id", textDocument.getId())
                .append("fileName", textDocument.getFileName())
                .append("content", textDocument.getContent())
                .append("contentHash", textDocument.getContentHash())
                .append("chunkVersion", chunkVersion)
                .append("importedAt", Date.from(textDocument.getImportedAt()));

        UpdateResult result = collection.updateOne(
                Filters.eq("filePath", textDocument.getFilePath()),
                new Document("$setOnInsert", document),
                new UpdateOptions().upsert(true)
        );

        return result.getUpsertedId() != null;
    }

    // Find an existing document by file path
    public Document findByFilePath(String filePath) {

        return collection.find(Filters.eq("filePath", filePath))
                .first();
    }

    // Update an existing document
    public void update(TextDocument textDocument) {

        collection.updateOne(
                Filters.eq("filePath", textDocument.getFilePath()),
                Updates.combine(
                        Updates.set("fileName", textDocument.getFileName()),
                        Updates.set("content", textDocument.getContent()),
                        Updates.set("contentHash", textDocument.getContentHash()),
                        Updates.set("importedAt",
                                Date.from(textDocument.getImportedAt()))
                )
        );
    }
    // Search documents using MongoDB full-text search
    public List<Document> searchByText(String query) {

        return collection.find(Filters.text(query))
                .projection(Projections.fields(
                        Projections.include("fileName", "content"),
                        Projections.metaTextScore("score")
                ))
                .sort(Sorts.metaTextScore("score"))
                .limit(10)
                .into(new ArrayList<>());
    }
    // Publish a new document and chunk version atomically
    public boolean publishVersion(TextDocument textDocument,
                                  String expectedHash,
                                  ObjectId expectedVersion,
                                  ObjectId newVersion) {

        UpdateResult result = collection.updateOne(
                Filters.and(
                        Filters.eq("_id", textDocument.getId()),
                        Filters.eq("contentHash", expectedHash),
                        Filters.eq("chunkVersion", expectedVersion)
                ),
                Updates.combine(
                        Updates.set("fileName",
                                textDocument.getFileName()),
                        Updates.set("content",
                                textDocument.getContent()),
                        Updates.set("contentHash",
                                textDocument.getContentHash()),
                        Updates.set("importedAt",
                                Date.from(textDocument.getImportedAt())),
                        Updates.set("chunkVersion", newVersion)
                )
        );

        return result.getMatchedCount() == 1;
    }
}