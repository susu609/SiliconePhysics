# SiliconePhysics

Experimental adaptive client-side soft-body physics for Minecraft Forge
1.20.1 (47.4.28), Java 17. Local third-person rendering; vanilla hitboxes
and server gameplay remain unchanged.

## Development

- Windows: `gradlew.bat build`
- Linux/macOS: `./gradlew build`
- The standard build runs `softBodySmokeTest`.
- Run `gradlew.bat runClient`, enter a world and open F8 to inspect the
  local-player preview. Physics/chest default to disabled in packaged
  runs unless enabled; development flags enable their first-use preview.

## Configuration

F8 has Character, Skin, Body, Chest, General, Material, Geometry, Motion,
Collision, Performance and Debug tabs. Character profiles, height presets,
body ratios and local/default skin selection are exposed in the staged UI. Two side panels leave the world visible in the center.
Drag the center to orbit, scroll to zoom, double-click to reset.
Scroll the right panel to browse settings. Draft edits preview after
five idle client ticks; Apply saves to the selected profile under config/siliconephysics/characters/; the old TOML is retained as a migration backup.
Revert/Close discard unsaved edits. Closing restores the original camera.

Adaptive chest V3 uses model-pixel size per Outer, independent proportions,
threshold-based Inner extension and heavy-body tuning. The legacy chest
path remains available. Fixed, Adaptive and Expansion UV use the original
skin. Debug controls expose lattice, stretch edges, targets and solver
metrics. Planned collision features are not active.

## Documentation

- [Character Customization — active roadmap](docs/character-customization-plan.md)
- [Adaptive Chest V3](docs/adaptive-chest-v3.md)
- [Adaptive Chest V2 — historical plan](docs/adaptive-chest-plan.md)
- [Orbit camera](docs/config-orbit-camera.md)
- [Architecture notes](docs/design.md)

## Validation

Standalone Java geometry, physics, mesh, configuration and camera tests
have been reported in their respective implementation documents. A full
Forge build and RunClient for the current head are not verified.
Character profile persistence, body morph rendering integration and a local/default skin resolver are implemented experimentally. V4 growth and anchored UV are opt-in; outward yaw and self-collision are pending. Experimental self-collision is optional and off by default. Outward yaw, complete collision handling, HUD hiding and full Forge/runtime validation remain in the active roadmap.
