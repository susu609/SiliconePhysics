# Architecture and status

Core: block-unit adaptive lattice, tetrahedral volume constraints, XPBD stretch and soft pose constraints, mass distribution, bounded timestep, per-entity state, trilinear mesh binding and face normals. Material values are game estimates, not calibrated silicone parameters.

The experimental vanilla adapter captures cuboid vertices and UVs through Cube.compile, and uses ModelPart.visit for transforms. The local-player preview replaces only the main third-person model pass, with basic skin overlay displacement. It simulates in model space with approximate inertial forcing, not the planned world-aligned frame. The preview is opt-in outside development.

Limitations: geometry classification only detects flat and exact duplicate cubes; no volumetric union, semantic general overlay classification, automatic joint inference, integrated world or self-collision, armor/item deformation, first person or other entity adapters. Explicit joint generation and plane collision are available in core but not yet wired into the preview. No dynamic LOD or shader integration.

Test harness: softBodySmokeTest. No Forge build, smoke test execution or Minecraft run has been verified. Validate the Mixin target and UV winding in game before expanding coverage.
