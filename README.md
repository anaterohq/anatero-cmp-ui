# anatero-cmp-ui

[![fluid on Maven Central](https://img.shields.io/maven-central/v/com.anatero.cmp/fluid?label=fluid)](https://central.sonatype.com/artifact/com.anatero.cmp/fluid)
[![motion on Maven Central](https://img.shields.io/maven-central/v/com.anatero.cmp/motion?label=motion)](https://central.sonatype.com/artifact/com.anatero.cmp/motion)
[![CI](https://github.com/anaterohq/anatero-cmp-ui/actions/workflows/ci.yml/badge.svg)](https://github.com/anaterohq/anatero-cmp-ui/actions/workflows/ci.yml)
[![Kotlin](https://img.shields.io/badge/dynamic/toml?url=https://raw.githubusercontent.com/anaterohq/anatero-gradle-plugins/main/gradle/libs.versions.toml&query=%24.versions.kotlin&label=Kotlin&logo=kotlin&color=7F52FF)](https://kotlinlang.org)
[![Platforms](https://img.shields.io/badge/platforms-android%2024%2B%20%7C%20iOS%20%7C%20JVM%20%7C%20wasm-lightgrey)](#install)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)

Two Compose Multiplatform libraries for how an app moves, on Android, iOS, desktop and web: layouts that glide across a width limit, and the few moments of motion every app wants. They're released together, at one version.

| Artifact | Package | What it holds |
|---|---|---|
| `com.anatero.cmp:fluid` | `com.anatero.cmp.fluid` | `FluidSplit`, `FluidGrid` and `fluidSpec()`: layouts that glide across a width limit. [API reference](https://javadoc.io/doc/com.anatero.cmp/fluid) |
| `com.anatero.cmp:motion` | `com.anatero.cmp.motion` | `ThemeReveal`, `Modifier.borderBeam`, `ShapeLoader`, `Modifier.shimmer`, and the person's reduce-motion setting. [API reference](https://javadoc.io/doc/com.anatero.cmp/motion) |

Each stands alone: an app takes either one, or both.

## Why it exists

An `if (wide) Row else Column` jumps when the window crosses a width, and the panes lose their state because they move to a different place in the composition. Every adaptive screen needs layouts that glide instead. Without a shared one, each project, and each agent, writes its own `BoxWithConstraints` branch and ships the jump.

With fluid, crossing the limit animates, an ordinary resize follows the window on the same frame, and children keep their state. A window that keeps changing size while a glide is on its way, as a preview does when it becomes another device, carries the glide with it: the elements move with the window and never reach past it. An agent that knows the rule "never `if (wide) Row else Column`" writes an adaptive screen without reading anything else.

Every app Anatero builds also wants the same few moments of motion: switching light and dark without the whole screen flashing, and a card that says "look here" while the AI is at work. Written by hand in each project they come out different and cost tokens every time. motion writes them once, tested, and the same on every platform.

## Install

```kotlin
kotlin.sourceSets.commonMain.dependencies {
    implementation("com.anatero.cmp:fluid:1.0.0")
    // or, once the Anatero catalog lists 1.0.0: implementation(anatero.fluid)

    implementation("com.anatero.cmp:motion:1.0.0")
}
```

Targets: `android · iosArm64 · iosSimulatorArm64 · jvm · wasmJs`.

## Use fluid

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

Don't use it for a long scrolling list: `FluidGrid` lays out every item at once. Use `LazyVerticalGrid` there.

## Use motion

### Theme reveal

Wrap the app once. The theme switch marks itself as the origin, and the new theme grows from it in a circle until it covers the screen:

```kotlin
ThemeReveal(dark = dark) { shown ->
    AppTheme(dark = shown) { App() }
}

// The control that changes the theme:
IconButton(onClick = toggle, modifier = Modifier.themeRevealOrigin(LocalThemeRevealOrigin.current)) { ... }
```

Without an origin the circle starts at the top center. Where the old screen can't be captured, the theme changes at once.

### Border beam

```kotlin
Card(Modifier.borderBeam(shape = BeamShape.rounded(20.dp), colors = sunsetBeam)) { ... }
```

Styles: `BeamStyle.Large` (a comet around the whole border, for cards and fields), `BeamStyle.Small` (tighter, for icon buttons and avatars), `BeamStyle.Line` (a glow along the bottom edge, for search bars). `BeamDirection.LeftToRight` (clockwise, the default) or `BeamDirection.RightToLeft`. `active = false` fades it out and stops the animation. Palettes: `colorfulBeam` (the default), `spectrumBeam`, `neonBeam`, `sunsetBeam`, `auroraBeam`, `silverBeam`, `monoBeam` and `singleColorBeam(color)`, or any `List<Color>` from tail to head. `BorderBeam(...)` is the same as a ready-made surface.

The beam is a shader on Android 13 and later and on Skia (iOS, desktop, web), with a drawn fallback elsewhere. It stands still under reduce motion, and when the system turns animations off.

### Shape loader

```kotlin
ShapeLoader(Modifier.size(72.dp), shape = LoaderShape.Circle, color = brand, accent = brandSoft)
```

An indeterminate loader: a comet travels around a `Circle`, `Star` or `Shield` (which ticks itself). Under reduce motion the comet holds still, and the shield's tick is drawn whole.

### Shimmer

```kotlin
CompositionLocalProvider(LocalShimmerColors provides ShimmerColors(base = ink.copy(alpha = 0.09f), shine = ink.copy(alpha = 0.04f))) {
    ShimmerHost {
        Column {
            Box(Modifier.size(200.dp, 16.dp).shimmer(RoundedCornerShape(4.dp)))
            Box(Modifier.size(120.dp, 16.dp).shimmer(RoundedCornerShape(4.dp)))
        }
    }
}
```

One host per screen: its shapes share one band of light, which crosses from the start edge to the end edge (right to left in Arabic and Hebrew).

### Reduce motion

```kotlin
CompositionLocalProvider(LocalReduceMotion provides systemReducesMotion()) { App() }
```

Provide it once near the root: `LocalReduceMotion` is the only signal motion reads, and it is false until you provide it. Under it, the shimmer, the beam and the loader's comet stand still, and a theme change happens at once. On desktop the system gives no signal yet, so `systemReducesMotion()` is false there.

## Credits

motion's border beam is adapted from work by ismnoiet, under the MIT License (`LICENSE-border-beam`, `NOTICE`). The rest is Apache-2.0.

## Contribute

```bash
./gradlew check
```

The tests run on the JVM, with Compose's test clock stepping through each frame. fluid's cover left to right and right to left, a window that keeps changing size, and a width with no limit, as in a horizontal scroll. Both libraries are common code, the same on every target, except the beam's shader: AGSL on Android, Skia everywhere else.

See [CONTRIBUTING.md](CONTRIBUTING.md).
