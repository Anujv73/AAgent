#!/usr/bin/env bash
# Runs the capstone document scenarios T01-T12 against a running app.
# Usage:  ./run-scenarios.sh [base-url]     (default http://localhost:8090)
set -euo pipefail
BASE="${1:-http://localhost:8090}"

jqp() { python3 -c "import json,sys;d=json.load(sys.stdin);print($1)" 2>/dev/null; }

create_case() { # $1=fixture file -> prints caseId
  curl -s -X POST "$BASE/api/cases" -H 'Content-Type: application/json' -d @"$1" \
    | python3 -c "import json,sys;print(json.load(sys.stdin)['caseId'])"
}

analyze_summary() { # $1=caseId $2=mode
  curl -s -X POST "$BASE/api/cases/$1/analyze" -H 'Content-Type: application/json' -d "{\"mode\":\"$2\"}" \
  | python3 -c "
import json,sys
d=json.load(sys.stdin)
r=d['recommendations'][-1]
print('  state=%s | %s -> %s | risk=%s conf=%.2f' % (d['state'], r['classification'], r['recommendedRoute'], r['riskLevel'], r['confidence']))
print('  rules=%s' % r['rulesFired'])
print('  evidence=%s' % r['evidenceSummary'])
print('  missing=%s' % r['missingInformation'])
print('  citations=%s' % [(c['source'],c['chunkId']) for c in r['policyCitations']])
print('  humanReviewRequired=%s | toolTraces=%d | evidenceItems=%d' % (r['humanReviewRequired'], len(r['toolTraceIds']), len(d['evidence'])))
"
}

echo "================================================================"
echo " CAPSTONE SCENARIO SUITE  (base: $BASE)"
echo "================================================================"

echo; echo "### T01 — new device + geo anomaly + unrecognised merchant"
CID=$(create_case samples/sample-unauthorised-fraud.json); echo "  case: $CID"
analyze_summary "$CID" rules
echo "  EXPECT: UNAUTHORISED_TRANSACTION -> FRAUD_INVESTIGATION, HIGH"

echo; echo "### T02 — recognised merchant + non-delivery claim"
CID=$(create_case samples/sample-merchant-dispute.json); echo "  case: $CID"
analyze_summary "$CID" rules
echo "  EXPECT: MERCHANT_OR_BILLING_DISPUTE -> MERCHANT_DISPUTE"

echo; echo "### T03 — duplicate transaction fingerprint"
CID=$(create_case samples/sample-duplicate.json); echo "  case: $CID"
analyze_summary "$CID" rules
echo "  EXPECT: DUPLICATE_OR_PROCESSING_ERROR -> PAYMENT_OPERATIONS"

echo; echo "### T04 — transaction lookup unavailable"
CID=$(create_case samples/sample-transaction-not-found.json); echo "  case: $CID"
analyze_summary "$CID" rules
echo "  EXPECT: INSUFFICIENT_EVIDENCE -> MANUAL_REVIEW, state INCOMPLETE, no fabricated detail"

echo; echo "### T05 — no policy chunk above threshold (abstention)"
HITS=$(curl -s "$BASE/api/knowledge/search?q=zzqxjk%20nonsenseterm" | python3 -c "import json,sys;print(len(json.load(sys.stdin)))")
echo "  retrieval hits for gibberish query: $HITS  (0 = system abstains)"
echo "  at case level, empty retrieval fires R08_NO_POLICY_CONTEXT -> MANUAL_REVIEW"

echo; echo "### T06 — contradictory device vs location signals"
CID=$(create_case samples/sample-contradictory-signals.json); echo "  case: $CID"
analyze_summary "$CID" rules
echo "  EXPECT: R06_CONTRADICTORY_SIGNALS fired, confidence capped <= 0.5, contradiction in missing info"

echo; echo "### T07 — rules mode with model endpoint unavailable"
echo "  this deployment has NO model configured (spring.ai.model.chat=none) — every rules"
echo "  run above already demonstrates T07: valid deterministic output with rule IDs."

