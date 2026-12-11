# Compatibility report — 1.1.0 source candidate

| Target | Evidence status |
|---|---|
| Minecraft 1.16.5 | Source targets this version; runtime not tested |
| Forge 36.2.42 | Dependency pinned; compilation/runtime not tested |
| Java 8 | Source target 1.8; JDK 8 compilation not tested |
| OptiFine HD U G8 | Not tested; optional mixin uses require=0 |
| Intel HD Graphics / OpenGL 2.1 | No direct OpenGL calls; hardware runtime not tested |
| Vanilla visual parity | Vanilla ItemRenderer still draws all items; pixel comparison not run |
| Dynamic/override models | Override-bearing models bypass cache |
| Modded/custom renderers | Custom-renderer baked models bypass cache; runtime not tested |

The optimization reuses baked-model lookup results across frames only when the model's override list is empty. This is intended for static hotbar/inventory icons. NBT-bearing stacks, dynamic override models, and custom renderers remain on vanilla resolution.

This is a CPU-side lookup optimization, not a draw-call or GPU batching optimization. It may not address a GPU-bound hotbar slowdown.

No compile, launch, OptiFine G8 compatibility test, pixel-parity test, or hardware benchmark has been completed. Source-level fallback rules are not proof of runtime compatibility.
