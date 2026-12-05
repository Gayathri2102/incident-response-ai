package com.incidentai.ingestion;

import com.incidentai.domain.incident.Environment;
import com.incidentai.domain.incident.Incident;
import com.incidentai.domain.incident.Severity;
import com.incidentai.domain.incident.Status;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/**
 * NOTE: IncidentNormalizer (the class under test here) could not be run in the
 * environment these tests were written in — no Jackson available there. This is
 * the first checkpoint to look at if `mvn test` reports failures.
 */
class IncidentNormalizerTest {

    private String loadFixture(String filename) throws IOException {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("fixtures/" + filename)) {
            if (in == null) {
                throw new IllegalStateException("Fixture not found on classpath: fixtures/" + filename);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void parsesCrashFixture() throws IOException {
        Incident incident = IncidentNormalizer.normalize(loadFixture("crash-oom.json"));

        assertEquals("inc-fixture-crash-001", incident.id().value());
        assertEquals(Environment.STAGING, incident.environment());
        assertEquals(Severity.HIGH, incident.severity());
        assertEquals(Status.RECEIVED, incident.status());
        assertEquals(2, incident.evidence().size());
    }

    @Test
    void parsesDbExhaustionFixture() throws IOException {
        Incident incident = IncidentNormalizer.normalize(loadFixture("db-connection-exhaustion.json"));

        assertEquals(Environment.PRODUCTION, incident.environment());
        assertEquals(Severity.CRITICAL, incident.severity());
        assertEquals(2, incident.evidence().size());
    }

    @Test
    void parsesSuspiciousLoginFixture() throws IOException {
        Incident incident = IncidentNormalizer.normalize(loadFixture("suspicious-login.json"));

        assertEquals(Severity.MEDIUM, incident.severity());
        assertEquals(3, incident.evidence().size());
    }

    @Test
    void parsesRestartLoopFixture() throws IOException {
        Incident incident = IncidentNormalizer.normalize(loadFixture("restart-loop.json"));

        assertEquals(Severity.HIGH, incident.severity());
        assertEquals(3, incident.evidence().size());
    }

    @Test
    void parsesInsufficientEvidenceFixture() throws IOException {
        Incident incident = IncidentNormalizer.normalize(loadFixture("insufficient-evidence.json"));

        assertEquals(Severity.LOW, incident.severity());
        assertEquals(1, incident.evidence().size(),
                "this fixture is deliberately sparse — one thin piece of evidence, to exercise the abstention path in Week 1's IncidentAssessment");
    }

    @Test
    void rejectsMalformedJson() {
        assertThrows(IllegalArgumentException.class, () -> IncidentNormalizer.normalize("{ not valid json"));
    }

    @Test
    void rejectsMissingRequiredField() {
        String missingDescription = """
                {
                  "incidentId": "inc-1",
                  "environment": "STAGING",
                  "severity": "HIGH",
                  "occurredAt": "2026-09-01T00:00:00Z",
                  "evidence": []
                }
                """;
        assertThrows(IllegalArgumentException.class, () -> IncidentNormalizer.normalize(missingDescription));
    }

    @Test
    void rejectsUnknownEnvironmentValue() {
        String badEnvironment = """
                {
                  "incidentId": "inc-1",
                  "environment": "MOON_BASE",
                  "severity": "HIGH",
                  "description": "test",
                  "occurredAt": "2026-09-01T00:00:00Z",
                  "evidence": []
                }
                """;
        assertThrows(IllegalArgumentException.class, () -> IncidentNormalizer.normalize(badEnvironment));
    }
}
