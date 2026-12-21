package com.capstone.fraudcase.persistence;

import com.capstone.fraudcase.domain.EvidenceItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EvidenceItemRepository extends JpaRepository<EvidenceItem, Long> {

    List<EvidenceItem> findByCaseIdOrderByObservedAtAsc(String caseId);
}
