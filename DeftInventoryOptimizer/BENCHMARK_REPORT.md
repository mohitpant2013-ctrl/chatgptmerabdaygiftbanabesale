# Benchmark report — 1.3.0

**Status: NOT RUN.** No FPS, frame-time, render-thread CPU-time, or GC improvement is claimed.

The current CI environment builds the source but does not run a Minecraft client on the target Intel HD Graphics / OpenGL 2.1 hardware. CI success is compile/package evidence only.

| Variant | Status |
|---|---|
| Forge 36.2.42 | Build target; in-game test not run |
| Forge + OptiFine HD U G8 | Not run |
| Forge + OptiFine G8 + DeftInventory 1.3.0 | Not run |

## Required test protocol

Use the same world, location, GUI scale, resource packs, render settings, resolution, and frame cap. Compare Forge-only, Forge+OptiFine, and Forge+OptiFine+DeftInventory.

Test empty and filled hotbars, inventory open/closed, 10/30/50/100 distinct item types, damaged items, enchanted items, NBT-heavy stacks, animated resource packs, custom HUD mods, and repeated resource reloads. Perform at least 5 warm-up cycles and 20 measured cycles per case.

Record median frame time, 1% low frame time, render-thread CPU time, GC count/time, cache hits/misses, and retained entries. Check icon orientation, transparency, glint, count text, durability bars, tooltips, and GUI layering.

A cache hit count or successful CI build is not evidence of an FPS improvement.
