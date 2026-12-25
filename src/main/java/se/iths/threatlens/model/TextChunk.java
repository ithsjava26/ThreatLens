package se.iths.threatlens.model;

import org.bson.types.ObjectId;

public class TextChunk {

    private final ObjectId documentId;
    private final int chunkIndex;
    private final String content;

    public TextChunk(ObjectId documentId,
                     int chunkIndex,
                     String content) {

        this.documentId = documentId;
        this.chunkIndex = chunkIndex;
        this.content = content;
    }

    public ObjectId getDocumentId() {
        return documentId;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public String getContent() {
        return content;
    }
}
