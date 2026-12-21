package com.capstone.fraudcase.domain;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Append-only record of one tool invocation. Stores a hash of the request and
 * a short result summary — never secrets or full sensitive payloads.
 */
@Entity
@Table(name = "tool_trace")
public class ToolTrace {

    @Id
    private String traceId;

    @Column(nullable = false)
    private String caseId;

    @Column(nullable = false)
    private String toolName;

    @Column(nullable = false)
    private String requestHash;

    @Column(nullable = false)
    private String status; // OK | ERROR

    private long durationMs;

    @Column(length = 2000)
    private String resultSummary;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected ToolTrace() {
    }

    public ToolTrace(String traceId, String caseId, String toolName, String requestHash,
                     String status, long durationMs, String resultSummary) {
        this.traceId = traceId;
        this.caseId = caseId;
        this.toolName = toolName;
        this.requestHash = requestHash;
        this.status = status;
        this.durationMs = durationMs;
        this.resultSummary = resultSummary;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getCaseId() {
        return caseId;
    }

    public String getToolName() {
        return toolName;
    }

    public String getRequestHash() {
        return requestHash;
    }

    public String getStatus() {
        return status;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public String getResultSummary() {
        return resultSummary;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
