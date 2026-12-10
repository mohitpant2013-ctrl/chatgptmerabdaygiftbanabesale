# Benchmark report — 1.0.0 source candidate

**Status: NOT RUN.** No FPS, frame-time, CPU-time, cache-hit-rate, or GC improvement is claimed.

The authoring environment did not have JDK 8, Gradle/ForgeGradle dependencies, network access, or a Minecraft client/Intel Ironlake GPU. No compile, launch, visual parity, Forge-only, OptiFine G8, or hardware benchmark result is available.

| Variant | Status |
|---|---|
| Forge 36.2.42 | Not run |
| Forge + OptiFine G8 | Not run |
| Forge + OptiFine G8 + DeftInventory | Not run |

Test inventories: 10, 30, 50, and 100 distinct item types, enchanted, NBT-heavy, animated, and modded stacks. Perform at least 5 warm-up opens and 20 measured open/close cycles per case. Record median FPS, median frame time, 1% low frame time, render-thread CPU time, GC count/time, cache hits/misses, and cache entries. Keep world, location, resource packs, resolution, VSync/frame cap, and settings identical.

A cache hit count is not an FPS improvement. Compare all three variants using the same capture method.
