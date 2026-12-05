# ADR-001: Defer Camunda orchestration until durable workflow phase

- **Status:** Accepted
- **Date:** 2026-08-24
- **Target review:** Week 9 — Durable workflow and approval

## Context

The planned incident-response workflow may eventually need durable, long-running
process state and human approval. Camunda could model and coordinate that flow,
including pauses for human tasks and work performed by Java job workers.

Adding a workflow engine during the foundation phase would introduce BPMN,
process deployment, job workers, process variables, and additional local
infrastructure before the core domain and lifecycle rules are understood.

## Decision

Do not add Camunda during Weeks 1–8.

Build the incident domain, lifecycle rules, assessment workflow, evaluation,
read-only tools, audit trail, and resilience in provider-neutral Java. Domain
and application code must not depend on Camunda APIs.

Re-evaluate Camunda in Week 9 as a possible infrastructure adapter for durable
workflow state and human approval.

## Consequences

- Week 1 remains focused on Java domain modelling and validation.
- Camunda dependencies and runtime infrastructure are not added yet.
- The workflow can be represented by a non-executable diagram before Week 9.
- A future Camunda adapter should orchestrate existing application operations;
  it should not contain or replace domain policy.
- Week 9 evaluation must compare Camunda with a simpler application-managed
  workflow before adoption.
