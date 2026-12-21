package com.capstone.fraudcase.agent;

import com.capstone.fraudcase.application.FraudCaseProcessor;
import com.capstone.fraudcase.domain.FraudCase;
import com.capstone.fraudcase.domain.FraudCaseContext;
import com.capstone.fraudcase.domain.FraudCaseRecommendation;
import com.capstone.fraudcase.domain.TransactionClaim;
import com.capstone.fraudcase.domain.enums.ClaimedIssue;
import com.capstone.fraudcase.domain.enums.Classification;
import com.capstone.fraudcase.domain.enums.RecommendedRoute;
import com.capstone.fraudcase.domain.enums.RiskLevel;
import com.capstone.fraudcase.knowledge.PolicyKnowledgeService;
import com.capstone.fraudcase.tools.CaseToolContext;
import com.capstone.fraudcase.tools.EvidenceTools;
import com.capstone.fraudcase.tools.dto.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Deterministic rules engine. No model dependency: the same case always
 * produces the same recommendation, and every result carries the rule IDs
 * fired plus the input facts used. Implements the configurable fallback
 * rules from §4.2.
 */
@Component
public class RulesFraudCaseAgent implements FraudCaseProcessor {

    private final EvidenceTools tools;
    private final PolicyKnowledgeService policyKnowledgeService;

    public RulesFraudCaseAgent(EvidenceTools tools, PolicyKnowledgeService policyKnowledgeService) {
        this.tools = tools;
        this.policyKnowledgeService = policyKnowledgeService;
    }

    @Override
    public FraudCaseRecommendation analyze(FraudCaseContext context) {
        FraudCase fraudCase = context.fraudCase();
        CaseToolContext.setCaseId(fraudCase.getCaseId());
        try {
            return doAnalyze(fraudCase);
        } finally {
            CaseToolContext.clear();
        }
    }

