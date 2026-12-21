documentId: BFS-SLA-006
version: 1.0
status: TRAINING_ONLY
effectiveDate: 2026-01-15
owner: Fraud & Dispute Operations Learning Team
approvedFor: Capstone laboratory use

## 1. Purpose
Synthetic case prioritisation and service level guide for the capstone laboratory.

## 2. Risk-based targets
High risk cases such as suspected unauthorised card use carry a short handling target and
are prioritised in the fraud investigation queue. Medium risk merchant billing disputes are
worked within one business day. Low risk customer queries follow the standard service queue.

## 3. Queue routing
The recommended route determines the queue: FRAUD_INVESTIGATION, MERCHANT_DISPUTE,
PAYMENT_OPERATIONS, SERVICE_RESOLUTION or MANUAL_REVIEW. Cases with insufficient evidence or
missing policy guidance always go to manual review rather than an automated queue.

## 4. SLA calculation
The SLA target is calculated from the route and risk level using the approved calculator
tool; analysts do not estimate deadlines by hand.
