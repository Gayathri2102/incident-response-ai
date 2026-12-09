package com.incidentai.domain.incident;

import java.time.Instant;
import java.util.Objects;

/**
 * A reference to one piece of evidence (a log excerpt, a metric window, etc).
 * Deliberately does NOT hold the raw evidence content — that's added in Week 2
 * once sanitization/redaction exists. For now this is the provenance envelope.
 */
public record EvidenceRef(
        String id,
        String source,
        Instant capturedAt,
        EvidenceSensitivity sensitivity,
        String redactedContent,
        String contentHash,
        String provenance
) {
    public EvidenceRef {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("EvidenceRef id must not be blank");
        }
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("EvidenceRef source must not be blank");
        }
        Objects.requireNonNull(capturedAt, "capturedAt is required");
        Objects.requireNonNull(sensitivity, "sensitivity is required");
        if (redactedContent == null || redactedContent.isBlank()) {
            throw new IllegalArgumentException("redactedContent must not be blank");
        }
        if (contentHash == null || contentHash.isBlank()) {
            throw new IllegalArgumentException("contentHash must not be blank");
        }
        if (provenance == null || provenance.isBlank()) {
            throw new IllegalArgumentException("provenance must not be blank");
        }
    }
}
