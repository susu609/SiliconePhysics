# Adaptive Chest & Skin — Implementation Plan V2

Status: Phase 1 foundation implemented; test execution and later phases pending.
Target: Minecraft Java 1.20.1, Forge 47.4.28, Java 17, official mappings.

## Design contract

Extend the existing BreastModelBox and soft-body pipeline rather than replace them.
Keep sharp-edged Minecraft cuboids, with no rounded geometry. Size 0% disables
chest geometry. Small and normal sizes have one Outer cuboid per side. Above the
extension threshold, a smaller Inner cuboid gradually emerges near the torso and
centerline. Outer remains larger and may move outward and downward. Both cuboids
have independently adjustable X rotations.

Align a selected Inner edge with the intended Outer seam, preserving a
positive-volume overlap rather than forcing entire faces to coincide. A visible
edge alignment alone is not a sufficient physical attachment. Avoid disjoint
geometry, accidental left/right intersections and discontinuities at the
extension threshold. Maintain the existing vanilla gameplay and hitboxes.

## Phase 1 — Rotated Cuboid Foundation

- [x] Extend ModelGeometry.Cube with a rest pivot and X rotation; preserve the existing constructor and zero-rotation behavior.
- [x] Implement forward and inverse coordinate transforms, normalized point sampling, containment and corner enumeration.
- [x] Keep volume and local dimensions independent of rotation; update duplicate classification and joint coordinate mapping.
- [ ] Audit adaptive chest attachment and UV projection when rotated chest segments are enabled (Phases 2, 4 and 5).
- [x] Add regression tests for round trips, positive/negative front directions, unchanged vanilla cuboids, lattice mass and rotation-invariant volume.
- [ ] Execute regression tests and validate the Forge build.

## Phase 2 — Adaptive Geometry & Edge Alignment

- [ ] Add an adaptive profile with Size 0–300%, threshold and independent tilt/gap parameters.
- [ ] Generate Outer first; add Inner only above the threshold and minimum viable geometry size.
- [ ] Grow Inner continuously from the torso, keeping it smaller and closer to the centerline than Outer.
- [ ] Add ChestSegment metadata (side, role, parent, stable ID) and ChestSeamResolver.
- [ ] Align selected edges using the rotated local coordinate frames rather than independent fixed offsets.
- [ ] Check actual 3D overlap and torso attachment; adjust placement within bounded limits or fall back safely.
- [ ] Prevent left/right intersections and invalid or degenerate geometry.
- [ ] Verify continuity around the threshold and preserve the existing one-cuboid path where applicable.

Initial seam construction for negative-Z front (model Y points down):

    u(theta) = (0, sin(theta), -cos(theta))
    E = A + innerLength * u(innerTilt)
    d = min(innerLength * overlapRatio, outerDepth * 0.35)
    B = E - d * u(outerTilt)

A is the Inner anchor, E the intended seam and B an initial Outer origin.
This is only a placement seed, not a proof of intersection. Resolve the actual
selected edges and X extents; validate volumetric overlap, torso contact and
the silhouette. Mirror the construction for positive-Z front. Keep the Outer
anchor continuous when Inner is absent or first appears.

## Phase 3 — Geometry Preview

- [ ] Generate front, side and perspective views from the same Java geometry, not separate schematic formulas.
- [ ] Show Inner, Outer, pivot, seam, overlap and lattice samples with debug toggles.
- [ ] Review Small (50%), Normal (100%), Large (180%) and XL (250–300%) silhouettes.
- [ ] Obtain visual approval of the shape before proceeding to overlap physics.

## Phase 4 — Overlap Physics

- [ ] Adapt LatticeGenerator to rotated rest points and inverse-coordinate bindings.
- [ ] Attach Outer directly to torso when Inner is absent; otherwise attach Inner to torso and bind Outer to Inner within their overlap.
- [ ] Reuse SurfaceAttachmentConstraint and MeshBinding; preserve animated rest displacement and couple multiple points rather than a single pivot.
- [ ] Define overlap-aware mass distribution, avoiding duplicate mass while keeping every simulated node's mass valid.
- [ ] Use a stiffer supporting Inner region and softer Outer region with existing regional material/motion controls.
- [ ] Update regional depth response and side classification for rotated geometry.
- [ ] Respect node budgets: baseline six body cubes at 8 nodes each, two Outer regions at 27 each, two Inner regions at 8 each = 118 minimum nodes.
- [ ] Handle tiny Inner segments without singular masses or zero-volume tetrahedra; use bounded fallback when resolution is insufficient.
- [ ] Test rest stability, seam separation, strain, volume and motion under load.

Keep XPBDSolver, SimulationClock and the existing animation sampling architecture.
Do not use a solver change to hide invalid rest geometry.

## Phase 5 — Surface Mesh & Adaptive UV Mapping

### 5A — Surface mesh

- [ ] Remove only occluded portions of intersecting faces, not entire partially visible faces.
- [ ] Bind generated/clipped vertices to the existing lattice and reconstruct normals from deformed geometry.
- [ ] Avoid visible holes, internal surfaces, z-fighting and seam separation during deformation.

### 5B — Face UV layouts

- [ ] Separate UV layout from geometry using explicit face, left/right and base/jacket identifiers.
- [ ] Read the original player's skin, using bounded torso UV regions; preserve asymmetric designs.
- [ ] Implement independent per-face mappings inspired by Wildfire's Female Gender Mod.
- [ ] Provide a FIXED mode for conventional per-face UV mapping.

### 5C — Adaptive allocation and pixel expansion

