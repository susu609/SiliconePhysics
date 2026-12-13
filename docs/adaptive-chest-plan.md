# Adaptive Chest & Skin — Implementation Plan V2

Status: Phases 1–4 foundations implemented; Phase 4 standalone Java regression tests passed. Phase 3 visual approval, Forge validation, and runtime mesh/UV integration remain pending.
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

- [x] Add an adaptive profile with Size 0–300%, threshold and independent tilt/gap parameters.
- [x] Generate Outer first; add Inner only above the threshold with a finite embedded seed.
- [x] Grow Inner from the torso, keeping it smaller and closer to the centerline than Outer.
- [x] Add ChestSegment metadata (side, role, parent, stable ID) and ChestSeamResolver.
- [x] Align the Inner front/top edge to the Outer top plane using rotated coordinates.
- [x] Compute actual 3D intersection by YZ polygon clipping times X overlap; fall back to Outer-only if the chain fails validation.
- [x] Bound width and gap to avoid left/right intersections.
- [x] Test continuity of the Outer corners around the threshold, both front directions and parameter extremes.

Implementation notes: the adaptive generator is pure Java and exposed via
BreastModelBox.fitAdaptive; the original fit/render path is unchanged.
Outer dimensions scale by sqrt(Size / 100); width is capped to the available
half-torso width. A small embedded Inner seed keeps Outer placement continuous
as extension begins. Inner length is bounded to 85% of Outer depth, and its
height/width remain smaller. The adaptive profile's model-pixel gaps override
the legacy proportional gap only in the new preview path. The effective Inner
gap is bounded by Outer gap. A failed overlap test reports extensionFallback
and keeps a directly attached Outer. No new solver/UV/renderer is activated.
Visual seam quality and the finite seed's visibility require Phase 3 review.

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

- [x] Generate front, side and orthographic three-quarter views from the same Java geometry, not separate schematic formulas.
- [x] Show Inner, Outer, pivot, seam, exact intersection prism projection and lattice samples with CLI debug toggles.
- [x] Export and inspect Small (50%), Normal (100%), Large (180%) and XL (250–300%) silhouettes.
- [ ] Review Outer penetration into torso and the seam silhouette with the user.
- [ ] Obtain visual approval of the shape before proceeding to overlap physics.

### Offline preview usage

Run `./gradlew chestGeometryPreview` (Windows: `gradlew.bat chestGeometryPreview`).
Default output: `build/reports/chest-preview.svg`. Open the SVG in a browser.

Custom examples:

    ./gradlew chestGeometryPreview --args="--size 180,300 --debug --output build/reports/chest-debug.svg"
    ./gradlew chestGeometryPreview --args="--size 300 --inner-tilt 57.5 --outer-tilt 45 --overlap 0.25"

Options: --size (comma-separated percentages), --threshold, --inner-tilt,
--outer-tilt, --overlap (fraction), --inner-gap, --outer-gap (model pixels),
--width, --height, --depth, --top (torso ratios), --positive-z, --output.
Debug switches: --pivot, --seam, --overlap-region, --nodes, --wireframe,
or --debug for all. The fixed reference torso is 8 x 12 x 4 model pixels.
Lattice points are illustrative 2x2x2 / 3x3x3 samples from actual cuboids,
not the runtime solver lattice. Face painter sorting is approximate; no
surface clipping, UV or physics is activated. The current shape still shows
torso penetration at large sizes, which requires visual review.

Validation: compiled the dependency-free geometry and preview with
javac --release 17; reran 5,940 geometry cases and exported the five default
sizes, a debug sheet, and positive-Z cases including 0%, 1% and the threshold.
Gradle/Forge build and runClient were not executed.

## Phase 4 — Overlap Physics

- [x] Reuse rotated LatticeGenerator rest points and inverse-coordinate bindings.
- [x] Build Torso–Outer or Torso–Inner–Outer attachments from the actual overlap prism.
- [x] Extend SurfaceAttachmentConstraint to couple two weighted lattice samples, preserving animated rest displacement.
- [x] Allocate shared volume once, including triple overlap; scale existing tetrahedral node masses proportionally per segment.
- [x] Use stiffer Inner material (one quarter chest stretch/pose compliance) and attenuated regional response; expose side/depth response metadata.
- [x] Respect the existing node budget with Outer-only and base-only fallback; reject nonviable tiny segments.
- [x] Add regression tests for rest, union mass, seams, motion and budget fallback.
- [x] Execute the standalone Phase 4 regression tests and measure loaded seam behavior for the reference profiles.
- [ ] Validate more extreme profiles under dynamic load and verify the Forge build.
- [ ] Connect the new prepared lattice to PlayerSoftBodyPreview only once Phase 5 mesh/UV is ready.

AdaptiveChestPhysics is an isolated preparation API, not active in Minecraft.
Shared volumes are exact for the current X-rotated torso/segments topology
(at most three solids overlap); per-cube mass scaling is an approximation to
local density distribution. It does not remove overlapping tetrahedral volume
constraints or account for intersections with other vanilla limbs. Attachments
sample the intersection centroid and interior points toward prism vertices,
not just a line. XPBDSolver and SimulationClock remain unchanged. This is not
collision or a welded mesh. Visual approval of Phase 3 still remains pending.


### Phase 4 validation (offline)

Compiled the committed pure Java source subset with javac --release 17 and
verified its source blob hashes against commit bff29104c18e2252bdf8b23f0b2967dac4eb36ff.
AdaptiveChestPhysicsTest and AdaptiveChestGeometryTest passed: 14 physics
profiles, three full-body budget checks, and 5,940 geometry cases. A separate
measurement harness prepared 432 combinations of Size, angles, overlap and
front direction for the reference torso; no fallback occurred. Four loaded
reference cases (180% and 300%, both front directions, 128-node budget,
120 Hz, four iterations, 120 forcing steps and 240 recovery steps) gave:

| Metric | Worst observed |
| --- | ---: |
| Seam displacement error | 0.001093011 blocks |
| Absolute stretch strain | 0.016693605 |
| Relative total tetrahedral volume error | 0.000699967 |
| Final pose error | 0.000095477 blocks |

Each loaded case used 94 nodes, 661 constraints, and 36 seam sample pairs.
These are offline measurements for the reference torso only, not performance
or visual results for a full player. The tetrahedral volume measure is not
the deformed union volume. Inner motion gain is 35% of Outer; inner stretch
and pose compliance are 25% of Outer. Seam samples are the centroid plus
unique points toward intersection vertices (not a fixed nine-point limit).
The full Gradle build, full smoke suite and Minecraft runClient were not run.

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
