package dev.kerolos.intellij.springprops.nav;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class PropertyKeyParserTest {
    @Test
    public void splitsDottedKeyIntoSegmentsWithOffsets() {
        List<PropertyKeySegment> segments = PropertyKeyParser.parse("sample.catalog.name");

        assertEquals(3, segments.size());
        assertSegment(segments.get(0), "sample", 0, 6);
        assertSegment(segments.get(1), "catalog", 7, 14);
        assertSegment(segments.get(2), "name", 15, 19);
    }

    @Test
    public void treatsBracketIndexAsPartOfPrecedingSegment() {
        List<PropertyKeySegment> segments = PropertyKeyParser.parse("items[0].display-name");

        assertEquals(2, segments.size());
        assertSegment(segments.get(0), "items", 0, 5);
        assertTrue(segments.get(0).bracketedValue());
        assertSegment(segments.get(1), "display-name", 9, 21);
    }

    @Test
    public void relaxedNameStripsSeparators() {
        List<PropertyKeySegment> segments = PropertyKeyParser.parse("display-name");
        assertEquals("displayname", segments.getFirst().relaxedName());
    }

    @Test
    public void skipsLeadingAndDuplicateDots() {
        List<PropertyKeySegment> segments = PropertyKeyParser.parse(".a..b");
        assertEquals(2, segments.size());
        assertEquals("a", segments.get(0).text());
        assertEquals("b", segments.get(1).text());
    }

    @Test
    public void emptyKeyHasNoSegments() {
        assertTrue(PropertyKeyParser.parse("").isEmpty());
    }

    private static void assertSegment(PropertyKeySegment segment, String text, int start, int end) {
        assertEquals(text, segment.text());
        assertEquals(start, segment.startOffset());
        assertEquals(end, segment.endOffset());
    }
}
