package com.incidentai.ingestion;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.incidentai.domain.incident.Environment;
import com.incidentai.domain.incident.EvidenceSensitivity;
import com.incidentai.domain.incident.Incident;
import com.incidentai.domain.incident.IncidentId;
import com.incidentai.domain.incident.Severity;
import com.incidentai.domain.incident.Status;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses fixture JSON into a validated Incident. Defensive on purpose: this reads
 * untrusted-shaped input (a fixture file today, potentially an external system
 * tomorrow), so every field is checked explicitly rather than trusting Jackson's
 * default null-handling — a missing or malformed field should fail loudly here,
 * not produce a half-built Incident that fails confusingly three calls later.
 *
 * NOTE: this file could not be execution-verified in the environment it was
 * written in (no Maven Central access to pull Jackson) — everything else in
 * Week 2 was verified by actually running it. Run `mvn test` and check this
 * file first if something fails.
 */
public final class IncidentNormalizer {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private IncidentNormalizer() {
    }

    public static Incident normalize(String json) {
        JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (Exception e) {
            throw new IllegalArgumentException("Fixture is not valid JSON: " + e.getMessage(), e);
        }

        IncidentId id = new IncidentId(requireText(root, "incidentId"));
        Environment environment = Environment.valueOf(requireText(root, "environment"));
        Severity severity = Severity.valueOf(requireText(root, "severity"));
        String description = requireText(root, "description");
        // The source alert calls it "occurredAt"; in our model it is when the incident was detected.
        Instant detectedAt = Instant.parse(requireText(root, "occurredAt"));

        List<com.incidentai.domain.incident.EvidenceRef> evidence = new ArrayList<>();
        JsonNode evidenceNode = root.get("evidence");
        if (evidenceNode != null && evidenceNode.isArray()) {
            for (JsonNode ev : evidenceNode) {
                RawEvidence raw = new RawEvidence(
                        requireText(ev, "id"),
                        requireText(ev, "source"),
                        Instant.parse(requireText(ev, "capturedAt")),
                        EvidenceSensitivity.valueOf(requireText(ev, "sensitivity")),
                        requireText(ev, "content")
                );
                evidence.add(EvidenceNormalizer.normalize(raw));
            }
        }

        return new Incident(id, environment, severity, Status.RECEIVED, description, detectedAt, evidence);
    }

    private static String requireText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull() || !value.isTextual() || value.asText().isBlank()) {
            throw new IllegalArgumentException("Fixture is missing required text field: " + field);
        }
        return value.asText();
    }
}
