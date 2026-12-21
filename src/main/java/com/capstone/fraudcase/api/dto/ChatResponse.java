package com.capstone.fraudcase.api.dto;

public record ChatResponse(String caseId, String reply, boolean modelBacked) {
}
