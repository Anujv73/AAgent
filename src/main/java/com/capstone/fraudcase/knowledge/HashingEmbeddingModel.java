package com.capstone.fraudcase.knowledge;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic, offline embedding model using the feature-hashing trick:
 * each token is hashed into a fixed-dimensional vector with a random sign,
 * term-frequency weighted and L2-normalised. Cosine similarity therefore
 * reflects lexical overlap — sufficient for a small synthetic policy pack,
 * fully reproducible in tests, and requiring no external service or key.
 *
 * Model name: "hashing-tfidf-v1", dimension 384. In a real deployment this
 * bean would be swapped for a managed embedding model (OpenAI, Ollama,
 * ONNX transformers); the VectorStore code does not change, but all vectors
 * must be re-ingested because dimensions/semantics differ.
 */
public class HashingEmbeddingModel implements EmbeddingModel {

    public static final String MODEL_NAME = "hashing-tfidf-v1";
    public static final int DIMENSIONS = 384;

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<Embedding> embeddings = new ArrayList<>();
        int index = 0;
        for (String text : request.getInstructions()) {
            embeddings.add(new Embedding(embedText(text), index++));
        }
        return new EmbeddingResponse(embeddings);
    }

    @Override
    public float[] embed(Document document) {
        return embedText(document.getText() != null ? document.getText() : "");
    }

    @Override
    public int dimensions() {
        return DIMENSIONS;
    }

    public float[] embedText(String text) {
        float[] vector = new float[DIMENSIONS];
        if (text != null) {
            for (String token : tokenize(text)) {
                long hash = tokenHash(token);
                int bucket = (int) (Math.abs(hash) % DIMENSIONS);
                double sign = (hash & 1L) == 0 ? 1.0 : -1.0;
                vector[bucket] += (float) sign;
            }
        }
        // sqrt term-weighting + L2 normalisation
        double norm = 0;
        for (int i = 0; i < DIMENSIONS; i++) {
            vector[i] = (float) Math.signum(vector[i]) * (float) Math.sqrt(Math.abs(vector[i]));
            norm += vector[i] * vector[i];
        }
        norm = Math.sqrt(norm);
        if (norm > 0) {
            for (int i = 0; i < DIMENSIONS; i++) {
                vector[i] /= (float) norm;
            }
        }
        return vector;
    }

    static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        for (String raw : text.toLowerCase().split("[^a-z0-9]+")) {
            if (raw.length() >= 2) {
                tokens.add(raw);
            }
        }
        return tokens;
    }

    private static long tokenHash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(("emb:" + token).getBytes(StandardCharsets.UTF_8));
            long value = 0;
            for (int i = 0; i < 8; i++) {
                value = (value << 8) | (hash[i] & 0xffL);
            }
            return value;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
