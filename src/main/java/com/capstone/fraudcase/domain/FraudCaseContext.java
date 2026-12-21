package com.capstone.fraudcase.domain;

/**
 * Immutable input to a {@code FraudCaseProcessor}: the case under analysis plus
 * the processing mode requested. Processors gather their own evidence through
 * the shared tool catalogue.
 */
public record FraudCaseContext(FraudCase fraudCase) {

    public String caseId() {
        return fraudCase.getCaseId();
    }
}
