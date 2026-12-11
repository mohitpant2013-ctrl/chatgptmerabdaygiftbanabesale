# DeftInventory Optimizer 1.2.0

Target: Minecraft 1.16.5 / Forge 36.2.42 / Java 8. OpenGL 2.1 compatibility path. OptiFine HD U G8 is a compatibility target, **not runtime-verified**.

## Implemented in source

- Bounded cross-frame baked-model lookup cache for models with no override predicates.
- GPU-resident GUI icon cache for eligible static items, shared by hotbar and inventory because both route through ItemRenderer.renderGuiItem.
- First occurrence temporarily saves the slot pixels, clears only the icon rectangle to transparent, runs the vanilla GUI item renderer once, copies the transparent icon into an OpenGL texture with glCopyTexImage2D, then restores the exact slot pixels. Later occurrences draw the cached textured quad using the OpenGL 2.1 compatibility API.
- Cache keys include item identity, damage value, and physical icon dimensions. Count and durability overlays remain vanilla-rendered separately.
- NBT-bearing stacks, enchanted items, override models, and custom-renderer models always use vanilla item rendering.
- GPU textures are bounded (default 96, hard maximum 256), deleted on eviction, and cleared when item resources reload.
- GPU cache can be disabled with rendering.enableGpuIconCache if a resource pack animates item icons or a graphics mod conflicts with the capture path.

## Important limitations

This is a conservative GUI-only texture cache, not a general-purpose GPU renderer or a draw-call batching system. It copies pixels from the active framebuffer after vanilla renders an icon; the first draw of each eligible item is therefore not accelerated. Animated resource-pack item textures may be frozen after the first capture. Items using partial-alpha textures can also differ slightly on some drivers because the icon is cached as a composited GUI image. Enchanted, NBT-dependent, override-driven, and custom-renderer items are intentionally excluded. The cache may not help if the bottleneck is GPU fill-rate or the driver itself.

The OpenGL cache uses compatibility-profile calls available in OpenGL 2.1; it does not require OpenGL 3.x, shaders, VAOs, or modern buffer APIs. OptiFine/Intel driver compatibility still needs an in-game test. If the cache path encounters a GL error, it disables itself for that session and vanilla rendering continues.

## Build

Use JDK 8 and Gradle 6.9.4:
```
gradle --no-daemon clean build
```

A successful CI build does not establish runtime compatibility or prove an FPS gain.

## Verification protocol

Compare Forge-only, Forge+OptiFine G8, and Forge+OptiFine+mod with the same world, GUI scale, resource packs, render settings, and frame cap. Test empty vs filled hotbar, inventory open/closed, 10/30/50/100 distinct items, damaged items, enchanted items, NBT-heavy stacks, animated resource packs, and repeated resource reloads. Record median frame time and 1% low frame time. Verify icon orientation, transparency, glint, count text, durability bars, tooltips, and GUI layering. This branch is source-authored; it must pass CI and in-game checks before being treated as a release.
