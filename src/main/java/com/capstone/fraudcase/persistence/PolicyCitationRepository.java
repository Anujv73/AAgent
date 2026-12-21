package com.capstone.fraudcase.persistence;

import com.capstone.fraudcase.domain.PolicyCitation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PolicyCitationRepository extends JpaRepository<PolicyCitation, Long> {

    List<PolicyCitation> findByRecommendationId(Long recommendationId);
}
