package dev.kerolos.intellij.springprops.nav;

import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiType;

record BindableMember(PsiElement target, PsiType valueType) {
}
