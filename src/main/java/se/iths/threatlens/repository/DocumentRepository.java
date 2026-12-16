package se.iths.threatlens.repository;

import com.mongodb.client.MongoCollection;
import org.bson.Document;
import se.iths.threatlens.config.MongoConnection;
import se.iths.threatlens.model.TextDocument;
import java.util.Date;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;

public class DocumentRepository {
    private final MongoCollection<Document> collection;


       public DocumentRepository() {
            this.collection = MongoConnection.getDatabase()
                    .getCollection("documents");
        }
    public void save(TextDocument textDocument) {

        Document document = new Document()
                .append("_id", textDocument.getId())
                .append("fileName", textDocument.getFileName())
                .append("filePath", textDocument.getFilePath())
                .append("content", textDocument.getContent())
                .append("contentHash", textDocument.getContentHash())
                .append("importedAt", Date.from(textDocument.getImportedAt()));

        collection.insertOne(document);
    }
    public Document findByFilePath(String filePath) {
        return collection.find(Filters.eq("filePath", filePath))
                .first();
    }
    public void update(TextDocument textDocument) {

        collection.updateOne(
                Filters.eq("filePath", textDocument.getFilePath()),
                Updates.combine(
                        Updates.set("fileName", textDocument.getFileName()),
                        Updates.set("content", textDocument.getContent()),
                        Updates.set("contentHash", textDocument.getContentHash()),
                        Updates.set("importedAt", Date.from(textDocument.getImportedAt()))
                )
        );
    }
}
