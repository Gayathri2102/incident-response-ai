package com.incidentai.domain.assessment;

import java.util.List;

/**
 * One candidate explanation for an incident. Deliberately REQUIRES at least one
 * cited evidence ID — an AI-generated hypothesis with no grounding is not a
 * hypothesis this domain accepts. This is the enforcement point for "evidence
 * is data, the model must cite it" from the design guide.
 */
public record Hypothesis(
        String description,
        double confidence,
        List<String> supportingEvidenceIds
) {
    public Hypothesis {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Hypothesis description must not be blank");
        }
        if (confidence < 0.0 || confidence > 1.0) {
            throw new IllegalArgumentException("confidence must be within [0,1], was " + confidence);
        }
        if (supportingEvidenceIds == null || supportingEvidenceIds.isEmpty()) {
            throw new IllegalArgumentException("Hypothesis must cite at least one evidence id");
        }
        supportingEvidenceIds = List.copyOf(supportingEvidenceIds);
    }
}
