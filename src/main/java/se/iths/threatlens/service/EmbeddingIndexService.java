package se.iths.threatlens.service;

import org.bson.Document;
import org.bson.types.ObjectId;
import se.iths.threatlens.repository.ChunkRepository;

import java.io.IOException;
import java.util.List;

public class EmbeddingIndexService {

    private final ChunkRepository chunkRepository =
            new ChunkRepository();

    private final EmbeddingService embeddingService =
            new EmbeddingService();

    // Generate embeddings for chunks that do not have one
    public void generateMissingEmbeddings()
            throws IOException, InterruptedException {

        List<Document> chunks =
                chunkRepository.findChunksWithoutEmbedding();

        if (chunks.isEmpty()) {
            System.out.println("All chunks already have embeddings.");
            return;
        }

        System.out.println(
                "Chunks requiring embeddings: " + chunks.size()
        );

        int processed = 0;

        for (Document chunk : chunks) {

            ObjectId chunkId = chunk.getObjectId("_id");

            String content = chunk.getString("content");

            List<Double> embedding =
                    embeddingService.generateDocumentEmbedding(content);

            chunkRepository.saveEmbedding(chunkId, embedding);

            processed++;

            System.out.println(
                    "Embedding generated: "
                            + processed + "/" + chunks.size()
                            + " | Dimensions: " + embedding.size()
            );
        }

        System.out.println(
                "Total embeddings generated: " + processed
        );
    }
}