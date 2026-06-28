package dev.kerolos.intellij.springprops.nav;

import com.intellij.codeInsight.daemon.impl.HighlightInfo;
import com.intellij.codeInsight.daemon.impl.HighlightInfoFilter;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.yaml.psi.YAMLFile;
import org.jetbrains.yaml.psi.YAMLKeyValue;

/** Hides Spring Boot's unresolved-property highlight in YAML files for keys this plugin resolves. */
public final class SpringYamlHighlightInfoFilter implements HighlightInfoFilter {
    private static final String UNRESOLVED_CONFIGURATION_PROPERTY_PREFIX =
        "Cannot resolve configuration property";

    @Override
    public boolean accept(@NotNull HighlightInfo highlightInfo, PsiFile file) {
        if (!(file instanceof YAMLFile)
            || !SpringPropertiesNavigatorSettings.getInstance().isSuppressUnresolvedWarnings()
            || !isUnresolvedConfigurationProperty(highlightInfo)) {
            return true;
        }

        YAMLKeyValue keyValue = keyValueAt(file, highlightInfo.getStartOffset(), highlightInfo.getEndOffset());
        if (keyValue == null) {
            return true;
        }

        YamlKeyPath path = YamlKeyPath.of(keyValue);
        if (path == null) {
            return true;
        }

        return !ConfigurationPropertiesResolver.resolvesWholeKey(keyValue.getProject(), path.canonicalKey());
    }

    private static boolean isUnresolvedConfigurationProperty(HighlightInfo highlightInfo) {
        String description = highlightInfo.getDescription();
        if (description != null && description.startsWith(UNRESOLVED_CONFIGURATION_PROPERTY_PREFIX)) {
            return true;
        }

        String toolTip = highlightInfo.getToolTip();
        return toolTip != null && toolTip.contains(UNRESOLVED_CONFIGURATION_PROPERTY_PREFIX);
    }

    private static YAMLKeyValue keyValueAt(PsiFile file, int startOffset, int endOffset) {
        YAMLKeyValue keyValue = keyValue(file.findElementAt(Math.max(0, startOffset)));
        if (keyValue != null) {
            return keyValue;
        }

        if (endOffset > startOffset) {
            return keyValue(file.findElementAt(Math.max(0, endOffset - 1)));
        }

        return null;
    }

    private static YAMLKeyValue keyValue(PsiElement element) {
        return element == null ? null : PsiTreeUtil.getParentOfType(element, YAMLKeyValue.class, false);
    }
}
