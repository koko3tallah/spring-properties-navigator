package dev.kerolos.intellij.springprops.nav;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.swing.Icon;

import com.intellij.codeInsight.daemon.RelatedItemLineMarkerInfo;
import com.intellij.codeInsight.daemon.RelatedItemLineMarkerProvider;
import com.intellij.codeInsight.navigation.NavigationGutterIconBuilder;
import com.intellij.icons.AllIcons;
import com.intellij.openapi.project.DumbService;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiField;
import com.intellij.psi.PsiIdentifier;
import com.intellij.psi.PsiMethod;
import com.intellij.psi.PsiModifierListOwner;
import com.intellij.psi.PsiParameter;
import org.jetbrains.annotations.NotNull;

/**
 * Gutter icons that jump from Java to the config entries that set a value: a {@code @ConfigurationProperties}
 * class or member, or a {@code @Value("${...}")} injection. Targets come from {@link SpringConfigPropertyIndex}.
 */
public final class SpringConfigPropertyLineMarkerProvider extends RelatedItemLineMarkerProvider {
    private static final Icon ICON = AllIcons.FileTypes.Properties;

    @Override
    protected void collectNavigationMarkers(
        @NotNull PsiElement element,
        @NotNull Collection<? super RelatedItemLineMarkerInfo<?>> result
    ) {
        if (!(element instanceof PsiIdentifier identifier)
            || !SpringPropertiesNavigatorSettings.getInstance().isShowGutterIcons()) {
            return;
        }

        Project project = element.getProject();
        if (DumbService.isDumb(project)) {
            return;
        }

        PsiElement parent = identifier.getParent();
        Set<PsiElement> targets = new LinkedHashSet<>();
        if (parent instanceof PsiClass psiClass && identifier.equals(psiClass.getNameIdentifier())) {
            addPrefixTargets(project, ConfigurationPropertiesResolver.configurationPrefix(psiClass), targets);
        } else if (parent instanceof PsiField field && identifier.equals(field.getNameIdentifier())) {
            addFieldTargets(project, field, targets);
        } else if (parent instanceof PsiParameter parameter && identifier.equals(parameter.getNameIdentifier())) {
            addValueTargets(project, parameter, targets);
        } else if (parent instanceof PsiMethod method && identifier.equals(method.getNameIdentifier())) {
            addValueTargets(project, method, targets);
        }

        if (!targets.isEmpty()) {
            result.add(buildMarker(identifier, targets));
        }
    }

    private static void addFieldTargets(Project project, PsiField field, Set<PsiElement> targets) {
        PsiClass containingClass = field.getContainingClass();
        String name = field.getName();
        if (containingClass != null) {
            String prefix = ConfigurationPropertiesResolver.configurationPrefix(containingClass);
            if (prefix != null && !prefix.isBlank()) {
                targets.addAll(SpringConfigPropertyIndex.getInstance(project)
                    .targetsUnder(SpringConfigKeyPaths.relaxed(prefix + '.' + name)));
            }
        }
        addValueTargets(project, field, targets);
    }

    private static void addPrefixTargets(Project project, String prefix, Set<PsiElement> targets) {
        if (prefix == null || prefix.isBlank()) {
            return;
        }
        targets.addAll(SpringConfigPropertyIndex.getInstance(project)
            .targetsUnder(SpringConfigKeyPaths.relaxed(prefix)));
    }

    private static void addValueTargets(Project project, PsiModifierListOwner owner, Set<PsiElement> targets) {
        List<String> keys = ValuePropertyResolver.placeholderKeysOf(owner);
        if (keys.isEmpty()) {
            return;
        }

        SpringConfigPropertyIndex index = SpringConfigPropertyIndex.getInstance(project);
        for (String key : keys) {
            targets.addAll(index.targetsFor(SpringConfigKeyPaths.relaxed(key)));
        }
    }

    private static RelatedItemLineMarkerInfo<PsiElement> buildMarker(PsiElement anchor, Set<PsiElement> targets) {
        return NavigationGutterIconBuilder.create(ICON)
            .setTargets(targets)
            .setTooltipText("Navigate to Spring configuration")
            .setPopupTitle("Spring Configuration")
            .createLineMarkerInfo(anchor);
    }

    @Override
    public @NotNull String getName() {
        return "Spring configuration property";
    }
}
