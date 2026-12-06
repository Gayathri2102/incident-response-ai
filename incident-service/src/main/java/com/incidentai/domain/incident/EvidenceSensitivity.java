package com.incidentai.domain.incident;

/** How sensitive a piece of evidence is — will drive redaction and logging rules in Week 2. */
public enum EvidenceSensitivity {
    PUBLIC,
    INTERNAL,
    SENSITIVE
}