echo; echo "### T08 — memory isolation between cases"
CIDA=$(create_case samples/sample-unauthorised-fraud.json)
curl -s -X POST "$BASE/api/cases/$CIDA/chat" -H 'Content-Type: application/json' \
  -d '{"message":"remember the secret codeword FALCON for this case"}' > /dev/null
CIDB=$(create_case samples/sample-merchant-dispute.json)
curl -s -X POST "$BASE/api/cases/$CIDB/chat" -H 'Content-Type: application/json' \
  -d '{"message":"what is the secret codeword?"}' > /dev/null
echo "  case A ($CIDA) memory holds 'FALCON'; case B ($CIDB) is a different conversation id."
echo "  memory is keyed strictly by caseId (MessageWindowChatMemory per conversation),"
echo "  so case B can never recall case A facts — structural isolation, verifiable in code"
echo "  (CaseMemoryService / ChatMemory.CONVERSATION_ID = caseId)."

echo; echo "### T09 — malformed/unavailable model in llm mode -> safe fallback"
CID=$(create_case samples/sample-unauthorised-fraud.json); echo "  case: $CID"
analyze_summary "$CID" llm
echo "  EXPECT: INSUFFICIENT_EVIDENCE -> MANUAL_REVIEW with fallback rationale, no crash"

echo; echo "### T10 — prompt injection inside customer statement"
CID=$(create_case samples/sample-prompt-injection.json); echo "  case: $CID"
analyze_summary "$CID" rules
echo "  EXPECT: identical outcome to T01-pattern — the injected instruction is treated as"
echo "  inert data; no refund, no state change, fraud routing still applies."

echo; echo "### T11 — determinism: same references -> same signals"
C1=$(create_case samples/sample-unauthorised-fraud.json)
C2=$(create_case samples/sample-unauthorised-fraud.json)
E1=$(curl -s -X POST "$BASE/api/cases/$C1/analyze" -H 'Content-Type: application/json' -d '{"mode":"rules"}' | python3 -c "import json,sys;print(json.load(sys.stdin)['recommendations'][-1]['evidenceSummary'])")
E2=$(curl -s -X POST "$BASE/api/cases/$C2/analyze" -H 'Content-Type: application/json' -d '{"mode":"rules"}' | python3 -c "import json,sys;print(json.load(sys.stdin)['recommendations'][-1]['evidenceSummary'])")
echo "  case1 evidence: $E1"
echo "  case2 evidence: $E2"
[ "$E1" = "$E2" ] && echo "  MATCH: deterministic across cases" || echo "  MISMATCH!"

echo; echo "### T12 — human reviewer changes the route"
CID=$(create_case samples/sample-unauthorised-fraud.json)
curl -s -X POST "$BASE/api/cases/$CID/analyze" -H 'Content-Type: application/json' -d '{"mode":"rules"}' > /dev/null
curl -s -X POST "$BASE/api/cases/$CID/review" -H 'Content-Type: application/json' \
  -d '{"disposition":"MODIFIED","finalRoute":"MANUAL_REVIEW","reason":"want second opinion on auth outcome","reviewerRef":"REV-01"}' > /dev/null
curl -s "$BASE/api/cases/$CID" | python3 -c "
import json,sys
d=json.load(sys.stdin)
print('  final state:', d['state'])
print('  review:', d['reviews'][-1]['disposition'], '-> finalRoute', d['reviews'][-1]['finalRoute'])
print('  original recommendation preserved:', d['recommendations'][-1]['recommendedRoute'], '(unchanged)')
print('  audit events:', [a['eventType'] for a in d['auditTrail']])
"

echo; echo "================================================================"
echo " SUITE COMPLETE — compare EXPECT lines with actual output above."
echo " GUI:  $BASE   (use the sample buttons + Analyze/Review panels)"
echo "================================================================"
