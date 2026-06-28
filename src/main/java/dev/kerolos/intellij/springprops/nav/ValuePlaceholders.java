package dev.kerolos.intellij.springprops.nav;

import java.util.ArrayList;
import java.util.List;

/** Parses property keys out of a {@code @Value} placeholder expression such as {@code ${my.key:default}}. */
final class ValuePlaceholders {
    private ValuePlaceholders() {
    }

    static List<String> keysOf(String value) {
        if (value == null || value.isEmpty()) {
            return List.of();
        }

        List<String> keys = new ArrayList<>();
        int index = 0;
        while (index < value.length()) {
            int start = value.indexOf("${", index);
            if (start < 0) {
                break;
            }

            int end = findPlaceholderEnd(value, start + 2);
            if (end < 0) {
                break;
            }

            String expression = value.substring(start + 2, end);
            int defaultSeparator = expression.indexOf(':');
            String key = defaultSeparator >= 0 ? expression.substring(0, defaultSeparator) : expression;
            key = key.trim();
            if (!key.isEmpty() && key.indexOf('$') < 0) {
                keys.add(key);
            }

            index = end + 1;
        }

        return keys;
    }

    private static int findPlaceholderEnd(String value, int from) {
        int nested = 0;
        for (int i = from; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '$' && i + 1 < value.length() && value.charAt(i + 1) == '{') {
                nested++;
                i++;
            } else if (c == '}') {
                if (nested == 0) {
                    return i;
                }
                nested--;
            }
        }

        return -1;
    }
}
