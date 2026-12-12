# Changelog

## 1.3.0 — First public release candidate

- Sample static-model-cache enablement and entry limit once per rendered frame.
- Remove redundant custom-renderer validation from eligible cache hits.
- Remove item-count comparisons from static baked-model cache keys; retain item identity and damage checks.
- Sample experimental GPU icon-cache enablement and size limit once per rendered frame.
- Disable the experimental framebuffer-based GPU icon cache by default pending real OptiFine, custom-HUD, resource-pack, and Intel OpenGL 2.1 testing.
- Align Gradle, mod metadata, logger, and CI artifact versions at 1.3.0.
- Document compatibility limits and benchmark status clearly.

No FPS gain is claimed; in-game benchmarks remain outstanding.
