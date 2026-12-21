package com.capstone.fraudcase.persistence;

import com.capstone.fraudcase.domain.TransactionClaim;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionClaimRepository extends JpaRepository<TransactionClaim, Long> {
}
