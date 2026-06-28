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
