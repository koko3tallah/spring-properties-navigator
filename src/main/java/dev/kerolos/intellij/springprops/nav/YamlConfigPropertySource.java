package dev.kerolos.intellij.springprops.nav;

import java.util.List;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.search.FileTypeIndex;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.yaml.YAMLFileType;
import org.jetbrains.yaml.psi.YAMLFile;
import org.jetbrains.yaml.psi.YAMLKeyValue;

/** Indexes keys from YAML files for reverse navigation; registered only when the YAML plugin is present. */
public final class YamlConfigPropertySource implements ConfigPropertySource {
    @Override
    public void collect(Project project, GlobalSearchScope scope, List<ConfigEntry> sink) {
        PsiManager psiManager = PsiManager.getInstance(project);
        for (VirtualFile file : FileTypeIndex.getFiles(YAMLFileType.YML, scope)) {
            PsiFile psiFile = psiManager.findFile(file);
            if (!(psiFile instanceof YAMLFile yamlFile)) {
                continue;
            }

            for (YAMLKeyValue keyValue : PsiTreeUtil.findChildrenOfType(yamlFile, YAMLKeyValue.class)) {
                YamlKeyPath path = YamlKeyPath.of(keyValue);
                if (path == null) {
                    continue;
                }

                String relaxed = SpringConfigKeyPaths.relaxed(path.canonicalKey());
                if (!relaxed.isEmpty()) {
                    sink.add(new ConfigEntry(relaxed, keyValue));
                }
            }
        }
    }
}
