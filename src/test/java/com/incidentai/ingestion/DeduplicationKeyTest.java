package com.incidentai.ingestion;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class DeduplicationKeyTest {

    private static final Duration FIVE_MIN = Duration.ofMinutes(5);

    @Test
    void sameWindowProducesSameKey() {
        Instant t1 = Instant.parse("2026-09-01T12:03:00Z");
        Instant t2 = Instant.parse("2026-09-01T12:04:30Z"); // same 5-min bucket as t1

        String key1 = DeduplicationKey.compute("STAGING", "pod-crashloop", t1, FIVE_MIN);
        String key2 = DeduplicationKey.compute("STAGING", "pod-crashloop", t2, FIVE_MIN);

        assertEquals(key1, key2);
    }

    @Test
    void differentWindowProducesDifferentKey() {
        Instant t1 = Instant.parse("2026-09-01T12:03:00Z");
        Instant t2 = Instant.parse("2026-09-01T12:11:00Z"); // different 5-min bucket

        String key1 = DeduplicationKey.compute("STAGING", "pod-crashloop", t1, FIVE_MIN);
        String key2 = DeduplicationKey.compute("STAGING", "pod-crashloop", t2, FIVE_MIN);

        assertNotEquals(key1, key2);
    }

    @Test
    void differentEnvironmentProducesDifferentKey() {
        Instant t = Instant.parse("2026-09-01T12:03:00Z");
        String key1 = DeduplicationKey.compute("STAGING", "pod-crashloop", t, FIVE_MIN);
        String key2 = DeduplicationKey.compute("PRODUCTION", "pod-crashloop", t, FIVE_MIN);
        assertNotEquals(key1, key2);
    }

    @Test
    void keyIsValidSha256Hex() {
        String key = DeduplicationKey.compute("STAGING", "pod-crashloop", Instant.now(), FIVE_MIN);
        assertTrue(key.matches("[0-9a-f]{64}"));
    }

    @Test
    void rejectsBlankEnvironment() {
        assertThrows(IllegalArgumentException.class, () ->
                DeduplicationKey.compute(" ", "pod-crashloop", Instant.now(), FIVE_MIN));
    }

    @Test
    void rejectsZeroWindow() {
        assertThrows(IllegalArgumentException.class, () ->
                DeduplicationKey.compute("STAGING", "pod-crashloop", Instant.now(), Duration.ZERO));
    }
}
