# DeftInventory Optimizer 1.0.0

Target: Minecraft 1.16.5 / Forge 36.2.42 / Java 8. OptiFine HD U G8 is a compatibility target, **not yet runtime-verified**.

## Implemented
- Bounded, render-frame-scoped identity cache around ItemRenderer.getModel.
- Exact ItemStack identity, world/entity identity, and item/damage/count validation.
- NBT-bearing stacks and custom-renderer baked models always use vanilla resolution.
- Entries are frame-stamped and reused; retained identities are bounded (default 256, hard maximum 1024).
- ModelBakeEvent invalidates cached baked-model references after model rebuilds.
- Optional aggregate hit/miss/skipped counters.
- Forge client configuration.

This cache only helps when the exact same ItemStack object is resolved more than once in one frame. Normal inventory slots often render once per frame, so a large FPS uplift is not expected from this optimization alone.

## Deliberately not implemented
GPU icon atlas replacement, draw-call batching, glint replacement, tooltip caching, and vanilla overlay replacement are not enabled. These can break NBT-dependent, animated, resource-pack, modded, custom-renderer, or OptiFine behavior. Vanilla remains responsible for drawing every item.

## Build
Use JDK 8 and Gradle 6.9.4:
```
gradle --no-daemon clean build
```
Expected JAR: build/libs/DeftInventory-Optimizer-1.0.0.jar.

A GitHub Actions workflow builds this project with Temurin Java 8. A CI build does not establish OptiFine runtime compatibility.

## Verification status
No local compilation, runtime test, OptiFine test, pixel-parity test, or FPS benchmark has been performed in the authoring environment. Do not treat this source archive as a compiled release.

## Test protocol
Compare Forge-only, Forge+OptiFine G8, and Forge+OptiFine+mod using the same world, inventory, resolution, render settings, resource packs, and frame cap. Test 10/30/50/100 distinct items, enchanted, NBT-heavy, animated, and modded stacks. Record median frame time, 1% low frame time, render-thread CPU time, GC activity, cache hits/misses, and retained entries over repeated open/close cycles.
