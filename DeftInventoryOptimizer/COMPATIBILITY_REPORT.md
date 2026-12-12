# Compatibility report — 1.3.0

| Target | Evidence status |
|---|---|
| Minecraft 1.16.5 | Build target; runtime not tested |
| Forge 36.2.42 | Dependency pinned; CI build pending for this release commit |
| Java 8 | CI toolchain configured; runtime not tested on user's machine |
| OptiFine HD U G8 | Intended target; not runtime tested |
| Intel HD Graphics / OpenGL 2.1 | Optional GPU cache uses compatibility-profile calls; hardware test not run |
| Custom HUD mods | Not runtime tested |
| Static baked models | Cached only when override list is empty; tagged and dynamic stacks bypass |
| GPU icon cache | Experimental and enabled by default |

The default path preserves vanilla GUI item drawing and only reuses eligible baked-model lookup results. The experimental GPU icon cache changes GUI drawing and uses framebuffer copies; it is enabled in this build but should be disabled if visual issues appear against OptiFine, animated resource packs, custom HUDs, and the target Intel driver.

No runtime launch, pixel-parity test, OptiFine compatibility test, or hardware benchmark has been completed.
