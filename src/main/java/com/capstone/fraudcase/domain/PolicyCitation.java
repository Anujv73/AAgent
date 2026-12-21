package com.capstone.fraudcase.domain;

import jakarta.persistence.*;

/**
 * Links a recommendation to the exact policy chunk it relied on,
 * supporting grounded review and reproducibility.
 */
@Entity
@Table(name = "policy_citation")
public class PolicyCitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long citationId;

    @Column(nullable = false)
    private Long recommendationId;

    @Column(nullable = false)
    private String source;

    private String section;

    @Column(nullable = false)
    private String chunkId;

    private double score;

    protected PolicyCitation() {
    }

    public PolicyCitation(Long recommendationId, String source, String section, String chunkId, double score) {
        this.recommendationId = recommendationId;
        this.source = source;
        this.section = section;
        this.chunkId = chunkId;
        this.score = score;
    }

    public Long getCitationId() {
        return citationId;
    }

    public Long getRecommendationId() {
        return recommendationId;
    }

    public String getSource() {
        return source;
    }

    public String getSection() {
        return section;
    }

    public String getChunkId() {
        return chunkId;
    }

    public double getScore() {
        return score;
    }
}
