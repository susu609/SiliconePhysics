# Character Customization — Roadmap

Status baseline: `4592a682653d9e4cf8602a852a20c37cfb1a6b73`.

This is the active feature backlog. The adaptive chest V2/V3 documents and
orbit camera document retain historical implementation details. A checked
item means code exists, not that a new Forge build or runtime test passed.

## Existing foundation

- [x] Client-only local-player third-person soft body rendering.
- [x] Adaptive lattice, XPBD stretch/volume/pose, limb attachments and hand
  attachment corrections.
- [x] Chest V3 pixel dimensions, threshold-based Inner/Outer extension,
  shared volume accounting and heavy-body response.
- [x] Rest-space clipped mesh, Fixed/Adaptive/Expansion UV, jacket UV mapping.
- [x] Staged F8 configuration with debounced live preview, Apply/Revert and
  two edge-aligned panels.
- [x] F8 orbit camera implementation: drag, scroll zoom, reset and restore
  original camera on removal.
- [ ] Verify latest Forge build and orbit camera in Minecraft.

## Phase 1 — Character Foundation

- [x] Define versioned CharacterProfile, SkinProfile and BodyMorph data,
  with the existing physics settings represented without duplicating them.
- [x] Store named profiles in config/siliconephysics/characters/.
- [x] Create, duplicate, rename, select and delete profiles (protect the
  default and active profile; use stable identifiers).
- [x] Migrate siliconephysics-client.toml without losing existing settings.
- [x] Keep draft preview separate from persisted profile; atomic saves,
  validation, malformed-file recovery and safe paths.
- [x] Tests for profile round-trip, migration, switching and cancellation.

Phase 1 implementation: versioned UTF-8 Java properties rather than JSON,
to keep persistence dependency-free. The legacy TOML remains untouched as
a migration backup. Store CRUD and manager APIs exist; profile management
widgets are still Phase 6. The manager uses the selected profile for F8
physics Apply, preserves unknown scalar keys, and refuses to overwrite
unreadable profiles. The independent CharacterStoreTest passed using
javac --release 17. Minecraft-dependent manager integration is unverified.

## Phase 2 — Body Morph

- [x] Height presets: Petite 80%, Short 90%, Normal 100%, Tall 110%,
  Very Tall 120%, Giant 130%; custom 75–135% (proposed visual ranges).
- [x] Uniform and proportional modes; independent head, torso, arm, leg
  length and torso width; classic/slim compatibility.
- [x] Keep feet on the ground and recompute part pivots, joint anchors,
  animated targets and attachment frames coherently.
- [x] Apply morph to the actual geometry before lattice/chest generation.
  Do not merely scale the final render while leaving collision unchanged.
- [x] Approximate orbit center using profile height.
- [ ] Fit zoom and orbit target to actual morphed/deformed bounds.
- [x] Standalone rest-layout identity, extreme proportions and foot-plane arithmetic (1,296 cases).
- [ ] Verify animated walking, sitting, swimming and hand alignment in Minecraft. Vanilla hitbox remains unchanged.

Phase 2 implementation: BodyMorphLayout computes six-part rest geometry and
pivot offsets. The player preview morphs source cuboids before generating
lattices, reuses normalized skin UVs, offsets bind/animated pivots, and
compares held-item attachments with the original vanilla hand frame. Skin
overlay dimensions use the same per-part scale. BodyMorphLayoutTest passed
1,296 combinations using javac --release 17. The renderer integration is
not Forge-compiled or visually verified. The initial implementation uses
fixed rest offsets during vanilla animations; crouching/swimming, armor,
head equipment and first-person alignment still need work. Values can be
edited in the profile or through the manager API; F8 widgets are Phase 6.
Morph currently requires the enabled local-player soft-body renderer.

## Phase 3 — Skin Library

- [x] Account skin, nine vanilla defaults (Steve, Alex, Noor, Sunny, Ari,
  Zuri, Makena, Kai, Efe; verify available 1.20.1 resources and variants),
  and local PNG files in config/siliconephysics/skins/.
- [x] Support 64x64 PNG and validated legacy 64x32 conversion.
- [x] Explicit classic/slim selection for local and default skins; choose model and skin consistently.
- [x] Local file scanning and texture refresh API.
- [x] Thumbnails, name search, refresh/open-folder UI.
- [x] Client texture registration/cache, resource reload, cleanup and
  missing/corrupt image fallback; no texture creation per frame.
- [x] Preserve transparent outer layers and asymmetric artwork; local
  appearance is not automatically shared with other players.

