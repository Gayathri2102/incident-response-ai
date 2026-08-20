# incident-response-ai

> AI-powered production incident detection and root cause analysis system

A distributed Java/Spring Boot system that monitors simulated microservices, detects anomalies in real-time metrics via Kafka, and generates AI-assisted root cause analysis — routing enriched incident reports to Slack. Built as a hands-on learning project to demonstrate safe, production-minded AI integration.

---

## Current status

**Stage:** 🟡 

**Last updated:** August 20th, 2026

### What's actually working today

- [ ] Metrics Simulator service
- [ ] Anomaly Detector service
- [ ] Incident Orchestrator service
- [ ] Incident API service
- [ ] Kafka event pipeline (metrics → anomalies → incidents)
- [ ] Claude API integration for RCA generation
- [ ] PostgreSQL incident storage
- [ ] Slack notification routing
- [ ] Resilience (circuit breaker, retries, DLQ)
- [ ] Observability (Prometheus/Grafana)
- [ ] Tests (unit / integration)

> **Note on scope:** No AI-driven action is taken automatically anywhere in this system. The AI proposes analysis; any remediation step requires explicit human approval.

---

## Architecture

```
Metrics Simulator
        │
        ▼  (event stream)
Anomaly Detector
        │
        ▼  (event stream)
Incident Orchestrator ──► AI provider (RCA generation)
        ├──► Persistence (incident storage)
        └──► Notification (Slack)
        │
        ▼
Incident API ──► REST (list / inspect / resolve incidents)
```

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.x |
| Streaming | Apache Kafka |
| Database | PostgreSQL |
| Caching | Redis |
| AI | Claude API |
| Resilience | Resilience4j |
| Observability | Prometheus + Grafana |
| CI/CD | GitHub Actions |

## Engineering approach (high level)

The specific implementation details of these are intentionally not published here while the project is in active development — happy to walk through the design in an interview.

- **Idempotency** — duplicate event redelivery from Kafka must never create duplicate incidents.
- **Resilience** — the AI provider is an external dependency and *will* fail; the system degrades gracefully (incidents still get created and stored without AI-generated RCA) rather than failing outright.
- **Reliability** — dead-letter handling, distributed job scheduling, and correlation IDs for end-to-end tracing.

## Quick Start

**Prerequisites:** Docker Desktop, Java 17, Maven

```bash
git clone https://github.com/Gayathri2102/incident-response-ai
cd incident-response-ai
docker-compose up -d
docker-compose ps
```

---

**Update**

> "I'm building a distributed Java/Spring Boot system that detects production anomalies via Kafka and uses AI to generate root cause analysis — routed to Slack, with incidents stored and queryable via a REST API. I'm treating it as a safety-first system: the AI proposes analysis, it never takes automatic action. Right now I'm at the [current stage] — [what's running]. Next up is [next milestone]."

## Roadmap

**Current phase:** 

| Phase | What it proves |
|---|---|
| 0. Foundation | Domain model, safe inputs, threat model |

Detailed week-by-week planning is kept private during active development.

---

## Author

Gayathri Balasubramanian — [linkedin.com/in/gayathri-bala](https://linkedin.com/in/gayathri-bala)
