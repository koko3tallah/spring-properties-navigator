# Spring Properties Navigator

Spring Properties Navigator is an IntelliJ IDEA plugin that adds reliable, bidirectional navigation between
Spring configuration keys and the Java code that defines or consumes them. It works in both `.properties` and
YAML (`application.yml`) files.

## Features

- Navigates `.properties` and YAML keys to `@ConfigurationProperties` classes and bindable members.
- Reverse navigation: gutter icons on `@ConfigurationProperties` members and `@Value("${...}")` injections jump
  to the configuration entries that set them.
- Supports Spring relaxed names such as `display-name` -> `displayName`.
- Supports indexed collection paths such as `items[0].display-name`, and YAML sequences.
- Resolves nested Java fields, record components, setters, and getters.
- Unwraps common containers: arrays, `List<T>`, `Map<K,V>`, and `Optional<T>`.
- Navigates keys backed only by direct `@Value("${...}")` usages.
- Hides Spring Boot unresolved-property warnings (in `.properties` and YAML) only when the plugin can resolve
  the full key.
- Configurable under `Settings | Tools | Spring Properties Navigator`.
- Includes light and dark plugin logos for the IDE plugin manager.

YAML support activates automatically when the bundled YAML plugin is enabled; the core `.properties` features
work without it.

## Example

Given:

```java
@ConfigurationProperties(prefix = "sample.catalog")
public class CatalogProperties {
    private List<CatalogItemProperties> items;

    public List<CatalogItemProperties> getItems() {
        return items;
    }

    public void setItems(List<CatalogItemProperties> items) {
        this.items = items;
    }
}
```

and:

```java
public class CatalogItemProperties {
    private String displayName;

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }
}
```

this property key is navigable:

```properties
sample.catalog.items[0].display-name=Featured item
```

The equivalent YAML is navigable too:

```yaml
sample:
  catalog:
    items:
      - display-name: Featured item
```

Expected targets:

- `sample.catalog` -> `CatalogProperties`
- `items` -> `CatalogProperties.items`
- `display-name` -> `CatalogItemProperties.displayName`

Reverse navigation works as well: a gutter icon next to `CatalogProperties`, its `items` member, or any
`@Value("${...}")` injection jumps to the matching keys in your `.properties` and YAML files.

Direct `@Value` usages are also supported:

```java
public TaskRunner(@Value("${sample.task.retry-count}") int retryCount) {
}
```

```properties
sample.task.retry-count=5
```

## Requirements

- IntelliJ IDEA 2026.1.x or another compatible IntelliJ Platform IDE (build 261 or newer).
- Java 21 for building the plugin.
- Bundled Java and Properties IntelliJ plugins enabled in the target IDE.
- The bundled YAML plugin enabled to navigate YAML files (optional; `.properties` support works without it).

## Build

Use the production build task:

```bash
cd <repo-root>
./gradlew productionBuild --no-configuration-cache
```

The plugin ZIP is created at:

```text
build/distributions/spring-properties-navigator-1.0.0.zip
```

By default, Gradle resolves the IntelliJ Platform version declared in `build.gradle`. To build against a local IDE
installation instead, pass `localIdeaPath`:

```bash
./gradlew productionBuild -PlocalIdeaPath="/path/to/IntelliJ IDEA.app" --no-configuration-cache
```

You can also set `INTELLIJ_IDEA_PATH` to avoid passing the property on every build.

## Run In A Sandbox IDE

```bash
cd <repo-root>
./gradlew runIde
```

In the launched IDE:

1. Open a Spring Boot project.
2. Wait for project import and indexing.
3. Open an `.properties` file.
4. Cmd-click a property key segment, or use `Navigate > Declaration or Usages`.

## Install Locally

1. Run `./gradlew productionBuild --no-configuration-cache`.
2. Open IntelliJ IDEA.
3. Go to `Settings > Plugins`.
4. Open the gear menu and choose `Install Plugin from Disk...`.
5. Select `build/distributions/spring-properties-navigator-1.0.0.zip`.
6. Restart the IDE.

## Settings

`Settings | Tools | Spring Properties Navigator` exposes two toggles (both on by default):

- Hide "Cannot resolve configuration property" warnings for keys this plugin resolves.
- Show gutter icons on Java members that navigate to configuration files.

## Testing

The project ships a unit and IDE test suite. Run it with:

```bash
./gradlew test
```

It covers the property-key parser, relaxed-name normalization, `@Value` placeholder parsing, and IDE-level
navigation for both `.properties` and YAML, plus whole-key resolution and the reverse-navigation gutter icons.

## Verification

The production build runs:

- `clean`
- `test`
- `buildPlugin`
- `verifyPluginStructure`

Expected result:

```text
BUILD SUCCESSFUL
```

Manual release testing is documented in `docs/RELEASE_GUIDE.md`.

Release metadata is declared in `src/main/resources/META-INF/plugin.xml`, including the plugin description,
change notes, and plugin logo assets.

Marketplace deployment is documented in `docs/MARKETPLACE_DEPLOYMENT.md`.

## Notes

- This plugin is focused on navigation and noise reduction for resolved keys.
- It does not implement completion, rename refactoring, or property generation.
- It intentionally filters Spring Boot unresolved-property highlighting only after independently resolving the key.

## License

Licensed under the [MIT License](LICENSE).