Phase 3 implementation: LocalSkinLibrary scans PNG basenames and validates
headers before decoding (1 MiB maximum, 64x32 or 64x64 only). Legacy limbs
are mirrored into the modern layout; base opacity and overlay alpha are
handled independently. LocalSkinLibraryTest passed, including malformed
files, traversal rejection and asymmetric legacy samples. The client cache
resolves one active texture and matching renderer model, checks vanilla
resource availability, and releases dynamic textures on change/reload/logout.
Invalid selection falls back to the account. Account mode uses the account
model; legacy skins use Classic. Default resource names follow 1.20.1
wide/slim paths; actual packaged resources and runtime mixins are unverified.
F8 skin selection and thumbnails remain Phase 6. Profile skin can be set
through the manager API or saved file.

## Phase 4 — Chest V4

- [x] Size becomes a growth parameter, not an absolute width at all sizes.
  Preserve V3/Legacy compatibility and define migration explicitly.
- [x] Small-size growth: broad, shallow patch emerging from torso rather
  than tiny protruding cubes. Zero remains flat. Proposed 4 px baseline.
- [x] Reduce width growth above 4 px (initial candidate 40%); independent
  height/depth curves, with softer depth growth above 8 px.
- [x] Small-size pitch starts near zero and grows smoothly.
- [ ] Outward Y yaw mirrored by side, mild and size-dependent; prototype
  angles and projected width before selecting defaults.
- [ ] Add general rotated cuboid transforms and replace X-only intersection
  assumptions in seam placement and shared-volume accounting before yaw.
- [x] Grow a short, thicker Inner only beyond the configurable threshold
  (initial candidate 8); maintain a near-center attachment and continuous
  Outer placement. Keep cuboid style and test positive overlap.
- [x] Anchor-based UV: upper torso source region, side-specific and
  base/jacket-aware. Preserve artwork in large shapes; no leakage into
  unrelated lower torso texels; avoid repeated edge-color dominance.
- [ ] Java-derived preview for flat, small, 4, 6, 8, threshold+step and XL;
  inspect front/side/top, both sides and actual skins.
- [ ] Rebalance material/force after final geometry; retain V3 heavy
  response as baseline, measure strain, sag, recovery and seam error.

Phase 4 partial implementation: opt-in V4 growth curve and fourth UV mode,
Anchored. V3 remains the default; no automatic migration of the existing
appearance. V4 dimensions scale with captured torso proportions; for the
reference torso the Outer width is capped at 6 px per side, height follows
Size and aspect, and depth grows more slowly above 8. Inner uses a shorter
extension and thicker cross section. Anchored UV maps the side's shared
rest-space domain into four source texel rows around the attachment top.
This avoids sampling distant lower torso rows but does not reconstruct
missing artwork. Both new controls are independently selectable in F8.
ChestGrowthCurveTest passed 13,851 growth cases and anchored projection
arithmetic with javac --release 17. Integrated geometry/seam, mesh/UV and
Forge tests have not run. Outward yaw and multi-axis intersection remain
unimplemented; no yaw is applied. Further force tuning and visual approval
remain pending.

## Phase 5 — Self-Collision

- [x] Collision group/filter: arms–chest and opposite Outer regions first.
  Exempt intentional Inner/Outer and torso support overlap, joints and
  cosmetic overlays. Do not treat the entire render mesh as colliders.
- [x] Broad-phase bounds and narrow-phase contact generation from surface
  lattice samples and deformed faces; handle already-overlapping poses.
- [x] Weighted unilateral XPBD contact constraint between regions, refreshed
  as the solver progresses. Existing node-plane CollisionConstraint is
  not yet a two-body contact implementation.
- [x] Initial zero-restitution normal velocity correction.
- [ ] Friction, animation-priority policy and in-game hand/joint checks.
- [ ] Bound contacts, handle fast movement, test rest contact, arm swing,
  opposite-side contact, extreme dimensions and solver convergence.
- [ ] Extend to other limb/body pairs with joint exemptions.
- [x] Experimental F8 toggle, contact margin and per-pair limit.
- [ ] Debug contact points/normals/penetration depth.
- [ ] World collision is a separate follow-up, not part of first delivery.

Phase 5 partial implementation: oriented lattice boundary triangles,
node and triangle-centroid samples, AABB broad phase, nearest-triangle
barycentric contacts and winding-number interior test. Contacts are
refreshed each solver iteration with a bounded number of deepest contacts
per pair, two-way hard XPBD projection, and a normal velocity correction
to suppress artificial restitution. The initial scope is arms versus
Outer and opposite Outer regions (Inner/joints/overlays excluded). F8
Self-collision is OFF by default; armor-hidden chest disables contacts.
SelfCollisionTest passed on dependency-free Java, including detection,
group exclusions, contact limit, inverse-mass correction, finite solver
step and per-iteration refresh. No continuous collision, exact edge-edge
contact, friction, arm-priority, full-body pair expansion, debug contact
display or actual performance/runtime validation. The discrete winding
test assumes a closed, non-inverted boundary; highly deformed shapes can
remain problematic.

