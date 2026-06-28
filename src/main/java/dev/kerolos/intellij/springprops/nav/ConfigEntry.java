package dev.kerolos.intellij.springprops.nav;

import com.intellij.psi.PsiElement;

/** A configuration key occurrence in a config file: its relaxed path and the element to navigate to. */
public record ConfigEntry(String relaxedPath, PsiElement target) {
}
