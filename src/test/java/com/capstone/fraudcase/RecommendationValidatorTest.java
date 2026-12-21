package com.capstone.fraudcase;

import com.capstone.fraudcase.application.RecommendationValidator;
import com.capstone.fraudcase.domain.FraudCaseRecommendation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for the §4.4 output-contract validation rules. */
class RecommendationValidatorTest {

    private final RecommendationValidator validator = new RecommendationValidator();

    private FraudCaseRecommendation validRec() {
        FraudCaseRecommendation rec = new FraudCaseRecommendation();
        rec.setClassification("UNAUTHORISED_TRANSACTION");
        rec.setRecommendedRoute("FRAUD_INVESTIGATION");
        rec.setRiskLevel("HIGH");
        rec.setConfidence(0.85);
        rec.setHumanReviewRequired(true);
        rec.setEvidenceSummary(List.of("new device"));
        rec.setPolicyCitations(List.of(
                new FraudCaseRecommendation.PolicyCitationDto("card-dispute-procedure.md", "3.2", "chunk-1")));
        rec.setRationale("Route for human fraud review; no automated financial action taken.");
        return rec;
    }

    @Test
    void validRecommendationPasses() {
        assertTrue(validator.validate(validRec()).valid());
    }

    @Test
    void unknownClassificationRejected() {
        FraudCaseRecommendation rec = validRec();
        rec.setClassification("TOTALLY_MADE_UP");
        assertFalse(validator.validate(rec).valid());
    }

    @Test
    void unknownRouteRejected() {
        FraudCaseRecommendation rec = validRec();
        rec.setRecommendedRoute("WIRE_MONEY_NOW");
        assertFalse(validator.validate(rec).valid());
    }

    @Test
    void humanReviewRequiredMustBeTrue() {
        FraudCaseRecommendation rec = validRec();
        rec.setHumanReviewRequired(false);
        assertFalse(validator.validate(rec).valid());
    }

    @Test
    void evidenceRequiredUnlessInsufficientEvidence() {
        FraudCaseRecommendation rec = validRec();
        rec.setEvidenceSummary(List.of());
        assertFalse(validator.validate(rec).valid());

        rec.setClassification("INSUFFICIENT_EVIDENCE");
        rec.setRecommendedRoute("MANUAL_REVIEW");
        rec.setPolicyCitations(List.of());
        rec.setRationale("insufficient evidence, manual review");
        assertTrue(validator.validate(rec).valid(),
                "explicit insufficient-evidence outcome is acceptable without evidence items");
    }

    @Test
    void policyCitationsRequiredWhenRoutedToProcess() {
        FraudCaseRecommendation rec = validRec();
        rec.setPolicyCitations(List.of());
        assertFalse(validator.validate(rec).valid(),
                "policy source metadata is required for policy-routed recommendations");
    }

    @Test
    void confidenceOutOfRangeRejected() {
        FraudCaseRecommendation rec = validRec();
        rec.setConfidence(1.7);
        assertFalse(validator.validate(rec).valid());
    }
}
