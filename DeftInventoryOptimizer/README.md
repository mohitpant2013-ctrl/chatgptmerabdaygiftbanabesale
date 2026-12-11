# DeftInventory Optimizer 1.1.0

Target: Minecraft 1.16.5 / Forge 36.2.42 / Java 8. OptiFine HD U G8 is a compatibility target, **not yet runtime-verified**.

## Implemented in source
- Bounded identity cache for baked item models with an empty override list.
- Static model results are reused across render frames, covering repeated hotbar and inventory rendering.
- Exact ItemStack identity plus item/damage/count validation.
- NBT-bearing stacks, models with override predicates, and custom-renderer models always use vanilla model resolution.
- ModelBakeEvent invalidates cached baked-model references after model rebuilds.
- Bounded eviction (default 256, hard maximum 1024).
- Optional aggregate hit/miss/skipped counters.

This targets CPU-side model lookup and override-resolution overhead. It does **not** remove item draw calls or guarantee an FPS increase. If the observed drop is GPU fill/draw-call bound, this cache may have little effect.

## Deliberately not implemented
GPU icon atlas replacement, draw-call batching, glint replacement, tooltip caching, and vanilla overlay replacement are not enabled. These can break NBT-dependent, animated, resource-pack, modded, custom-renderer, or OptiFine behavior. Vanilla remains responsible for drawing every item.

## Build
Use JDK 8 and Gradle 6.9.4:
```
gradle --no-daemon clean build
```
Expected JAR: build/libs/DeftInventory-Optimizer-1.0.0.jar (version metadata is updated separately before release).

A GitHub Actions workflow builds this project with Temurin Java 8. A CI build does not establish OptiFine runtime compatibility.

## Verification status
The cross-frame cache change is source-authored but has not yet been compiled, launched, visually compared, or benchmarked. Do not treat it as a verified release until CI and in-game tests pass.

## Test protocol
Compare Forge-only, Forge+OptiFine G8, and Forge+OptiFine+mod using the same world, inventory, resolution, render settings, resource packs, and frame cap. Test 9 empty slots vs 9 filled slots, then 10/30/50/100 distinct items, enchanted, NBT-heavy, animated, and modded stacks. Record median frame time, 1% low frame time, render-thread CPU time, GPU utilization if available, GC activity, cache hits/misses, and retained entries over repeated open/close cycles.
