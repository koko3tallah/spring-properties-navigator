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
        List<GutterMark> gutters = myFixture.findAllGutters();
        return gutters.stream().anyMatch(gutter -> {
            String tooltip = gutter.getTooltipText();
            return tooltip != null && tooltip.contains("Spring configuration");
        });
    }
}
