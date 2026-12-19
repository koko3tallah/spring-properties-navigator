package dev.kerolos.intellij.springprops.nav;

public class ConfigurationPropertyResolutionTest extends SpringNavigationTestCase {
    public void testResolvesWholeKeyForBoundProperty() {
        addCatalogProperties();
        assertTrue(resolvesWholeKey("sample.catalog.display-name"));
    }

    public void testRelaxedNameVariantsAllResolve() {
        addCatalogProperties();
        assertTrue(resolvesWholeKey("sample.catalog.displayName"));
        assertTrue(resolvesWholeKey("sample.catalog.display_name"));
        assertTrue(resolvesWholeKey("sample.catalog.DISPLAY-NAME"));
    }

    public void testDoesNotResolvePartialPrefix() {
        addCatalogProperties();
        // The prefix alone is not a complete bound key.
        assertFalse(resolvesWholeKey("sample.catalog"));
    }

    public void testDoesNotResolveUnknownMember() {
        addCatalogProperties();
        assertFalse(resolvesWholeKey("sample.catalog.unknown-thing"));
    }

    public void testResolvesWholeKeyThroughIndexedCollection() {
        addCatalogWithItems();
        assertTrue(resolvesWholeKey("sample.catalog.items[0].display-name"));
        assertFalse(resolvesWholeKey("sample.catalog.items[0].unknown-thing"));
    }

    public void testResolvesWholeKeyThroughMapKey() {
        addCatalogWithMaps();
        assertTrue(resolvesWholeKey("sample.catalog.regions.eu.display-name"));
        assertTrue(resolvesWholeKey("sample.catalog.regions[eu].display-name"));
        assertTrue(resolvesWholeKey("sample.catalog.regions[eu.west].display-name"));
        assertTrue(resolvesWholeKey("sample.catalog.zones.north.eu.display-name"));
        assertTrue(resolvesWholeKey("sample.catalog.shelves.front[0].display-name"));
    }

    public void testDoesNotResolveUnknownMemberOfMapValue() {
        addCatalogWithMaps();
        assertFalse(resolvesWholeKey("sample.catalog.regions.eu.unknown-thing"));
        assertFalse(resolvesWholeKey("sample.catalog.regions[eu].unknown-thing"));
        assertFalse(resolvesWholeKey("sample.catalog.regions.eu.display-name.extra"));
        assertFalse(resolvesWholeKey("sample.catalog.zones.north.eu.unknown-thing"));
    }

    public void testScalarMapTakesTheRestOfTheKey() {
        addCatalogWithMaps();
        // Spring binds everything after a Map<String, String> property as one key, dots included.
        assertTrue(resolvesWholeKey("sample.catalog.labels.env"));
        assertTrue(resolvesWholeKey("sample.catalog.labels.team.owner"));
        assertTrue(resolvesWholeKey("sample.catalog.labels[team.owner]"));
    }

    public void testBracketedScalarMapKeyTakesTheRestOfTheKey() {
        addCatalogWithMaps();
        // Spring binds labels[team].owner as the single key team.owner.
        assertTrue(resolvesWholeKey("sample.catalog.labels[team].owner"));
        assertTrue(resolvesWholeKey("sample.catalog.modes.shop.weekend"));
    }

    public void testNonScalarMapValueTakesOneKeySegment() {
        addCatalogWithMaps();
        // Only java.lang types and enums let the key run on; a Duration is bound from the first segment.
        assertTrue(resolvesWholeKey("sample.catalog.timeouts.read"));
        assertFalse(resolvesWholeKey("sample.catalog.timeouts.read.extra"));
    }

    public void testUntypedMapTakesTheRestOfTheKey() {
        addCatalogWithMaps();
        // java.util.Properties is a Map<Object, Object>.
        assertTrue(resolvesWholeKey("sample.catalog.extras.any.thing"));
    }

    public void testResolvesWholeKeyForValueAnnotation() {
        myFixture.addClass(
                """
                        package sample;
                        import org.springframework.beans.factory.annotation.Value;
                        public class TaskRunner {
                            public TaskRunner(@Value("${sample.task.retry-count}") int retryCount) {}
                        }""");
        assertTrue(resolvesWholeKey("sample.task.retry-count"));
        assertFalse(resolvesWholeKey("sample.task.missing"));
    }

    private boolean resolvesWholeKey(String key) {
        // Test methods run on the EDT with read access available.
        return ConfigurationPropertiesResolver.resolvesWholeKey(getProject(), key);
    }
}
