package dev.kerolos.intellij.springprops.nav;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.jetbrains.annotations.Nullable;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.JavaPsiFacade;
import com.intellij.psi.PsiAnnotation;
import com.intellij.psi.PsiAnnotationMemberValue;
import com.intellij.psi.CommonClassNames;
import com.intellij.psi.PsiArrayType;
import com.intellij.psi.PsiCapturedWildcardType;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiClassType;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiField;
import com.intellij.psi.PsiLiteralExpression;
import com.intellij.psi.PsiMethod;
import com.intellij.psi.PsiModifier;
import com.intellij.psi.PsiParameter;
import com.intellij.psi.PsiPrimitiveType;
import com.intellij.psi.PsiRecordComponent;
import com.intellij.psi.PsiType;
import com.intellij.psi.PsiTypes;
import com.intellij.psi.PsiWildcardType;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.search.searches.AnnotatedElementsSearch;
import com.intellij.psi.util.CachedValueProvider;
import com.intellij.psi.util.CachedValuesManager;
import com.intellij.psi.util.PsiModificationTracker;
import com.intellij.psi.util.PsiUtil;

final class ConfigurationPropertiesResolver {
    private static final String CONFIGURATION_PROPERTIES_ANNOTATION =
        "org.springframework.boot.context.properties.ConfigurationProperties";
    private static final String OPTIONAL = "java.util.Optional";

    // Bounds the walk through nested containers, so a self-referential type cannot loop forever.
    private static final int MAX_CONTAINER_DEPTH = 16;

    private ConfigurationPropertiesResolver() {
    }

    static List<ResolvedPropertyReference> resolve(
        Project project,
        List<PropertyKeySegment> keySegments
    ) {
        return resolveStructured(project, keySegments).references();
    }

    /**
     * @param endsInMapKey the last segment was taken as a map key, so it points at the map member rather than
     *                     at a member of its own
     */
    private record Resolution(List<ResolvedPropertyReference> references, boolean endsInMapKey) {
        private static final Resolution NONE = new Resolution(List.of(), false);
    }

    private static Resolution resolveStructured(Project project, List<PropertyKeySegment> keySegments) {
        ConfigurationPropertiesRoot root = findBestRoot(project, keySegments);
        if (root == null) {
            return Resolution.NONE;
        }

        List<ResolvedPropertyReference> references = new ArrayList<>();
        PropertyKeySegment firstPrefixSegment = keySegments.getFirst();
        PropertyKeySegment lastPrefixSegment = keySegments.get(root.segmentCount() - 1);
        references.add(new ResolvedPropertyReference(
            new TextRange(
                firstPrefixSegment.startOffset(),
                lastPrefixSegment.endOffset()
            ),
            root.psiClass()
        ));

        Binding binding = Binding.ofClass(root.psiClass());
        boolean endsInMapKey = false;
        for (int i = root.segmentCount(); i < keySegments.size(); i++) {
            PropertyKeySegment segment = keySegments.get(i);
            TextRange range = new TextRange(segment.startOffset(), segment.endOffset());

            PsiElement mapMember = binding.mapMember();
            endsInMapKey = mapMember != null;
            if (mapMember != null) {
                // The segment is a key of the map that mapMember declares, so it navigates to that member.
                references.add(new ResolvedPropertyReference(range, mapMember));
                if (binding.keyTakesRest()) {
                    addBracketKeyReferences(segment, mapMember, references);
                } else {
                    binding = descend(mapMember, binding.mapValueType(), segment.brackets(), references);
                }
                continue;
            }

            PsiClass currentClass = binding.bindableClass();
            if (currentClass == null) {
                break;
            }

            BindableMember member = findBindableMember(currentClass, segment.relaxedName());
            if (member == null) {
                break;
            }

            references.add(new ResolvedPropertyReference(range, member.target()));
            binding = descend(member.target(), member.valueType(), segment.brackets(), references);
        }

        return new Resolution(references, endsInMapKey);
    }

    // Inside a scalar map's key, a quoted part such as "[a.b]" is still key text; an index is not.
    private static void addBracketKeyReferences(
        PropertyKeySegment segment,
        PsiElement mapMember,
        List<ResolvedPropertyReference> references
    ) {
        for (PropertyKeySegment.BracketKey key : segment.brackets()) {
            if (!key.isIndex()) {
                references.add(new ResolvedPropertyReference(
                    new TextRange(key.startOffset(), key.endOffset()),
                    mapMember
                ));
            }
        }
    }

