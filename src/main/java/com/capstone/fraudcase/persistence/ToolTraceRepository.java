package com.capstone.fraudcase.persistence;

import com.capstone.fraudcase.domain.ToolTrace;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ToolTraceRepository extends JpaRepository<ToolTrace, String> {

    List<ToolTrace> findByCaseIdOrderByCreatedAtAsc(String caseId);
}
