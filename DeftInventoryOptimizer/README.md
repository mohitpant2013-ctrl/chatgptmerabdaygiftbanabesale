# DeftInventory 2.0.0 — Forge 1.16.5

One client-side Forge mod, one mod ID, one JAR. Combines a conservative item-model lookup cache with fully configurable Totem of Undying highlighting.

**Target:** Minecraft 1.16.5 · Forge 36.2.42 · Java 8.

## Totem highlighting

Settings are generated in config/deftinventory-client.toml after first launch. Close Minecraft before editing, then relaunch.

| Option | Values | Default |
|---|---|---|
| enabled | true / false | true |
| red, green, blue | 0–255 each | 255, 228, 92 |
| alpha | 0–255 | 160 |
| style | FILL / OUTLINE / BOTH | BOTH |
| outlineThickness | 1–4 pixels | 2 |
| highlightHotbar | true / false | true |
| highlightMainInventory | true / false | true |
| highlightArmor | true / false | true |
| highlightOffhand | true / false | true |

The renderer checks that the active screen is the player's own InventoryScreen and each highlighted slot is backed by the local player's inventory. Chests, shulkers, barrels, furnaces, crafting tables and all other container screens are excluded. Region toggles cannot enable highlighting in another screen.

## Item-model cache

- Reuses a model lookup only for the same ItemStack object and matching item, damage, count, world and entity in the same render frame.
- NBT-bearing stacks and custom-renderer models bypass the cache.
- Retained identities are bounded (default 256; maximum 1024).
- Model bake/reload invalidates retained baked-model references.
- Vanilla remains responsible for drawing item icons; no GPU atlas replacement or draw-call batching is introduced.
- Optional aggregate counters can be enabled with logCacheStats.

This is a narrow optimization, not a universal FPS booster. Normal inventory stacks may only resolve once per frame, so gains can be zero. A cache hit count is not an FPS improvement; benchmark frame-time with the cache on and off.

## Build

GitHub Actions builds with Temurin Java 8 and Gradle 6.9.4. Local build:

    gradle --no-daemon clean build

Expected reobfuscated artifact: build/libs/DeftInventory-Forge-1.16.5-2.0.0.jar.

## Installation and compatibility

- Requires Minecraft 1.16.5, Forge 36.2.42 and Java 8.
- Remove previous standalone DeftInventory and Totem Highlight JARs before installing this combined JAR.
- OptiFine HD U G8 is a compatibility target, not certified until tested in the exact runtime/modpack.
- Test on a copy of the instance first.

A successful CI build proves compilation/reobfuscation only. It does not prove GUI rendering, Mixin compatibility with OptiFine, or FPS uplift. Those require runtime testing.

MIT license; see LICENSE.
