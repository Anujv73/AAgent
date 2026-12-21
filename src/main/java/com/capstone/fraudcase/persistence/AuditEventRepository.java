package com.capstone.fraudcase.persistence;

import com.capstone.fraudcase.domain.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {

    List<AuditEvent> findByCaseIdOrderByTimestampAsc(String caseId);
}
