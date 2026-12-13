# Adaptive Chest & Skin — Implementation Plan V2

Status: V3 phases A–E implemented; standalone V3 and V2 regression suites passed. Forge build, runtime review and visual approval remain pending. See [Adaptive Chest V3](adaptive-chest-v3.md). Historical V2 phases below document the original implementation.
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
- [x] Connect the new prepared lattice to PlayerSoftBodyPreview behind the adaptive configuration toggle.

AdaptiveChestPhysics was implemented as an isolated preparation API in Phase 4; Phase 6 wires it into the experimental player renderer.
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

- [x] Implement convex face subtraction against rotated cuboids, with coplanar ownership.
- [x] Bind clipped polygons to rest-space lattices, subdividing along owner lattice planes and mesh spacing.
- [x] Capture all six torso face UV regions independently for base and jacket.
- [x] Provide FIXED, ADAPTIVE and EXPANSION modes, retaining the original skin texture.
- [x] Use a shared rest-space projection for Inner/Outer in adaptive modes, preserving side-specific UV regions.
- [x] Split faces at UV clamp boundaries; repeat edge texels rather than extrapolate into unrelated skin regions.
- [x] Provide separate jacket mesh UVs on the same physical geometry.
- [x] Select a deterministic common lattice for identical rest-space seam vertices.
- [x] Add offline regression tests for both front directions, multiple sizes/modes, bounded UVs, exterior surface area and seam UVs.
- [x] Execute standalone mesh regression tests across 36 size/front/mode combinations.
- [ ] Verify actual asymmetric/transparent skins in game.
- [x] Integrate with PlayerSoftBodyPreview and cache by applied profile, with complete torso/jacket fallback when chest is hidden.
- [ ] Verify deformed seam continuity, lighting, winding, z-fighting and vertex cost.
- [ ] Consider a dynamic texture only if the UV-only approach is insufficient.

Implementation: AdaptiveChestMesh, SkinUVLayout and ChestUVMapper. The output
is a clipped rest-space surface, not a welded deformed manifold. Matching
seam vertices select the same lattice, but T-junctions and interpolation
between independently deformed faces can still cause gaps. UV projection
uses torso-local X and Y plus a forward-depth contribution; EXPANSION
prioritizes a 16 texels/block reference in that projected domain, not exact
surface-geodesic density. FIXED uses per-face regions. Base torso UVs are
preserved; chest UVs use half-texel-inset bounds. Jacket uses the same
geometry with separately captured UVs; layer visibility and geometric
offset remain renderer responsibilities. No texture allocation or pixel
readback is required. The mesh must be cached after configuration Apply,
not regenerated per frame. Maximum 32,768 quads per layer; oversize or
invalid layouts must trigger a safe legacy fallback during integration.
Do not activate clipped torso surfaces when chest surfaces are hidden.

Validation: compiled the dependency-free sources with javac --release 17
and successfully executed AdaptiveChestGeometryTest (5,940 parameter cases),
AdaptiveChestPhysicsTest and AdaptiveChestMeshTest (36 combinations). The
compiled sources matched Git blob hashes. Forge build, complete
SoftBodySmokeTest and runClient have not been executed.

Reference approach: original implementation inspired by per-face UV mapping
in [Gender Mod 1.20.1](https://github.com/FemaleGenderMod/FemaleGenderMod/blob/forge-1.20.1/src/main/java/com/wildfire/render/WildfireModelRenderer.java)
and its [UV layout configuration](https://github.com/FemaleGenderMod/FemaleGenderMod/blob/multiloader/common/src/main/java/com/wildfire/common/config/UVs.java).
No source copied and no mod dependency. Missing skin artwork cannot be recovered.

## Phase 6 — Configuration & UI

- [x] Add staged F8 Body controls for Adaptive Chest, Size, Inner threshold, independent tilts/gaps and edge overlap.
- [x] Retain existing Width, Height, Depth, Top offset, legacy gap and front direction controls.
- [x] Add a Fixed/Adaptive/Expansion texture mode cycle; retain live jacket visibility.
- [x] Display front and side reference projections from the same adaptive geometry generator, with a geometry-fallback indicator.
- [x] Validate coupled gap fields and preserve legacy configurations; retain Apply, Revert and Defaults.
- [x] Rebuild runtime geometry/UV templates only after relevant applied changes, not while dragging sliders or every frame.
- [x] Add runtime preparation using AdaptiveChestPhysics and AdaptiveChestMesh, retaining limb joints, held item bindings and animation response.
- [x] Keep uncut torso/jacket surfaces for armor hiding and fall back to the legacy preparation path on adaptive preparation errors.
- [x] Execute the standalone configuration and reference-preview regression tests.
- [ ] Validate Forge compilation, F8 behavior and the actual Minecraft render.

Existing TOML files without adaptive_chest retain legacy geometry. Fresh defaults
enable adaptive geometry, but the overall physics/chest enable flags still
control activation. To migrate an existing profile, enable Adaptive chest in
F8 > Body and Apply. Defaults / Reset Body use the new adaptive defaults.
Size 0 disables chest geometry in adaptive mode. The legacy proportional gap
remains a legacy setting; adaptive gaps are in model pixels and the Inner
gap cannot exceed Outer gap. The preview uses the same reference torso and
geometry generator but not the runtime lattice, clipping or UVs.

| Setting | Default | Range |
| --- | --- | --- |
| Adaptive chest | On for fresh config | Off / On |
| Size | 100% | 0–300% |
| Inner threshold | 100% | 80–200% |
| Inner tilt | 57.5 degrees | 20–70 degrees |
| Outer tilt | 20 degrees | 0–45 degrees |
| Edge overlap | 25% | 10–70% |
| Inner gap | 0.10 model px | 0–0.50 model px |
| Outer gap | 0.25 model px | 0–1 model px |
| Texture mode | Adaptive | Fixed / Adaptive / Expansion |

Runtime preparation reuses captured skin UVs and the existing template cache.
Adaptive seams are not welded after deformation. Armor hiding selects the
uncut torso/jacket on the same physics lattice (chest nodes remain simulated).
Preparation errors are logged and fall back to legacy chest proportions;
Size 0 is respected. Any unrecoverable renderer error retains vanilla fallback.
The new runtime path is experimental; no new Minecraft build/run result is
claimed. Configuration changes and preview geometry remain client-only.

Validation: compiled the dependency-free source subset with javac --release 17.
AdaptiveChestConfigTest, AdaptiveChestGeometryTest (5,940 cases),
AdaptiveChestPhysicsTest and AdaptiveChestMeshTest passed. The four locally
added/copied configuration, geometry-panel, legacy box and configuration-test
sources match the draft Git blob hashes. Minecraft-dependent renderer, screen
and config-manager integration have not been compiled or executed here.

### In-world side-panel configuration

F8 uses two edge-aligned panels with no center background or schematic.
The actual local player remains visible in the world. Opening the screen
temporarily selects the front third-person camera; the View button switches
front/back and removal restores the previous camera. The screen does not
pause singleplayer and does not forward movement or attack input.

Draft changes are previewed in memory after five client ticks without a new
edit (roughly 250 ms at 20 TPS), so dragging does not rebuild the template
every frame. Apply writes the config and commits the preview; Revert or
screen removal clears unsaved changes. Template revision tracks effective
configuration changes, including preview cancellation. Camera collisions
with blocks and actual render behavior require in-game validation.
The old offline geometry tool remains available. SidePanelLayoutTest passed
30 GUI-size combinations using javac --release 17 (layout arithmetic only).
Minecraft-dependent screen and preview lifecycle still need runtime testing.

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
