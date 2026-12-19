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

    public void testNavigateMapValueMember() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.yaml",
            "sample:\n  catalog:\n    regions:\n      eu:\n        display-<caret>name: Books\n");
        assertResolvesToField(target);
    }

    public void testNavigateMapKeyToMapField() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.yaml",
            "sample:\n  catalog:\n    regions:\n      e<caret>u:\n        display-name: Books\n");
        assertResolvesToField(target, "regions");
    }

    public void testNavigateBracketedMapKeyValueMember() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.yaml",
            "sample:\n  catalog:\n    regions:\n      \"[eu.west]\":\n        display-<caret>name: Books\n");
        assertResolvesToField(target);
    }

    public void testNavigateBracketedMapKeyToMapField() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.yaml",
            "sample:\n  catalog:\n    regions:\n      \"[eu.w<caret>est]\":\n        display-name: Books\n");
        assertResolvesToField(target, "regions");
    }

    public void testNavigateScalarMapKeyToMapField() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.yaml",
            "sample:\n  catalog:\n    labels:\n      team:\n        own<caret>er: core\n");
        assertResolvesToField(target, "labels");
    }

    public void testNavigateBracketedPartOfScalarMapKeyToMapField() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.yaml",
            "sample:\n  catalog:\n    labels:\n      team:\n        \"[own<caret>er.name]\": core\n");
        assertResolvesToField(target, "labels");
    }

    public void testNavigateMapOfSequencesValueMember() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.yaml",
            "sample:\n  catalog:\n    shelves:\n      front:\n        - display-<caret>name: Books\n");
        assertResolvesToField(target);
    }

    public void testNavigateSequenceOfMapsValueMember() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.yaml",
            "sample:\n  catalog:\n    batches:\n      - spring:\n          display-<caret>name: Books\n");
        assertResolvesToField(target);
    }

    public void testUnknownMemberUnderMapValueHasNoReference() {
        addCatalogWithMaps();
        myFixture.configureByText(
            "application.yaml",
            "sample:\n  catalog:\n    regions:\n      eu:\n        myster<caret>y: x\n");
        assertNull(myFixture.getFile().findReferenceAt(myFixture.getCaretOffset()));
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
