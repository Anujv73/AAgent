package com.capstone.fraudcase.application;

import com.capstone.fraudcase.domain.AuditEvent;
import com.capstone.fraudcase.domain.enums.ActorType;
import com.capstone.fraudcase.persistence.AuditEventRepository;
import com.capstone.fraudcase.tools.DeterministicSignals;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Append-only operational audit trail. Events are never updated or deleted.
 */
@Service
public class AuditService {

    private final AuditEventRepository repository;

    public AuditService(AuditEventRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AuditEvent record(String caseId, String eventType, ActorType actorType, String payloadSummary) {
        String payload = payloadSummary != null ? payloadSummary : "";
        return repository.save(new AuditEvent(caseId, eventType, actorType,
                DeterministicSignals.sha256(eventType + "|" + payload).substring(0, 24),
                payload.length() > 2000 ? payload.substring(0, 2000) : payload));
    }

    public List<AuditEvent> eventsForCase(String caseId) {
        return repository.findByCaseIdOrderByTimestampAsc(caseId);
    }
}