## Phase 6 — Character UI

- [x] Character, Skin, Body and Chest tabs; reorganize existing controls
  without losing General enable switches or geometry/performance settings.
- [x] Profile management and paginated skin gallery with search/refresh.
- [x] Keep existing in-world two-panel layout and orbit controls.
- [x] Reflow navigation for additional tabs at small GUI sizes.
- [x] Preview draft character/skin/morph safely, Apply persists, Revert
  and Close restore saved values. Camera state remains independent.
- [ ] Optional temporary HUD/chat hiding and exact restoration.

Phase 6 implementation: F8 adds Character, Skin and Body morph tabs, and
labels the existing chest tab Chest. It preserves the two side panels and
orbit gestures. Navigation and skin/profile lists are paginated; profile
CRUD is explicit and deletion requires confirmation. Preview stages profile
selection, body and skin alongside physics; Apply saves the selected draft
and updates the active pointer, while Revert/Close discard preview changes.
Create/copy/rename/delete are explicit persistent operations, not draft edits.
The skin list includes local/default PNG head thumbnails with actual overlay
pixels, search, Refresh, Open Folder and arm-model cycling. Account has no
CPU thumbnail. Body morph controls include preset cycling and bounded
percentage sliders. Uniform mode hides ignored part-specific controls.
CharacterUiTest passed 90 layout combinations plus immutable morph edit
and thumbnail alpha checks. The Forge Screen/texture/manager integration
and actual input lifecycle have not been compiled/run. HUD hiding is pending.
Profile file save and active-pointer save are individually atomic, not a
single cross-file transaction; a pointer failure can leave an edited
non-active profile on disk.

## Phase 7 — Compatibility & validation

- [x] Re-run six new standalone regression suites against the exact current
  source subset (29 Git blob hashes verified).

- [ ] Run clean Forge build, softBodySmokeTest and runClient; record actual
  results, screenshots and errors. Prior standalone passes are not
  evidence of a successful new Forge build.
- [ ] Verify legacy/V3/V4, classic/slim, all height presets, local/default
  skins, overlay alpha, armor hiding and held-item alignment.
- [ ] Test camera clipping, reset/restore and unexpected screen removal.
- [ ] Inspect normals, z-fighting, deformed seam gaps and arm intersections.
- [ ] Measure solver time, contact/constraint/node/vertex counts and FPS;
  profile XL cases before enabling collision by default.
- [ ] Armor fitting, head equipment, first-person, cape/elytra and other
  entities remain separate compatibility tasks after local third-person.

### Current validation checkpoint

At code commit `6a33663`, compiled 29 dependency-free Java source files
with `javac --release 17` and executed all six new standalone regression
entrypoints in one pass. Every compiled source matched its Git blob hash.

| Suite | Result |
| --- | --- |
| CharacterStoreTest | PASS |
| BodyMorphLayoutTest | PASS, 1,296 layout cases |
| LocalSkinLibraryTest | PASS |
| ChestGrowthCurveTest | PASS, 13,851 growth cases and UV arithmetic |
| SelfCollisionTest | PASS, isolated contact and solver checks |
| CharacterUiTest | PASS, 90 layout combinations and thumbnail/draft checks |

A full checkout attempt failed: `fatal: unable to access ... Could not
resolve host: github.com` (exit 128). No installed Gradle executable was
available. The complete Gradle smoke suite, Forge compilation, Minecraft
integration, visual checks and runtime profiling were therefore not run.
No claim that the current mod builds or launches successfully.

Next runtime gate on the development machine:

1. `git pull`
2. `gradlew.bat clean build`
3. `gradlew.bat runClient`
4. In F8, check profile create/preview/Apply/Revert/Close; height presets,
   default/local skin and arm model, camera restoration, V3/V4, Anchored UV.
5. Enable self-collision only after baseline checks; test idle, walk,
   swing and XL geometry, capture logs and solver/FPS data.

Unfinished implementation: multi-axis rotation and Outward Yaw; integrated
V4 seam validation and visual tuning; complete collision friction, CCD,
animation priority, other pairs and contact debug; optional HUD hiding;
equipment and additional render paths. These remain open above.

## Delivery rules

Complete and validate each foundation before its dependents. No server-side
hitbox, reach, attack or player rotation changes for cosmetic features.
Do not mark planned features implemented merely because UI options exist.
Growth curves, collision tuning, height presets and folder schema are
proposed defaults pending implementation and visual verification.
