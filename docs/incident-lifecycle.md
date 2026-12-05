# Incident Lifecycle

Source of truth: `Status.canTransition()` in the domain model. This diagram must
stay in sync with that method — if you change one, change the other.

```mermaid
stateDiagram-v2
    [*] --> RECEIVED
    RECEIVED --> ANALYSIS_PENDING
    ANALYSIS_PENDING --> ASSESSED
    ANALYSIS_PENDING --> NEEDS_REVIEW
    ANALYSIS_PENDING --> FAILED
    FAILED --> ANALYSIS_PENDING : retry
    ASSESSED --> CLOSED
    NEEDS_REVIEW --> CLOSED
    CLOSED --> [*]
```

## Why these states, specifically

- **RECEIVED** — incident captured and validated; nothing has analysed it yet.
- **ANALYSIS_PENDING** — waiting for, or going through, AI analysis.
- **ASSESSED** — a typed, validated `IncidentAssessment` exists. Its hypotheses are still advisory, not confirmed.
- **NEEDS_REVIEW** — the AI could not produce a trustworthy assessment (not enough evidence, invalid output, unverifiable citations, low confidence). A safe outcome, not a failure.
- **FAILED** — something technical broke (timeout, provider outage, internal error). Can be retried.
- **CLOSED** — terminal. A human reviewed the incident and closed it. The AI can never close an incident.

NEEDS_REVIEW and FAILED are kept apart on purpose: people need to tell "the AI wasn't sure" from "the system broke".

Changed on Dec 5, 2026 from NEW → ANALYZING → ASSESSED → RESOLVED / REOPENED. Reopening is deferred to the future roadmap.

## What's intentionally NOT here yet

No "remediating" or "verifying" states — those belong to the approval/remediation
workflow (Weeks 9-10), which is a separate state machine layered on top of an
ASSESSED incident, not a replacement for this one.
