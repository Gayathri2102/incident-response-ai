package com.incidentai.ingestion;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Strips secrets, tokens, and credentials out of evidence content before it's
 * allowed anywhere near an AI prompt or a log line. This is deliberately NOT
 * exhaustive — new patterns will need adding as real fixtures surface gaps.
 * Treat this as "known dangerous patterns caught," not "guaranteed clean."
 */
public final class Redactor {

    private static final String REDACTED = "[REDACTED]";

    // Patterns whose value portion gets redacted, keeping the key/label for readability.
    private static final List<Pattern> KEY_VALUE_PATTERNS = List.of(
            Pattern.compile("(?i)(password)\\s*[:=]\\s*\\S+"),
            Pattern.compile("(?i)(api[_-]?key|secret|token)\\s*[:=]\\s*\\S+"),
            Pattern.compile("(?i)Bearer\\s+[A-Za-z0-9\\-_.]+"),
            Pattern.compile("(?i)(Authorization|Cookie|X-Api-Key)\\s*:\\s*\\S+")
    );

    // jdbc:protocol://user:password@host — credentials portion redacted, structure kept.
    private static final Pattern JDBC_CREDENTIALS =
            Pattern.compile("(jdbc:[a-zA-Z0-9]+://)([^:/\\s@]+):([^@\\s]+)@");

    private Redactor() {
    }

    public static String redact(String input) {
        if (input == null) {
            return null;
        }
        String result = JDBC_CREDENTIALS.matcher(input).replaceAll("$1" + REDACTED + ":" + REDACTED + "@");

        for (Pattern pattern : KEY_VALUE_PATTERNS) {
            Matcher matcher = pattern.matcher(result);
            result = matcher.replaceAll(m -> {
                String whole = m.group();
                int sep = -1;
                for (int i = 0; i < whole.length(); i++) {
                    char c = whole.charAt(i);
                    if (c == ':' || c == '=') {
                        sep = i;
                        break;
                    }
                }
                String replacement = sep >= 0
                        ? whole.substring(0, sep + 1) + " " + REDACTED
                        : REDACTED;
                return Matcher.quoteReplacement(replacement);
            });
        }
        return result;
    }
}
