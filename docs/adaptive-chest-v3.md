# Adaptive Chest V3

## A — Absolute geometry

The new runtime uses absolute model-pixel width per Outer (0–14 px in
0.25 px steps). Height = width * aspect. Depth = width * depth ratio,
with a shallow ramp below 4 px. Zero is flat. Width is no longer limited
to half the torso. The default 4 x 4 px profile uses a depth ratio of 80%.
An 8 x 8 px profile still has one segment per side; above 8 px the Inner
grows from a small embedded seed. Threshold, growth, tilt and gaps remain
adjustable. Outer width and height are retained even when extension falls
back. The old percentage API remains for regression and legacy callers.

## B — Seam

Reuse the edge-guided placement and exact intersection volume. Inner
width is capped to half the torso so that the support remains near the
centerline. The two sides never intentionally overlap. A failed extension
uses a direct torso-attached Outer; node budget/degeneracy fallback remains.
No third segment is introduced. Large cuboids may intersect arms; self
collision is not implemented by this change.

## C — Heavy response

Use the existing XPBD solver, but a new adaptive material policy. Default
firmness 75% corresponds to 5x base stretch and 12x base pose compliance
at 4 px, scaled down with increasing size to limit deformation. Default
damping 125% of base, with an additional size-dependent increase beyond
8 px. Weight response 100% and bounce 35% use bounded regional acceleration:
tip response blends toward half base inertia + bounce-scaled gait +
half animation, capped at 20 blocks/s². Rear nodes retain whole-body inertia.
The legacy mode retains its existing controls. These are initial tuning
values, not a calibrated physical material model.

## D — UV

Reuse the clipped rest-space mesh and fixed/adaptive/expansion mapping.
Large dimensions extend beyond the source skin half; boundary texels are
repeated rather than sampling the opposite side or an unrelated region.
No new textures or GPU allocations. XL vertex counts and seam behavior
require runtime verification.

## E — F8 and validation

Adaptive mode shows Size (px), Aspect, Depth ratio, Inner threshold (px),
growth, tilt/gap/overlap, texture mode, Firmness, Chest damping,
Weight response and Bounce intensity. Legacy-specific controls are hidden
in adaptive mode and remain available when the adaptive toggle is off.
Existing V2 percentage values migrate approximately to 4 * sqrt(old/100)
pixels when the new size key is missing; explicit V3 values take precedence.
Old proportions remain for legacy mode; aspect and depth use V3 defaults.
Existing saved adaptive enable/disable preference is preserved. F8 retains
debounced live in-world preview and Apply/Revert semantics.

Offline geometry export: gradlew.bat chestGeometryPreview --args="--pixels --size 0,4,8,8.5,12 --debug"
The V2 command remains supported without --pixels.

Added PixelChestV3Test covering absolute dimensions, side/parent overlap,
threshold topology, bounded motion, and XL UV. Full Forge compilation,
RunClient, camera/GUI behavior, arm clipping, armor and visual seam
approval remain pending until tested. No claim of a successful build.

### Offline validation

Compiled the dependency-free source subset with javac --release 17.
Verified the eight changed geometry/config/preview/test source blobs against
the draft tree. PixelChestV3Test passed 3,888 geometry combinations, including
1,458 extension combinations (no geometry fallback in that sweep), ten loaded
reference profiles (five sizes, both front directions), and 30 mesh/UV cases.
The V2 geometry regression (5,940 cases), physics regression, mesh regression
(36 combinations), and configuration migration test also passed. Generated the
V3 SVG directly from the Java geometry; each row fits to its own viewport.

A separate synthetic comparison used the same V3 geometry and default
solver settings for both force/material policies, with 120 loaded steps
and 240 recovery steps. Input was vertical inertia (4 blocks/s² sine),
gait (12 blocks/s² cosine), and horizontal animation (4 blocks/s² sine).
The old comparison used the previous 25x/50x/50% material defaults and
regional gain times inertia + gait + 1.5x animation; V3 used the new defaults.
These are controlled offline torso-only measurements, not in-game motion.

| Size (px) | Old max chest displacement (blocks) | V3 max chest displacement (blocks) |
| --- | ---: | ---: |
| 4 | 0.014393 | 0.004480 |
| 8 | 0.155671 | 0.011323 |
| 8.5 | 0.107391 | 0.008840 |
| 12 | 0.116317 | 0.009143 |
| 14 | 0.120688 | 0.010093 |

At 8.5 px the V3 maximum local stretch strain in that comparison remained
0.112084, so the small newly introduced support needs visual and dynamic
review. Larger widths can intersect limbs and can extend below the torso.
UV tests check sampled coordinates, not the visual quality of real skins.
No complete Forge build or runClient was executed. Runtime renderer,
F8 integration, armor, motion feel, and visual continuity remain unverified.
