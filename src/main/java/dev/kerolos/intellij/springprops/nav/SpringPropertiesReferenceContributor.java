package dev.kerolos.intellij.springprops.nav;

import com.intellij.lang.properties.psi.Property;
import com.intellij.lang.properties.psi.impl.PropertyKeyImpl;
import com.intellij.patterns.PlatformPatterns;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiReference;
import com.intellij.psi.PsiReferenceContributor;
import com.intellij.psi.PsiReferenceProvider;
import com.intellij.psi.PsiReferenceRegistrar;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.util.ProcessingContext;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class SpringPropertiesReferenceContributor extends PsiReferenceContributor {
    @Override
    public void registerReferenceProviders(@NotNull PsiReferenceRegistrar registrar) {
        registrar.registerReferenceProvider(
            PlatformPatterns.psiElement(PropertyKeyImpl.class),
            new PsiReferenceProvider() {
                @Override
                public PsiReference @NotNull [] getReferencesByElement(
                    @NotNull PsiElement element,
                    @NotNull ProcessingContext context
                ) {
                    Property property = PsiTreeUtil.getParentOfType(element, Property.class, false);
                    if (property == null) {
                        return PsiReference.EMPTY_ARRAY;
                    }

                    String key = element.getText();
                    if (key == null || key.isBlank() || key.indexOf('$') >= 0) {
                        return PsiReference.EMPTY_ARRAY;
                    }

                    List<ResolvedPropertyReference> resolvedReferences =
                        ConfigurationPropertiesResolver.resolveReferences(property.getProject(), key);
                    if (resolvedReferences.isEmpty()) {
                        return PsiReference.EMPTY_ARRAY;
                    }

                    return resolvedReferences.stream()
                        .map(reference -> new SpringPropertyPsiReference(element, reference))
                        .toArray(PsiReference[]::new);
                }
            }
        );
    }
}
