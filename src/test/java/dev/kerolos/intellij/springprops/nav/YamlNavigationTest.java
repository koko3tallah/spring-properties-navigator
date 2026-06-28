package dev.kerolos.intellij.springprops.nav;

import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiParameter;

public class YamlNavigationTest extends SpringNavigationTestCase {
    public void testNavigateNestedScalarMemberToField() {
        addCatalogProperties();
        PsiElement target = resolveAtCaret(
            "application.yaml",
            "sample:\n  catalog:\n    display-<caret>name: Books\n");
        assertResolvesToField(target);
    }

    public void testNavigatePrefixSegmentToConfigurationClass() {
        addCatalogProperties();
        PsiElement target = resolveAtCaret(
            "application.yaml",
            "sample:\n  cat<caret>alog:\n    display-name: Books\n");
        PsiClass psiClass = assertInstanceOf(target, PsiClass.class);
        assertEquals("CatalogProperties", psiClass.getName());
    }

    public void testNavigateSequenceItemMember() {
        addCatalogWithItems();
        PsiElement target = resolveAtCaret(
            "application.yaml",
            "sample:\n  catalog:\n    items:\n      - display-<caret>name: Books\n");
        assertResolvesToField(target);
    }

    public void testNavigateInlineDottedKey() {
        addCatalogProperties();
        PsiElement target = resolveAtCaret(
            "application.yaml",
            "sample:\n  catalog.display-<caret>name: Books\n");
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
        PsiElement target = resolveAtCaret(
            "application.yaml",
            "sample:\n  task:\n    retry-<caret>count: 5\n");
        assertInstanceOf(target, PsiParameter.class);
    }

    public void testUnknownYamlKeyHasNoReference() {
        addCatalogProperties();
        myFixture.configureByText("application.yaml", "sample:\n  catalog:\n    myster<caret>y: x\n");
        assertNull(myFixture.getFile().findReferenceAt(myFixture.getCaretOffset()));
    }
}
