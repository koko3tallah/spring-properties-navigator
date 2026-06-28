package dev.kerolos.intellij.springprops.nav;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;

import com.intellij.openapi.project.DumbService;
import com.intellij.openapi.project.IndexNotReadyException;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.util.CachedValueProvider;
import com.intellij.psi.util.CachedValuesManager;
import com.intellij.psi.util.PsiModificationTracker;

/**
 * Project-wide cached index of configuration keys from all {@link ConfigPropertySource}s, keyed by relaxed path
 * in a {@link NavigableMap} so both exact and prefix (descendant) lookups are efficient.
 */
final class SpringConfigPropertyIndex {
    private final NavigableMap<String, List<ConfigEntry>> entriesByPath;

    private SpringConfigPropertyIndex(NavigableMap<String, List<ConfigEntry>> entriesByPath) {
        this.entriesByPath = entriesByPath;
    }

    static SpringConfigPropertyIndex getInstance(Project project) {
        return CachedValuesManager.getManager(project).getCachedValue(project, () ->
            CachedValueProvider.Result.create(
                build(project),
                PsiModificationTracker.MODIFICATION_COUNT,
                DumbService.getInstance(project).getModificationTracker()
            )
        );
    }

    /** Navigation targets whose relaxed path equals {@code relaxedKey} or is a descendant of it. */
    List<PsiElement> targetsUnder(String relaxedKey) {
        if (relaxedKey == null || relaxedKey.isEmpty() || entriesByPath.isEmpty()) {
            return List.of();
        }

        Set<PsiElement> targets = new LinkedHashSet<>();
        collectTargets(entriesByPath.get(relaxedKey), targets);

        // '/' is the character immediately after '.', so the half-open range [relaxedKey + '.', relaxedKey + '/')
        // contains exactly the descendant keys "relaxedKey.<...>" and excludes siblings such as "relaxedKey2".
        String from = relaxedKey + '.';
        String to = relaxedKey + '/';
        for (List<ConfigEntry> entries : entriesByPath.subMap(from, true, to, false).values()) {
            collectTargets(entries, targets);
        }

        return targets.isEmpty() ? List.of() : new ArrayList<>(targets);
    }

    /** Navigation targets whose relaxed path equals {@code relaxedKey} exactly. */
    List<PsiElement> targetsFor(String relaxedKey) {
        if (relaxedKey == null || relaxedKey.isEmpty()) {
            return List.of();
        }

        Set<PsiElement> targets = new LinkedHashSet<>();
        collectTargets(entriesByPath.get(relaxedKey), targets);
        return targets.isEmpty() ? List.of() : new ArrayList<>(targets);
    }

    private static void collectTargets(List<ConfigEntry> entries, Set<PsiElement> sink) {
        if (entries == null) {
            return;
        }
        for (ConfigEntry entry : entries) {
            if (entry.target() != null && entry.target().isValid()) {
                sink.add(entry.target());
            }
        }
    }

    private static SpringConfigPropertyIndex build(Project project) {
        GlobalSearchScope scope = GlobalSearchScope.projectScope(project);
        List<ConfigEntry> collected = new ArrayList<>();
        for (ConfigPropertySource source : ConfigPropertySource.EP_NAME.getExtensionList()) {
            try {
                source.collect(project, scope, collected);
            } catch (IndexNotReadyException ignored) {
                // Indexes are not ready yet; the cached value will be invalidated and rebuilt in smart mode.
            }
        }

        NavigableMap<String, List<ConfigEntry>> byPath = new TreeMap<>();
        for (ConfigEntry entry : collected) {
            String path = entry.relaxedPath();
            if (path != null && !path.isEmpty()) {
                byPath.computeIfAbsent(path, key -> new ArrayList<>()).add(entry);
            }
        }

        return new SpringConfigPropertyIndex(byPath);
    }
}
