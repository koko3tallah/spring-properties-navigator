package dev.kerolos.intellij.springprops.nav;

import java.util.ArrayList;
import java.util.List;

final class PropertyKeyParser {
    private PropertyKeyParser() {
    }

    static List<PropertyKeySegment> parse(String key) {
        List<PropertyKeySegment> segments = new ArrayList<>();
        int index = 0;

        while (index < key.length()) {
            while (index < key.length() && key.charAt(index) == '.') {
                index++;
            }

            int segmentStart = index;
            while (index < key.length()) {
                char c = key.charAt(index);
                if (c == '.' || c == '[') {
                    break;
                }
                index++;
            }

            int segmentEnd = index;
            boolean hasBracket = false;
            if (index < key.length() && key.charAt(index) == '[') {
                hasBracket = true;
                int closeBracket = key.indexOf(']', index + 1);
                index = closeBracket >= 0 ? closeBracket + 1 : key.length();
            }

            if (segmentEnd > segmentStart) {
                segments.add(new PropertyKeySegment(
                    key.substring(segmentStart, segmentEnd),
                    segmentStart,
                    segmentEnd,
                    hasBracket
                ));
            }

            if (index < key.length() && key.charAt(index) == '.') {
                index++;
            }
        }

        return segments;
    }
}
