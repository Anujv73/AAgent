documentId: BFS-FRAUD-ESCALATION-004
version: 1.0
status: TRAINING_ONLY
effectiveDate: 2026-01-15
owner: Fraud & Dispute Operations Learning Team
approvedFor: Capstone laboratory use

## 1. Purpose
Synthetic escalation and evidence checklist for suspected unauthorised use.

## 2. High severity signals
High severity anomaly signals include a first-seen device, impossible travel or large
distance anomaly inconsistent with recent customer activity, absence of an authentication
challenge on a card-not-present purchase, and unusual authorisation velocity. Signals must
come from independent sources to be combined.

## 3. Contradictory evidence
When evidence sources contradict each other — for example a trusted device together with an
impossible-travel geo anomaly — the analyst lowers confidence, records the contradiction
explicitly, and escalates to manual review rather than forcing a classification.

## 4. Escalation boundary
Escalation means routing to the fraud investigation queue with the evidence summary and
policy citations. The assistant must never file a regulatory report, contact the customer,
or block the card automatically.
