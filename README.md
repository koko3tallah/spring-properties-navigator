# Spring Properties Navigator

[![Build](https://github.com/koko3tallah/spring-properties-navigator/actions/workflows/build.yml/badge.svg)](https://github.com/koko3tallah/spring-properties-navigator/actions/workflows/build.yml)
[![Version](https://img.shields.io/jetbrains/plugin/v/32536.svg)](https://plugins.jetbrains.com/plugin/32536-spring-properties-navigator)
[![Downloads](https://img.shields.io/jetbrains/plugin/d/32536.svg)](https://plugins.jetbrains.com/plugin/32536-spring-properties-navigator)

Spring Properties Navigator is an IntelliJ IDEA plugin that adds reliable, bidirectional navigation between
Spring configuration keys and the Java code that defines or consumes them. It works in both `.properties` and
YAML (`application.yml`) files.

## Install

Install from the JetBrains Marketplace — in your IDE open `Settings > Plugins > Marketplace`, search for
**Spring Properties Navigator**, and click **Install**. Or get it from the web:
[plugins.jetbrains.com/plugin/32536-spring-properties-navigator](https://plugins.jetbrains.com/plugin/32536-spring-properties-navigator).

To install a local build from disk instead, see [Install Locally](#install-locally) below.

## Features

- Navigates `.properties` and YAML keys to `@ConfigurationProperties` classes and bindable members.
- Reverse navigation: gutter icons on `@ConfigurationProperties` members and `@Value("${...}")` injections jump
  to the configuration entries that set them.
- Supports Spring relaxed names such as `display-name` -> `displayName`.
- Supports indexed collection paths such as `items[0].display-name`, and YAML sequences.
- Supports map keys written as `regions.eu.display-name`, `regions[eu].display-name` or
  `regions[eu.west].display-name`, and as nested YAML mappings. The key itself jumps to the map member.
- Resolves nested Java fields, record components, setters, and getters.
- Unwraps containers, nested ones included: arrays, any `Collection` or `Map` type (`List<T>`, `HashMap<K,V>`,
  `Map<String, List<T>>`, ...), and `Optional<T>`.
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

Maps work the same way. With this member on `CatalogProperties`:

```java
private Map<String, CatalogItemProperties> regions;
```

all of these reach `CatalogItemProperties.displayName`, and the key (`eu`) navigates to `regions`:

```properties
sample.catalog.regions.eu.display-name=Europe
sample.catalog.regions[eu].display-name=Europe
sample.catalog.regions[eu.west].display-name=Western Europe
```

```yaml
sample:
  catalog:
    regions:
      eu:
        display-name: Europe
      "[eu.west]":
        display-name: Western Europe
```

For a map of scalars such as `Map<String, String> labels`, everything after `labels` is the key, dots
included, the way Spring binds it: `sample.catalog.labels.team.owner=core` navigates to `labels`. Scalars here
are what Spring's binder counts as such: `java.lang` types (so also `Object`) and enums.

One form is not covered: a dotted key in front of a list index, as in `shelves.a.b[0].display-name` for a
`Map<String, List<T>>`. Spring reads `a.b` as the key there; the plugin takes only `a`. Write it as
`shelves[a.b][0].display-name` to get navigation.

Direct `@Value` usages are also supported:

```java
public TaskRunner(@Value("${sample.task.retry-count}") int retryCount) {
}
```

```properties
sample.task.retry-count=5
```

## Requirements

- IntelliJ IDEA 2026.1 or newer, or another compatible IntelliJ Platform IDE (build 261 or newer). The test
  suite runs against 2026.1.3 and 2026.3.2.
- Java 21 for building the plugin (JDK 25 when building against IntelliJ IDEA 2026.3 or newer).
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
build/distributions/spring-properties-navigator-1.1.0.zip
```

By default, Gradle resolves the IntelliJ Platform version declared in `build.gradle`. To build against a local IDE
installation instead, pass `localIdeaPath`:

```bash
./gradlew productionBuild -PlocalIdeaPath="/path/to/IntelliJ IDEA.app" --no-configuration-cache
```

You can also set `INTELLIJ_IDEA_PATH` to avoid passing the property on every build.

The default target is the oldest supported IDE. To build and test against another release, pass its version:

```bash
./gradlew test -PplatformVersion=2026.3.2 --no-configuration-cache
```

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
5. Select `build/distributions/spring-properties-navigator-1.1.0.zip`.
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

Continuous integration (GitHub Actions) builds and tests against IntelliJ IDEA 2026.1.3 and 2026.3.2 on every
push to `main` and on pull requests once they are marked ready, via `.github/workflows/build.yml`. Pushing a
`v*` tag runs the same build and tests, then publishes to the Marketplace via `.github/workflows/release.yml`.

## Scope

This plugin focuses on navigation and warning suppression for keys it can resolve. It does not provide
completion, rename refactoring, or property generation.

## License

Licensed under the [MIT License](LICENSE).
