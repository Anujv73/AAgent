package com.capstone.fraudcase.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * The structured output contract shared by every {@code FraudCaseProcessor}
 * implementation and used as the LLM structured-output schema.
 *
 * This object is advisory only — it is never an automated decision.
 */
public class FraudCaseRecommendation {

    private String caseId;

    /** One of: UNAUTHORISED_TRANSACTION, MERCHANT_OR_BILLING_DISPUTE,
     *  DUPLICATE_OR_PROCESSING_ERROR, CUSTOMER_QUERY, INSUFFICIENT_EVIDENCE. */
    private String classification;

    /** One of: LOW, MEDIUM, HIGH. */
    private String riskLevel;

    /** One of: FRAUD_INVESTIGATION, MERCHANT_DISPUTE, PAYMENT_OPERATIONS,
     *  SERVICE_RESOLUTION, MANUAL_REVIEW. */
    private String recommendedRoute;

    private double confidence;

    /** Must always be true — a human reviewer owns the final disposition. */
    private boolean humanReviewRequired = true;

    private List<String> evidenceSummary = new ArrayList<>();

    private List<PolicyCitationDto> policyCitations = new ArrayList<>();

    private List<String> missingInformation = new ArrayList<>();

    private List<String> rulesFired = new ArrayList<>();

    private List<String> toolTraceIds = new ArrayList<>();

    /** Concise rationale linked to observable evidence. Never chain-of-thought. */
    private String rationale;

    public static class PolicyCitationDto {
        private String source;
        private String section;
        private String chunkId;

        public PolicyCitationDto() {
        }

        public PolicyCitationDto(String source, String section, String chunkId) {
            this.source = source;
            this.section = section;
            this.chunkId = chunkId;
        }

        public String getSource() {
            return source;
        }

        public void setSource(String source) {
            this.source = source;
        }

        public String getSection() {
            return section;
        }

        public void setSection(String section) {
            this.section = section;
        }

        public String getChunkId() {
            return chunkId;
        }

        public void setChunkId(String chunkId) {
            this.chunkId = chunkId;
        }
    }

    public String getCaseId() {
        return caseId;
    }

    public void setCaseId(String caseId) {
        this.caseId = caseId;
    }

    public String getClassification() {
        return classification;
    }

    public void setClassification(String classification) {
        this.classification = classification;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(String riskLevel) {
        this.riskLevel = riskLevel;
    }

    public String getRecommendedRoute() {
        return recommendedRoute;
    }

    public void setRecommendedRoute(String recommendedRoute) {
        this.recommendedRoute = recommendedRoute;
    }

    public double getConfidence() {
        return confidence;
    }

    public void setConfidence(double confidence) {
        this.confidence = confidence;
    }

    public boolean isHumanReviewRequired() {
        return humanReviewRequired;
    }

    public void setHumanReviewRequired(boolean humanReviewRequired) {
        this.humanReviewRequired = humanReviewRequired;
    }

    public List<String> getEvidenceSummary() {
        return evidenceSummary;
    }

    public void setEvidenceSummary(List<String> evidenceSummary) {
        this.evidenceSummary = evidenceSummary;
    }

    public List<PolicyCitationDto> getPolicyCitations() {
        return policyCitations;
    }

    public void setPolicyCitations(List<PolicyCitationDto> policyCitations) {
        this.policyCitations = policyCitations;
    }

    public List<String> getMissingInformation() {
        return missingInformation;
    }

    public void setMissingInformation(List<String> missingInformation) {
        this.missingInformation = missingInformation;
    }

    public List<String> getRulesFired() {
        return rulesFired;
    }

    public void setRulesFired(List<String> rulesFired) {
        this.rulesFired = rulesFired;
    }

    public List<String> getToolTraceIds() {
        return toolTraceIds;
    }

    public void setToolTraceIds(List<String> toolTraceIds) {
        this.toolTraceIds = toolTraceIds;
    }

    public String getRationale() {
        return rationale;
    }

    public void setRationale(String rationale) {
        this.rationale = rationale;
    }
}
