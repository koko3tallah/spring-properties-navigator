package dev.kerolos.intellij.springprops.nav;

import com.intellij.psi.PsiClass;
import java.util.List;

import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiField;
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

    public void testListIndexHasNoReference() {
        addCatalogWithItems();
        myFixture.configureByText("application.properties", "sample.catalog.items[<caret>0].display-name=Books");
        assertNull(myFixture.getFile().findReferenceAt(myFixture.getCaretOffset()));
    }

    public void testNavigateMapValueMember() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.properties", "sample.catalog.regions.eu.display-<caret>name=Books");
        assertResolvesToField(target);
    }

    public void testNavigateMapKeyToMapField() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.properties", "sample.catalog.regions.e<caret>u.display-name=Books");
        assertResolvesToField(target, "regions");
    }

    public void testNavigateBracketedMapKeyValueMember() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.properties", "sample.catalog.regions[eu].display-<caret>name=Books");
        assertResolvesToField(target);
    }

    public void testNavigateBracketedMapKeyWithDotsValueMember() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.properties", "sample.catalog.regions[eu.west].display-<caret>name=Books");
        assertResolvesToField(target);
    }

    public void testNavigateBracketedMapKeyToMapField() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.properties", "sample.catalog.regions[eu.w<caret>est].display-name=Books");
        assertResolvesToField(target, "regions");
    }

    public void testNavigateScalarMapKeyToMapField() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret("application.properties", "sample.catalog.labels.team.own<caret>er=core");
        assertResolvesToField(target, "labels");
    }

    public void testNavigateMapOfListsValueMember() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.properties", "sample.catalog.shelves.front[0].display-<caret>name=Books");
        assertResolvesToField(target);
    }

    public void testNavigateNestedMapValueMember() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.properties", "sample.catalog.zones.north.eu.display-<caret>name=Books");
        assertResolvesToField(target);
    }

    public void testNavigateNestedMapInnerKeyToMapField() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.properties", "sample.catalog.zones.north.e<caret>u.display-name=Books");
        assertResolvesToField(target, "zones");
    }

    public void testNavigateMapSubclassValueMember() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.properties", "sample.catalog.ordered.first.display-<caret>name=Books");
        assertResolvesToField(target);
    }

    public void testNavigateListOfMapsValueMember() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.properties", "sample.catalog.batches[0].spring.display-<caret>name=Books");
        assertResolvesToField(target);
    }

    public void testSegmentAfterMapIsReadAsItsKey() {
        addCatalogWithMaps();
        // A map needs a key before its value's members, so display-name is the key here, not the member.
        PsiElement target = resolveAtCaret(
            "application.properties", "sample.catalog.regions.display-<caret>name=Books");
        assertResolvesToField(target, "regions");
    }

    public void testNavigateOptionalListMember() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.properties", "sample.catalog.featured[0].display-<caret>name=Books");
        assertResolvesToField(target);
    }

    public void testNavigateNestedListMember() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret(
            "application.properties", "sample.catalog.grid[0][1].display-<caret>name=Books");
        assertResolvesToField(target);
    }

    public void testMapKeyKeepsExactValueAnnotationTarget() {
        addCatalogWithMaps();
        myFixture.addClass(
                """
                        package sample;
                        import org.springframework.beans.factory.annotation.Value;
                        public class OwnerBadge {
                            public OwnerBadge(@Value("${sample.catalog.labels.owner}") String owner) {}
                        }""");
        List<PsiElement> targets = resolveAllAtCaret(
            "application.properties", "sample.catalog.labels.own<caret>er=core");
        assertEquals(2, targets.size());
        assertTrue(targets.stream().anyMatch(target -> target instanceof PsiField field
            && "labels".equals(field.getName())));
        assertTrue(targets.stream().anyMatch(PsiParameter.class::isInstance));
    }

    public void testNavigateMemberOfIterableObject() {
        addCatalogWithMaps();
        PsiElement target = resolveAtCaret("application.properties", "sample.catalog.hosts.prim<caret>ary=a");
        assertResolvesToField(target, "primary");
    }

    public void testUnknownMemberUnderMapValueHasNoReference() {
        addCatalogWithMaps();
        myFixture.configureByText("application.properties", "sample.catalog.regions.eu.myster<caret>y=x");
        assertNull(myFixture.getFile().findReferenceAt(myFixture.getCaretOffset()));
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
