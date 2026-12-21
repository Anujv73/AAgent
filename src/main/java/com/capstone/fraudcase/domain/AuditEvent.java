package com.capstone.fraudcase.domain;

import com.capstone.fraudcase.domain.enums.ActorType;
import jakarta.persistence.*;

import java.time.Instant;

/**
 * Append-only audit event. Rows must never be updated or deleted.
 */
@Entity
@Table(name = "audit_event")
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long eventId;

    @Column(nullable = false)
    private String caseId;

    @Column(nullable = false)
    private String eventType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ActorType actorType;

    @Column(name = "event_timestamp", nullable = false)
    private Instant timestamp = Instant.now();

    /** SHA-256 of the payload, so large payloads need not be stored in full. */
    @Column(nullable = false)
    private String payloadHash;

    @Column(length = 4000)
    private String payloadSummary;

    protected AuditEvent() {
    }

    public AuditEvent(String caseId, String eventType, ActorType actorType,
                      String payloadHash, String payloadSummary) {
        this.caseId = caseId;
        this.eventType = eventType;
        this.actorType = actorType;
        this.payloadHash = payloadHash;
        this.payloadSummary = payloadSummary;
    }

    public Long getEventId() {
        return eventId;
    }

    public String getCaseId() {
        return caseId;
    }

    public String getEventType() {
        return eventType;
    }

    public ActorType getActorType() {
        return actorType;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String getPayloadHash() {
        return payloadHash;
    }

    public String getPayloadSummary() {
        return payloadSummary;
    }
}
