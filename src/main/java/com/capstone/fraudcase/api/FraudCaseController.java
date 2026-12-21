package com.capstone.fraudcase.api;

import com.capstone.fraudcase.api.dto.*;
import com.capstone.fraudcase.application.FraudCaseService;
import com.capstone.fraudcase.domain.FraudCase;
import com.capstone.fraudcase.domain.HumanReview;
import com.capstone.fraudcase.domain.Recommendation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cases")
public class FraudCaseController {

    private final FraudCaseService service;

    public FraudCaseController(FraudCaseService service) {
        this.service = service;
    }

    /** Create and validate a case. The caseId is generated server-side. */
    @PostMapping
    public ResponseEntity<CaseDetailResponse> create(@Valid @RequestBody CreateCaseRequest request) {
        FraudCase created = service.createCase(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.detail(created.getCaseId()));
    }

    /** Run the selected processing mode and persist the recommendation. Idempotent. */
    @PostMapping("/{caseId}/analyze")
    public CaseDetailResponse analyze(@PathVariable String caseId,
                                      @RequestBody(required = false) AnalyzeRequest request) {
        service.analyze(caseId, request != null ? request.mode() : null);
        return service.detail(caseId);
    }

    /** Return case, evidence, recommendation, traces and review status. */
    @GetMapping("/{caseId}")
    public CaseDetailResponse get(@PathVariable String caseId) {
        return service.detail(caseId);
    }

    /** Case-scoped follow-up question — memory never mixes between cases. */
    @PostMapping("/{caseId}/chat")
    public ChatResponse chat(@PathVariable String caseId, @Valid @RequestBody ChatRequest request) {
        String reply = service.chat(caseId, request.message());
        return new ChatResponse(caseId, reply, false);
    }

    /** Record the human disposition — the only authoritative decision. */
    @PostMapping("/{caseId}/review")
    public HumanReview review(@PathVariable String caseId, @Valid @RequestBody ReviewRequest request) {
        return service.review(caseId, request);
    }
}
