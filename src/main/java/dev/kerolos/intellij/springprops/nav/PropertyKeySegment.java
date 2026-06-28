package dev.kerolos.intellij.springprops.nav;

record PropertyKeySegment(String text, int startOffset, int endOffset, boolean bracketedValue) {
    String relaxedName() {
        return RelaxedNames.normalize(text);
    }
}
