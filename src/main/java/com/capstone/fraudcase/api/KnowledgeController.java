package com.capstone.fraudcase.api;

import com.capstone.fraudcase.application.AuditService;
import com.capstone.fraudcase.domain.enums.ActorType;
import com.capstone.fraudcase.knowledge.PolicyKnowledgeService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {

    private final PolicyKnowledgeService knowledgeService;
    private final AuditService auditService;

    public KnowledgeController(PolicyKnowledgeService knowledgeService, AuditService auditService) {
        this.knowledgeService = knowledgeService;
        this.auditService = auditService;
    }

    /** Ingest approved synthetic policy documents and rebuild the index. */
    @PostMapping("/ingest")
    public Map<String, Object> ingest() {
        List<PolicyKnowledgeService.IngestedDocument> documents = knowledgeService.ingest();
        auditService.record("KNOWLEDGE", "POLICY_INGESTED", ActorType.POLICY_OWNER,
                "ingested " + documents.size() + " policy documents");
        return Map.of("ingested", documents);
    }

    /** Inspect retrieved chunks and scores during development. */
    @GetMapping("/search")
    public List<PolicyKnowledgeService.PolicyHit> search(@RequestParam("q") String query) {
        return knowledgeService.search(query);
    }
}
