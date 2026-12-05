package com.incidentai.domain.assessment;

/**
 * A recommended next action for a human to take. Note this is a RECOMMENDATION
 * only — nothing in this domain model executes anything. Execution, approval,
 * and policy enforcement are later weeks (9-10).
 */
public record NextStep(String description, String rationale) {
    public NextStep {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("NextStep description must not be blank");
        }
        if (rationale == null || rationale.isBlank()) {
            throw new IllegalArgumentException("NextStep rationale must not be blank");
        }
    }
}
