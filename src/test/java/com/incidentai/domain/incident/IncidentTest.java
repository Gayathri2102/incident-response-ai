package com.incidentai.domain.incident;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IncidentTest {

    private EvidenceRef sampleEvidence() {
        return new EvidenceRef("ev-1", "app-log", Instant.now(), EvidenceSensitivity.INTERNAL, "sha256:abc", "collected-by-simulator");
    }

    private Incident sampleIncident() {
        return new Incident(new IncidentId("inc-1"), Environment.STAGING, Severity.HIGH,
                Status.NEW, "pod crashloop", Instant.now(), List.of(sampleEvidence()));
    }

    @Test
    void constructsWithValidFields() {
        Incident incident = sampleIncident();
        assertEquals(Status.NEW, incident.status());
        assertEquals(1, incident.evidence().size());
    }

    @Test
    void rejectsBlankDescription() {
        assertThrows(IllegalArgumentException.class, () ->
                new Incident(new IncidentId("inc-1"), Environment.STAGING, Severity.HIGH,
                        Status.NEW, "   ", Instant.now(), List.of(sampleEvidence())));
    }

    @Test
    void rejectsNullEnvironment() {
        assertThrows(NullPointerException.class, () ->
                new Incident(new IncidentId("inc-1"), null, Severity.HIGH,
                        Status.NEW, "pod crashloop", Instant.now(), List.of(sampleEvidence())));
    }

    @Test
    void evidenceListIsImmutable() {
        Incident incident = sampleIncident();
        assertThrows(UnsupportedOperationException.class, () -> incident.evidence().add(sampleEvidence()));
    }

    @Test
    void newToAnalyzingIsValidTransition() {
        Incident incident = sampleIncident();
        Incident analyzing = incident.transitionTo(Status.ANALYZING);
        assertEquals(Status.ANALYZING, analyzing.status());
    }

    @Test
    void newToResolvedIsRejected() {
        Incident incident = sampleIncident();
        assertThrows(IllegalStateException.class, () -> incident.transitionTo(Status.RESOLVED));
    }

    @Test
    void fullHappyPathLifecycle() {
        Incident incident = sampleIncident()
                .transitionTo(Status.ANALYZING)
                .transitionTo(Status.ASSESSED);
        assertEquals(Status.ASSESSED, incident.status());

        Incident resolved = incident.transitionTo(Status.RESOLVED);
        assertEquals(Status.RESOLVED, resolved.status());
    }

    @Test
    void assessedCanReopenBackToAnalyzing() {
        Incident assessed = sampleIncident().transitionTo(Status.ANALYZING).transitionTo(Status.ASSESSED);
        Incident reopened = assessed.transitionTo(Status.REOPENED);
        assertEquals(Status.REOPENED, reopened.status());
        assertEquals(Status.ANALYZING, reopened.transitionTo(Status.ANALYZING).status());
    }

    @Test
    void resolvedIsTerminal() {
        Incident resolved = sampleIncident()
                .transitionTo(Status.ANALYZING)
                .transitionTo(Status.ASSESSED)
                .transitionTo(Status.RESOLVED);
        assertThrows(IllegalStateException.class, () -> resolved.transitionTo(Status.ANALYZING));
    }

    @Test
    void originalIncidentIsUnchangedAfterTransition() {
        Incident original = sampleIncident();
        original.transitionTo(Status.ANALYZING);
        assertEquals(Status.NEW, original.status(), "transitionTo must not mutate the original — records are immutable");
    }
}
