package dev.kerolos.intellij.springprops.nav;

import java.util.List;

import com.intellij.lang.properties.IProperty;
import com.intellij.lang.properties.PropertiesFileType;
import com.intellij.lang.properties.psi.PropertiesFile;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.search.FileTypeIndex;
import com.intellij.psi.search.GlobalSearchScope;

/** Indexes keys from {@code .properties} files for reverse navigation. */
public final class PropertiesConfigPropertySource implements ConfigPropertySource {
    @Override
    public void collect(Project project, GlobalSearchScope scope, List<ConfigEntry> sink) {
        PsiManager psiManager = PsiManager.getInstance(project);
        for (VirtualFile file : FileTypeIndex.getFiles(PropertiesFileType.INSTANCE, scope)) {
            PsiFile psiFile = psiManager.findFile(file);
            if (!(psiFile instanceof PropertiesFile propertiesFile)) {
                continue;
            }

            for (IProperty property : propertiesFile.getProperties()) {
                String key = property.getKey();
                if (key == null || key.isBlank()) {
                    continue;
                }

                String relaxed = SpringConfigKeyPaths.relaxed(key);
                PsiElement target = property.getPsiElement();
                if (!relaxed.isEmpty()) {
                    sink.add(new ConfigEntry(relaxed, target));
                }
            }
        }
    }
}
