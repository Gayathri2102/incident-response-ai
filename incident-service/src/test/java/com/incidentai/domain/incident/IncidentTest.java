package com.incidentai.domain.incident;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IncidentTest {

    private EvidenceRef sampleEvidence() {
        return new EvidenceRef("ev-1", "app-log", Instant.now(), EvidenceSensitivity.INTERNAL, "pod restarted", "sha256:abc", "collected-by-simulator");
    }

    private Incident sampleIncident() {
        return new Incident(new IncidentId("inc-1"), Environment.STAGING, Severity.HIGH,
                Status.RECEIVED, "pod crashloop", Instant.now(), List.of(sampleEvidence()));
    }

    @Test
    void constructsWithValidFields() {
        Incident incident = sampleIncident();
        assertEquals(Status.RECEIVED, incident.status());
        assertEquals(1, incident.evidence().size());
    }

    @Test
    void rejectsBlankDescription() {
        assertThrows(IllegalArgumentException.class, () ->
                new Incident(new IncidentId("inc-1"), Environment.STAGING, Severity.HIGH,
                        Status.RECEIVED, "   ", Instant.now(), List.of(sampleEvidence())));
    }

    @Test
    void rejectsNullEnvironment() {
        assertThrows(NullPointerException.class, () ->
                new Incident(new IncidentId("inc-1"), null, Severity.HIGH,
                        Status.RECEIVED, "pod crashloop", Instant.now(), List.of(sampleEvidence())));
    }

    @Test
    void evidenceListIsImmutable() {
        Incident incident = sampleIncident();
        assertThrows(UnsupportedOperationException.class, () -> incident.evidence().add(sampleEvidence()));
    }

    @Test
    void receivedToAnalysisPendingIsValidTransition() {
        Incident pending = sampleIncident().transitionTo(Status.ANALYSIS_PENDING);
        assertEquals(Status.ANALYSIS_PENDING, pending.status());
    }

    @Test
    void receivedCannotSkipAnalysis() {
        Incident incident = sampleIncident();
        assertThrows(IllegalStateException.class, () -> incident.transitionTo(Status.ASSESSED));
        assertThrows(IllegalStateException.class, () -> incident.transitionTo(Status.CLOSED));
    }

    @Test
    void fullHappyPathLifecycle() {
        Incident assessed = sampleIncident()
                .transitionTo(Status.ANALYSIS_PENDING)
                .transitionTo(Status.ASSESSED);
        assertEquals(Status.ASSESSED, assessed.status());

        Incident closed = assessed.transitionTo(Status.CLOSED);
        assertEquals(Status.CLOSED, closed.status());
    }

    @Test
    void untrustworthyAnalysisGoesToNeedsReviewThenClosed() {
        Incident needsReview = sampleIncident()
                .transitionTo(Status.ANALYSIS_PENDING)
                .transitionTo(Status.NEEDS_REVIEW);
        assertEquals(Status.NEEDS_REVIEW, needsReview.status());
        assertEquals(Status.CLOSED, needsReview.transitionTo(Status.CLOSED).status());
    }

    @Test
    void failedAnalysisCanBeRetried() {
        Incident failed = sampleIncident()
                .transitionTo(Status.ANALYSIS_PENDING)
                .transitionTo(Status.FAILED);
        assertEquals(Status.ANALYSIS_PENDING, failed.transitionTo(Status.ANALYSIS_PENDING).status());
    }

    @Test
    void failedCannotBeClosedWithoutRetry() {
        Incident failed = sampleIncident()
                .transitionTo(Status.ANALYSIS_PENDING)
                .transitionTo(Status.FAILED);
        assertThrows(IllegalStateException.class, () -> failed.transitionTo(Status.CLOSED));
    }

    @Test
    void closedIsTerminal() {
        Incident closed = sampleIncident()
                .transitionTo(Status.ANALYSIS_PENDING)
                .transitionTo(Status.ASSESSED)
                .transitionTo(Status.CLOSED);
        for (Status target : Status.values()) {
            assertThrows(IllegalStateException.class, () -> closed.transitionTo(target));
        }
    }

    @Test
    void originalIncidentIsUnchangedAfterTransition() {
        Incident original = sampleIncident();
        original.transitionTo(Status.ANALYSIS_PENDING);
        assertEquals(Status.RECEIVED, original.status(), "transitionTo must not mutate the original — records are immutable");
    }
}
