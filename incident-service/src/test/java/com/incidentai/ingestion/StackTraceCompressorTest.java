package com.incidentai.ingestion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StackTraceCompressorTest {

    @Test
    void compressesLongTrace() {
        StringBuilder longTrace = new StringBuilder();
        for (int i = 0; i < 50; i++) {
            longTrace.append("at com.example.Frame").append(i).append("(File.java:").append(i).append(")\n");
        }
        String compressed = StackTraceCompressor.compress(longTrace.toString().stripTrailing(), 5, 5);

        assertTrue(compressed.contains("lines omitted"));
        assertTrue(compressed.split("\n").length < 15);
        assertTrue(compressed.contains("Frame0"), "should keep the head");
        assertTrue(compressed.contains("Frame49"), "should keep the tail");
    }

    @Test
    void leavesShortTraceUntouched() {
        String shortTrace = "at com.example.A(A.java:1)\nat com.example.B(B.java:2)";
        assertEquals(shortTrace, StackTraceCompressor.compress(shortTrace, 5, 5));
    }

    @Test
    void handlesExactBoundaryWithoutCompressing() {
        StringBuilder trace = new StringBuilder();
        for (int i = 0; i < 10; i++) trace.append("line").append(i).append("\n");
        String result = StackTraceCompressor.compress(trace.toString().stripTrailing(), 5, 5);
        assertEquals(trace.toString().stripTrailing(), result, "exactly keepHead+keepTail lines should not be compressed");
    }
}
