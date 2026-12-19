package dev.kerolos.intellij.springprops.nav;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
    public void recordsBracketContentWithOffsets() {
        List<PropertyKeySegment> segments = PropertyKeyParser.parse("regions[eu.west].display-name");

        assertEquals(2, segments.size());
        assertSegment(segments.get(0), "regions", 0, 7);
        assertEquals(1, segments.get(0).brackets().size());
        PropertyKeySegment.BracketKey key = segments.get(0).brackets().getFirst();
        assertEquals("eu.west", key.text());
        assertEquals(8, key.startOffset());
        assertEquals(15, key.endOffset());
        assertFalse(key.isIndex());
        assertSegment(segments.get(1), "display-name", 17, 29);
    }

    @Test
    public void attachesBracketAfterDotToPrecedingSegment() {
        // YAML joins the quoted key "[eu.west]" under regions as regions.[eu.west].
        List<PropertyKeySegment> segments = PropertyKeyParser.parse("regions.[eu.west].name");

        assertEquals(2, segments.size());
        assertEquals("eu.west", segments.get(0).brackets().getFirst().text());
        assertSegment(segments.get(1), "name", 18, 22);
    }

    @Test
    public void keepsEveryBracketGroupOfASegment() {
        List<PropertyKeySegment> segments = PropertyKeyParser.parse("grid[0][eu].name");

        assertEquals(2, segments.size());
        assertEquals(2, segments.get(0).brackets().size());
        assertTrue(segments.get(0).brackets().get(0).isIndex());
        assertFalse(segments.get(0).brackets().get(1).isIndex());
    }

    @Test
    public void toleratesUnclosedAndEmptyBrackets() {
        List<PropertyKeySegment> unclosed = PropertyKeyParser.parse("items[0");
        assertEquals(1, unclosed.size());
        assertEquals("0", unclosed.getFirst().brackets().getFirst().text());

        List<PropertyKeySegment> empty = PropertyKeyParser.parse("items[].name");
        assertEquals(2, empty.size());
        assertFalse(empty.get(0).bracketedValue());
        assertFalse(empty.get(1).bracketedValue());
    }

    @Test
    public void segmentWithoutBracketsIsNotBracketed() {
        assertFalse(PropertyKeyParser.parse("sample.catalog").getFirst().bracketedValue());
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
