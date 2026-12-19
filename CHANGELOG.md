# Changelog

## 1.1.0

- Map properties are navigable, the way lists already were. With `Map<String, Region> regions`, the keys
  `regions.eu.display-name`, `regions[eu].display-name`, `regions[eu.west].display-name` and the equivalent
  nested YAML (including the quoted `"[eu.west]"` form) all reach `Region.displayName`. The map key itself
  navigates to the `regions` member.
- For a map of scalars such as `Map<String, String> labels`, everything after `labels` is the key, dots
  included (`labels.team.owner`), which is how Spring binds it. Those keys used to be left unresolved, so the
  "Cannot resolve configuration property" warning stayed on them. Scalars are `java.lang` types (`Object`
  included) and enums, as in Spring's binder. If the same key is also injected with `@Value`, both targets
  are offered.
- A key under a map now has to name the map key first. `regions.display-name` used to jump straight to
  `Region.displayName`; it is now read as the map key `display-name`.
- Nested containers resolve: `Map<String, List<T>>`, `Map<String, Map<String, T>>`, `List<Map<String, T>>`,
  `List<List<T>>`, `Optional<List<T>>`.
- Collections and maps are recognized by supertype, so members declared as `HashMap`, `LinkedHashMap`,
  `ArrayList` and the like work, not only the `java.util` interfaces.
- Not covered yet: a dotted map key in front of a list index (`shelves.a.b[0].name` for a
  `Map<String, List<T>>`). Use `shelves[a.b][0].name`.
- The test suite runs against IntelliJ IDEA 2026.1.3 and 2026.3.2, locally and in CI. Building against 2026.3
  needs JDK 25; the plugin's own bytecode stays at Java 21.
- The release workflow runs the full build and tests before it publishes.

## 1.0.0

Initial release.

- Navigation from `.properties` and YAML (`application.yml` / `application.yaml`) keys to
  `@ConfigurationProperties` classes and bindable members (fields, record components, setters, getters).
- Navigation to matching `@Value("${...}")` usages.
- Reverse navigation: gutter icons on `@ConfigurationProperties` classes/members and `@Value("${...}")`
  injections jump to the `.properties` and YAML entries that set them.
- Spring relaxed names, such as `display-name` -> `displayName`.
- Indexed collection paths such as `items[0].display-name`, plus YAML sequences.
- Unwraps common value containers: arrays, `List<T>`, `Map<K,V>`, and `Optional<T>`.
- Suppresses Spring Boot unresolved-configuration-property warnings in `.properties` and YAML only when the
  plugin resolves the full key.
- `ConfigPropertySource` extension point so the configuration index is pluggable per file format; YAML support
  is wired through it and activates only when the bundled YAML plugin is present.
- Settings page (`Settings | Tools | Spring Properties Navigator`) to toggle warning suppression and gutter icons.
- Light and dark plugin logos.
- Unit and IDE test suite.
- MIT license.
