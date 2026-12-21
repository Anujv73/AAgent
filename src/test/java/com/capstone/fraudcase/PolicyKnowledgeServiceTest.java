package com.capstone.fraudcase;

import com.capstone.fraudcase.config.CapstoneProperties;
import com.capstone.fraudcase.knowledge.PolicyKnowledgeService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Retrieval tests required by §7.4: relevant retrieval, irrelevant-query
 * abstention, metadata preservation and re-ingestion (stale replacement).
 */
class PolicyKnowledgeServiceTest {

    private PolicyKnowledgeService service() {
        PolicyKnowledgeService service = new PolicyKnowledgeService(new CapstoneProperties());
        service.ingest();
        return service;
    }

    @Test
    void relevantQueryRetrievesExpectedSection() {
        List<PolicyKnowledgeService.PolicyHit> hits =
                service().search("unrecognised card-not-present transaction");
        assertFalse(hits.isEmpty(), "expected retrieval for a relevant query");
        PolicyKnowledgeService.PolicyHit best = hits.get(0);
        assertNotNull(best.source());
        assertNotNull(best.chunkId());
        assertTrue(best.score() > 0);
        // expected section: card-not-present dispute procedure or fraud escalation checklist
        assertTrue(best.source().contains("card-dispute") || best.source().contains("fraud-escalation"),
                "unexpected top source: " + best.source());
    }

    @Test
    void irrelevantQueryAbstains() {
        List<PolicyKnowledgeService.PolicyHit> hits = service().search("zzqxjk nonsenseterm");
        assertTrue(hits.isEmpty(), "no chunk should clear the threshold for gibberish — abstain");
    }

    @Test
    void metadataIsPreservedDuringChunking() {
        List<PolicyKnowledgeService.PolicyHit> hits =
                service().search("duplicate transaction fingerprint payment operations");
        assertFalse(hits.isEmpty());
        for (PolicyKnowledgeService.PolicyHit hit : hits) {
            assertNotNull(hit.documentId(), "documentId metadata must survive chunking");
            assertNotNull(hit.version(), "version metadata must survive chunking");
            assertTrue(hit.chunkId().startsWith(hit.documentId()), "chunkId derives from documentId");
        }
    }

    @Test
    void reIngestionRebuildsIndexWithoutDuplicates() {
        PolicyKnowledgeService service = service();
        int firstCount = service.search("unrecognised card-not-present transaction").size();
        service.ingest(); // rebuild — stale chunks must not accumulate
        int secondCount = service.search("unrecognised card-not-present transaction").size();
        assertEquals(firstCount, secondCount, "re-ingestion replaces rather than duplicates");
        assertEquals(6, service.ingestedDocuments().size(), "six synthetic policy documents");
    }

    @Test
    void embeddingsAreDeterministic() {
        com.capstone.fraudcase.knowledge.HashingEmbeddingModel model =
                new com.capstone.fraudcase.knowledge.HashingEmbeddingModel();
        float[] a = model.embedText("unrecognised card-not-present transaction");
        float[] b = model.embedText("unrecognised card-not-present transaction");
        assertArrayEquals(a, b, "same input must produce the same embedding");
        assertEquals(384, a.length, "documented dimension compatibility");
    }
}
