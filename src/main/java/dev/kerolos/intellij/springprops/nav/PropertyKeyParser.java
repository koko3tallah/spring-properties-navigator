package dev.kerolos.intellij.springprops.nav;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class PropertyKeyParser {
    private PropertyKeyParser() {
    }

    static List<PropertyKeySegment> parse(String key) {
        List<PropertyKeySegment> segments = new ArrayList<>();
        List<PropertyKeySegment.BracketKey> brackets = null;
        int index = 0;

        while (index < key.length()) {
            char c = key.charAt(index);
            if (c == '.') {
                index++;
                continue;
            }

            if (c == '[') {
                // A bracket group belongs to the segment before it, also across a dot: YAML joins the quoted
                // key "[eu.west]" under regions as regions.[eu.west].
                int closeBracket = key.indexOf(']', index + 1);
                int contentEnd = closeBracket >= 0 ? closeBracket : key.length();
                if (brackets != null && contentEnd > index + 1) {
                    brackets.add(new PropertyKeySegment.BracketKey(
                        key.substring(index + 1, contentEnd),
                        index + 1,
                        contentEnd
                    ));
                }
                index = closeBracket >= 0 ? closeBracket + 1 : key.length();
                continue;
            }

            int segmentStart = index;
            while (index < key.length() && key.charAt(index) != '.' && key.charAt(index) != '[') {
                index++;
            }

            brackets = new ArrayList<>();
            segments.add(new PropertyKeySegment(
                key.substring(segmentStart, index),
                segmentStart,
                index,
                Collections.unmodifiableList(brackets)
            ));
        }

        return segments;
    }
}
