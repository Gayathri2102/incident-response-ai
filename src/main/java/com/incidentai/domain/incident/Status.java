package com.incidentai.domain.incident;

/**
 * Incident lifecycle state. See docs/incident-lifecycle.md for the diagram.
 *
 * Valid transitions:
 *   NEW       -> ANALYZING
 *   ANALYZING -> ASSESSED
 *   ASSESSED  -> RESOLVED | REOPENED
 *   REOPENED  -> ANALYZING
 *   RESOLVED  -> (terminal — no further transitions)
 */
public enum Status {
    NEW,
    ANALYZING,
    ASSESSED,
    RESOLVED,
    REOPENED;

    public static boolean canTransition(Status from, Status to) {
        return switch (from) {
            case NEW -> to == ANALYZING;
            case ANALYZING -> to == ASSESSED;
            case ASSESSED -> to == RESOLVED || to == REOPENED;
            case REOPENED -> to == ANALYZING;
            case RESOLVED -> false;
        };
    }
}
