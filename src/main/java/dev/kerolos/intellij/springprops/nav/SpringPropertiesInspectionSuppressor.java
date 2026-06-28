package dev.kerolos.intellij.springprops.nav;

import com.intellij.codeInspection.InspectionSuppressor;
import com.intellij.codeInspection.SuppressQuickFix;
import com.intellij.lang.properties.psi.Property;
import com.intellij.lang.properties.psi.impl.PropertyKeyImpl;
import com.intellij.psi.PsiElement;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

public final class SpringPropertiesInspectionSuppressor implements InspectionSuppressor {
    private static final Set<String> SPRING_BOOT_PROPERTIES_INSPECTION_IDS = Set.of(
        "SpringBootApplicationProperties",
        "SpringBootApplicationPropertiesInspection"
    );

    @Override
    public boolean isSuppressedFor(@NotNull PsiElement element, @NotNull String toolId) {
        if (!SPRING_BOOT_PROPERTIES_INSPECTION_IDS.contains(toolId)
            || !SpringPropertiesNavigatorSettings.getInstance().isSuppressUnresolvedWarnings()) {
            return false;
        }

        PropertyKeyImpl keyElement = keyElement(element);
        if (keyElement == null) {
            return false;
        }

        return ConfigurationPropertiesResolver.resolvesWholeKey(keyElement.getProject(), keyElement.getText());
    }

    @Override
    public SuppressQuickFix @NotNull [] getSuppressActions(@Nullable PsiElement element, @NotNull String toolId) {
        return SuppressQuickFix.EMPTY_ARRAY;
    }

    private static @Nullable PropertyKeyImpl keyElement(PsiElement element) {
        if (element instanceof PropertyKeyImpl propertyKey) {
            return propertyKey;
        }

        PropertyKeyImpl keyParent = PsiTreeUtil.getParentOfType(element, PropertyKeyImpl.class, false);
        if (keyParent != null) {
            return keyParent;
        }

        Property property = PsiTreeUtil.getParentOfType(element, Property.class, false);
        if (property == null) {
            return null;
        }

        return PsiTreeUtil.findChildOfType(property, PropertyKeyImpl.class);
    }
}
