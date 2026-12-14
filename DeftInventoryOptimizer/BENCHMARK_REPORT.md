# Benchmark report — 2.0.0

**Status: NOT RUN.** No FPS or frame-time improvement is claimed.

The model cache only avoids work when the exact same ItemStack object requests its baked model more than once in one render frame. Ordinary inventory stacks may be resolved only once per frame, so cache hits and FPS gains can be zero. The Totem overlay is only active while the player's own inventory screen is open and examines a bounded set of player-inventory slots.

For a useful comparison, warm up with five inventory open/close cycles, then record at least 20 measured cycles with the same world, inventory, resource packs, resolution, render settings, frame cap and background processes. Compare cache disabled/enabled. Record median frame time, 1% low frame time, render-thread CPU time, cache hits/misses and retained entries. A cache hit count is not an FPS improvement.
