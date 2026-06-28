package dev.kerolos.intellij.springprops.nav;

public class SpringConfigPropertyIndexTest extends SpringNavigationTestCase {
    public void testPrefixQueryMatchesDescendantsOnly() {
        myFixture.addFileToProject(
            "application.properties",
                """
                        app.value=1
                        app.nested.key=2
                        app2.value=3
                        apple.value=4
                        """);

        SpringConfigPropertyIndex index = SpringConfigPropertyIndex.getInstance(getProject());

        // app.value and app.nested.key are descendants of "app"; app2.* and apple.* are siblings, not descendants.
        assertEquals(2, index.targetsUnder("app").size());
    }

    public void testPrefixQueryIncludesNestedYamlEntries() {
        myFixture.addFileToProject(
            "application.yaml",
            "sample:\n  catalog:\n    display-name: Books\n    page-size: 20\n");

        SpringConfigPropertyIndex index = SpringConfigPropertyIndex.getInstance(getProject());

        // YAML also indexes the intermediate "catalog" mapping node, so a prefix query returns that node plus
        // the two leaf keys (display-name, page-size).
        assertEquals(3, index.targetsUnder("sample.catalog").size());
        assertEquals(1, index.targetsFor("sample.catalog.displayname").size());
    }

    public void testExactQueryDoesNotMatchDescendants() {
        myFixture.addFileToProject(
            "application.properties",
                """
                        app.value=1
                        app.value.extra=2
                        """);

        SpringConfigPropertyIndex index = SpringConfigPropertyIndex.getInstance(getProject());

        assertEquals(1, index.targetsFor("app.value").size());
    }

    public void testRelaxedMatchingAcrossKinds() {
        myFixture.addFileToProject("application.properties", "my-app.pool-size=5\n");

        SpringConfigPropertyIndex index = SpringConfigPropertyIndex.getInstance(getProject());

        // The Java-side key "myApp.poolSize" normalizes to the same relaxed path as "my-app.pool-size".
        assertEquals(1, index.targetsFor(SpringConfigKeyPaths.relaxed("myApp.poolSize")).size());
    }
}
