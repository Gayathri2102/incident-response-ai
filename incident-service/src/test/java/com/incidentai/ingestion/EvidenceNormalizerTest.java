package com.incidentai.ingestion;

import com.incidentai.domain.incident.EvidenceRef;
import com.incidentai.domain.incident.EvidenceSensitivity;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class EvidenceNormalizerTest {

    @Test
    void normalizesCleanEvidence() {
        RawEvidence raw = new RawEvidence("ev-1", "app-log", Instant.now(), EvidenceSensitivity.INTERNAL, "pod restarted, exit code 137");
        EvidenceRef ref = EvidenceNormalizer.normalize(raw);

        assertEquals("ev-1", ref.id());
        assertEquals("app-log", ref.source());
        assertNotNull(ref.contentHash());
        assertEquals(64, ref.contentHash().length(), "should be a sha256 hex digest");
    }

    @Test
    void keepsRedactedContentWithoutTheSecret() {
        RawEvidence raw = new RawEvidence("ev-1", "app-log", Instant.EPOCH, EvidenceSensitivity.SENSITIVE, "password=secret1 login ok");
        EvidenceRef ref = EvidenceNormalizer.normalize(raw);

        assertFalse(ref.redactedContent().contains("secret1"), "the secret must never be kept");
        assertTrue(ref.redactedContent().contains("[REDACTED]"));
        assertTrue(ref.redactedContent().contains("login ok"), "the useful, non-secret part is kept");
    }

    @Test
    void hashMatchesTheStoredRedactedContent() {
        RawEvidence raw = new RawEvidence("ev-1", "app-log", Instant.EPOCH, EvidenceSensitivity.SENSITIVE, "password=secret1 login ok");
        EvidenceRef ref = EvidenceNormalizer.normalize(raw);

        assertEquals(sha256(ref.redactedContent()), ref.contentHash(),
                "the hash must be a fingerprint of exactly the content we keep");
    }

    @Test
    void producesDifferentHashForRedactedVsRawContent() {
        // Two RawEvidence with different secrets but otherwise identical content should
        // normalize to the SAME hash, because the secret gets redacted before hashing —
        // this proves the hash is computed on redacted content, not raw content.
        RawEvidence rawA = new RawEvidence("ev-1", "app-log", Instant.EPOCH, EvidenceSensitivity.SENSITIVE, "password=secret1 login ok");
        RawEvidence rawB = new RawEvidence("ev-1", "app-log", Instant.EPOCH, EvidenceSensitivity.SENSITIVE, "password=secret2 login ok");

        EvidenceRef refA = EvidenceNormalizer.normalize(rawA);
        EvidenceRef refB = EvidenceNormalizer.normalize(rawB);

        assertEquals(refA.contentHash(), refB.contentHash(),
                "both secrets get redacted to the same placeholder, so hashes should match — proving redaction runs BEFORE hashing");
    }

    @Test
    void compressesLongContentBeforeHashing() {
        StringBuilder longContent = new StringBuilder();
        for (int i = 0; i < 60; i++) longContent.append("frame ").append(i).append("\n");

        RawEvidence raw = new RawEvidence("ev-1", "app-log", Instant.now(), EvidenceSensitivity.INTERNAL, longContent.toString());
        EvidenceRef ref = EvidenceNormalizer.normalize(raw);

        // The kept content is the compressed version: fewer lines than the original 60,
        // and its hash differs from the hash of the uncompressed content.
        long keptLines = ref.redactedContent().lines().count();
        assertTrue(keptLines < 60, "long content must be compressed before it is kept");
        assertNotEquals(sha256(longContent.toString()), ref.contentHash());
    }

    private String sha256(String input) {
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
