# Architecture

**Goal:** when something breaks in production, detect it, gather the evidence, and give the on-call developer and manager an AI-assisted analysis — likely causes with evidence, confidence, next steps and the matching runbook. **A human always decides.**

## Diagram

![Architecture](architecture.svg)

**Walkthrough**

1. **anomaly-detector** reads `metrics.raw` and applies our rules. When a rule fires, it publishes `anomalies.detected`.
2. **incident-service** turns anomalies into one incident, gathers and redacts evidence, saves it, and publishes `incidents.created`.
3. **analysis-service** retrieves similar past incidents and runbooks, asks the AI, validates the answer, and publishes `incidents.analyzed`.
4. **Knowledge base** grows from every confirmed root cause (the feedback loop).
5. **People** sign in through Keycloak, read the report, confirm the cause and approve actions. Slack notifies on-call.

## Services

| Service | Responsibility | Owns |
|---|---|---|
| metrics-simulator | Emits service metrics (latency, error rate, load). Replaced by real sources later through the same adapter interface. | — |
| anomaly-detector | Applies our rules to metrics and raises anomalies. No AI. | Rule config |
| incident-service | Turns anomalies into one incident, gathers and redacts evidence, stores reports, serves the API, handles human review, sends Slack. | Incident DB |
| analysis-service | Builds the prompt from evidence + retrieved runbooks and past incidents, calls the AI, validates the answer. | Knowledge base |

## Key decisions

**1. Detection uses rules, not AI.**
*Why:* how the system should behave (business rules, upstream/downstream load, rate limits) lives in our decisions, not in the model. Rules are explainable and tunable as we learn.
*Trade-off:* rules miss what we didn't anticipate; statistical detection can be added later.

**2. AI analysis is its own service, behind Kafka.**
*Why:* AI calls are slow, rate-limited, can fail and cost money. Detection and incident handling never wait for them; failures retry or go to a DLQ without losing the incident.
*Trade-off:* more topics and contracts; an incident shows `ANALYSIS_PENDING` until the analysis arrives.

**3. incident-service owns the whole incident lifecycle and its database.**
*Why:* one clear boundary — created → evidence → analysed → reviewed → resolved. Only one service writes incident data.
*Trade-off:* a larger service, so its internal packages must stay clean.

**4. The AI suggests; people decide.**
*Why:* AI can be wrong. It returns ranked hypotheses, each citing evidence IDs; answers without valid citations are rejected. Any action needs approval.
*Trade-off:* slower than automation — on purpose.

**5. Microservices over a monolith.**
*Why:* isolates the unreliable AI part, gives independent scaling, and shows event-driven design.
*Trade-off:* more setup, distributed debugging, eventual consistency. Kept to four services; one repo with a shared `contracts` module.

**6. Kafka, not RabbitMQ.**
*Why:* replay and ordering. Kafka keeps events, so past incidents can be replayed through a new prompt or model to measure whether the analysis improved; metrics stay ordered per service (key); several consumers can read the same stream later. Same reasoning as the fantasy-team Kafka path at Betr.
*Trade-off:* RabbitMQ would suit the `incidents.created` → analysis job queue well (per-message acks, delayed retries); running two brokers wasn't worth the extra setup.

**7. Provider-independent AI access.**
*Why:* one domain-facing interface (via Spring AI) keeps prompts, validation and the workflow independent of any single AI provider. Claude is the first provider; others can be added and compared on the same incidents.
*Trade-off:* providers differ in structured output, tool calling, limits and pricing, so each one still needs its own tests.

## Guardrails

- **The AI never touches our systems.** The app collects evidence with read-only access; the AI only sees what we send.
- **Redaction** of secrets and personal data before anything leaves.
- **Logs are untrusted input** (prompt injection): marked as data, output validated, AI cannot trigger actions.
- **Users sign in with OIDC.** Roles: *viewer* (read), *responder* (investigate, confirm root cause), *approver* (approve actions). Every approval is audit-logged.
- **Every event carries a correlation ID** to trace one incident across services.

## How we know it works

- **Evaluation set:** incidents with a known root cause; score whether the true cause is #1 or in the top 3, on every prompt or model change.
- **Feedback loop:** confirmed root causes become new test cases and retrievable past incidents.
