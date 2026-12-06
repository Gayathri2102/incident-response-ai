package com.incidentai.domain.incident;

/**
 * Incident lifecycle state. See docs/incident-lifecycle.md for the diagram.
 *
 * Valid transitions:
 *   RECEIVED         -> ANALYSIS_PENDING
 *   ANALYSIS_PENDING -> ASSESSED | NEEDS_REVIEW | FAILED
 *   FAILED           -> ANALYSIS_PENDING   (retry after a technical failure)
 *   ASSESSED         -> CLOSED
 *   NEEDS_REVIEW     -> CLOSED
 *   CLOSED           -> (terminal — no further transitions)
 *
 * NEEDS_REVIEW means the AI could not produce a trustworthy assessment
 * (not enough evidence, invalid output, low confidence). FAILED means something
 * technical broke (timeout, provider outage). Keeping them apart lets people
 * tell uncertainty from system failure.
 */
public enum Status {
    RECEIVED,
    ANALYSIS_PENDING,
    ASSESSED,
    NEEDS_REVIEW,
    FAILED,
    CLOSED;

    public static boolean canTransition(Status from, Status to) {
        return switch (from) {
            case RECEIVED -> to == ANALYSIS_PENDING;
            case ANALYSIS_PENDING -> to == ASSESSED || to == NEEDS_REVIEW || to == FAILED;
            case FAILED -> to == ANALYSIS_PENDING;
            case ASSESSED, NEEDS_REVIEW -> to == CLOSED;
            case CLOSED -> false;
        };
    }
}
