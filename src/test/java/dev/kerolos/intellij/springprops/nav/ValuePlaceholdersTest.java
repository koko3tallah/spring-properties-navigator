package dev.kerolos.intellij.springprops.nav;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class ValuePlaceholdersTest {
    @Test
    public void extractsSimpleKey() {
        assertEquals(List.of("server.port"), ValuePlaceholders.keysOf("${server.port}"));
    }

    @Test
    public void dropsDefaultValue() {
        assertEquals(List.of("server.port"), ValuePlaceholders.keysOf("${server.port:8080}"));
    }

    @Test
    public void extractsMultiplePlaceholders() {
        assertEquals(List.of("a.b", "c.d"), ValuePlaceholders.keysOf("${a.b}-${c.d}"));
    }

    @Test
    public void ignoresPlainText() {
        assertTrue(ValuePlaceholders.keysOf("just text").isEmpty());
    }

    @Test
    public void ignoresUnterminatedPlaceholder() {
        assertTrue(ValuePlaceholders.keysOf("${unterminated").isEmpty());
    }

    @Test
    public void skipsNestedDynamicKeys() {
        // The outer key contains a nested placeholder, so it is not a literal property key.
        assertTrue(ValuePlaceholders.keysOf("${${dynamic}.suffix}").isEmpty());
    }

    @Test
    public void handlesNullAndEmpty() {
        assertTrue(ValuePlaceholders.keysOf(null).isEmpty());
        assertTrue(ValuePlaceholders.keysOf("").isEmpty());
    }
}
