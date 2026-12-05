# Threat Model — v1

Scope: the ingestion path built so far (raw evidence → redaction → domain model).
Nothing about AI providers, tools, or remediation exists yet — this threat model
covers only what's actually built, and will grow as each later week adds surface
area (this document should be revisited, not just added to, each time it does).

## Assets

- **Evidence content** — logs, metrics, tickets. May contain secrets (tokens,
  passwords, connection strings), PII, or internal system details.
- **The eventual AI prompt** — not built yet, but evidence flows toward it, so
  its integrity depends on everything upstream.
- **Audit trail** (not built yet) — once it exists, its accuracy is itself an
  asset: a falsified or incomplete audit trail undermines the whole safety story.

## Trust boundaries

```
Untrusted                    │  Trusted (this codebase's responsibility)
──────────────────────────── │ ─────────────────────────────────────────
Raw evidence content         │  RawEvidence (typed, but content still raw)
(logs, tickets, metrics —    │       │
could contain anything,      │       ▼ Redactor.redact()
including attacker-crafted   │  Redacted content
text)                        │       │
                              │       ▼ EvidenceNormalizer
                              │  EvidenceRef (no raw content — hash + metadata only)
                              │       │
                              │       ▼
                              │  Incident (domain model, validated)
```

The important line: **raw evidence content never crosses out of the `ingestion`
package.** `EvidenceRef` — the type everything downstream actually works with —
doesn't have a content field at all (a deliberate Week 1 decision). That's not
just a redaction step, it's a structural guarantee: there's no accessor to leak,
because there's nothing to leak from.

## Risks considered

### 1. Secret/credential leakage in evidence content
**Risk:** a log line contains a password, API token, or database connection
string, and it ends up somewhere it shouldn't (a stored hash isn't the risk —
the risk is if raw content were ever persisted, logged, or sent to an AI
provider before redaction).
**Mitigation today:** `Redactor` strips known patterns (passwords, bearer
tokens, auth headers, jdbc credentials) before anything is hashed or stored.
**Known gap:** the pattern list is not exhaustive. It will miss anything that
doesn't match a known shape (a secret with an unusual field name, a
base64-encoded blob with no recognizable prefix). This is a "known dangerous
patterns caught," not "guaranteed clean," tool — noted directly in the code
comment so it doesn't get oversold later.
**Residual risk:** real, and worth expanding the pattern list as new fixture
shapes surface gaps — this is exactly the kind of thing to keep growing rather
than treat as "solved."

### 2. Prompt injection via evidence content
**Risk:** not yet applicable — no AI prompt exists yet (that's Week 3). Flagging
it now because the fixtures already model realistic untrusted text (e.g. a
support ticket with a customer's exact words), and it's worth remembering:
evidence content is attacker-influenced in the general case. A customer support
ticket, in particular, is direct user input.
**Mitigation planned:** Week 7 is dedicated to this — evidence must be
delimited from instructions in the eventual prompt, and the domain model
already provides a structural start (an AI's hypothesis is a typed object with
a required evidence citation, not free text the model can use to smuggle
instructions back into whatever consumes its output).

### 3. Evidence storms / cost blowup
**Risk:** a pathological failure (a tight crash loop, a repeated stack trace)
produces unbounded evidence volume — expensive to store, expensive to eventually
send to an AI provider.
**Mitigation today:** `StackTraceCompressor` bounds any single piece of evidence
content to head+tail with a compression marker once it exceeds a line threshold.
**Known gap:** this bounds *one piece* of evidence, not the *total number* of
evidence items an incident can accumulate. That's an unaddressed gap — worth a
cap on `evidence.size()` before this goes near a real ingestion pipeline.

### 4. Duplicate incident creation
**Risk:** the same underlying problem gets reported multiple times (redelivered
message, retried request, multiple monitors alerting on the same thing) and
creates multiple `Incident` objects instead of one.
**Mitigation today:** `DeduplicationKey` produces a stable hash from
environment + category + a time-window bucket, so redelivered events matching
those three things hash identically.
**Known gap:** this isn't wired into anything yet — no persistence layer exists
to actually check "have I seen this key before." The key computation is ready;
the deduplication *enforcement* is Week 9 territory (durable workflow state).

### 5. Malformed or adversarial input to the normalizer
**Risk:** fixture (or future external) JSON is malformed, missing fields, or
has an unexpected value in an enum-like field (e.g. `"environment": "MOON_BASE"`).
**Mitigation today:** `IncidentNormalizer` treats every field as required and
fails loudly (`IllegalArgumentException`) rather than silently defaulting or
producing a partially-built `Incident`. Covered by tests for malformed JSON,
missing fields, and invalid enum values.
**Known gap:** this file is the one piece of Week 2 that couldn't be
execution-verified before being handed off (no Jackson available in the
environment it was written in) — treat it as the first place to look if
`mvn test` surfaces something unexpected here.

### 6. Approval bypass / audit gaps
**Not applicable yet** — no approval workflow or audit trail exists (Weeks 7
and 9). Listed here as a placeholder so this document's structure doesn't need
reshaping later, just filling in.

## What this threat model does NOT cover yet

- AI provider integration (Week 3)
- Tool calling / any action-taking (Weeks 6, 10)
- Persistence and the actual deduplication *enforcement* (Week 9)
- Anything related to the Kafka/metrics pipeline referenced in the README but
  not yet built
