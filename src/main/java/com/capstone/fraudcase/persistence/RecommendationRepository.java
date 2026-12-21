package com.capstone.fraudcase.persistence;

import com.capstone.fraudcase.domain.Recommendation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecommendationRepository extends JpaRepository<Recommendation, Long> {

    List<Recommendation> findByCaseIdOrderByCreatedAtAsc(String caseId);

    Optional<Recommendation> findFirstByCaseIdOrderByCreatedAtDesc(String caseId);
}
