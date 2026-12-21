package com.capstone.fraudcase.agent;

import com.capstone.fraudcase.application.FraudCaseProcessor;
import com.capstone.fraudcase.application.RecommendationValidator;
import com.capstone.fraudcase.domain.FraudCase;
import com.capstone.fraudcase.domain.FraudCaseContext;
import com.capstone.fraudcase.domain.FraudCaseRecommendation;
import com.capstone.fraudcase.domain.TransactionClaim;
import com.capstone.fraudcase.knowledge.PolicyKnowledgeService;
import com.capstone.fraudcase.tools.CaseToolContext;
import com.capstone.fraudcase.tools.EvidenceTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

/**
 * LLM-backed investigation agent using Spring AI:
 *  - reusable system/user prompt templates with runtime variables,
 *  - typed Java methods exposed as tools (model selects, deterministic mocks answer),
 *  - policy retrieval grounded in the vector store (Top-K + threshold),
 *  - case-scoped chat memory via the memory advisor (conversationId = caseId),
 *  - structured output mapped to {@link FraudCaseRecommendation} and validated,
 *  - one bounded repair retry, then a safe manual-review fallback.
 *
 * If no live model is configured the agent still returns a valid schema-conformant
 * INSUFFICIENT_EVIDENCE/manual-review fallback — it never throws into the caller
 * and never fabricates evidence.
 */
@Component
public class SpringAiFraudCaseAgent implements FraudCaseProcessor {

    private static final Logger log = LoggerFactory.getLogger(SpringAiFraudCaseAgent.class);
    public static final String PROMPT_VERSION = "prompt-v1";

    private final ObjectProvider<ChatClient> chatClientProvider;
    private final ChatMemory chatMemory;
    private final EvidenceTools evidenceTools;
    private final PolicyKnowledgeService policyKnowledgeService;
    private final RecommendationValidator validator;
    private final String systemPrompt;
    private final String userPrompt;

    public SpringAiFraudCaseAgent(ObjectProvider<ChatClient> chatClientProvider,
                                  ChatMemory chatMemory,
                                  EvidenceTools evidenceTools,
                                  PolicyKnowledgeService policyKnowledgeService,
                                  RecommendationValidator validator,
                                  @Value("classpath:prompts/system.st") Resource systemResource,
                                  @Value("classpath:prompts/user.st") Resource userResource) throws IOException {
        this.chatClientProvider = chatClientProvider;
        this.chatMemory = chatMemory;
        this.evidenceTools = evidenceTools;
        this.policyKnowledgeService = policyKnowledgeService;
        this.validator = validator;
        this.systemPrompt = systemResource.getContentAsString(StandardCharsets.UTF_8);
        this.userPrompt = userResource.getContentAsString(StandardCharsets.UTF_8);
    }

    @Override
    public FraudCaseRecommendation analyze(FraudCaseContext context) {
        FraudCase fraudCase = context.fraudCase();
        ChatClient chatClient = chatClientProvider.getIfAvailable();
        if (chatClient == null) {
            log.info("no live model configured — returning safe manual-review fallback for case {}",
                    fraudCase.getCaseId());
            return fallback(fraudCase, "no live model configured");
        }
        CaseToolContext.setCaseId(fraudCase.getCaseId());
        try {
            FraudCaseRecommendation first = attempt(chatClient, fraudCase, null);
            RecommendationValidator.ValidationResult result = validator.validate(first);
            if (result.valid()) {
                return first;
            }
            log.warn("LLM output failed validation for case {}: {} — attempting one bounded repair",
                    fraudCase.getCaseId(), result.errors());
            FraudCaseRecommendation repaired = attempt(chatClient, fraudCase,
                    "Your previous response was invalid: " + String.join("; ", result.errors())
                            + ". Correct it and return only the valid structured recommendation.");
            RecommendationValidator.ValidationResult second = validator.validate(repaired);
            if (second.valid()) {
                return repaired;
            }
            log.warn("Repair attempt failed validation for case {}: {} — falling back to manual review",
                    fraudCase.getCaseId(), second.errors());
            return fallback(fraudCase, "model output failed schema validation after bounded retry");
        } catch (Exception e) {
            log.warn("LLM analysis unavailable for case {}: {} — falling back to manual review",
                    fraudCase.getCaseId(), e.getMessage());
            return fallback(fraudCase, "model endpoint unavailable or malformed response");
        } finally {
            CaseToolContext.clear();
        }
    }

