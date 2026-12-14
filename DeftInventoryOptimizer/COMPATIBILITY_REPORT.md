# Compatibility report — 2.0.0

| Target | Evidence status |
|---|---|
| Minecraft 1.16.5 | Source target; runtime test pending |
| Forge 36.2.42 | Dependency pinned; CI compile pending |
| Java 8 | Source and CI target; compilation pending |
| OptiFine HD U G8 | Compatibility target only; runtime not certified |
| Intel HD / OpenGL 2.1 | No direct OpenGL API calls; hardware test pending |
| Other container screens | Source has strict InventoryScreen and local-inventory guards; visual runtime test pending |

The optional Mixin injections use require=0 and the config is not required, intending to fail open if the target method is not transformed. This is not proof of compatibility with OptiFine or other Mixin mods. Runtime verification is still required.
