package com.capstone.fraudcase.application;

import com.capstone.fraudcase.domain.enums.CaseState;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * Enforces the allowed case-state transitions from §2.3. The model never owns
 * state transitions — only the application service may move a case, and only
 * along these edges. RESOLVED cases reopen only through an audited action
 * back into ENRICHING.
 */
@Component
public class CaseStateMachine {

    private static final Map<CaseState, Set<CaseState>> ALLOWED = new EnumMap<>(CaseState.class);

    static {
        ALLOWED.put(CaseState.NEW, Set.of(CaseState.ENRICHING));
        ALLOWED.put(CaseState.ENRICHING, Set.of(CaseState.READY_FOR_REVIEW, CaseState.INCOMPLETE, CaseState.ERROR));
        ALLOWED.put(CaseState.INCOMPLETE, Set.of(CaseState.ENRICHING));
        ALLOWED.put(CaseState.READY_FOR_REVIEW, Set.of(CaseState.UNDER_REVIEW));
        ALLOWED.put(CaseState.UNDER_REVIEW, Set.of(CaseState.RESOLVED, CaseState.ENRICHING));
        ALLOWED.put(CaseState.RESOLVED, Set.of(CaseState.ENRICHING)); // audited reopen only
        ALLOWED.put(CaseState.ERROR, Set.of(CaseState.ENRICHING));
    }

    public boolean canTransition(CaseState from, CaseState to) {
        return ALLOWED.getOrDefault(from, Set.of()).contains(to);
    }

    public void assertTransition(CaseState from, CaseState to) {
        if (!canTransition(from, to)) {
            throw new IllegalStateException(
                    "Illegal case state transition: %s -> %s".formatted(from, to));
        }
    }
}
