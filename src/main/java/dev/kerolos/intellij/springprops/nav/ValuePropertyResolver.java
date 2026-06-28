package dev.kerolos.intellij.springprops.nav;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.JavaPsiFacade;
import com.intellij.psi.PsiAnnotation;
import com.intellij.psi.PsiAnnotationMemberValue;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiLiteralExpression;
import com.intellij.psi.PsiModifierListOwner;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.search.searches.AnnotatedElementsSearch;
import com.intellij.psi.util.CachedValueProvider;
import com.intellij.psi.util.CachedValuesManager;
import com.intellij.psi.util.PsiModificationTracker;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

final class ValuePropertyResolver {
    private static final String VALUE_ANNOTATION = "org.springframework.beans.factory.annotation.Value";

    private ValuePropertyResolver() {
    }

    static List<ResolvedPropertyReference> resolve(Project project, String key) {
        if (key == null || key.isBlank()) {
            return List.of();
        }

        List<ResolvedPropertyReference> references = new ArrayList<>();
        TextRange range = new TextRange(0, key.length());
        for (ValuePropertyUsage usage : usages(project)) {
            if (usage.matches(key)) {
                references.add(new ResolvedPropertyReference(range, usage.target()));
            }
        }

        return references;
    }

    /** Returns the property keys referenced by an element's {@code @Value} annotation, if any. */
    static List<String> placeholderKeysOf(PsiModifierListOwner owner) {
        PsiAnnotation annotation = owner.getAnnotation(VALUE_ANNOTATION);
        String value = stringAttribute(annotation);
        return value == null ? List.of() : ValuePlaceholders.keysOf(value);
    }

    static boolean hasUsage(Project project, String key) {
        if (key == null || key.isBlank()) {
            return false;
        }

        for (ValuePropertyUsage usage : usages(project)) {
            if (usage.matches(key)) {
                return true;
            }
        }

        return false;
    }

    private static List<ValuePropertyUsage> usages(Project project) {
        return CachedValuesManager.getManager(project).getCachedValue(project, () ->
            CachedValueProvider.Result.create(loadUsages(project), PsiModificationTracker.MODIFICATION_COUNT)
        );
    }

    private static List<ValuePropertyUsage> loadUsages(Project project) {
        GlobalSearchScope scope = GlobalSearchScope.allScope(project);
        PsiClass annotationClass = JavaPsiFacade.getInstance(project).findClass(VALUE_ANNOTATION, scope);
        if (annotationClass == null) {
            return List.of();
        }

        Collection<PsiModifierListOwner> annotatedElements =
            AnnotatedElementsSearch.searchElements(annotationClass, scope, PsiModifierListOwner.class).findAll();

        List<ValuePropertyUsage> usages = new ArrayList<>();
        for (PsiModifierListOwner element : annotatedElements) {
            PsiAnnotation annotation = element.getAnnotation(VALUE_ANNOTATION);
            String value = stringAttribute(annotation);
            if (value == null) {
                continue;
            }

            for (String key : ValuePlaceholders.keysOf(value)) {
                usages.add(new ValuePropertyUsage(key, element));
            }
        }

        return usages;
    }

    private static @Nullable String stringAttribute(@Nullable PsiAnnotation annotation) {
        if (annotation == null) {
            return null;
        }

        PsiAnnotationMemberValue value = annotation.findDeclaredAttributeValue("value");
        if (value instanceof PsiLiteralExpression literal && literal.getValue() instanceof String stringValue) {
            return stringValue;
        }

        return null;
    }

    private record ValuePropertyUsage(String key, PsiElement target) {
        boolean matches(String otherKey) {
            return key.equals(otherKey);
        }
    }
}
