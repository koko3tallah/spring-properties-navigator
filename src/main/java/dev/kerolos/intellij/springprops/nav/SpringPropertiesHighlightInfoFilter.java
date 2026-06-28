package dev.kerolos.intellij.springprops.nav;

import com.intellij.codeInsight.daemon.impl.HighlightInfo;
import com.intellij.codeInsight.daemon.impl.HighlightInfoFilter;
import com.intellij.lang.properties.psi.Property;
import com.intellij.lang.properties.psi.impl.PropertyKeyImpl;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;

public final class SpringPropertiesHighlightInfoFilter implements HighlightInfoFilter {
    private static final String UNRESOLVED_CONFIGURATION_PROPERTY_PREFIX =
        "Cannot resolve configuration property";

    @Override
    public boolean accept(@NotNull HighlightInfo highlightInfo, PsiFile file) {
        if (file == null
            || !SpringPropertiesNavigatorSettings.getInstance().isSuppressUnresolvedWarnings()
            || !isUnresolvedConfigurationProperty(highlightInfo)) {
            return true;
        }

        PropertyKeyImpl keyElement = keyElementAt(file, highlightInfo.getStartOffset(), highlightInfo.getEndOffset());
        if (keyElement == null) {
            return true;
        }

        return !ConfigurationPropertiesResolver.resolvesWholeKey(keyElement.getProject(), keyElement.getText());
    }

    private static boolean isUnresolvedConfigurationProperty(HighlightInfo highlightInfo) {
        String description = highlightInfo.getDescription();
        if (description != null && description.startsWith(UNRESOLVED_CONFIGURATION_PROPERTY_PREFIX)) {
            return true;
        }

        String toolTip = highlightInfo.getToolTip();
        return toolTip != null && toolTip.contains(UNRESOLVED_CONFIGURATION_PROPERTY_PREFIX);
    }

    private static PropertyKeyImpl keyElementAt(PsiFile file, int startOffset, int endOffset) {
        PsiElement element = file.findElementAt(Math.max(0, startOffset));
        PropertyKeyImpl keyElement = keyElement(element);
        if (keyElement != null) {
            return keyElement;
        }

        if (endOffset > startOffset) {
            element = file.findElementAt(Math.max(0, endOffset - 1));
            return keyElement(element);
        }

        return null;
    }

    private static PropertyKeyImpl keyElement(PsiElement element) {
        if (element == null) {
            return null;
        }

        if (element instanceof PropertyKeyImpl propertyKey) {
            return propertyKey;
        }

        PropertyKeyImpl keyParent = PsiTreeUtil.getParentOfType(element, PropertyKeyImpl.class, false);
        if (keyParent != null) {
            return keyParent;
        }

        Property property = PsiTreeUtil.getParentOfType(element, Property.class, false);
        return property == null ? null : PsiTreeUtil.findChildOfType(property, PropertyKeyImpl.class);
    }
}
