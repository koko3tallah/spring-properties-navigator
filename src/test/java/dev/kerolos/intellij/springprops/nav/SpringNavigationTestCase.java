package dev.kerolos.intellij.springprops.nav;

import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiField;
import com.intellij.psi.PsiReference;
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

    protected PsiElement resolveAtCaret(String fileName, String content) {
        myFixture.configureByText(fileName, content);
        PsiReference reference = myFixture.getFile().findReferenceAt(myFixture.getCaretOffset());
        assertNotNull("expected a navigable reference at the caret", reference);
        return reference.resolve();
    }

    protected static void assertResolvesToField(PsiElement target) {
        assertInstanceOf(target, PsiField.class);
        assertEquals("displayName", ((PsiField) target).getName());
    }
}
