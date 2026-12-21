package com.capstone.fraudcase.tools.dto;

/** Aggregate recent dispute frequency — counts by lookback band, no raw data. */
public record PriorDisputesSummary(
        String customerRef,
        int count30Days,
        int count90Days,
        int count12Months,
        String outcomesSummary,
        String provenance) {
}
