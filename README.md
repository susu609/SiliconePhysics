# SiliconePhysics

Experimental adaptive client-side soft-body physics for Minecraft Forge 1.20.1 (47.4.28), Java 17.

## Development

- Windows: `gradlew.bat build`
- Linux/macOS: `./gradlew build`
- The standard build runs the standalone `softBodySmokeTest`.
- Run `gradlew.bat runClient`, create a world, press F5, then walk, jump and stop to inspect the local-player preview.
- Press F8 in game to open the configuration screen. Apply saves and activates changes without restarting. Close discards unapplied edits.
- Settings are stored in `config/siliconephysics-client.toml` on Apply. Development JVM flags enable physics and chest preview on first use; packaged runs default to disabled until enabled in configuration.

## Configuration

Eight tabs: General, Material, Geometry, Body, Motion, Collision, Performance and Debug. The screen has vanilla sliders, toggles, page navigation, per-tab reset, Defaults, Revert and Apply. Unsupported features are disabled and labelled Planned; adaptive lattice and normal recalculation are fixed on.

Material, geometry, chest profile and solver settings rebuild the template on the next render. Motion, gravity, skin visibility, armor visibility and debug controls take effect without rebuilding. The screen does not pause the game. On sufficiently large GUI scales the schematic reflects draft geometry; it is not a separate simulated 3D entity.

The Debug tab controls the actual third-person wireframe, node markers, stretch edges and pose targets. Metrics HUD reports node/constraint counts, volume ratio, strain, pose error and elapsed simulation update time (not GPU time or individual substep time).

## Adaptive chest preview

The original `BreastModelBox` generates torso-relative solids with adjustable proportional width, height, depth, top offset, gap and front direction. The rear nodes attach to the torso lattice; skin overlays share physical nodes. Chest armor can hide the additional mesh while its physical nodes remain active. Side UV stretching, seams, armor clipping and self-collision remain limitations. This is not a compatibility adapter for Wildfire's mod.

## Validation

The earlier solver and adaptive geometry smoke test passed on the user's Windows development machine. The configuration update adds new assertions but has not been rebuilt or launched in Minecraft. See docs/design.md.
