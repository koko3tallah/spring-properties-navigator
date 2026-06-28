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
import com.intellij.psi.PsiArrayType;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiClassType;
import com.intellij.psi.PsiField;
import com.intellij.psi.PsiLiteralExpression;
import com.intellij.psi.PsiMethod;
import com.intellij.psi.PsiModifier;
import com.intellij.psi.PsiParameter;
import com.intellij.psi.PsiPrimitiveType;
import com.intellij.psi.PsiRecordComponent;
import com.intellij.psi.PsiSubstitutor;
import com.intellij.psi.PsiType;
import com.intellij.psi.PsiTypes;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.search.searches.AnnotatedElementsSearch;
import com.intellij.psi.util.CachedValueProvider;
import com.intellij.psi.util.CachedValuesManager;
import com.intellij.psi.util.PsiModificationTracker;

final class ConfigurationPropertiesResolver {
    private static final String CONFIGURATION_PROPERTIES_ANNOTATION =
        "org.springframework.boot.context.properties.ConfigurationProperties";

    private ConfigurationPropertiesResolver() {
    }

    static List<ResolvedPropertyReference> resolve(
        Project project,
        List<PropertyKeySegment> keySegments
    ) {
        ConfigurationPropertiesRoot root = findBestRoot(project, keySegments);
        if (root == null) {
            return List.of();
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

        PsiClass currentClass = root.psiClass();
        for (int i = root.segmentCount(); i < keySegments.size() && currentClass != null; i++) {
            PropertyKeySegment segment = keySegments.get(i);
            BindableMember member = findBindableMember(currentClass, segment.relaxedName());
            if (member == null) {
                break;
            }

            references.add(new ResolvedPropertyReference(
                new TextRange(segment.startOffset(), segment.endOffset()),
                member.target()
            ));

            currentClass = resolveBindableClass(member.valueType());
        }

        return references;
    }

    /**
     * All navigable references for a key, with ranges zero-based relative to the key start. {@code @Value}
     * usages are added only when the structured model does not already resolve the full key.
     */
    static List<ResolvedPropertyReference> resolveReferences(Project project, String key) {
        List<PropertyKeySegment> segments = PropertyKeyParser.parse(key);
        if (segments.isEmpty()) {
            return List.of();
        }

        List<ResolvedPropertyReference> references = new ArrayList<>(resolve(project, segments));
        if (!coversLastSegment(references, segments)) {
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
        PsiType unwrappedType = unwrapContainerType(type);
        if (!(unwrappedType instanceof PsiClassType classType)) {
            return null;
        }

        PsiClass resolvedClass = classType.resolve();
        if (resolvedClass == null || isTerminalType(resolvedClass)) {
            return null;
        }

        return resolvedClass;
    }

    private static @Nullable PsiType unwrapContainerType(@Nullable PsiType type) {
        if (type == null || type instanceof PsiPrimitiveType) {
            return null;
        }

        if (type instanceof PsiArrayType arrayType) {
            return arrayType.getComponentType();
        }

        if (!(type instanceof PsiClassType classType)) {
            return type;
        }

        PsiClassType.ClassResolveResult resolveResult = classType.resolveGenerics();
        PsiClass resolvedClass = resolveResult.getElement();
        if (resolvedClass == null) {
            return type;
        }

        String qualifiedName = resolvedClass.getQualifiedName();
        PsiType[] parameters = classType.getParameters();
        if (qualifiedName == null || parameters.length == 0) {
            return type;
        }

        if (isCollectionType(qualifiedName) || isOptionalType(qualifiedName)) {
            return substitute(parameters[0], resolveResult.getSubstitutor());
        }

        if (isMapType(qualifiedName) && parameters.length >= 2) {
            return substitute(parameters[1], resolveResult.getSubstitutor());
        }

        return type;
    }

    private static PsiType substitute(PsiType type, PsiSubstitutor substitutor) {
        PsiType substituted = substitutor.substitute(type);
        return substituted != null ? substituted : type;
    }

    private static boolean isCollectionType(String qualifiedName) {
        return qualifiedName.equals("java.lang.Iterable")
            || qualifiedName.equals("java.util.Collection")
            || qualifiedName.equals("java.util.List")
            || qualifiedName.equals("java.util.Set")
            || qualifiedName.equals("java.util.Queue")
            || qualifiedName.equals("java.util.Deque");
    }

    private static boolean isMapType(String qualifiedName) {
        return qualifiedName.equals("java.util.Map")
            || qualifiedName.equals("java.util.SortedMap")
            || qualifiedName.equals("java.util.NavigableMap")
            || qualifiedName.equals("java.util.concurrent.ConcurrentMap");
    }

    private static boolean isOptionalType(String qualifiedName) {
        return qualifiedName.equals("java.util.Optional");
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
