package com.incidentai.domain.incident;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * An incident: the thing being investigated. Immutable — transitioning state
 * produces a new Incident rather than mutating this one, so history is never
 * silently lost.
 */
public record Incident(
        IncidentId id,
        Environment environment,
        Severity severity,
        Status status,
        String description,
        Instant detectedAt,
        List<EvidenceRef> evidence
) {
    public Incident {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(environment, "environment is required");
        Objects.requireNonNull(severity, "severity is required");
        Objects.requireNonNull(status, "status is required");
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("description must not be blank");
        }
        Objects.requireNonNull(detectedAt, "detectedAt is required");
        evidence = evidence == null ? List.of() : List.copyOf(evidence);
    }

    /**
     * Moves this incident to a new status, if the transition is valid.
     * @throws IllegalStateException if the transition isn't allowed — see {@link Status#canTransition}
     */
    public Incident transitionTo(Status newStatus) {
        if (!Status.canTransition(this.status, newStatus)) {
            throw new IllegalStateException("Cannot transition from " + status + " to " + newStatus);
        }
        return new Incident(id, environment, severity, newStatus, description, detectedAt, evidence);
    }
}
