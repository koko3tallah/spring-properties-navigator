package dev.kerolos.intellij.springprops.nav;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RelaxedNamesTest {
    @Test
    public void normalizesKebabCaseToLowerAlphanumeric() {
        assertEquals("displayname", RelaxedNames.normalize("display-name"));
    }

    @Test
    public void normalizesCamelCase() {
        assertEquals("displayname", RelaxedNames.normalize("displayName"));
    }

    @Test
    public void normalizesSnakeCaseAndUpperCase() {
        assertEquals("displayname", RelaxedNames.normalize("DISPLAY_NAME"));
    }

    @Test
    public void treatsAllSeparatorVariantsAsEqual() {
        String reference = RelaxedNames.normalize("display-name");
        assertEquals(reference, RelaxedNames.normalize("display_name"));
        assertEquals(reference, RelaxedNames.normalize("displayName"));
        assertEquals(reference, RelaxedNames.normalize("Display.Name"));
    }

    @Test
    public void keepsDigits() {
        assertEquals("item0value", RelaxedNames.normalize("item-0-value"));
    }

    @Test
    public void emptyStringNormalizesToEmpty() {
        assertEquals("", RelaxedNames.normalize(""));
    }
}
