# Changelog

## 2.0.0
- Combined the model cache and configurable Totem highlighter into one Forge mod ID and one JAR.
- Added configurable RGB, opacity, fill/outline/both style, outline thickness, and independent hotbar/main/armor/offhand toggles.
- Hard-restricted Totem rendering to the player's own InventoryScreen and slots backed by the local player's inventory.
- Scoped the render-frame event subscriber to the DeftInventory mod ID.
- Added a Java 8 / Gradle 6.9.4 CI build with artifact checksum.
- No FPS uplift or OptiFine runtime certification is claimed without measurements.
