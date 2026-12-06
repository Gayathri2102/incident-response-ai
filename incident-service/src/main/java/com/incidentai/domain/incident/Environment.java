package com.incidentai.domain.incident;

/** Where the incident occurred. Used later to gate which tools/actions are ever allowed. */
public enum Environment {
    DEV,
    STAGING,
    PRODUCTION
}
