package dev.kerolos.intellij.springprops.nav;

import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiReferenceBase;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

final class SpringPropertyPsiReference extends PsiReferenceBase<PsiElement> {
    private final ResolvedPropertyReference reference;

    SpringPropertyPsiReference(@NotNull PsiElement element, @NotNull ResolvedPropertyReference reference) {
        super(element, reference.range(), false);
        this.reference = reference;
    }

    @Override
    public @Nullable PsiElement resolve() {
        return reference.target();
    }

    @Override
    public @NotNull Object @NonNull [] getVariants() {
        return EMPTY_ARRAY;
    }

    @Override
    public @NotNull TextRange getRangeInElement() {
        return reference.range();
    }
}
