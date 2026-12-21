package com.capstone.fraudcase.api.dto;

import jakarta.validation.constraints.Pattern;

/** Optional per-request processing-mode override. */
public record AnalyzeRequest(
        @Pattern(regexp = "llm|rules", message = "mode must be 'llm' or 'rules'") String mode) {
}
