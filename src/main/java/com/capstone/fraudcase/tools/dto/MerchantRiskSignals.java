package com.capstone.fraudcase.tools.dto;

import java.util.List;

/** Training-only merchant profile indicators. */
public record MerchantRiskSignals(
        String merchantRef,
        String category,
        String priorDisputeRateBand,
        List<String> riskFlags,
        String provenance) {
}
