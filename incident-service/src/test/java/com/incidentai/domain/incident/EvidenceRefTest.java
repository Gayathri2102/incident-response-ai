package com.incidentai.domain.incident;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;

class EvidenceRefTest {

    @Test
    void constructsWithValidFields() {
        EvidenceRef ref = new EvidenceRef("ev-1", "app-log", Instant.now(), EvidenceSensitivity.INTERNAL, "sha256:abc", "sim");
        assertEquals("ev-1", ref.id());
    }

    @Test
    void rejectsBlankContentHash() {
        assertThrows(IllegalArgumentException.class, () ->
                new EvidenceRef("ev-2", "app-log", Instant.now(), EvidenceSensitivity.INTERNAL, "", "sim"));
    }

    @Test
    void rejectsBlankProvenance() {
        assertThrows(IllegalArgumentException.class, () ->
                new EvidenceRef("ev-2", "app-log", Instant.now(), EvidenceSensitivity.INTERNAL, "sha256:abc", " "));
    }

    @Test
    void rejectsNullCapturedAt() {
        assertThrows(NullPointerException.class, () ->
                new EvidenceRef("ev-2", "app-log", null, EvidenceSensitivity.INTERNAL, "sha256:abc", "sim"));
    }

    @Test
    void incidentIdRejectsBlank() {
        assertThrows(IllegalArgumentException.class, () -> new IncidentId(" "));
    }

    @Test
    void incidentIdRejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> new IncidentId(null));
    }
}
