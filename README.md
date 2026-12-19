# anatero-cmp-fluid

[![Maven Central](https://img.shields.io/maven-central/v/com.anatero.cmp/fluid?label=Maven%20Central)](https://central.sonatype.com/artifact/com.anatero.cmp/fluid)
[![CI](https://github.com/anaterohq/anatero-cmp-fluid/actions/workflows/ci.yml/badge.svg)](https://github.com/anaterohq/anatero-cmp-fluid/actions/workflows/ci.yml)
[![Kotlin](https://img.shields.io/badge/dynamic/toml?url=https://raw.githubusercontent.com/anaterohq/anatero-gradle-plugins/main/gradle/libs.versions.toml&query=%24.versions.kotlin&label=Kotlin&logo=kotlin&color=7F52FF)](https://kotlinlang.org)
[![Platforms](https://img.shields.io/badge/platforms-android%2024%2B%20%7C%20iOS%20%7C%20JVM%20%7C%20wasm-lightgrey)](#install)
[![API reference](https://javadoc.io/badge2/com.anatero.cmp/fluid/API%20reference.svg)](https://javadoc.io/doc/com.anatero.cmp/fluid)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)

Layouts that glide across a width limit: `FluidSplit`, `FluidGrid` and `fluidSpec()`, on Android, iOS, desktop and web.

Artifact: `com.anatero.cmp:fluid`. Package: `com.anatero.cmp.fluid`.

## Why it exists

An `if (wide) Row else Column` jumps when the window crosses a width, and the panes lose their state because they move to a different place in the composition. Every adaptive screen needs layouts that glide instead. Without a shared one, each project, and each agent, writes its own `BoxWithConstraints` branch and ships the jump.

With fluid, crossing the limit animates, an ordinary resize follows the window on the same frame, and children keep their state. A window that keeps changing size while a glide is on its way, as a preview does when it becomes another device, carries the glide with it: the elements move with the window and never reach past it. An agent that knows the rule "never `if (wide) Row else Column`" writes an adaptive screen without reading anything else.

Don't use it for a long scrolling list: `FluidGrid` lays out every item at once. Use `LazyVerticalGrid` there.

## Install

```kotlin
kotlin.sourceSets.commonMain.dependencies {
    implementation("com.anatero.cmp:fluid:1.0.0")
    // or, once the Anatero catalog lists 1.0.0: implementation(anatero.fluid)
}
```

Targets: `android · iosArm64 · iosSimulatorArm64 · jvm · wasmJs`.

## Use

Two panes, side by side from 900 dp, stacked below:

```kotlin
FluidSplit(
    splitFrom = 900.dp,
    spacing = 16.dp,
    startWeight = 1.2f,
    start = { Details() },
    end = { Notes() },
)
```

A grid whose column count comes from its width:

```kotlin
FluidGrid(
    items = stats,
    key = { it.id },
    columns = adaptiveColumns(minCellWidth = 260.dp, spacing = 12.dp),
    spacing = 12.dp,
) { stat ->
    StatCard(stat)
}
```

Any other value that changes at the limit, such as padding or a corner radius, animates with the same motion:

```kotlin
val padding by animateDpAsState(if (wide) 32.dp else 16.dp, fluidSpec())
```

## Contribute

```bash
./gradlew check
```

The layout tests run on the JVM, with Compose's test clock stepping through each frame: left to right and right to left, a window that keeps changing size, and a width with no limit, as in a horizontal scroll. The layouts are common code, the same on every target.

See [CONTRIBUTING.md](CONTRIBUTING.md).
