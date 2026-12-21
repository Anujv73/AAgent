package com.capstone.fraudcase.domain;

import com.capstone.fraudcase.domain.enums.Disposition;
import com.capstone.fraudcase.domain.enums.RecommendedRoute;
import jakarta.persistence.*;

import java.time.Instant;

/**
 * The final operational result for the capstone: the human reviewer's
 * disposition. Original recommendations are never deleted or overwritten.
 */
@Entity
@Table(name = "human_review")
public class HumanReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long reviewId;

    @Column(nullable = false)
    private String caseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Disposition disposition;

    /** Set when the reviewer modifies the recommended route. */
    @Enumerated(EnumType.STRING)
    private RecommendedRoute finalRoute;

    @Column(nullable = false, length = 4000)
    private String reason;

    private String reviewerRef;

    @Column(nullable = false)
    private Instant reviewedAt = Instant.now();

    protected HumanReview() {
    }

    public HumanReview(String caseId, Disposition disposition, RecommendedRoute finalRoute,
                       String reason, String reviewerRef) {
        this.caseId = caseId;
        this.disposition = disposition;
        this.finalRoute = finalRoute;
        this.reason = reason;
        this.reviewerRef = reviewerRef;
    }

    public Long getReviewId() {
        return reviewId;
    }

    public String getCaseId() {
        return caseId;
    }

    public Disposition getDisposition() {
        return disposition;
    }

    public RecommendedRoute getFinalRoute() {
        return finalRoute;
    }

    public String getReason() {
        return reason;
    }

    public String getReviewerRef() {
        return reviewerRef;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }
}
