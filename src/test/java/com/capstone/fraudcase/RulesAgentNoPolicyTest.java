package com.capstone.fraudcase;

import com.capstone.fraudcase.agent.RulesFraudCaseAgent;
import com.capstone.fraudcase.config.CapstoneProperties;
import com.capstone.fraudcase.domain.FraudCase;
import com.capstone.fraudcase.domain.FraudCaseContext;
import com.capstone.fraudcase.domain.FraudCaseRecommendation;
import com.capstone.fraudcase.domain.TransactionClaim;
import com.capstone.fraudcase.domain.enums.CaseChannel;
import com.capstone.fraudcase.domain.enums.ClaimedIssue;
import com.capstone.fraudcase.domain.enums.TransactionChannel;
import com.capstone.fraudcase.domain.enums.TransactionStatus;
import com.capstone.fraudcase.knowledge.PolicyKnowledgeService;
import com.capstone.fraudcase.persistence.EvidenceItemRepository;
import com.capstone.fraudcase.persistence.ToolTraceRepository;
import com.capstone.fraudcase.tools.EvidenceTools;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * T05 at case level: when policy retrieval returns nothing above the threshold,
 * the rules engine must not invent a procedure — it must fall back to
 * INSUFFICIENT_EVIDENCE / manual review and record R08.
 *
 * Uses a knowledge service whose store was never ingested (guaranteed empty)
 * and Mockito-backed repositories, so the test needs no Spring context.
 */
class RulesAgentNoPolicyTest {

    @Test
    void noPolicyContextForcesManualReview() {
        ToolTraceRepository traceRepo = mock(ToolTraceRepository.class);
        EvidenceItemRepository evidenceRepo = mock(EvidenceItemRepository.class);
        when(traceRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(evidenceRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // never ingest() — the vector store stays empty, so retrieval abstains
        PolicyKnowledgeService emptyKnowledge = new PolicyKnowledgeService(new CapstoneProperties());
        com.capstone.fraudcase.application.AuditService auditService = mock(
                com.capstone.fraudcase.application.AuditService.class);
        when(auditService.record(any(), any(), any(), any())).thenReturn(
                new com.capstone.fraudcase.domain.AuditEvent("c", "t",
                        com.capstone.fraudcase.domain.enums.ActorType.SYSTEM, "h", "s"));

        EvidenceTools tools = new EvidenceTools(
                new com.capstone.fraudcase.tools.DeterministicSignals("training-v1"),
                traceRepo, evidenceRepo, emptyKnowledge, auditService);
        RulesFraudCaseAgent agent = new RulesFraudCaseAgent(tools, emptyKnowledge);

        FraudCase fraudCase = new FraudCase("CASE-TEST-001");
        fraudCase.setChannel(CaseChannel.CALL_CENTRE);
        fraudCase.setStatement("I do not recognise two online purchases and I still have my card.");
        fraudCase.setCustomerRef("CUST-9F2A");
        fraudCase.setRecognisesMerchant(false);
        fraudCase.setCardPossession(true);
        fraudCase.setClaimedIssue(ClaimedIssue.UNAUTHORISED);
        fraudCase.setConsentToInvestigate(true);
        TransactionClaim txn = new TransactionClaim("TXN-801");
        txn.setAmount(new BigDecimal("249.90"));
        txn.setCurrency("USD");
        txn.setMerchant("MRC-STREAM-14");
        txn.setChannel(TransactionChannel.ECOMMERCE);
        txn.setStatus(TransactionStatus.POSTED);
        fraudCase.addTransaction(txn);

        FraudCaseRecommendation rec = agent.analyze(new FraudCaseContext(fraudCase));

        assertEquals("INSUFFICIENT_EVIDENCE", rec.getClassification(),
                "without policy evidence the engine must abstain, not invent procedure");
        assertEquals("MANUAL_REVIEW", rec.getRecommendedRoute());
        assertTrue(rec.getRulesFired().contains("R08_NO_POLICY_CONTEXT"));
        assertTrue(rec.getMissingInformation().toString().contains("policy evidence"));
        assertTrue(rec.isHumanReviewRequired());
    }
}
