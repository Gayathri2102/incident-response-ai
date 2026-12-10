package com.incidentai.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs the Flyway migrations against a real Postgres and checks that the database
 * itself enforces the rules (decisions 29 and 33). Only the database part of the app
 * starts (@JdbcTest), and each test is rolled back afterwards.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class IncidentSchemaMigrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
            DockerImageName.parse("pgvector/pgvector:pg16").asCompatibleSubstituteFor("postgres"));

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void v1MigrationIsApplied() {
        Integer applied = jdbc.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE version = '1' AND success", Integer.class);

        assertThat(applied).isEqualTo(1);
    }

    @Test
    void validIncidentWithEvidenceAndHistoryIsStored() {
        UUID id = insertIncident("RECEIVED", "a".repeat(64));
        insertEvidence(id, "ev-crash-001-a");
        jdbc.update("INSERT INTO incident_status_history (incident_id, from_status, to_status, changed_by) "
                + "VALUES (?, NULL, 'RECEIVED', 'system')", id);

        assertThat(jdbc.queryForObject("SELECT status FROM incidents WHERE id = ?", String.class, id))
                .isEqualTo("RECEIVED");
        assertThat(jdbc.queryForObject("SELECT version FROM incidents WHERE id = ?", Long.class, id))
                .isZero();
        assertThat(jdbc.queryForObject("SELECT source_ref FROM incidents WHERE id = ?", String.class, id))
                .isEqualTo("inc-fixture-crash-001");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM evidence WHERE incident_id = ?", Integer.class, id))
                .isEqualTo(1);
    }

    @Test
    void sameDedupKeyTwiceIsRejected() {
        insertIncident("RECEIVED", "b".repeat(64));

        assertThatThrownBy(() -> insertIncident("RECEIVED", "b".repeat(64)))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void unknownStatusIsRejected() {
        assertThatThrownBy(() -> insertIncident("RESOLVED", "c".repeat(64)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void evidenceForMissingIncidentIsRejected() {
        assertThatThrownBy(() -> insertEvidence(UUID.randomUUID(), "E1"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void sameEvidenceIdTwiceInOneIncidentIsRejected() {
        UUID id = insertIncident("RECEIVED", "d".repeat(64));
        insertEvidence(id, "E1");

        assertThatThrownBy(() -> insertEvidence(id, "E1"))
                .isInstanceOf(DuplicateKeyException.class);
    }

    private UUID insertIncident(String status, String dedupKey) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO incidents (id, source_ref, environment, severity, status, description, detected_at, dedup_key) "
                        + "VALUES (?, 'inc-fixture-crash-001', 'PRODUCTION', 'HIGH', ?, 'Payment API errors', ?, ?)",
                id, status, Timestamp.from(Instant.parse("2026-12-10T10:00:00Z")), dedupKey);
        return id;
    }

    private void insertEvidence(UUID incidentId, String evidenceId) {
        jdbc.update("INSERT INTO evidence (incident_id, evidence_id, source, captured_at, sensitivity, "
                        + "redacted_content, content_hash) VALUES (?, ?, 'app-logs', ?, 'INTERNAL', ?, ?)",
                incidentId, evidenceId, Timestamp.from(Instant.parse("2026-12-10T10:00:05Z")),
                "ERROR Connection refused password=[REDACTED]", "e".repeat(64));
    }
}
