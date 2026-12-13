# SiliconePhysics

Experimental adaptive client-side soft-body physics for Minecraft Forge 1.20.1 (47.4.28), Java 17.

## Development

- Windows: `gradlew.bat build softBodySmokeTest`
- Linux/macOS: `./gradlew build softBodySmokeTest`
- Run `gradlew.bat runClient`, create a world, press F5, walk, jump and stop to inspect the local-player preview.
- Development runs set `-Dsiliconephysics.playerPreview=true`; packaged runs are opt-in with the same JVM property.

The preview is not validated in Minecraft yet. Only third-person local-player base body and basic outer skin are targeted. Armor, held items, first person, full world-space collision and automatic joint inference remain out of scope. See docs/design.md.

## Adaptive chest preview

The optional original `BreastModelBox` generates two torso-relative solids using normalized width, height, depth, top offset and gap. Front direction is explicit. Each solid uses its own volume lattice; rear nodes attach to trilinear torso surface weights using XPBD constraints. UVs are projected from the existing front texture; side textures are stretched, and the jacket reuses the same nodes. Development enables `-Dsiliconephysics.chestPreview=true`; packaged runs require it together with `-Dsiliconephysics.playerPreview=true`. The current player adapter uses negative Z as front and hides added surfaces with chest armor; the extra solids remain simulated. This is not an adapter for Wildfire's mod. No code from that mod is copied. Appearance, seams, armor clipping, self-collision and Forge runtime compatibility are not validated. Geometry and recovery assertions are included in the smoke test, but the test has not been executed.
