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
path remains available. Fixed, Adaptive, Expansion, Anchored and Segmented UV (default) use the
selected skin. Debug controls expose lattice, stretch edges, targets and
solver metrics. Experimental full-body and block collision use weighted lattice contacts. New configs enable them; existing explicit self-collision settings are retained.

The F8 Jiggle tab controls a separate damped chest motion driver and has a stationary test pulse. It does not change V3 geometry or UV.

F8 Chest includes automatic aspect ratio, with independent left/right attachment pivots. F8 Collision includes block bounds, temporal sampling and friction.

The latest chest tuning prioritizes arm animation in direct contacts and adds an optional adaptive XL collision/mesh budget and Jiggle mesh follow strength.

Wedge chest is the default V3 shape, with an acute truncated root, independent left/right anchors and a single tapered lattice per side. Rect retains the previous Inner/Outer shape.

## Documentation

- [Character Customization — active roadmap](docs/character-customization-plan.md)
- [Adaptive Chest V3](docs/adaptive-chest-v3.md)
- [Adaptive Chest V2 — historical plan](docs/adaptive-chest-plan.md)
- [Wedge chest](docs/wedge-chest.md)
- [Chest aspect and pivots](docs/chest-aspect.md)
- [Interpolated collision](docs/interpolated-collision.md)
- [Chest jiggle](docs/chest-jiggle.md)
- [Orbit camera](docs/config-orbit-camera.md)
- [Architecture notes](docs/design.md)

## Validation

Six new standalone Java suites passed against 29 hash-verified source files
at code commit `6a33663`. See the [active roadmap](docs/character-customization-plan.md)
for exact results and remaining work. A full Forge checkout failed because
the execution environment could not resolve github.com; Gradle and RunClient
were not executed. Character customization, Segmented UV and
self-collision integrations remain experimental pending a local Forge build.
