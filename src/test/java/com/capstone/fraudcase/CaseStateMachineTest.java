package com.capstone.fraudcase;

import com.capstone.fraudcase.application.CaseStateMachine;
import com.capstone.fraudcase.domain.enums.CaseState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for the §2.3 case-state transition table. */
class CaseStateMachineTest {

    private final CaseStateMachine sm = new CaseStateMachine();

    @Test
    void happyPathTransitionsAreLegal() {
        assertTrue(sm.canTransition(CaseState.NEW, CaseState.ENRICHING));
        assertTrue(sm.canTransition(CaseState.ENRICHING, CaseState.READY_FOR_REVIEW));
        assertTrue(sm.canTransition(CaseState.ENRICHING, CaseState.INCOMPLETE));
        assertTrue(sm.canTransition(CaseState.READY_FOR_REVIEW, CaseState.UNDER_REVIEW));
        assertTrue(sm.canTransition(CaseState.UNDER_REVIEW, CaseState.RESOLVED));
        assertTrue(sm.canTransition(CaseState.UNDER_REVIEW, CaseState.ENRICHING));
        assertTrue(sm.canTransition(CaseState.INCOMPLETE, CaseState.ENRICHING));
        assertTrue(sm.canTransition(CaseState.ERROR, CaseState.ENRICHING));
    }

    @Test
    void illegalTransitionsRejected() {
        assertFalse(sm.canTransition(CaseState.NEW, CaseState.RESOLVED));
        assertFalse(sm.canTransition(CaseState.NEW, CaseState.UNDER_REVIEW));
        assertFalse(sm.canTransition(CaseState.READY_FOR_REVIEW, CaseState.RESOLVED),
                "must pass through UNDER_REVIEW first");
        assertThrows(IllegalStateException.class,
                () -> sm.assertTransition(CaseState.NEW, CaseState.RESOLVED));
    }

    @Test
    void resolvedOnlyReopensThroughEnriching() {
        assertTrue(sm.canTransition(CaseState.RESOLVED, CaseState.ENRICHING));
        assertFalse(sm.canTransition(CaseState.RESOLVED, CaseState.NEW));
        assertFalse(sm.canTransition(CaseState.RESOLVED, CaseState.UNDER_REVIEW));
    }
}
