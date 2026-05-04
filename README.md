# incident-response-ai

> AI-powered production incident detection and root cause analysis system

A distributed Java/Spring Boot system that monitors simulated microservices, detects anomalies in real-time metrics via Kafka, and automatically generates root cause analysis using the Claude AI API — routing enriched incident reports to Slack.

---

## Architecture

```
Metrics Simulator (Spring Boot :8081)
        │
        ▼  Kafka: system.metrics
Anomaly Detector (Spring Boot :8082)
        │
        ▼  Kafka: system.anomalies
Incident Orchestrator (Spring Boot :8083)
        ├──► Claude API (RCA generation)
        ├──► PostgreSQL (incident storage)
        └──► Slack Webhook (notifications)
        │
        ▼
Incident API (Spring Boot :8084)
        └──► REST API (GET /incidents, POST /incidents/{id}/resolve)
```

---

## Tech Stack

| Layer | Technology | Why |
|---|---|---|
| Language | Java 17 | Strong typing, production-grade |
| Framework | Spring Boot 3.x | Industry standard microservices |
| Streaming | Apache Kafka | At-least-once delivery, replay, DLQ |
| Database | PostgreSQL | ACID compliance, idempotency enforcement |
| Caching | Redis | Rate limiting, deduplication |
| AI | Claude API | Superior technical reasoning for RCA |
| Resilience | Resilience4j | Circuit Breaker + retry with backoff |
| Scheduling | ShedLock | Distributed job deduplication |
| Observability | Prometheus + Grafana | Production-grade metrics |
| CI/CD | GitHub Actions | Automated testing on every push |

---

## Production Patterns

| Pattern | Implementation | Why It Matters |
|---|---|---|
| Idempotency keys | SHA-256 hash + PostgreSQL UNIQUE | Prevents duplicate incidents from Kafka redelivery |
| Circuit Breaker | Resilience4j on Claude API | Graceful degradation when AI is unavailable |
| Exponential backoff + jitter | Resilience4j retry | Prevents thundering herd on retry |
| Dead Letter Queue | Kafka DLQ topic | No lost messages on processing failure |
| Distributed locking | ShedLock | One scheduled job per cluster, not per pod |
| Correlation IDs | Kafka message headers | Full request tracing across services |
| Connection pooling | HikariCP tuned config | Prevents DB connection exhaustion |

---

## Quick Start

**Prerequisites:** Docker Desktop, Java 17, Maven

```bash
# 1. Clone the repo
git clone https://github.com/gayathri-bala/incident-response-ai
cd incident-response-ai

# 2. Start all infrastructure
docker-compose up -d

# 3. Verify everything is running
docker-compose ps

# 4. Open Kafka UI: http://localhost:8090
# 5. Open Grafana: http://localhost:3000 (admin/admin)
# 6. Open Prometheus: http://localhost:9090

# 7. Start the metrics simulator
cd metrics-simulator
mvn spring-boot:run
```

---

## Architecture Decision Records

- [ADR-001: Kafka over RabbitMQ](docs/ADR/001-kafka-vs-rabbitmq.md)
- [ADR-002: Claude API over OpenAI](docs/ADR/002-claude-api-integration.md)
- [ADR-003: Idempotency Strategy](docs/ADR/003-idempotency-strategy.md)

---

## API Endpoints

```
GET  /api/incidents              — List all incidents (paginated)
GET  /api/incidents/{id}         — Get incident with full AI RCA
POST /api/incidents/{id}/resolve — Mark incident as resolved
GET  /actuator/prometheus        — Prometheus metrics
GET  /actuator/health            — Health check
```

---

## Key Engineering Decisions

**Why Kafka?** Message retention allows replaying anomaly events for debugging. Consumer groups allow independent scaling of anomaly processing.

**Why idempotency keys?** Kafka's at-least-once delivery guarantees mean anomaly events can be redelivered. A SHA-256 hash of (service + anomaly_type + time_window) ensures the same anomaly never creates duplicate incidents, enforced at the database level with a UNIQUE constraint.

**Why Circuit Breaker on Claude API?** The AI API is an external dependency — it will fail. When it does, incidents are still created and stored, just without AI-generated RCA. The system degrades gracefully rather than failing entirely.

---

## Author

Gayathri Balasubramanian — [linkedin.com/in/gayathri-bala](https://linkedin.com/in/gayathri-bala)
