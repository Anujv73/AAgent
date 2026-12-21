package com.capstone.fraudcase.tools.dto;

import java.util.List;

/** Behavioural risk signals for a masked customer reference. */
public record CustomerRiskSignals(
        String customerRef,
        String accountAgeBand,
        List<Signal> signals,
        String provenance) {

    public record Signal(String name, String severity, String detail) {
    }
}
