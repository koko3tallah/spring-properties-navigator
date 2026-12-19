package dev.kerolos.intellij.springprops.nav;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SpringConfigKeyPathsTest {
    @Test
    public void stripsBracketsAndNormalizesSegments() {
        assertEquals(
            "sample.catalog.items.displayname",
            SpringConfigKeyPaths.relaxed("sample.catalog.items[0].display-name"));
    }

    @Test
    public void dropsBracketedMapKeysButKeepsDottedOnes() {
        assertEquals("regions.displayname", SpringConfigKeyPaths.relaxed("regions[eu.west].display-name"));
        assertEquals("regions.eu.displayname", SpringConfigKeyPaths.relaxed("regions.eu.display-name"));
    }

    @Test
    public void collapsesSeparatorVariantsToSameCanonicalPath() {
        String reference = SpringConfigKeyPaths.relaxed("my-app.data-source.pool-size");
        assertEquals(reference, SpringConfigKeyPaths.relaxed("myApp.dataSource.poolSize"));
        assertEquals(reference, SpringConfigKeyPaths.relaxed("MY_APP.DATA_SOURCE.POOL_SIZE"));
    }

    @Test
    public void emptyKeyYieldsEmptyPath() {
        assertEquals("", SpringConfigKeyPaths.relaxed(""));
    }
}
