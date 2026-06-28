# Changelog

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
