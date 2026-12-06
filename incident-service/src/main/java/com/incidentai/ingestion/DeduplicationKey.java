package com.incidentai.ingestion;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;

/**
 * Produces a stable key for "is this the same incident I already saw?" — the
 * same environment + category within the same time window always hashes to the
 * same value, so redelivered or duplicate anomaly events can be recognized and
 * collapsed rather than creating a new Incident each time. This is the same
 * problem the multi-provider guide's "idempotency key" pattern describes,
 * scoped down to what the ingestion layer needs before any Kafka/DB exists.
 */
public final class DeduplicationKey {

    private DeduplicationKey() {
    }

    public static String compute(String environment, String category, Instant occurredAt, Duration window) {
        if (environment == null || environment.isBlank()) {
            throw new IllegalArgumentException("environment must not be blank");
        }
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("category must not be blank");
        }
        if (window == null || window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException("window must be a positive duration");
        }
        long bucket = occurredAt.toEpochMilli() / window.toMillis();
        String raw = environment + "|" + category + "|" + bucket;
        return sha256Hex(raw);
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