    private FraudCaseRecommendation attempt(ChatClient chatClient, FraudCase fraudCase, String correctionNote) {
        // Ground the prompt in real retrieval: same Top-K/threshold configuration as rules mode.
        String query = buildPolicyQuery(fraudCase);
        List<PolicyKnowledgeService.PolicyHit> hits = policyKnowledgeService.search(query);

        String conversation = chatMemory.get(fraudCase.getCaseId()).stream()
                .map(m -> m.getMessageType() + ": " + m.getText())
                .collect(Collectors.joining("\n"));

        String userText = correctionNote != null
                ? correctionNote + "\n\n" + userPrompt
                : userPrompt;

        FraudCaseRecommendation rec = chatClient.prompt()
                .system(systemPrompt)
                .user(u -> u.text(userText)
                        .param("caseSummary", caseSummary(fraudCase))
                        .param("policyContext", formatPolicyContext(hits))
                        .param("conversationContext", conversation.isBlank() ? "(none)" : conversation))
                .advisors(a -> a
                        .advisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                        .param(ChatMemory.CONVERSATION_ID, fraudCase.getCaseId()))
                .toolCallbacks(ToolCallbacks.from(evidenceTools))
                .call()
                .entity(FraudCaseRecommendation.class);

        if (rec == null) {
            throw new IllegalStateException("model returned no structured output");
        }
        // Guardrails applied regardless of what the model produced.
        rec.setHumanReviewRequired(true);
        rec.setCaseId(fraudCase.getCaseId());
        if ((rec.getPolicyCitations() == null || rec.getPolicyCitations().isEmpty()) && !hits.isEmpty()) {
            // If the model omitted citations but we have grounded retrieval, attach the real
            // retrieval metadata rather than trusting free text.
            rec.setPolicyCitations(hits.stream()
                    .map(h -> new FraudCaseRecommendation.PolicyCitationDto(h.source(), h.section(), h.chunkId()))
                    .collect(Collectors.toList()));
        }
        return rec;
    }

    /** Schema-conformant safe fallback: never fabricates evidence or policy. */
    static FraudCaseRecommendation fallback(FraudCase fraudCase, String cause) {
        FraudCaseRecommendation rec = new FraudCaseRecommendation();
        rec.setCaseId(fraudCase.getCaseId());
        rec.setClassification("INSUFFICIENT_EVIDENCE");
        rec.setRecommendedRoute("MANUAL_REVIEW");
        rec.setRiskLevel("MEDIUM");
        rec.setConfidence(0.0);
        rec.setHumanReviewRequired(true);
        rec.setMissingInformation(List.of("model-generated analysis unavailable: " + cause));
        rec.setRationale("Automatic analysis could not complete safely (%s). Routed to manual review; "
                .formatted(cause) + "no automated financial or customer-impacting action taken.");
        return rec;
    }

    static String caseSummary(FraudCase fraudCase) {
        StringBuilder sb = new StringBuilder();
        sb.append("caseId: ").append(fraudCase.getCaseId()).append('\n');
        sb.append("intakeChannel: ").append(fraudCase.getChannel()).append('\n');
        sb.append("customerRef: ").append(fraudCase.getCustomerRef()).append('\n');
        sb.append("accountAgeBand: ").append(fraudCase.getAccountAgeBand()).append('\n');
        sb.append("customerPresent: ").append(fraudCase.isCustomerPresent()).append('\n');
        sb.append("recognisesMerchant: ").append(fraudCase.getRecognisesMerchant()).append('\n');
        sb.append("cardPossession: ").append(fraudCase.getCardPossession()).append('\n');
        sb.append("claimedIssue: ").append(fraudCase.getClaimedIssue()).append('\n');
        sb.append("consentToInvestigate: ").append(fraudCase.isConsentToInvestigate()).append('\n');
        sb.append("customerStatement (untrusted): ").append(fraudCase.getStatement()).append('\n');
        for (TransactionClaim claim : fraudCase.getTransactions()) {
            sb.append("transaction: ref=").append(claim.getTransactionRef())
                    .append(" amount=").append(claim.getAmount())
                    .append(" currency=").append(claim.getCurrency())
                    .append(" merchant=").append(claim.getMerchant())
                    .append(" channel=").append(claim.getChannel())
                    .append(" status=").append(claim.getStatus()).append('\n');
        }
        return sb.toString();
    }

    private static String buildPolicyQuery(FraudCase fraudCase) {
        return (fraudCase.getClaimedIssue() != null
                ? fraudCase.getClaimedIssue().name().replace('_', ' ').toLowerCase() + " " : "")
                + (Boolean.TRUE.equals(fraudCase.getRecognisesMerchant())
                        ? "recognised merchant dispute " : "unrecognised card-not-present transaction ")
                + fraudCase.getStatement();
    }

    static String formatPolicyContext(List<PolicyKnowledgeService.PolicyHit> hits) {
        if (hits.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (PolicyKnowledgeService.PolicyHit hit : hits) {
            sb.append("[chunkId=").append(hit.chunkId())
                    .append(" source=").append(hit.source())
                    .append(" section=").append(hit.section())
                    .append(" score=").append(String.format("%.2f", hit.score()))
                    .append("]\n").append(hit.text()).append("\n\n");
        }
        return sb.toString();
    }

    /** Used by tests and documentation to show the structured-output schema. */
    static String outputSchema() {
        return new BeanOutputConverter<>(FraudCaseRecommendation.class).getFormat();
    }
}
