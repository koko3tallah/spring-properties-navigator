package dev.kerolos.intellij.springprops.nav;

import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;

record ResolvedPropertyReference(TextRange range, PsiElement target) {
}
