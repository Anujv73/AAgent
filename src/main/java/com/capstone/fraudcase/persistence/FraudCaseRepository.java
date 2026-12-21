package com.capstone.fraudcase.persistence;

import com.capstone.fraudcase.domain.FraudCase;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FraudCaseRepository extends JpaRepository<FraudCase, String> {
}
