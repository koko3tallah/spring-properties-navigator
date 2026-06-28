package dev.kerolos.intellij.springprops.nav;

import java.util.Set;

import com.intellij.codeInspection.InspectionSuppressor;
import com.intellij.codeInspection.SuppressQuickFix;
import com.intellij.psi.PsiElement;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.yaml.psi.YAMLKeyValue;

/** Suppresses Spring Boot's unresolved-property inspection for YAML keys this plugin can resolve. */
public final class SpringYamlInspectionSuppressor implements InspectionSuppressor {
    private static final Set<String> SPRING_BOOT_PROPERTIES_INSPECTION_IDS = Set.of(
        "SpringBootApplicationProperties",
        "SpringBootApplicationPropertiesInspection",
        "SpringBootApplicationYaml",
        "SpringBootApplicationYamlInspection"
    );

    @Override
    public boolean isSuppressedFor(@NotNull PsiElement element, @NotNull String toolId) {
        if (!SPRING_BOOT_PROPERTIES_INSPECTION_IDS.contains(toolId)
            || !SpringPropertiesNavigatorSettings.getInstance().isSuppressUnresolvedWarnings()) {
            return false;
        }

        YAMLKeyValue keyValue = PsiTreeUtil.getParentOfType(element, YAMLKeyValue.class, false);
        if (keyValue == null) {
            return false;
        }

        YamlKeyPath path = YamlKeyPath.of(keyValue);
        if (path == null) {
            return false;
        }

        return ConfigurationPropertiesResolver.resolvesWholeKey(keyValue.getProject(), path.canonicalKey());
    }

    @Override
    public SuppressQuickFix @NotNull [] getSuppressActions(@Nullable PsiElement element, @NotNull String toolId) {
        return SuppressQuickFix.EMPTY_ARRAY;
    }
}
