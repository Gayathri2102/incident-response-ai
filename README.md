# incident-response-ai

> AI-assisted production incident detection and analysis, built on Java, Spring Boot and Kafka.

When something breaks in production, the system detects it with rule-based checks, gathers and redacts the evidence, and gives the on-call developer and manager an AI-assisted analysis: likely causes that cite evidence, confidence, next steps and the matching runbook. **The AI suggests; people decide.** Built as a hands-on project in safe, production-minded AI engineering.

---

## Current status

**Stage:** 🟡 Setup — domain model and evidence ingestion built; service structure and Kafka pipeline next

**Last updated:** December 5, 2026

### What's working today

- [x] Domain model — `Incident`, `EvidenceRef`, `Hypothesis`, `IncidentAssessment`, `NextStep`, lifecycle rules, with unit tests
- [x] Evidence ingestion — normalization, secret redaction, stack-trace compression, deduplication key, with unit tests and 5 incident fixtures
- [x] Threat model (v1) for the ingestion path
- [ ] Multi-module service structure
- [ ] Metrics simulator, Prometheus alert rules and Alertmanager
- [ ] Alert ingestion and Kafka pipeline (alerts → incidents)
- [ ] AI analysis service (structured output, validation)
- [ ] Retrieval of past incidents and runbooks (RAG)
- [ ] Evaluation against known-cause incidents
- [ ] Human review and approval (Keycloak roles)
- [ ] Resilience (timeouts, retries, circuit breaker, DLQ)
- [ ] Observability

> **Scope note:** no AI-driven action is taken automatically anywhere in this system. The AI proposes analysis; any action requires explicit human approval.

---

## Architecture

![Architecture](docs/architecture.svg)

Detection runs in existing monitoring tools (Prometheus + Alertmanager locally; Datadog or PagerDuty later). Three services connected by Kafka sit on top: **alert-ingestion** turns alerts into a common format, **incident-service** owns the incident lifecycle and evidence, and a separate **analysis-service** handles the AI, so slow or failing AI calls never block anything else. Design decisions and trade-offs: [docs/architecture.md](docs/architecture.md).

Incident lifecycle: `RECEIVED → ANALYSIS_PENDING → ASSESSED / NEEDS_REVIEW / FAILED → CLOSED` ([docs/incident-lifecycle.md](docs/incident-lifecycle.md)).

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.x |
| Monitoring | Prometheus + Alertmanager |
| Messaging | Apache Kafka |
| Database | PostgreSQL + pgvector |
| AI access | Spring AI, provider-independent (Claude first) |
| Access control | Keycloak (OIDC) |
| Resilience | Resilience4j |
| Observability | Micrometer, Prometheus, Grafana |
| CI | GitHub Actions |

## Engineering approach

- **Monitoring detects, AI analyses.** How a system should behave lives in the team's decisions, so detection uses explicit, versioned alert rules in existing monitoring tools; the AI only explains what was detected.
- **Evidence-grounded answers.** Every suggested cause must cite evidence that was actually supplied; answers that don't are rejected.
- **Untrusted input.** Logs and evidence are treated as data, never instructions, and secrets are redacted before anything reaches an AI provider.
- **Failure isolation.** The AI is an external dependency and will fail; incidents are still created and stored, and analysis is retried or sent to a dead-letter queue.
- **Idempotency.** Kafka redelivery must never create duplicate incidents.

## Quick start

**Prerequisites:** Java 17, Docker

```bash
git clone https://github.com/Gayathri2102/incident-response-ai
cd incident-response-ai
./mvnw test
```

_(Run commands for each service will be added as they come online.)_

---

## Roadmap

**Current phase:** Setup

| Phase | What it proves |
|---|---|
| Setup | Service structure, local Kafka and Postgres, one event end to end |
| Foundations | Reliable structured AI output, prompt design, failure handling, prompt-injection defence |
| Knowledge | Retrieval of past incidents and runbooks, retrieval quality, evaluation |
| Production | Tool use with limits, human approval, cost tracking, observability, MCP |

---

## Author

Gayathri Balasubramanian — [linkedin.com/in/gayathri-bala](https://linkedin.com/in/gayathri-bala)
