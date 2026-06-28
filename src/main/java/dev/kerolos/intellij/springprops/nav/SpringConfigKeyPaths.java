package dev.kerolos.intellij.springprops.nav;

import java.util.List;

/**
 * Relaxed canonical form of a property path: brackets are dropped and each segment is normalized, so
 * {@code items[0].display-name} and {@code items.displayName} both collapse to {@code items.displayname}.
 */
final class SpringConfigKeyPaths {
    private SpringConfigKeyPaths() {
    }

    static String relaxed(String key) {
        if (key == null || key.isEmpty()) {
            return "";
        }

        List<PropertyKeySegment> segments = PropertyKeyParser.parse(key);
        StringBuilder builder = new StringBuilder(key.length());
        for (PropertyKeySegment segment : segments) {
            if (!builder.isEmpty()) {
                builder.append('.');
            }
            builder.append(segment.relaxedName());
        }

        return builder.toString();
    }
}
