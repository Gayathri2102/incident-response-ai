package com.incidentai.domain.assessment;

import com.incidentai.domain.incident.IncidentId;
import com.incidentai.domain.incident.Severity;

import java.util.List;
import java.util.Objects;

/**
 * The typed, validated output of AI analysis for one incident. This is the
 * contract every AI provider adapter (Week 3+) must produce — no provider-specific
 * shape ever leaks past this type.
 *
 * Requires at least one hypothesis: an assessment that found nothing must say so
 * explicitly (a Hypothesis describing "insufficient evidence" with low confidence),
 * not omit hypotheses silently. Silence and "I don't know" must look different.
 */
public record IncidentAssessment(
        IncidentId incidentId,
        Severity severity,
        double confidence,
        List<Hypothesis> hypotheses,
        List<String> unknowns,
        NextStep nextStep
) {
    public IncidentAssessment {
        Objects.requireNonNull(incidentId, "incidentId is required");
        Objects.requireNonNull(severity, "severity is required");
        if (confidence < 0.0 || confidence > 1.0) {
            throw new IllegalArgumentException("confidence must be within [0,1], was " + confidence);
        }
        if (hypotheses == null || hypotheses.isEmpty()) {
            throw new IllegalArgumentException(
                    "IncidentAssessment must include at least one hypothesis "
                            + "(use a low-confidence 'insufficient evidence' hypothesis to abstain, don't omit)");
        }
        hypotheses = List.copyOf(hypotheses);
        unknowns = unknowns == null ? List.of() : List.copyOf(unknowns);
        Objects.requireNonNull(nextStep, "nextStep is required");
    }
}
