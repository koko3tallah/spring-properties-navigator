package dev.kerolos.intellij.springprops.nav;

import java.util.Arrays;
import java.util.List;

import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiField;
import com.intellij.psi.PsiReference;
import com.intellij.psi.impl.source.resolve.reference.impl.PsiMultiReference;
import com.intellij.testFramework.LightProjectDescriptor;
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import org.jetbrains.annotations.NotNull;

/** Base class for navigation tests: adds Spring annotation stubs and a helper to resolve the reference at {@code <caret>}. */
public abstract class SpringNavigationTestCase extends LightJavaCodeInsightFixtureTestCase {
    @Override
    protected @NotNull LightProjectDescriptor getProjectDescriptor() {
        // Real JDK so java.util collections resolve and the resolver can unwrap them.
        return JAVA_LATEST_WITH_LATEST_JDK;
    }

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        myFixture.addClass(
                """
                        package org.springframework.boot.context.properties;
                        public @interface ConfigurationProperties {
                            String value() default "";
                            String prefix() default "";
                        }""");
        myFixture.addClass(
                """
                        package org.springframework.beans.factory.annotation;
                        public @interface Value {
                            String value();
                        }""");
    }

    protected void addCatalogProperties() {
        myFixture.addClass(
                """
                        package sample;
                        import org.springframework.boot.context.properties.ConfigurationProperties;
                        @ConfigurationProperties(prefix = "sample.catalog")
                        public class CatalogProperties {
                            private String displayName;
                            public String getDisplayName() { return displayName; }
                            public void setDisplayName(String displayName) { this.displayName = displayName; }
                        }""");
    }

    protected void addCatalogWithItems() {
        myFixture.addClass(
                """
                        package sample;
                        import java.util.List;
                        import org.springframework.boot.context.properties.ConfigurationProperties;
                        @ConfigurationProperties(prefix = "sample.catalog")
                        public class CatalogProperties {
                            private List<CatalogItemProperties> items;
                            public List<CatalogItemProperties> getItems() { return items; }
                            public void setItems(List<CatalogItemProperties> items) { this.items = items; }
                        }""");
        myFixture.addClass(
                """
                        package sample;
                        public class CatalogItemProperties {
                            private String displayName;
                            public String getDisplayName() { return displayName; }
                            public void setDisplayName(String displayName) { this.displayName = displayName; }
                        }""");
    }

    protected void addCatalogWithMaps() {
        myFixture.addClass(
                """
                        package sample;
                        import java.time.Duration;
                        import java.util.LinkedHashMap;
                        import java.util.List;
                        import java.util.Map;
                        import java.util.Optional;
                        import java.util.Properties;
                        import org.springframework.boot.context.properties.ConfigurationProperties;
                        @ConfigurationProperties(prefix = "sample.catalog")
                        public class CatalogProperties {
                            private Optional<List<CatalogItemProperties>> featured;
                            private List<List<CatalogItemProperties>> grid;
                            private Properties extras;
                            private Map<String, Duration> timeouts;
                            private Map<String, CatalogMode> modes;
                            private CatalogHosts hosts;
                            private Map<String, CatalogItemProperties> regions;
                            private Map<String, String> labels;
                            private Map<String, List<CatalogItemProperties>> shelves;
                            private Map<String, Map<String, CatalogItemProperties>> zones;
                            private LinkedHashMap<String, CatalogItemProperties> ordered;
                            private List<Map<String, CatalogItemProperties>> batches;
                            public Map<String, CatalogItemProperties> getRegions() { return regions; }
                            public void setRegions(Map<String, CatalogItemProperties> regions) { this.regions = regions; }
                            public Map<String, String> getLabels() { return labels; }
                            public void setLabels(Map<String, String> labels) { this.labels = labels; }
                            public Map<String, List<CatalogItemProperties>> getShelves() { return shelves; }
                            public void setShelves(Map<String, List<CatalogItemProperties>> shelves) { this.shelves = shelves; }
                            public Map<String, Map<String, CatalogItemProperties>> getZones() { return zones; }
                            public void setZones(Map<String, Map<String, CatalogItemProperties>> zones) { this.zones = zones; }
                            public LinkedHashMap<String, CatalogItemProperties> getOrdered() { return ordered; }
                            public void setOrdered(LinkedHashMap<String, CatalogItemProperties> ordered) { this.ordered = ordered; }
                            public List<Map<String, CatalogItemProperties>> getBatches() { return batches; }
                            public void setBatches(List<Map<String, CatalogItemProperties>> batches) { this.batches = batches; }
                        }""");
        myFixture.addClass(
                """
                        package sample;
                        public class CatalogItemProperties {
                            private String displayName;
                            public String getDisplayName() { return displayName; }
                            public void setDisplayName(String displayName) { this.displayName = displayName; }
                        }""");
        myFixture.addClass("package sample; public enum CatalogMode { OPEN, CLOSED }");
        // Iterable but not a Collection: Spring binds it as a plain object, member by member.
        myFixture.addClass(
                """
                        package sample;
                        import java.util.Iterator;
                        import java.util.List;
                        public class CatalogHosts implements Iterable<String> {
                            private String primary;
                            public String getPrimary() { return primary; }
                            public void setPrimary(String primary) { this.primary = primary; }
                            public Iterator<String> iterator() { return List.of(primary).iterator(); }
                        }""");
    }

    /** Every target offered at {@code <caret>}, for keys that resolve to more than one place. */
    protected List<PsiElement> resolveAllAtCaret(String fileName, String content) {
        myFixture.configureByText(fileName, content);
        PsiReference reference = myFixture.getFile().findReferenceAt(myFixture.getCaretOffset());
        assertNotNull("expected a navigable reference at the caret", reference);
        if (reference instanceof PsiMultiReference multiReference) {
            return Arrays.stream(multiReference.getReferences()).map(PsiReference::resolve).toList();
        }
        return List.of(reference.resolve());
    }

    protected PsiElement resolveAtCaret(String fileName, String content) {
        myFixture.configureByText(fileName, content);
        PsiReference reference = myFixture.getFile().findReferenceAt(myFixture.getCaretOffset());
        assertNotNull("expected a navigable reference at the caret", reference);
        return reference.resolve();
    }

    protected static void assertResolvesToField(PsiElement target) {
        assertResolvesToField(target, "displayName");
    }

    protected static void assertResolvesToField(PsiElement target, String fieldName) {
        assertInstanceOf(target, PsiField.class);
        assertEquals(fieldName, ((PsiField) target).getName());
    }
}
