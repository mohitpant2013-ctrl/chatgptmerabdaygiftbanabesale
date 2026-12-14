# DeftInventory

Lightweight client-side inventory utilities for **Minecraft 1.16.5 + Forge 36.2.42**. Both features ship in one JAR under one mod ID.

## Custom Totem highlighting
- Highlights Totems only in the player's own inventory screen.
- Chests, shulkers, barrels, furnaces, crafting tables and other container screens are excluded.
- Customize RGB color, opacity, fill/outline/both style, border thickness, and hotbar/main inventory/armor/offhand slot groups.
- Settings are in config/deftinventory-client.toml under [totemHighlight].

## Experimental item-model cache
- Bounded, frame-scoped reuse of repeated item-model lookups.
- NBT-bearing stacks and custom-renderer models bypass the cache.
- No universal FPS improvement is promised; benchmark your own setup.

**Target:** Minecraft 1.16.5, Forge 36.2.42, Java 8. OptiFine combinations require separate runtime testing before being listed as supported.
