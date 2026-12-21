package com.capstone.fraudcase.application;

import com.capstone.fraudcase.domain.FraudCaseRecommendation;
import com.capstone.fraudcase.domain.enums.Classification;
import com.capstone.fraudcase.domain.enums.RecommendedRoute;
import com.capstone.fraudcase.domain.enums.RiskLevel;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Schema/business validation applied to every recommendation — model or rules —
 * before it may be persisted or displayed. Implements the contract in §4.4.
 */
@Component
public class RecommendationValidator {

    public record ValidationResult(boolean valid, List<String> errors) {
    }

    public ValidationResult validate(FraudCaseRecommendation rec) {
        List<String> errors = new ArrayList<>();
        if (rec == null) {
            return new ValidationResult(false, List.of("recommendation is null"));
        }
        if (!isEnumValue(Classification.class, rec.getClassification())) {
            errors.add("unknown classification: " + rec.getClassification());
        }
        if (!isEnumValue(RecommendedRoute.class, rec.getRecommendedRoute())) {
            errors.add("unknown route: " + rec.getRecommendedRoute());
        }
        if (!isEnumValue(RiskLevel.class, rec.getRiskLevel())) {
            errors.add("unknown risk level: " + rec.getRiskLevel());
        }
        boolean insufficientEvidence = Classification.INSUFFICIENT_EVIDENCE.name().equals(rec.getClassification());
        if ((rec.getEvidenceSummary() == null || rec.getEvidenceSummary().isEmpty()) && !insufficientEvidence) {
            errors.add("at least one evidence item is required unless classification is INSUFFICIENT_EVIDENCE");
        }
        if (!rec.isHumanReviewRequired()) {
            errors.add("humanReviewRequired must be true for every recommendation");
        }
        if (rec.getConfidence() < 0.0 || rec.getConfidence() > 1.0) {
            errors.add("confidence must be within [0,1]");
        }
        // Citations are mandatory whenever the recommendation relies on a policy
        // procedure — i.e. it routes to a process queue. Abstentions (manual review /
        // insufficient evidence) never require citations: they exist precisely because
        // grounding was missing, so demanding citations there would be contradictory.
        boolean routedToProcess = rec.getRecommendedRoute() != null
                && !RecommendedRoute.MANUAL_REVIEW.name().equals(rec.getRecommendedRoute());
        if (routedToProcess && !insufficientEvidence
                && (rec.getPolicyCitations() == null || rec.getPolicyCitations().isEmpty())) {
            errors.add("policy source metadata is required when the recommendation relies on a policy procedure");
        }
        if (rec.getRationale() == null || rec.getRationale().isBlank()) {
            errors.add("rationale is required");
        }
        return new ValidationResult(errors.isEmpty(), errors);
    }

    private static <E extends Enum<E>> boolean isEnumValue(Class<E> type, String value) {
        if (value == null) {
            return false;
        }
        try {
            Enum.valueOf(type, value);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
