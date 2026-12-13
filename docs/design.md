# Architecture and status

Core: block-unit adaptive lattice, tetrahedral volume constraints, XPBD stretch and soft pose constraints, mass distribution, bounded timestep, per-entity state, trilinear mesh binding and face normals. Material values are game estimates, not calibrated silicone parameters.

The experimental vanilla adapter captures cuboid vertices and UVs through Cube.compile, and uses ModelPart.visit for transforms. The local-player preview replaces only the main third-person model pass, with basic skin overlay displacement. It simulates in model space with approximate inertial forcing, not the planned world-aligned frame. The preview is opt-in outside development.

Limitations: geometry classification only detects flat and exact duplicate cubes; no volumetric union, semantic general overlay classification, automatic joint inference, integrated world or self-collision, armor/item deformation, first person or other entity adapters. Explicit joint generation and plane collision are available in core but not yet wired into the preview. No dynamic LOD or shader integration.

Test harness: softBodySmokeTest. No Forge build, smoke test execution or Minecraft run has been verified. Validate the Mixin target and UV winding in game before expanding coverage.

## Adaptive chest preview

The optional original `BreastModelBox` generates two torso-relative solids using normalized width, height, depth, top offset and gap. Front direction is explicit. Each solid uses its own volume lattice; rear nodes attach to trilinear torso surface weights using XPBD constraints. UVs are projected from the existing front texture; side textures are stretched, and the jacket reuses the same nodes. Development enables `-Dsiliconephysics.chestPreview=true`; packaged runs require it together with `-Dsiliconephysics.playerPreview=true`. The current player adapter uses negative Z as front and hides added surfaces with chest armor; the extra solids remain simulated. This is not an adapter for Wildfire's mod. No code from that mod is copied. Appearance, seams, armor clipping, self-collision and Forge runtime compatibility are not validated. Geometry and recovery assertions are included in the smoke test, but the test has not been executed.

## Configuration overlay

F8 opens a non-pausing staged Screen. The config manager saves bounded scalar values to config/siliconephysics-client.toml, then swaps the active snapshot. Template-affecting changes clear model caches and physics instances; motion, gravity and visibility/debug options do not. All geometry dimensions are validated together. Debug lines render in model space and the HUD reports measured metrics. The screen uses a schematic, not a second simulated entity. World collision, self-collision, independent movement source controls, configurable joint compliance, armor resistance and LOD remain disabled Planned controls. Adaptive lattice and normal reconstruction remain always on. The latest GUI, config tests and rendering changes require a new build and runtime verification.

## Joint continuity and regional response

The humanoid preview now explicitly links head, arms and legs to the torso. JointSurfaceBuilder chooses the child face nearest its local pivot (normalized by geometry size), projects its bind-pose nodes into the torso lattice, and constrains the difference between physical and animated displacement along each axis. These are soft-body displacement attachments, not rigid animation locks or welded meshes. Vanilla joint gaps and extreme poses may still require seam geometry or collision handling.

Chest regions have at least 3x3x3 nodes each, independent stretch and pose compliance multipliers, regional damping, separate inertial response and gait-driven acceleration. The minimum player node budget is 128. MotionSampler uses game-tick velocity changes, rotates opposing acceleration into model space, and adds ground-only gait to the chest nodes. Force magnitudes are capped. New configuration controls are active in Material and Motion. Defaults are initial game tuning, not calibrated material properties. No new Forge runtime or visual validation has been performed; smoke tests now include joint and regional checks.
