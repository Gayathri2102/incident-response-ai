# Incident Lifecycle

Source of truth: `Status.canTransition()` in the domain model. This diagram must
stay in sync with that method — if you change one, change the other.

```mermaid
stateDiagram-v2
    [*] --> NEW
    NEW --> ANALYZING
    ANALYZING --> ASSESSED
    ASSESSED --> RESOLVED
    ASSESSED --> REOPENED
    REOPENED --> ANALYZING
    RESOLVED --> [*]
```

## Why these states, specifically

- **NEW** — incident captured, nothing has looked at it yet.
- **ANALYZING** — AI assessment in progress (or re-running, after a reopen).
- **ASSESSED** — a typed `IncidentAssessment` exists for this incident.
- **RESOLVED** — terminal. A human confirmed the incident is closed.
- **REOPENED** — an assessed-but-not-yet-resolved incident turned out to need
  another look (new evidence arrived, hypothesis was wrong, etc.) — goes back
  through ANALYZING rather than being treated as a brand new incident, so the
  original evidence and history aren't lost.

## What's intentionally NOT here yet

No "remediating" or "verifying" states — those belong to the approval/remediation
workflow (Weeks 9-10), which is a separate state machine layered on top of an
ASSESSED incident, not a replacement for this one.