    /**
     * What the next key segment binds against: a member of {@code bindableClass}, or a key of the map declared
     * by {@code mapMember}. When neither is set the path ends here.
     *
     * @param keyTakesRest the map holds scalar values, so every remaining segment is part of the key, the way
     *                     Spring binds {@code labels.a.b=x} into a {@code Map<String, String>} as key {@code a.b}
     */
    private record Binding(
        @Nullable PsiClass bindableClass,
        @Nullable PsiElement mapMember,
        @Nullable PsiType mapValueType,
        boolean keyTakesRest
    ) {
        private static final Binding NONE = new Binding(null, null, null, false);

        static Binding ofClass(@Nullable PsiClass psiClass) {
            return psiClass == null ? NONE : new Binding(psiClass, null, null, false);
        }

        static Binding ofMapKey(PsiElement mapMember, PsiType valueType, boolean keyTakesRest) {
            return new Binding(null, mapMember, valueType, keyTakesRest);
        }
    }

    /**
     * Walks from a member's declared type to what the next segment binds against, unwrapping {@code Optional},
     * arrays, collections and maps on the way. A collection needs no index (a YAML sequence contributes no
     * segment); a map needs a key, taken from {@code brackets} when present ({@code regions[eu]}) and
     * otherwise from the next segment ({@code regions.eu}). A bracketed map key navigates to {@code member}.
     */
    private static Binding descend(
        PsiElement member,
        @Nullable PsiType type,
        List<PropertyKeySegment.BracketKey> brackets,
        List<ResolvedPropertyReference> references
    ) {
        PsiType current = type;
        int nextBracket = 0;
        for (int depth = 0; depth < MAX_CONTAINER_DEPTH; depth++) {
            PsiType unwrapped = unwrapValueWrapper(current);
            if (unwrapped != null) {
                current = unwrapped;
                continue;
            }

            // Spring's Binder also tries Map before Collection.
            PsiType mapValueType = mapValueType(current);
            if (mapValueType != null) {
                boolean keyTakesRest = isScalarValue(mapValueType);
                if (nextBracket == brackets.size()) {
                    return Binding.ofMapKey(member, mapValueType, keyTakesRest);
                }

                PropertyKeySegment.BracketKey key = brackets.get(nextBracket++);
                references.add(new ResolvedPropertyReference(
                    new TextRange(key.startOffset(), key.endOffset()),
                    member
                ));
                if (keyTakesRest) {
                    // labels[a].b binds as the single key a.b, so what follows is still part of the key.
                    return Binding.ofMapKey(member, mapValueType, true);
                }
                current = mapValueType;
                continue;
            }

            PsiType elementType = collectionElementType(current);
            if (elementType == null) {
                return Binding.ofClass(resolveBindableClass(current));
            }
            if (nextBracket < brackets.size() && brackets.get(nextBracket).isIndex()) {
                nextBracket++;
            }
            current = elementType;
        }

        return Binding.NONE;
    }

    /**
     * All navigable references for a key, with ranges zero-based relative to the key start. {@code @Value}
     * usages are added when the structured model does not resolve the full key, and also when the key ends in
     * a map key: that segment only points at the map member, so an exact {@code @Value} usage stays reachable.
     */
    static List<ResolvedPropertyReference> resolveReferences(Project project, String key) {
        List<PropertyKeySegment> segments = PropertyKeyParser.parse(key);
        if (segments.isEmpty()) {
            return List.of();
        }

        Resolution resolution = resolveStructured(project, segments);
        List<ResolvedPropertyReference> references = new ArrayList<>(resolution.references());
        if (resolution.endsInMapKey() || !coversLastSegment(references, segments)) {
            references.addAll(ValuePropertyResolver.resolve(project, key));
        }

        return references;
    }

    static boolean resolvesWholeKey(Project project, String key) {
        return resolvesConfigurationPropertiesWholeKey(project, key)
            || ValuePropertyResolver.hasUsage(project, key);
    }

    private static boolean coversLastSegment(
        List<ResolvedPropertyReference> references,
        List<PropertyKeySegment> segments
    ) {
        PropertyKeySegment lastSegment = segments.getLast();
        TextRange lastSegmentRange = new TextRange(lastSegment.startOffset(), lastSegment.endOffset());
        return references.stream().anyMatch(reference -> reference.range().equals(lastSegmentRange));
    }

    static boolean resolvesConfigurationPropertiesWholeKey(Project project, String key) {
        List<PropertyKeySegment> segments = PropertyKeyParser.parse(key);
        if (segments.isEmpty()) {
            return false;
        }

        return coversLastSegment(resolve(project, segments), segments);
    }