- [ ] Implement ADAPTIVE mode as the default: allocate a coherent rest-space UV domain across visible Inner and Outer surfaces.
- [ ] Keep original pattern regions intact where practical; expand boundary texels when geometry exceeds the available source region.
- [ ] Implement EXPANSION mode prioritizing pixel density (reference: one skin texel per model pixel, 16 model pixels per block).
- [ ] Split mesh into UV strips or cells and sample edge texel centers with nearest filtering; do not rely on unclamped UV extrapolation.
- [ ] Handle front, top, bottom, side and visible rear portions with bounded source coordinates.
- [ ] Preserve independent left/right patterns; never assume symmetry.
- [ ] Reuse the original skin texture without allocating a new GPU texture in the initial implementation.

### 5D — Seam continuity and overlays

- [ ] Resolve UV coordinates consistently along the visible intersection seam; avoid duplicate clothing motifs and unrelated skin regions.
- [ ] Map jacket separately, preserving alpha, visibility and the same physical deformation.
- [ ] Cache rest-space geometry and UV data; no texture generation or UV layout rebuild per simulation frame.
- [ ] Test seam continuity, texel density and vertex cost at XL with plain, striped, asymmetric and transparent-overlay skins.
- [ ] Consider dynamic texture generation only if the UV-only approach cannot meet visual or performance requirements.

Proposed package: client/render/uv/ (UVRegion, UVLayout, ChestUVMapper,
AdaptiveUVAllocator, PixelExpansion, SeamUVResolver). These names are provisional.
An original implementation is intended, not a dependency on or copy of Gender Mod.
The reference mod uses the existing skin and per-face UV layouts; it does not
synthesize missing skin detail. Pixel expansion similarly cannot recover artwork
that was never present in the skin.

References:
- [GenderLayer (Forge 1.20.1)](https://github.com/FemaleGenderMod/FemaleGenderMod/blob/forge-1.20.1/src/main/java/com/wildfire/render/GenderLayer.java)
- [WildfireModelRenderer (Forge 1.20.1)](https://github.com/FemaleGenderMod/FemaleGenderMod/blob/forge-1.20.1/src/main/java/com/wildfire/render/WildfireModelRenderer.java)
- [UV layout configuration (multiloader)](https://github.com/FemaleGenderMod/FemaleGenderMod/blob/multiloader/common/src/main/java/com/wildfire/common/config/UVs.java)

## Phase 6 — Configuration & UI

- [ ] Add staged F8 Body controls for Size, Inner threshold, independent tilts/gaps and edge overlap.
- [ ] Retain existing Width, Height, Depth, Top offset and front direction controls.
- [ ] Add texture mode and adaptive pixel expansion options; preserve jacket visibility.
- [ ] Use the same geometry generator for the F8 preview; show invalid profiles and safe fallback.
- [ ] Validate coupled fields and migrate existing config defaults safely; retain Apply, Revert and Defaults.
- [ ] Rebuild geometry/UV templates only after relevant applied changes, not while dragging sliders or every frame.

Initial tuning proposals (subject to Phase 3 approval):

| Setting | Default | Range |
| --- | --- | --- |
| Size | 100% | 0–300% |
| Inner threshold | 100% | 80–200% |
| Inner tilt | 57.5 degrees | 20–70 degrees |
| Outer tilt | 20 degrees | 0–45 degrees |
| Edge overlap | 25% | 10–70% |
| Inner gap | 0.1 model px | 0–0.5 model px |
| Outer gap | 0.25 model px | 0–1 model px |
| Automatic edge alignment | On | Always on |
| Texture mode | ADAPTIVE | FIXED / ADAPTIVE / EXPANSION |

Gap settings must be validated together with actual segment widths and torso
proportions. Keep the existing proportional profile controls; decide migration
semantics explicitly rather than silently overriding saved values.

## Phase 7 — Validation & Balancing

- [ ] Test Size 0, 1, 50, 100, 101, 180, 250 and 300%, and all supported tilt extremes.
- [ ] Check transitions at the Inner threshold, including tiny or fully occluded segments.
- [ ] Check intersection, mass, finite node states, strain and volume ratio.
- [ ] Test idle, walking, sprinting, jumping, turning, attacks, swings and charged item use.
- [ ] Check standard/slim players, asymmetric skins, jacket alpha and armor hiding.
- [ ] Check seam clipping, UV leakage, normals, z-fighting and held-item regressions.
- [ ] Measure FPS, solver time, node count and render vertex count.
- [ ] Run Gradle build, softBodySmokeTest and runClient; record actual results and screenshots.

## Deferred backlog

- [ ] Self-collision between soft-body regions and world collision integration.
- [ ] Armor adaptation, first-person rendering, head equipment, cape and elytra.
- [ ] Additional entity adapters beyond the local third-person player.
- [ ] Optional custom UV editor and dynamic texture fallback.
- [ ] Dynamic LOD and further render optimization.

## Delivery order and scope

Phases 1–3 establish the approved geometry. Phases 4 and 5 can be developed
against that geometry, then integrated through Phase 6 and validated in Phase 7.
Keep MeshBinding, SurfaceAttachmentConstraint, AttachmentResolver,
AnimationMotionSampler and the core XPBD architecture reusable. No changes to
vanilla hitboxes or server gameplay.

Suggested commits:

    feat(geometry): support rotated cuboids
    feat(chest): add adaptive edge alignment
    feat(debug): add chest geometry preview
    feat(physics): bind overlapping chest regions
    fix(render): remove internal chest surfaces
    feat(uv): add adaptive chest UVs
    feat(config): add adaptive chest settings
    test(chest): validate adaptive geometry

This document is a roadmap, not a claim of implementation or test success.
