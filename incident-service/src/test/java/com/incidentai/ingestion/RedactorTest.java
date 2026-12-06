package com.incidentai.ingestion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RedactorTest {

    @Test
    void redactsPassword() {
        String input = "connecting with password=hunter2 to db";
        String result = Redactor.redact(input);
        assertTrue(result.contains("[REDACTED]"));
        assertFalse(result.contains("hunter2"));
    }

    @Test
    void redactsJdbcConnectionStringCredentials() {
        String input = "jdbc:postgresql://svc_user:S3cr3t!@db-host:5432/incidents";
        String result = Redactor.redact(input);
        assertFalse(result.contains("svc_user"));
        assertFalse(result.contains("S3cr3t"));
        assertTrue(result.contains("jdbc:postgresql://"), "should preserve the connection string structure");
    }

    @Test
    void redactsBearerToken() {
        String input = "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.abc.def";
        String result = Redactor.redact(input);
        assertFalse(result.contains("eyJhbGciOiJIUzI1NiJ9"));
    }

    @Test
    void redactsApiKeyField() {
        String input = "config loaded: api_key=sk-abc123def456 timeout=30s";
        String result = Redactor.redact(input);
        assertFalse(result.contains("sk-abc123def456"));
        assertTrue(result.contains("timeout=30s"), "should not redact unrelated fields");
    }

    @Test
    void leavesCleanTextUntouched() {
        String input = "pod payment-service-7f9 restarted at 12:03:01, exit code 137";
        assertEquals(input, Redactor.redact(input));
    }

    @Test
    void handlesNullGracefully() {
        assertEquals(null, Redactor.redact(null));
    }
}
