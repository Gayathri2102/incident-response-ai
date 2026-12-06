package com.incidentai.ingestion;

import com.incidentai.domain.incident.EvidenceSensitivity;

import java.time.Instant;
import java.util.Objects;

/**
 * Evidence exactly as captured — BEFORE redaction. This type exists specifically
 * so "unredacted" and "redacted" are different types, not a boolean flag someone
 * can forget to check. Nothing outside this package should ever see raw content;
 * EvidenceNormalizer is the only thing allowed to turn this into a safe EvidenceRef.
 */
public record RawEvidence(
        String id,
        String source,
        Instant capturedAt,
        EvidenceSensitivity sensitivity,
        String content
) {
    public RawEvidence {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("RawEvidence id must not be blank");
        }
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("RawEvidence source must not be blank");
        }
        Objects.requireNonNull(capturedAt, "capturedAt is required");
        Objects.requireNonNull(sensitivity, "sensitivity is required");
        if (content == null) {
            throw new IllegalArgumentException("RawEvidence content must not be null (use empty string, not null)");
        }
    }
}
