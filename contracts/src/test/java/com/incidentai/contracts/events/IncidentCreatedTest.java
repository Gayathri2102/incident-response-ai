package com.incidentai.contracts.events;

import org.apache.avro.AvroRuntimeException;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Proves the IncidentCreated contract: an event survives conversion to Avro
 * binary and back with nothing lost, required fields can't be left out, and
 * enums fall back to UNKNOWN for values a reader doesn't know.
 */
class IncidentCreatedTest {

    @Test
    void roundTripsThroughAvroBinaryWithoutLosingAnything() throws Exception {
        IncidentCreated original = sampleEvent();

        ByteBuffer bytes = original.toByteBuffer();
        IncidentCreated decoded = IncidentCreated.fromByteBuffer(bytes);

        assertEquals(original, decoded);
        assertEquals("[REDACTED] login ok", decoded.getIncident().getEvidence().get(0).getRedactedContent());
    }

    @Test
    void rejectsAnEventWithoutItsRequiredFields() {
        assertThrows(AvroRuntimeException.class, () ->
                IncidentCreated.newBuilder()
                        .setEventId("evt-1")
                        // correlationId, occurredAt and incident are missing
                        .build());
    }

    @Test
    void enumsDefaultToUnknownForValuesAReaderDoesNotKnow() {
        assertEquals("UNKNOWN", Severity.SCHEMA$.getEnumDefault());
        assertEquals("UNKNOWN", Environment.SCHEMA$.getEnumDefault());
        assertEquals("UNKNOWN", EvidenceSensitivity.SCHEMA$.getEnumDefault());
    }

    private static IncidentCreated sampleEvent() {
        EvidenceData evidence = EvidenceData.newBuilder()
                .setEvidenceId("ev-1")
                .setSource("app-log")
                .setCapturedAt(Instant.parse("2026-09-02T03:11:47Z"))
                .setSensitivity(EvidenceSensitivity.SENSITIVE)
                .setRedactedContent("[REDACTED] login ok")
                .setContentHash("a".repeat(64))
                .build();

        IncidentData incident = IncidentData.newBuilder()
                .setIncidentId("inc-1")
                .setEnvironment(Environment.PRODUCTION)
                .setSeverity(Severity.CRITICAL)
                .setDescription("orders-service unable to acquire database connections")
                .setDetectedAt(Instant.parse("2026-09-02T03:11:00Z"))
                .setEvidence(List.of(evidence))
                .build();

        return IncidentCreated.newBuilder()
                .setEventId("evt-1")
                .setCorrelationId("corr-1")
                .setOccurredAt(Instant.parse("2026-09-02T03:12:00Z"))
                .setIncident(incident)
                .build();
    }
}
