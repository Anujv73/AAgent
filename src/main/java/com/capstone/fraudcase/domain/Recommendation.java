package com.capstone.fraudcase.domain;

import com.capstone.fraudcase.domain.enums.Classification;
import com.capstone.fraudcase.domain.enums.ProcessingMode;
import com.capstone.fraudcase.domain.enums.RecommendedRoute;
import com.capstone.fraudcase.domain.enums.RiskLevel;
import com.capstone.fraudcase.persistence.StringListJsonConverter;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A persisted, schema-validated advisory recommendation. Never an automated
 * decision — the human reviewer's disposition is stored separately in
 * {@link HumanReview} and original rows are never mutated.
 */
@Entity
@Table(name = "recommendation")
public class Recommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long recommendationId;

    @Column(nullable = false)
    private String caseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProcessingMode mode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Classification classification;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecommendedRoute recommendedRoute;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RiskLevel riskLevel;

    private double confidence;

    @Column(nullable = false)
    private boolean humanReviewRequired = true;

    @Column(nullable = false, length = 4000)
    private String rationale;

    @Convert(converter = StringListJsonConverter.class)
    @Column(length = 4000)
    private List<String> evidenceSummary = new ArrayList<>();

    @Convert(converter = StringListJsonConverter.class)
    @Column(length = 4000)
    private List<String> missingInformation = new ArrayList<>();

    @Convert(converter = StringListJsonConverter.class)
    @Column(length = 2000)
    private List<String> rulesFired = new ArrayList<>();

    @Convert(converter = StringListJsonConverter.class)
    @Column(length = 2000)
    private List<String> toolTraceIds = new ArrayList<>();

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    /** Model/prompt/config version stamp for reproducibility. */
    private String versionStamp;

    public Recommendation() {
    }

    public Long getRecommendationId() {
        return recommendationId;
    }

    public String getCaseId() {
        return caseId;
    }

    public void setCaseId(String caseId) {
        this.caseId = caseId;
    }

    public ProcessingMode getMode() {
        return mode;
    }

    public void setMode(ProcessingMode mode) {
        this.mode = mode;
    }

    public Classification getClassification() {
        return classification;
    }

    public void setClassification(Classification classification) {
        this.classification = classification;
    }

    public RecommendedRoute getRecommendedRoute() {
        return recommendedRoute;
    }

    public void setRecommendedRoute(RecommendedRoute recommendedRoute) {
        this.recommendedRoute = recommendedRoute;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(RiskLevel riskLevel) {
        this.riskLevel = riskLevel;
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

    public String getRationale() {
        return rationale;
    }

    public void setRationale(String rationale) {
        this.rationale = rationale;
    }

    public List<String> getEvidenceSummary() {
        return evidenceSummary;
    }

    public void setEvidenceSummary(List<String> evidenceSummary) {
        this.evidenceSummary = evidenceSummary;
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

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getVersionStamp() {
        return versionStamp;
    }

    public void setVersionStamp(String versionStamp) {
        this.versionStamp = versionStamp;
    }
}
