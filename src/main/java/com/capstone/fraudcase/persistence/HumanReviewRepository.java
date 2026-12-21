package com.capstone.fraudcase.persistence;

import com.capstone.fraudcase.domain.HumanReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HumanReviewRepository extends JpaRepository<HumanReview, Long> {

    List<HumanReview> findByCaseIdOrderByReviewedAtAsc(String caseId);

    Optional<HumanReview> findFirstByCaseIdOrderByReviewedAtDesc(String caseId);
}
