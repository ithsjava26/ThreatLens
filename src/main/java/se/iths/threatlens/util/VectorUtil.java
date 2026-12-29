package se.iths.threatlens.util;

import java.util.List;

public final class VectorUtil {

    private VectorUtil() {
    }

    // Calculate cosine similarity between two vectors
    public static double cosineSimilarity(
            List<Double> vectorA,
            List<Double> vectorB) {

        if (vectorA == null || vectorB == null) {
            throw new IllegalArgumentException(
                    "Vectors cannot be null."
            );
        }

        if (vectorA.isEmpty() || vectorB.isEmpty()) {
            throw new IllegalArgumentException(
                    "Vectors cannot be empty."
            );
        }

        if (vectorA.size() != vectorB.size()) {
            throw new IllegalArgumentException(
                    "Vectors must have the same dimensions."
            );
        }

        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < vectorA.size(); i++) {

            double a = vectorA.get(i);
            double b = vectorB.get(i);

            dotProduct += a * b;

            normA += a * a;
            normB += b * b;
        }

        double magnitudeA = Math.sqrt(normA);
        double magnitudeB = Math.sqrt(normB);

        if (magnitudeA == 0 || magnitudeB == 0) {
            throw new IllegalArgumentException(
                    "Vector magnitude cannot be zero."
            );
        }

        return dotProduct / (magnitudeA * magnitudeB);
    }
}
