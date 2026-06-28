package dev.kerolos.intellij.springprops.nav;

import java.util.ArrayList;
import java.util.List;

import com.intellij.openapi.util.TextRange;
import com.intellij.patterns.PlatformPatterns;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiReference;
import com.intellij.psi.PsiReferenceContributor;
import com.intellij.psi.PsiReferenceProvider;
import com.intellij.psi.PsiReferenceRegistrar;
import com.intellij.util.ProcessingContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.yaml.psi.YAMLKeyValue;

/** Attaches navigation references to YAML configuration keys, mirroring the {@code .properties} contributor. */
public final class SpringYamlReferenceContributor extends PsiReferenceContributor {
    @Override
    public void registerReferenceProviders(@NotNull PsiReferenceRegistrar registrar) {
        registrar.registerReferenceProvider(
            PlatformPatterns.psiElement(YAMLKeyValue.class),
            new PsiReferenceProvider() {
                @Override
                public PsiReference @NotNull [] getReferencesByElement(
                    @NotNull PsiElement element,
                    @NotNull ProcessingContext context
                ) {
                    if (!(element instanceof YAMLKeyValue keyValue)) {
                        return PsiReference.EMPTY_ARRAY;
                    }

                    YamlKeyPath path = YamlKeyPath.of(keyValue);
                    if (path == null) {
                        return PsiReference.EMPTY_ARRAY;
                    }

                    String canonicalKey = path.canonicalKey();
                    if (canonicalKey.isBlank() || canonicalKey.indexOf('$') >= 0) {
                        return PsiReference.EMPTY_ARRAY;
                    }

                    List<ResolvedPropertyReference> resolved =
                        ConfigurationPropertiesResolver.resolveReferences(keyValue.getProject(), canonicalKey);
                    if (resolved.isEmpty()) {
                        return PsiReference.EMPTY_ARRAY;
                    }

                    List<PsiReference> references = new ArrayList<>();
                    for (ResolvedPropertyReference reference : resolved) {
                        TextRange local = clipToLeaf(reference.range(), path);
                        if (local != null) {
                            references.add(new SpringPropertyPsiReference(
                                keyValue,
                                new ResolvedPropertyReference(local, reference.target())
                            ));
                        }
                    }

                    return references.isEmpty()
                        ? PsiReference.EMPTY_ARRAY
                        : references.toArray(PsiReference.EMPTY_ARRAY);
                }
            }
        );
    }

    // Keep only the part of a resolved range that this key's own text covers (ancestor segments belong to their
    // own elements), translated to an element-relative range; null when nothing overlaps.
    private static TextRange clipToLeaf(TextRange range, YamlKeyPath path) {
        int start = Math.max(range.getStartOffset(), path.leafStart());
        int end = Math.min(range.getEndOffset(), path.leafEnd());
        if (start >= end) {
            return null;
        }

        return new TextRange(path.toElementOffset(start), path.toElementOffset(end));
    }
}
