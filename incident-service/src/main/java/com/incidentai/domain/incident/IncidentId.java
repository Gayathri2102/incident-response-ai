package com.incidentai.domain.incident;

/** Typed identifier — prevents accidentally passing an arbitrary String where an incident ID is expected. */
public record IncidentId(String value) {
    public IncidentId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("IncidentId must not be blank");
        }
    }
}
