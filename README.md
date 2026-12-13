# SiliconePhysics

Experimental adaptive client-side soft-body physics for Minecraft Forge 1.20.1 (47.4.28), Java 17.

## Development

- Windows: `gradlew.bat build softBodySmokeTest`
- Linux/macOS: `./gradlew build softBodySmokeTest`
- Run `gradlew.bat runClient`, create a world, press F5, walk, jump and stop to inspect the local-player preview.
- Development runs set `-Dsiliconephysics.playerPreview=true`; packaged runs are opt-in with the same JVM property.

The preview is not validated in Minecraft yet. Only third-person local-player base body and basic outer skin are targeted. Armor, held items, first person, full world-space collision and automatic joint inference remain out of scope. See docs/design.md.
