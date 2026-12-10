# Compatibility report — 1.0.0 source candidate

| Target | Evidence status |
|---|---|
| Minecraft 1.16.5 | Source targets this version; runtime not tested |
| Forge 36.2.42 | Dependency pinned; compilation/runtime not tested |
| Java 8 | Source target 1.8; JDK 8 compilation not tested |
| OptiFine HD U G8 | Not tested; optional mixin uses require=0 |
| Intel HD Graphics / OpenGL 2.1 | No direct OpenGL calls; hardware runtime not tested |
| Vanilla visual parity | Vanilla ItemRenderer draws items; pixel comparison not run |
| Modded/custom renderers | Custom-renderer baked models bypass the cache; runtime not tested |

The optional mixin is configured to fail open if the target method does not match. This is a source-level fallback design, not proof of OptiFine transformation-order compatibility.

Safety changes: frame-stamped cache entries; bounded eviction; NBT stacks bypass; custom-renderer models bypass; ModelBakeEvent clears retained model references. All changes require compilation and runtime validation.
