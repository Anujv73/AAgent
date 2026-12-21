package com.capstone.fraudcase.tools.dto;

import java.math.BigDecimal;

/** Structured transaction lookup result with provenance. */
public record TransactionDetails(
        boolean found,
        String transactionRef,
        String status,
        String channel,
        String timestamp,
        BigDecimal amount,
        String currency,
        String maskedMerchant,
        String authenticationOutcome,
        boolean duplicateFingerprintSuspected,
        String timelineSummary,
        String provenance) {
}
