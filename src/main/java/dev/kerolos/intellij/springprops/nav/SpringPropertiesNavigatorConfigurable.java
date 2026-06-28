package dev.kerolos.intellij.springprops.nav;

import javax.swing.JComponent;
import javax.swing.JPanel;

import com.intellij.openapi.options.Configurable;
import com.intellij.ui.components.JBCheckBox;
import com.intellij.util.ui.FormBuilder;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.Nullable;

/** Settings page under {@code Settings | Tools | Spring Properties Navigator}. */
public final class SpringPropertiesNavigatorConfigurable implements Configurable {
    private JBCheckBox suppressUnresolvedWarnings;
    private JBCheckBox showGutterIcons;
    private JPanel panel;

    @Override
    public @Nls(capitalization = Nls.Capitalization.Title) String getDisplayName() {
        return "Spring Properties Navigator";
    }

    @Override
    public @Nullable JComponent createComponent() {
        suppressUnresolvedWarnings = new JBCheckBox(
            "Hide \"Cannot resolve configuration property\" warnings for keys this plugin resolves");
        showGutterIcons = new JBCheckBox(
            "Show gutter icons on Java members that navigate to configuration files");

        panel = FormBuilder.createFormBuilder()
            .addComponent(suppressUnresolvedWarnings)
            .addComponent(showGutterIcons)
            .addComponentFillVertically(new JPanel(), 0)
            .getPanel();
        return panel;
    }

    @Override
    public boolean isModified() {
        SpringPropertiesNavigatorSettings settings = SpringPropertiesNavigatorSettings.getInstance();
        return suppressUnresolvedWarnings.isSelected() != settings.isSuppressUnresolvedWarnings()
            || showGutterIcons.isSelected() != settings.isShowGutterIcons();
    }

    @Override
    public void apply() {
        SpringPropertiesNavigatorSettings settings = SpringPropertiesNavigatorSettings.getInstance();
        settings.setSuppressUnresolvedWarnings(suppressUnresolvedWarnings.isSelected());
        settings.setShowGutterIcons(showGutterIcons.isSelected());
        // Open editors re-highlight on the next analysis pass after the dialog closes.
    }

    @Override
    public void reset() {
        SpringPropertiesNavigatorSettings settings = SpringPropertiesNavigatorSettings.getInstance();
        suppressUnresolvedWarnings.setSelected(settings.isSuppressUnresolvedWarnings());
        showGutterIcons.setSelected(settings.isShowGutterIcons());
    }

    @Override
    public void disposeUIResources() {
        suppressUnresolvedWarnings = null;
        showGutterIcons = null;
        panel = null;
    }
}
