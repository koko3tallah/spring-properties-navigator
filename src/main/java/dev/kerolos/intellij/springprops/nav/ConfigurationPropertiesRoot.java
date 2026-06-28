package dev.kerolos.intellij.springprops.nav;

import com.intellij.psi.PsiClass;

import java.util.List;

record ConfigurationPropertiesRoot(String prefix, List<PropertyKeySegment> prefixSegments, PsiClass psiClass) {
    int segmentCount() {
        return prefixSegments.size();
    }
}
