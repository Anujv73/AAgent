package com.capstone.fraudcase.knowledge;

import com.capstone.fraudcase.config.CapstoneProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ingests, chunks, embeds and searches the approved synthetic policy pack.
 *
 * - Documents are split at `##` section boundaries so chunks are coherent.
 * - Header metadata (documentId, version, owner, effective date) is preserved
 *   on every chunk so recommendations can cite the exact source.
 * - Retrieval applies configured Top-K and a similarity threshold. When no
 *   chunk clears the threshold the result is empty — callers must abstain
 *   rather than invent procedure.
 */
@Service
public class PolicyKnowledgeService {

    private static final Logger log = LoggerFactory.getLogger(PolicyKnowledgeService.class);

    /** One retrieved policy chunk with full provenance. */
    public record PolicyHit(String source, String section, String chunkId,
                            double score, String text, String documentId, String version) {
    }

    /** Metadata about one ingested source document. */
    public record IngestedDocument(String source, String documentId, String version, int chunkCount) {
    }

    private final CapstoneProperties properties;
    private volatile SimpleVectorStore vectorStore;
    private final List<IngestedDocument> ingested = new ArrayList<>();

    public PolicyKnowledgeService(CapstoneProperties properties) {
        this.properties = properties;
        this.vectorStore = SimpleVectorStore.builder(new HashingEmbeddingModel()).build();
    }

    public VectorStore vectorStore() {
        return vectorStore;
    }

    /** Re-ingest the approved policy pack, replacing the in-memory index. */
    public synchronized List<IngestedDocument> ingest() {
        List<IngestedDocument> result = new ArrayList<>();
        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources(properties.getKnowledge().getDirectory() + "*.md");
            List<Document> chunks = new ArrayList<>();
            for (Resource resource : resources) {
                String text = resource.getContentAsString(StandardCharsets.UTF_8);
                String source = resource.getFilename();
                List<Document> docChunks = chunk(source, text);
                chunks.addAll(docChunks);
                result.add(new IngestedDocument(source,
                        headerValue(text, "documentId"), headerValue(text, "version"), docChunks.size()));
            }
            // Rebuild the in-memory store wholesale so superseded chunks from a
            // previous version cannot survive (stale-document replacement).
            SimpleVectorStore fresh = SimpleVectorStore.builder(new HashingEmbeddingModel()).build();
            fresh.add(chunks);
            vectorStore = fresh;
            ingested.clear();
            ingested.addAll(result);
            log.info("Ingested {} policy documents into {} chunks", result.size(), chunks.size());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to ingest policy documents", e);
        }
        return result;
    }

    public List<IngestedDocument> ingestedDocuments() {
        return List.copyOf(ingested);
    }

    /** Top-K similarity search with configured threshold. Empty means abstain. */
    public List<PolicyHit> search(String query) {
        SearchRequest request = SearchRequest.builder()
                .query(query)
                .topK(properties.getRetrieval().getTopK())
                .similarityThreshold(properties.getRetrieval().getSimilarityThreshold())
                .build();
        List<Document> documents = vectorStore.similaritySearch(request);
        if (documents == null) {
            return List.of();
        }
        List<PolicyHit> hits = new ArrayList<>();
        for (Document doc : documents) {
            Map<String, Object> meta = doc.getMetadata();
            hits.add(new PolicyHit(
                    str(meta, "source"), str(meta, "section"), str(meta, "chunkId"),
                    doc.getScore() != null ? doc.getScore() : 0.0,
                    doc.getText(), str(meta, "documentId"), str(meta, "version")));
        }
        return hits;
    }

    private static String str(Map<String, Object> meta, String key) {
        Object value = meta.get(key);
        return value != null ? value.toString() : null;
    }

    /** Split a markdown policy document at section headings, preserving header metadata. */
    static List<Document> chunk(String source, String text) {
        Map<String, String> header = parseHeader(text);
        List<Document> chunks = new ArrayList<>();
        String section = "header";
        StringBuilder current = new StringBuilder();
        int index = 0;
        List<String[]> sections = new ArrayList<>(); // [sectionName, body]
        for (String line : text.split("\n")) {
            if (line.startsWith("## ")) {
                if (!current.isEmpty()) {
                    sections.add(new String[]{section, current.toString().trim()});
                }
                section = line.substring(3).trim();
                current = new StringBuilder();
            } else {
                current.append(line).append('\n');
            }
        }
        if (!current.isEmpty()) {
            sections.add(new String[]{section, current.toString().trim()});
        }
        for (String[] pair : sections) {
            String body = pair[1];
            if (body.length() < 30) {
                continue; // skip near-empty front-matter chunk
            }
            String chunkId = header.getOrDefault("documentId", source) + "-" + String.format("%03d", index++);
            Map<String, Object> meta = new HashMap<>();
            meta.put("source", source);
            meta.put("documentId", header.getOrDefault("documentId", "unknown"));
            meta.put("version", header.getOrDefault("version", "unknown"));
            meta.put("owner", header.getOrDefault("owner", "unknown"));
            meta.put("section", pair[0]);
            meta.put("chunkId", chunkId);
            // Include the section heading in the embedded text for lexical grounding.
            chunks.add(Document.builder()
                    .id(chunkId)
                    .text(pair[0] + "\n" + body)
                    .metadata(meta)
                    .build());
        }
        return chunks;
    }

    static Map<String, String> parseHeader(String text) {
        Map<String, String> header = new HashMap<>();
        for (String line : text.split("\n")) {
            if (line.startsWith("## ")) {
                break;
            }
            int colon = line.indexOf(':');
            if (colon > 0 && !line.startsWith("#")) {
                header.put(line.substring(0, colon).trim(), line.substring(colon + 1).trim());
            }
        }
        return header;
    }

    static String headerValue(String text, String key) {
        return parseHeader(text).getOrDefault(key, "unknown");
    }
}
