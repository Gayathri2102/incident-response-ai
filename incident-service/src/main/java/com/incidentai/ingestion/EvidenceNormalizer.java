package com.incidentai.ingestion;

import com.incidentai.domain.incident.EvidenceRef;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Turns RawEvidence into an EvidenceRef: redacts, caps length, and computes a
 * content hash of the result. This is the ONLY place raw evidence content is
 * ever read. Raw content never leaves this class; EvidenceRef keeps only the
 * redacted, bounded content (needed for AI analysis) and its hash.
 */
public final class EvidenceNormalizer {

    /** Evidence content longer than this gets stack-trace-compressed before hashing/storage. */
    public static final int MAX_CONTENT_LINES_BEFORE_COMPRESSION = 40;
    private static final int COMPRESS_KEEP_HEAD = 10;
    private static final int COMPRESS_KEEP_TAIL = 10;

    private EvidenceNormalizer() {
    }

    public static EvidenceRef normalize(RawEvidence raw) {
        String redacted = Redactor.redact(raw.content());

        long lineCount = redacted.chars().filter(c -> c == '\n').count() + 1;
        String bounded = lineCount > MAX_CONTENT_LINES_BEFORE_COMPRESSION
                ? StackTraceCompressor.compress(redacted, COMPRESS_KEEP_HEAD, COMPRESS_KEEP_TAIL)
                : redacted;

        return new EvidenceRef(
                raw.id(),
                raw.source(),
                raw.capturedAt(),
                raw.sensitivity(),
                bounded,
                sha256Hex(bounded),
                "ingested-and-redacted-by-EvidenceNormalizer"
        );
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