    private static @Nullable ConfigurationPropertiesRoot findBestRoot(
        Project project,
        List<PropertyKeySegment> keySegments
    ) {
        return roots(project).stream()
            .filter(root -> rootMatches(root, keySegments))
            .max(Comparator.comparingInt(ConfigurationPropertiesRoot::segmentCount))
            .orElse(null);
    }

    private static boolean rootMatches(ConfigurationPropertiesRoot root, List<PropertyKeySegment> keySegments) {
        if (root.segmentCount() > keySegments.size()) {
            return false;
        }

        for (int i = 0; i < root.segmentCount(); i++) {
            String rootPart = root.prefixSegments().get(i).relaxedName();
            String keyPart = keySegments.get(i).relaxedName();
            if (!rootPart.equals(keyPart)) {
                return false;
            }
        }

        return true;
    }

    private static List<ConfigurationPropertiesRoot> roots(Project project) {
        return CachedValuesManager.getManager(project).getCachedValue(project, () ->
            CachedValueProvider.Result.create(loadRoots(project), PsiModificationTracker.MODIFICATION_COUNT)
        );
    }

    private static List<ConfigurationPropertiesRoot> loadRoots(Project project) {
        GlobalSearchScope scope = GlobalSearchScope.allScope(project);
        PsiClass annotationClass = JavaPsiFacade.getInstance(project)
            .findClass(CONFIGURATION_PROPERTIES_ANNOTATION, scope);
        if (annotationClass == null) {
            return List.of();
        }

        Collection<PsiClass> annotatedClasses =
            AnnotatedElementsSearch.searchPsiClasses(annotationClass, scope).findAll();
        List<ConfigurationPropertiesRoot> roots = new ArrayList<>();

        for (PsiClass psiClass : annotatedClasses) {
            String prefix = configurationPrefix(psiClass);
            if (prefix == null || prefix.isBlank()) {
                continue;
            }

            List<PropertyKeySegment> prefixSegments = PropertyKeyParser.parse(prefix);
            if (!prefixSegments.isEmpty()) {
                roots.add(new ConfigurationPropertiesRoot(prefix, prefixSegments, psiClass));
            }
        }

        return roots;
    }

    static @Nullable String configurationPrefix(PsiClass psiClass) {
        PsiAnnotation annotation = psiClass.getAnnotation(CONFIGURATION_PROPERTIES_ANNOTATION);
        if (annotation == null) {
            return null;
        }

        String prefix = stringAttribute(annotation, "prefix");
        if (prefix != null && !prefix.isBlank()) {
            return prefix;
        }

        return stringAttribute(annotation, "value");
    }

    private static @Nullable String stringAttribute(PsiAnnotation annotation, String name) {
        PsiAnnotationMemberValue value = annotation.findDeclaredAttributeValue(name);
        if (value instanceof PsiLiteralExpression literal && literal.getValue() instanceof String stringValue) {
            return stringValue;
        }

        return null;
    }

    private static @Nullable BindableMember findBindableMember(PsiClass psiClass, String relaxedName) {
        for (PsiField field : psiClass.getAllFields()) {
            if (RelaxedNames.normalize(field.getName()).equals(relaxedName)) {
                return new BindableMember(field, field.getType());
            }
        }

        for (PsiRecordComponent component : psiClass.getRecordComponents()) {
            if (RelaxedNames.normalize(component.getName()).equals(relaxedName)) {
                return new BindableMember(component, component.getType());
            }
        }

        for (PsiMethod method : psiClass.getAllMethods()) {
            String propertyName = setterPropertyName(method);
            if (propertyName != null && RelaxedNames.normalize(propertyName).equals(relaxedName)) {
                PsiParameter parameter = method.getParameterList().getParameters()[0];
                return new BindableMember(method, parameter.getType());
            }
        }

        for (PsiMethod method : psiClass.getAllMethods()) {
            String propertyName = getterPropertyName(method);
            if (propertyName != null && RelaxedNames.normalize(propertyName).equals(relaxedName)) {
                return new BindableMember(method, method.getReturnType());
            }
        }

        return null;
    }

    private static @Nullable String setterPropertyName(PsiMethod method) {
        String name = method.getName();
        if (!name.startsWith("set") || name.length() <= 3 || method.getParameterList().getParametersCount() != 1) {
            return null;
        }
        if (method.hasModifierProperty(PsiModifier.STATIC)) {
            return null;
        }
        return decapitalize(name.substring(3));
    }

    private static @Nullable String getterPropertyName(PsiMethod method) {
        String name = method.getName();
        if (method.hasModifierProperty(PsiModifier.STATIC) || method.getParameterList().getParametersCount() != 0) {
            return null;
        }
        if (name.startsWith("get") && name.length() > 3 && method.getReturnType() != PsiTypes.voidType()) {
            return decapitalize(name.substring(3));
        }
        if (name.startsWith("is") && name.length() > 2 && PsiTypes.booleanType().equals(method.getReturnType())) {
            return decapitalize(name.substring(2));
        }
        return null;
    }

