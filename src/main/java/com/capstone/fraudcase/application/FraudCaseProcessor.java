package com.capstone.fraudcase.application;

import com.capstone.fraudcase.domain.FraudCaseContext;
import com.capstone.fraudcase.domain.FraudCaseRecommendation;

/**
 * Framework-neutral processing contract. The deterministic rules engine and
 * the LLM-backed agent both implement this interface and produce the same
 * output schema, so processing modes are interchangeable behind configuration.
 */
public interface FraudCaseProcessor {

    FraudCaseRecommendation analyze(FraudCaseContext context);
}
