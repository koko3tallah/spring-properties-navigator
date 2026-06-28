package dev.kerolos.intellij.springprops.nav;

import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiParameter;

public class PropertiesNavigationTest extends SpringNavigationTestCase {
    public void testNavigateScalarMemberToField() {
        addCatalogProperties();
        PsiElement target = resolveAtCaret("application.properties", "sample.catalog.display-<caret>name=Books");
        assertResolvesToField(target);
    }

    public void testNavigatePrefixToConfigurationClass() {
        addCatalogProperties();
        PsiElement target = resolveAtCaret("application.properties", "sample.cat<caret>alog.display-name=Books");
        PsiClass psiClass = assertInstanceOf(target, PsiClass.class);
        assertEquals("CatalogProperties", psiClass.getName());
    }

    public void testNavigateIndexedCollectionMember() {
        addCatalogWithItems();
        PsiElement target = resolveAtCaret(
            "application.properties", "sample.catalog.items[0].display-<caret>name=Books");
        assertResolvesToField(target);
    }

    public void testNavigateValueAnnotatedKeyToParameter() {
        myFixture.addClass(
                """
                        package sample;
                        import org.springframework.beans.factory.annotation.Value;
                        public class TaskRunner {
                            public TaskRunner(@Value("${sample.task.retry-count}") int retryCount) {}
                        }""");
        PsiElement target = resolveAtCaret("application.properties", "sample.task.retry-<caret>count=5");
        assertInstanceOf(target, PsiParameter.class);
    }

    public void testUnknownMemberHasNoReference() {
        addCatalogProperties();
        myFixture.configureByText("application.properties", "sample.catalog.unknown-<caret>thing=x");
        assertNull(myFixture.getFile().findReferenceAt(myFixture.getCaretOffset()));
    }

    public void testKeyWithoutConfigurationClassHasNoReference() {
        myFixture.configureByText("application.properties", "totally.unrelated.<caret>key=x");
        assertNull(myFixture.getFile().findReferenceAt(myFixture.getCaretOffset()));
    }
}