    private static String decapitalize(String value) {
        if (value.length() >= 2
            && Character.isUpperCase(value.charAt(0))
            && Character.isUpperCase(value.charAt(1))) {
            return value;
        }

        return value.substring(0, 1).toLowerCase(Locale.ROOT) + value.substring(1);
    }

    private static @Nullable PsiClass resolveBindableClass(@Nullable PsiType type) {
        if (!(type instanceof PsiClassType classType)) {
            return null;
        }

        PsiClass resolvedClass = classType.resolve();
        if (resolvedClass == null || isTerminalType(resolvedClass)) {
            return null;
        }

        return resolvedClass;
    }

    /** The type inside a wildcard or an {@code Optional}; null when {@code type} is neither. */
    private static @Nullable PsiType unwrapValueWrapper(@Nullable PsiType type) {
        if (type instanceof PsiWildcardType wildcardType) {
            return wildcardType.getExtendsBound();
        }
        if (type instanceof PsiCapturedWildcardType capturedType) {
            return capturedType.getUpperBound();
        }
        if (type instanceof PsiClassType classType) {
            PsiClass resolvedClass = classType.resolve();
            if (resolvedClass != null && OPTIONAL.equals(resolvedClass.getQualifiedName())) {
                return PsiUtil.substituteTypeParameter(type, OPTIONAL, 0, true);
            }
        }

        return null;
    }

    /**
     * The element type of an array or of any {@code java.util.Collection} (a raw one yields {@code Object});
     * null for other types. Like Spring, this leaves other {@code Iterable} classes alone: they bind as plain
     * objects. A member declared as {@code Iterable} itself is the one exception, kept from earlier versions.
     */
    private static @Nullable PsiType collectionElementType(@Nullable PsiType type) {
        if (type instanceof PsiArrayType arrayType) {
            return arrayType.getComponentType();
        }
        if (!(type instanceof PsiClassType classType)) {
            return null;
        }

        PsiClass resolvedClass = classType.resolve();
        String superClass = resolvedClass != null
            && CommonClassNames.JAVA_LANG_ITERABLE.equals(resolvedClass.getQualifiedName())
            ? CommonClassNames.JAVA_LANG_ITERABLE
            : CommonClassNames.JAVA_UTIL_COLLECTION;
        return PsiUtil.substituteTypeParameter(type, superClass, 0, true);
    }

    /** The value type of any {@code java.util.Map} (a raw one yields {@code Object}); null for other types. */
    private static @Nullable PsiType mapValueType(@Nullable PsiType type) {
        if (!(type instanceof PsiClassType)) {
            return null;
        }

        return PsiUtil.substituteTypeParameter(type, CommonClassNames.JAVA_UTIL_MAP, 1, true);
    }

    /**
     * Whether a map value type ends in a scalar once collections are unwrapped, so that the rest of the key
     * belongs to the map key. As in Spring's MapBinder, only {@code java.lang} types (which includes
     * {@code Object}, i.e. a free-form nested map) and enums count; a {@code Duration} or an unresolved class
     * does not. A nested map is not scalar either: its own keys are resolved one segment at a time.
     */
    private static boolean isScalarValue(PsiType valueType) {
        PsiType current = valueType;
        for (int depth = 0; depth < MAX_CONTAINER_DEPTH; depth++) {
            PsiType inner = unwrapValueWrapper(current);
            if (inner == null && mapValueType(current) == null) {
                inner = collectionElementType(current);
            }
            if (inner == null) {
                break;
            }
            current = inner;
        }

        if (current instanceof PsiPrimitiveType) {
            return true;
        }
        if (!(current instanceof PsiClassType classType) || mapValueType(current) != null) {
            return false;
        }

        PsiClass resolvedClass = classType.resolve();
        if (resolvedClass == null) {
            return false;
        }

        String qualifiedName = resolvedClass.getQualifiedName();
        return resolvedClass.isEnum() || (qualifiedName != null && qualifiedName.startsWith("java.lang."));
    }

    private static boolean isTerminalType(PsiClass psiClass) {
        String qualifiedName = psiClass.getQualifiedName();
        return qualifiedName == null
            || qualifiedName.startsWith("java.lang.")
            || qualifiedName.startsWith("java.time.")
            || qualifiedName.startsWith("java.math.")
            || qualifiedName.equals("java.util.UUID")
            || psiClass.isEnum();
    }
}
