package se.iths.threatlens.model;

import org.bson.types.ObjectId;
import java.time.Instant;

public class TextDocument {

    private final ObjectId id;
    private final String fileName;
    private final String filePath;
    private final String content;
    private final String contentHash;
    private final Instant importedAt;

    public TextDocument(ObjectId id, String fileName, String filePath,
                        String content, String contentHash, Instant importedAt) {

        this.id = id;
        this.fileName = fileName;
        this.filePath = filePath;
        this.content = content;
        this.contentHash = contentHash;
        this.importedAt = importedAt;
    }
    public ObjectId getId() {
        return id;
    }

    public String getFileName() {
        return fileName;
    }

    public String getFilePath() {
        return filePath;
    }

    public String getContent() {
        return content;
    }

    public String getContentHash() {
        return contentHash;
    }

    public Instant getImportedAt() {
        return importedAt;
    }

}