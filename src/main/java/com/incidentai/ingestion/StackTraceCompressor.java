package com.incidentai.ingestion;

/**
 * Bounds how much of a long stack trace (or any multi-line evidence) gets kept.
 * Exists for two reasons: cost (don't send 500 lines to an AI provider when the
 * useful signal is in the first and last few frames) and storm control (a
 * pathological repeated-exception loop shouldn't blow out evidence storage).
 */
public final class StackTraceCompressor {

    private StackTraceCompressor() {
    }

    public static String compress(String content, int keepHead, int keepTail) {
        if (content == null) {
            return null;
        }
        String[] lines = content.split("\n", -1);
        if (lines.length <= keepHead + keepTail) {
            return content;
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < keepHead; i++) {
            sb.append(lines[i]).append("\n");
        }
        int omitted = lines.length - keepHead - keepTail;
        sb.append("... ").append(omitted).append(" lines omitted ...\n");
        for (int i = lines.length - keepTail; i < lines.length; i++) {
            sb.append(lines[i]).append("\n");
        }
        return sb.toString().stripTrailing();
    }
}
