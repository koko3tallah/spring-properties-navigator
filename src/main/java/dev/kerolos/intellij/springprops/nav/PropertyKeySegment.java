package dev.kerolos.intellij.springprops.nav;

import java.util.List;

/**
 * One named part of a property key, with the bracket groups that follow it: {@code regions[eu][0]} is the
 * segment {@code regions} with brackets {@code eu} and {@code 0}. Offsets are relative to the key start.
 */
record PropertyKeySegment(String text, int startOffset, int endOffset, List<BracketKey> brackets) {
    /** The content of one {@code [...]} group: a collection index or a map key. */
    record BracketKey(String text, int startOffset, int endOffset) {
        boolean isIndex() {
            return !text.isEmpty() && text.chars().allMatch(Character::isDigit);
        }
    }

    String relaxedName() {
        return RelaxedNames.normalize(text);
    }

    boolean bracketedValue() {
        return !brackets.isEmpty();
    }
}
