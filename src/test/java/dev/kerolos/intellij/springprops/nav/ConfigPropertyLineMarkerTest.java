package dev.kerolos.intellij.springprops.nav;

import java.util.List;

import com.intellij.codeInsight.daemon.GutterMark;

public class ConfigPropertyLineMarkerTest extends SpringNavigationTestCase {
    public void testGutterIconOnValueAnnotatedField() {
        myFixture.addFileToProject("application.properties", "app.token=secret\n");
        myFixture.configureByText(
            "Service.java",
                """
                        import org.springframework.beans.factory.annotation.Value;
                        public class Service {
                            @Value("${app.token}")
                            private String token;
                        }""");
        assertTrue("expected a Spring configuration gutter icon", hasSpringGutter());
    }

    public void testGutterIconOnConfigurationPropertiesClassFromYaml() {
        myFixture.addFileToProject("application.yaml", "sample:\n  catalog:\n    display-name: Books\n");
        myFixture.configureByText(
            "CatalogProperties.java",
                """
                        package sample;
                        import org.springframework.boot.context.properties.ConfigurationProperties;
                        @ConfigurationProperties(prefix = "sample.catalog")
                        public class CatalogProperties {
                            private String displayName;
                            public void setDisplayName(String displayName) { this.displayName = displayName; }
                        }""");
        assertTrue("expected a Spring configuration gutter icon", hasSpringGutter());
    }

    public void testGutterIconOnMapFieldFromYamlEntries() {
        myFixture.addFileToProject(
            "application.yaml",
            "sample:\n  catalog:\n    regions:\n      eu:\n        display-name: Books\n");
        myFixture.addClass(
                """
                        package sample;
                        public class CatalogItemProperties {
                            private String displayName;
                            public void setDisplayName(String displayName) { this.displayName = displayName; }
                        }""");
        myFixture.configureByText(
            "CatalogProperties.java",
                """
                        package sample;
                        import java.util.Map;
                        import org.springframework.boot.context.properties.ConfigurationProperties;
                        @ConfigurationProperties(prefix = "sample.catalog")
                        public class CatalogProperties {
                            private Map<String, CatalogItemProperties> regions;
                            private Map<String, String> labels;
                            public void setRegions(Map<String, CatalogItemProperties> regions) { this.regions = regions; }
                            public void setLabels(Map<String, String> labels) { this.labels = labels; }
                        }""");
        // One icon on the class and one on regions; labels has no entries, so it gets none.
        assertEquals(2, springGutterCount());
    }

    public void testNoGutterWhenKeyIsNotConfigured() {
        myFixture.addFileToProject("application.properties", "some.other.key=1\n");
        myFixture.configureByText(
            "Service.java",
                """
                        import org.springframework.beans.factory.annotation.Value;
                        public class Service {
                            @Value("${app.token}")
                            private String token;
                        }""");
        assertFalse("no gutter expected for an unconfigured key", hasSpringGutter());
    }

    public void testNoGutterWhenDisabledInSettings() {
        SpringPropertiesNavigatorSettings settings = SpringPropertiesNavigatorSettings.getInstance();
        settings.setShowGutterIcons(false);
        try {
            myFixture.addFileToProject("application.properties", "app.token=secret\n");
            myFixture.configureByText(
                "Service.java",
                    """
                            import org.springframework.beans.factory.annotation.Value;
                            public class Service {
                                @Value("${app.token}")
                                private String token;
                            }""");
            assertFalse("gutter should be hidden when disabled", hasSpringGutter());
        } finally {
            settings.setShowGutterIcons(true);
        }
    }

    private boolean hasSpringGutter() {
        return springGutterCount() > 0;
    }

    private long springGutterCount() {
        List<GutterMark> gutters = myFixture.findAllGutters();
        return gutters.stream().filter(gutter -> {
            String tooltip = gutter.getTooltipText();
            return tooltip != null && tooltip.contains("Spring configuration");
        }).count();
    }
}