    private FraudCaseRecommendation doAnalyze(FraudCase fraudCase) {
        List<String> rulesFired = new ArrayList<>();
        List<String> evidenceSummary = new ArrayList<>();
        List<String> missingInformation = new ArrayList<>();

        // ---- gather evidence through the approved tool catalogue ----------
        CustomerRiskSignals customerSignals = tools.getCustomerRiskSignals(fraudCase.getCustomerRef());
        PriorDisputesSummary priorDisputes = tools.getPriorDisputes(fraudCase.getCustomerRef());

        List<TransactionDetails> transactions = new ArrayList<>();
        List<DeviceGeoSignals> deviceGeo = new ArrayList<>();
        List<MerchantRiskSignals> merchants = new ArrayList<>();
        for (TransactionClaim claim : fraudCase.getTransactions()) {
            TransactionDetails details = tools.getTransactionDetails(claim.getTransactionRef());
            transactions.add(details);
            deviceGeo.add(tools.checkDeviceAndGeoSignals(
                    fraudCase.getCustomerRef(), claim.getTransactionRef()));
            merchants.add(tools.getMerchantRiskSignals(claim.getMerchant()));
        }

        // ---- policy retrieval (traced via the tool catalogue) -------------
        String query = buildPolicyQuery(fraudCase);
        List<PolicyKnowledgeService.PolicyHit> policyHits =
                tools.retrievePolicyEvidence(query);
        boolean policyFound = !policyHits.isEmpty();

        // ---- evaluate rule inputs ------------------------------------------
        boolean anyLookupFailed = transactions.stream().anyMatch(t -> !t.found());
        boolean duplicate = transactions.stream().anyMatch(TransactionDetails::duplicateFingerprintSuspected);
        boolean newDevice = deviceGeo.stream().anyMatch(DeviceGeoSignals::newDevice);
        boolean geoAnomaly = deviceGeo.stream().anyMatch(DeviceGeoSignals::geoAnomaly);
        boolean impossibleTravel = deviceGeo.stream().anyMatch(DeviceGeoSignals::impossibleTravel);
        boolean noAuth = transactions.stream()
                .anyMatch(t -> t.found() && "NONE".equals(t.authenticationOutcome()));
        boolean velocityAnomaly = customerSignals.signals().stream()
                .anyMatch(s -> "VELOCITY_ANOMALY".equals(s.name()) && "HIGH".equals(s.severity()));
        boolean merchantHighRisk = merchants.stream()
                .anyMatch(m -> "HIGH".equals(m.priorDisputeRateBand()));
        boolean contradictory = deviceGeo.stream()
                .anyMatch(d -> d.detail() != null && d.detail().startsWith("CONTRADICTION"));
        boolean recognisesMerchant = Boolean.TRUE.equals(fraudCase.getRecognisesMerchant());

        // Count independently-sourced high-severity anomaly signals.
        int independentHighSignals = 0;
        if (newDevice || impossibleTravel) {
            independentHighSignals++; // device/geo source
        }
        if (velocityAnomaly) {
            independentHighSignals++; // customer behaviour source
        }
        if (noAuth) {
            independentHighSignals++; // transaction/authentication source
        }

        // ---- apply rules in priority order ---------------------------------
        Classification classification;
        RecommendedRoute route;
        RiskLevel riskLevel;
        double confidence;

        if (fraudCase.getTransactions().isEmpty() || anyLookupFailed) {
            rulesFired.add("R01_MISSING_REQUIRED_EVIDENCE");
            missingInformation.add("transaction ledger details for one or more disputed transactions");
            classification = Classification.INSUFFICIENT_EVIDENCE;
            route = RecommendedRoute.MANUAL_REVIEW;
            riskLevel = RiskLevel.MEDIUM;
            confidence = 0.9;
        } else if (duplicate) {
            rulesFired.add("R02_DUPLICATE_FINGERPRINT");
            evidenceSummary.add("duplicate transaction fingerprint detected for the same merchant/amount");
            classification = Classification.DUPLICATE_OR_PROCESSING_ERROR;
            route = RecommendedRoute.PAYMENT_OPERATIONS;
            riskLevel = RiskLevel.MEDIUM;
            confidence = 0.9;
        } else if (!recognisesMerchant && independentHighSignals >= 2) {
            rulesFired.add("R03_MULTI_SOURCE_HIGH_SEVERITY_ANOMALY");
            if (newDevice) {
                evidenceSummary.add("new device");
            }
            if (impossibleTravel) {
                evidenceSummary.add("impossible-travel geo anomaly");
            } else if (geoAnomaly) {
                evidenceSummary.add("geo anomaly");
            }
            if (noAuth) {
                evidenceSummary.add("no authentication challenge recorded");
            }
            if (velocityAnomaly) {
                evidenceSummary.add("behavioural velocity anomaly");
            }
            if (merchantHighRisk) {
                evidenceSummary.add("merchant in high dispute-rate band");
            }
            evidenceSummary.add("customer denies recognising the merchant");
            classification = Classification.UNAUTHORISED_TRANSACTION;
            route = RecommendedRoute.FRAUD_INVESTIGATION;
            riskLevel = RiskLevel.HIGH;
            confidence = 0.85;
        } else if (recognisesMerchant && isMerchantBillingIssue(fraudCase.getClaimedIssue())) {
            rulesFired.add("R04_MERCHANT_BILLING_DISPUTE");
            evidenceSummary.add("customer recognises the merchant but disputes fulfilment/cancellation/amount");
            classification = Classification.MERCHANT_OR_BILLING_DISPUTE;
            route = RecommendedRoute.MERCHANT_DISPUTE;
            riskLevel = RiskLevel.MEDIUM;
            confidence = 0.8;
        } else if (fraudCase.getClaimedIssue() == ClaimedIssue.QUERY) {
            rulesFired.add("R05_CUSTOMER_QUERY");
            evidenceSummary.add("customer seeks an explanation, no loss claimed");
            classification = Classification.CUSTOMER_QUERY;
            route = RecommendedRoute.SERVICE_RESOLUTION;
            riskLevel = RiskLevel.LOW;
            confidence = 0.8;
        } else {
            rulesFired.add("R07_DEFAULT_INSUFFICIENT_EVIDENCE");
            missingInformation.add("independently sourced anomaly signals or a clearer customer claim");
            classification = Classification.INSUFFICIENT_EVIDENCE;
            route = RecommendedRoute.MANUAL_REVIEW;
            riskLevel = RiskLevel.MEDIUM;
            confidence = 0.6;
        }

        // ---- contradiction reduces confidence (T06) ------------------------
        if (contradictory) {
            rulesFired.add("R06_CONTRADICTORY_SIGNALS");
            missingInformation.add("resolution of contradictory device vs. location signals");
            confidence = Math.min(confidence, 0.5);
        }

        // ---- no policy context means abstain (T05) -------------------------
        if (!policyFound && classification != Classification.INSUFFICIENT_EVIDENCE) {
            rulesFired.add("R08_NO_POLICY_CONTEXT");
            missingInformation.add("policy evidence above the retrieval threshold");
            classification = Classification.INSUFFICIENT_EVIDENCE;
            route = RecommendedRoute.MANUAL_REVIEW;
            confidence = 0.5;
        }

        // Authentication outcome is required evidence for card-not-present fraud.
        if (classification == Classification.UNAUTHORISED_TRANSACTION && noAuth) {
            missingInformation.add("authentication challenge outcome");
        }

        // ---- SLA target for the selected route -----------------------------
        CaseSla sla = tools.calculateCaseSla(route.name(), riskLevel.name());

        // ---- assemble the structured recommendation ------------------------
        FraudCaseRecommendation rec = new FraudCaseRecommendation();
        rec.setCaseId(fraudCase.getCaseId());
        rec.setClassification(classification.name());
        rec.setRecommendedRoute(route.name());
        rec.setRiskLevel(riskLevel.name());
        rec.setConfidence(confidence);
        rec.setHumanReviewRequired(true);
        rec.setEvidenceSummary(evidenceSummary);
        rec.setMissingInformation(missingInformation.stream().distinct().toList());
        rec.setRulesFired(rulesFired);
        rec.setRationale(buildRationale(classification, route, rulesFired, sla));

        List<FraudCaseRecommendation.PolicyCitationDto> citations = new ArrayList<>();
        for (PolicyKnowledgeService.PolicyHit hit : policyHits) {
            citations.add(new FraudCaseRecommendation.PolicyCitationDto(
                    hit.source(), hit.section(), hit.chunkId()));
        }
        rec.setPolicyCitations(citations);
        return rec;
    }

    private static boolean isMerchantBillingIssue(ClaimedIssue issue) {
        return issue != null && EnumSet.of(
                ClaimedIssue.NON_DELIVERY, ClaimedIssue.CANCELLATION,
                ClaimedIssue.AMOUNT_DISPUTE, ClaimedIssue.SERVICE_ISSUE).contains(issue);
    }

    private static String buildPolicyQuery(FraudCase fraudCase) {
        StringBuilder query = new StringBuilder();
        if (fraudCase.getClaimedIssue() != null) {
            query.append(fraudCase.getClaimedIssue().name().replace('_', ' ').toLowerCase()).append(' ');
        }
        query.append(Boolean.TRUE.equals(fraudCase.getRecognisesMerchant())
                ? "recognised merchant dispute " : "unrecognised card-not-present transaction ");
        query.append(fraudCase.getStatement());
        return query.toString();
    }

    private static String buildRationale(Classification classification, RecommendedRoute route,
                                         List<String> rulesFired, CaseSla sla) {
        return "Rules engine recommendation (%s): route to %s for human review; %s "
                .formatted(String.join(",", rulesFired), route, sla.explanation())
                + "No automated financial or customer-impacting action taken.";
    }
}
