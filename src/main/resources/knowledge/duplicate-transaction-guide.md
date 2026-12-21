documentId: BFS-DUPLICATE-003
version: 1.0
status: TRAINING_ONLY
effectiveDate: 2026-01-15
owner: Fraud & Dispute Operations Learning Team
approvedFor: Capstone laboratory use

## 1. Purpose
Synthetic training guide for duplicate or processing-error investigation.

## 2. Duplicate fingerprint detection
A duplicate fingerprint exists when two authorisations share the same merchant, amount and
currency within a short time window, or when a sequence reference repeats. When a duplicate
fingerprint is detected the case is routed to the payment operations queue, not the fraud
queue, because the root cause is usually processing rather than criminal misuse.

## 3. Evidence
The analyst records the two transaction references, the shared fingerprint attributes and
the posting timeline. Payment operations confirms whether one authorisation must be reversed
through the proper manual process. The assistant never reverses a transaction itself.
