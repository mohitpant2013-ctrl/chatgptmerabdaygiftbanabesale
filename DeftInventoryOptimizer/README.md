# DeftInventory Optimizer 1.3.0

Client-side hotbar and inventory rendering optimizations for **Minecraft 1.16.5**, **Forge 36.2.42**, and **Java 8**.

## Included optimizations

- Bounded cross-frame baked-model lookup cache for static models with no override predicates.
- Item identity and damage checks prevent reuse after an item/durability change.
- Config values that affect hot-path lookups are sampled once per render frame rather than fetched for every item.
- Cache size is bounded and model references are cleared when Minecraft reloads item resources.
- Vanilla item rendering remains responsible for drawing icons, count text, durability bars, glint, tooltips, and overlays unless the optional experimental GPU cache is explicitly enabled.

## Experimental GPU icon cache

The OpenGL 2.1 GUI icon cache is **disabled by default** in this first release. It uses framebuffer pixel copies and custom textured quads; its OptiFine G8, resource-pack animation, custom-HUD, and Intel driver compatibility have not been verified in-game. Enable `rendering.enableGpuIconCache` in the client config only for testing, and turn it off if icons, transparency, layering, or HUD elements look wrong.

This cache is not a draw-call batching system. It can cost extra work on first capture and may not help if the game is GPU- or driver-bound. The conservative default release path uses the static baked-model lookup cache.

## Compatibility status

- Minecraft 1.16.5 / Forge 36.2.42: build target.
- Java 8: source and CI toolchain target.
- OpenGL 2.1: optional cache uses compatibility-profile APIs.
- OptiFine HD U G8 and third-party HUD mods: intended compatibility targets, **not runtime verified**.

## Install

1. Install Minecraft 1.16.5 with Forge 36.2.42.
2. Use Java 8.
3. Put `DeftInventory-Optimizer-1.3.0.jar` in the instance's `mods` folder.
4. Launch the game and check the log for `deftinventory`.

Client-side mod; do not install on a dedicated server.

## Build from source

Use JDK 8 and Gradle 7.3.3:

```sh
gradle --no-daemon clean build
```

The CI workflow compiles and packages the mod. A successful build does not establish in-game compatibility or prove an FPS gain.

## Benchmark status

No FPS, frame-time, CPU-time, or GC improvement is claimed yet. Run the test protocol in [BENCHMARK_REPORT.md](BENCHMARK_REPORT.md) on the target machine before treating performance as measured.

## Reports

- [Compatibility report](COMPATIBILITY_REPORT.md)
- [Benchmark protocol and status](BENCHMARK_REPORT.md)
- [Changelog](CHANGELOG.md)
- [MIT License](LICENSE)
