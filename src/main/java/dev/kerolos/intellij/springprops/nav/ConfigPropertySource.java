package dev.kerolos.intellij.springprops.nav;

import java.util.List;

import com.intellij.openapi.extensions.ExtensionPointName;
import com.intellij.openapi.project.Project;
import com.intellij.psi.search.GlobalSearchScope;

/**
 * Pluggable provider of configuration-key occurrences for one file format. The extension point lets the optional
 * YAML module contribute keys without the core ever referencing YAML PSI classes.
 */
public interface ConfigPropertySource {
    ExtensionPointName<ConfigPropertySource> EP_NAME =
        ExtensionPointName.create("dev.kerolos.spring-properties-navigator.configPropertySource");

    /** Appends a {@link ConfigEntry} for each key in {@code scope}; called within a read action. */
    void collect(Project project, GlobalSearchScope scope, List<ConfigEntry> sink);
}
