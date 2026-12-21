package com.capstone.fraudcase.tools;

/**
 * Binds the case under analysis to the current thread so that tool methods
 * (which are also exposed to the LLM via Spring AI tool calling) can persist
 * traces and evidence against the correct case without requiring the model
 * to pass the case ID as an argument.
 */
public final class CaseToolContext {

    private static final ThreadLocal<String> CURRENT_CASE = new ThreadLocal<>();

    private CaseToolContext() {
    }

    public static void setCaseId(String caseId) {
        CURRENT_CASE.set(caseId);
    }

    public static String currentCaseId() {
        String id = CURRENT_CASE.get();
        return id != null ? id : "NO-CASE";
    }

    public static void clear() {
        CURRENT_CASE.remove();
    }
}
