package com.capstone.fraudcase.knowledge;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Ingests the approved synthetic policy pack at startup. */
@Component
public class KnowledgeStartup implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeStartup.class);

    private final PolicyKnowledgeService knowledgeService;

    public KnowledgeStartup(PolicyKnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    @Override
    public void run(ApplicationArguments args) {
        var documents = knowledgeService.ingest();
        log.info("Policy knowledge ready: {} documents ingested", documents.size());
    }
}
