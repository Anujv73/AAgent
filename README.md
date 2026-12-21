# Intelligent Payment Fraud Investigation & Dispute Resolution Agent

BFS capstone — an explainable agentic assistant that helps a bank operations analyst triage a
disputed payment, collect evidence through deterministic tools, retrieve the applicable policy
via RAG, and recommend the next investigation route. **The final decision always stays with a
human reviewer** — the system never moves money, blocks cards, or contacts customers.

Java 21 · Spring Boot 3.4 · Spring AI 1.0 · H2 · **no API key or external service needed to run**

## Quick start

```bash
mvn spring-boot:run          # starts on http://localhost:8090
curl localhost:8090/actuator/health
```

## End-to-end in 4 commands (rules mode, no model needed)

```bash
# 1. create the sample fraud case (server generates the caseId)
curl -s -X POST localhost:8090/api/cases -H 'Content-Type: application/json' \
  -d @samples/sample-unauthorised-fraud.json

# 2. run analysis — note the caseId from step 1
curl -s -X POST localhost:8090/api/cases/<CASE-ID>/analyze \
  -H 'Content-Type: application/json' -d '{"mode":"rules"}'

# 3. case-scoped follow-up question (memory never mixes between cases)
curl -s -X POST localhost:8090/api/cases/<CASE-ID>/chat \
  -H 'Content-Type: application/json' -d '{"message":"what evidence did you find?"}'

# 4. record the human disposition — the only authoritative decision
curl -s -X POST localhost:8090/api/cases/<CASE-ID>/review \
  -H 'Content-Type: application/json' -d '{"disposition":"ACCEPTED","reason":"agree with fraud routing","reviewerRef":"REV-01"}'

# inspect everything: evidence, citations, tool traces, audit trail
curl -s localhost:8090/api/cases/<CASE-ID>
```

## Sample scenarios (fixtures in `samples/`)

| File | Reference fixtures | Expected outcome |
|---|---|---|
| `sample-unauthorised-fraud.json` | CUST-9F2A, TXN-801/802 | UNAUTHORISED_TRANSACTION → FRAUD_INVESTIGATION, HIGH |
| `sample-merchant-dispute.json` | CUST-MERCH, TXN-MERCH-501 | MERCHANT_OR_BILLING_DISPUTE → MERCHANT_DISPUTE |
| `sample-duplicate.json` | CUST-DUPL, TXN-DUP-901 | DUPLICATE_OR_PROCESSING_ERROR → PAYMENT_OPERATIONS |
| `sample-transaction-not-found.json` | TXN-LOST-* | INSUFFICIENT_EVIDENCE → MANUAL_REVIEW, state INCOMPLETE |

Curated fixture references (`CUST-9F2A`, `TXN-801`, `TXN-DUP-*`, `TXN-MERCH-*`, `TXN-LOST-*`,
`CUST-CONTRA`/`TXN-CONTRA-601` for contradictory signals) are pinned in `DeterministicSignals`;
every other reference is derived from a stable hash — same input, same output, always.

## LLM mode (optional)

```bash
export OPENAI_API_KEY=sk-...
# in application.yml set spring.ai.model.chat=openai and capstone.processor-mode=llm
```

Without a model, `{"mode":"llm"}` safely falls back to an INSUFFICIENT_EVIDENCE/manual-review
recommendation instead of failing — demonstrating the bounded-failure guardrail.

## RAG / knowledge

```bash
curl -s "localhost:8090/api/knowledge/search?q=unrecognised card not present transaction"
curl -s -X POST localhost:8090/api/knowledge/ingest   # rebuild the index
```

Six synthetic policy documents in `src/main/resources/knowledge/` are chunked at `##` sections,
embedded with a deterministic offline hashing embedding (`hashing-tfidf-v1`, 384 dims — swap for
a managed embedding model in production), and searched with Top-K=4 + similarity threshold.
Empty retrieval = abstain (rule R08 → manual review).

## Architecture

```
REST API (api/) → FraudCaseService (application/) → FraudCaseProcessor (contract)
                                                    ├── RulesFraudCaseAgent   (deterministic, no model)
                                                    └── SpringAiFraudCaseAgent (ChatClient, tools, memory, RAG)
EvidenceTools (tools/) — deterministic hash-based mocks, every call traced
PolicyKnowledgeService (knowledge/) — ingestion, chunking, vector search, citations
H2 (persistence/) — cases, evidence, recommendations, citations, traces, audit, reviews
```

Key controls: schema-validated output · `humanReviewRequired=true` enforced by the platform ·
append-only audit · case-scoped memory (conversationId = caseId) · tool trace IDs taken from real
traces, never model claims · state machine owns transitions, not the model.
```
