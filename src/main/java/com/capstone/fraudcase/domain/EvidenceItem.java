package com.capstone.fraudcase.domain;

import com.capstone.fraudcase.domain.enums.EvidenceType;
import com.capstone.fraudcase.domain.enums.Severity;
import jakarta.persistence.*;

import java.time.Instant;

/**
 * One material evidence signal collected during enrichment — one row per signal.
 */
@Entity
@Table(name = "evidence_item")
public class EvidenceItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long evidenceId;

    @Column(nullable = false)
    private String caseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EvidenceType type;

    @Column(nullable = false)
    private String name;

    @Column(name = "signal_value", nullable = false, length = 2000)
    private String value;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    /** Provenance: which tool or actor produced this signal. */
    @Column(nullable = false)
    private String source;

    @Column(nullable = false)
    private Instant observedAt;

    protected EvidenceItem() {
    }

    public EvidenceItem(String caseId, EvidenceType type, String name, String value,
                        Severity severity, String source) {
        this.caseId = caseId;
        this.type = type;
        this.name = name;
        this.value = value;
        this.severity = severity;
        this.source = source;
        this.observedAt = Instant.now();
    }

    public Long getEvidenceId() {
        return evidenceId;
    }

    public String getCaseId() {
        return caseId;
    }

    public EvidenceType getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public String getValue() {
        return value;
    }

    public Severity getSeverity() {
        return severity;
    }

    public String getSource() {
        return source;
    }

    public Instant getObservedAt() {
        return observedAt;
    }
}
