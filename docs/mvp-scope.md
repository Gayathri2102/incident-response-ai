# MVP Scope — Incident Response AI

## What this system does (v1)

Takes a **historical incident** (sanitized log/metric evidence, already captured — not live production access) and produces a **typed, validated AI assessment**: likely severity, hypotheses about root cause, which evidence supports each hypothesis, and a recommended next step.

## What this system explicitly does NOT do (v1)

- No live production access — evidence is pre-captured, sanitized fixtures only
- No automatic remediation — this version is analysis-only, no tools, no actions
- No unsupervised AI decisions — every output is validated against domain rules before it's trusted

## Input → Output

```
Historical incident (sanitized evidence)
        │
        ▼
   AI Assessment (typed, validated)
        │
        ▼
  severity, hypotheses[], cited evidence[], next step
```

## Success criteria (how we know Week 1 is done)

- [ ] `Incident`, `EvidenceRef`, and `IncidentAssessment` exist as typed domain objects (Java records)
- [ ] Each has unit tests proving invalid states are rejected (e.g. an assessment with no evidence citations, an incident with an invalid severity)
- [ ] A lifecycle diagram shows valid incident states and transitions (`RECEIVED → ANALYSIS_PENDING → ASSESSED / NEEDS_REVIEW / FAILED → CLOSED`)
- [ ] None of this touches Kafka, the AI API, or the database yet — pure domain code, no external dependencies

## Why this scoping matters

Every later week builds on these types. Getting the domain model right now — before any AI or infrastructure — is what makes the rest of the project testable without needing live services running. This is also the answer to "walk me through your architecture" in an interview: start here, not with Kafka.
