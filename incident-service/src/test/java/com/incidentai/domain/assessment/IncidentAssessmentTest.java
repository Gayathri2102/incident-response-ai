package com.incidentai.domain.assessment;

import com.incidentai.domain.incident.IncidentId;
import com.incidentai.domain.incident.Severity;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IncidentAssessmentTest {

    private Hypothesis sampleHypothesis() {
        return new Hypothesis("DB connection pool exhausted", 0.72, List.of("ev-1"));
    }

    private NextStep sampleNextStep() {
        return new NextStep("Increase pool size and redeploy", "Pool exhaustion correlates with peak traffic window");
    }

    @Test
    void hypothesisRejectsEmptyEvidenceCitations() {
        assertThrows(IllegalArgumentException.class, () ->
                new Hypothesis("DB connection pool exhausted", 0.7, List.of()));
    }

    @Test
    void hypothesisRejectsOutOfRangeConfidence() {
        assertThrows(IllegalArgumentException.class, () ->
                new Hypothesis("DB connection pool exhausted", 1.4, List.of("ev-1")));
    }

    @Test
    void hypothesisRejectsNegativeConfidence() {
        assertThrows(IllegalArgumentException.class, () ->
                new Hypothesis("DB connection pool exhausted", -0.1, List.of("ev-1")));
    }

    @Test
    void assessmentConstructsWithValidFields() {
        IncidentAssessment assessment = new IncidentAssessment(
                new IncidentId("inc-1"), Severity.HIGH, 0.72,
                List.of(sampleHypothesis()), List.of("unclear if related to recent deploy"), sampleNextStep());

        assertEquals(Severity.HIGH, assessment.severity());
        assertEquals(1, assessment.hypotheses().size());
    }

    @Test
    void assessmentRejectsZeroHypotheses() {
        assertThrows(IllegalArgumentException.class, () ->
                new IncidentAssessment(new IncidentId("inc-1"), Severity.HIGH, 0.72,
                        List.of(), List.of(), sampleNextStep()));
    }

    @Test
    void assessmentAllowsAbstentionViaLowConfidenceHypothesis() {
        Hypothesis abstain = new Hypothesis("Insufficient evidence to determine root cause", 0.1, List.of("ev-1"));
        IncidentAssessment assessment = new IncidentAssessment(
                new IncidentId("inc-1"), Severity.LOW, 0.1, List.of(abstain), List.of(), sampleNextStep());
        assertEquals(0.1, assessment.confidence());
    }

    @Test
    void assessmentRejectsOutOfRangeConfidence() {
        assertThrows(IllegalArgumentException.class, () ->
                new IncidentAssessment(new IncidentId("inc-1"), Severity.HIGH, 1.5,
                        List.of(sampleHypothesis()), List.of(), sampleNextStep()));
    }
}
