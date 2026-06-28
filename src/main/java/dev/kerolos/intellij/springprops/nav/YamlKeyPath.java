package dev.kerolos.intellij.springprops.nav;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.intellij.psi.PsiElement;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.yaml.psi.YAMLKeyValue;

/**
 * The canonical dotted key for a YAML {@link YAMLKeyValue}, rebuilt by joining ancestor key fragments. Sequence
 * levels contribute no fragment because the resolver unwraps the collection element type as it descends. The
 * leaf offsets let callers map a range in canonical-key space back onto the key element, accounting for the
 * opening quote of a quoted key.
 */
record YamlKeyPath(String canonicalKey, int leafStart, int leafLength, int leafOffsetInElement) {

    static @Nullable YamlKeyPath of(YAMLKeyValue keyValue) {
        String leafText = keyValue.getKeyText();
        if (leafText.isEmpty()) {
            return null;
        }

        PsiElement key = keyValue.getKey();
        if (key == null) {
            return null;
        }

        int leafOffsetInKey = key.getText().indexOf(leafText);
        if (leafOffsetInKey < 0) {
            return null;
        }
        int leafOffsetInElement = key.getStartOffsetInParent() + leafOffsetInKey;

        List<String> fragments = new ArrayList<>();
        YAMLKeyValue current = keyValue;
        while (current != null) {
            String fragment = current.getKeyText();
            if (fragment.isEmpty()) {
                return null;
            }
            fragments.add(fragment);
            current = PsiTreeUtil.getParentOfType(current, YAMLKeyValue.class);
        }
        Collections.reverse(fragments);

        String canonicalKey = String.join(".", fragments);
        int leafStart = canonicalKey.length() - leafText.length();
        return new YamlKeyPath(canonicalKey, leafStart, leafText.length(), leafOffsetInElement);
    }

    int toElementOffset(int canonicalOffset) {
        return leafOffsetInElement + (canonicalOffset - leafStart);
    }

    int leafEnd() {
        return leafStart + leafLength;
    }
}
