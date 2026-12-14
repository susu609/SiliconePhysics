# Experimental interpolated model and block collision

F8 > Collision provides Self-collision, Block collision, Swept collision
and Contact friction (30%). New configurations enable these controls;
existing explicit self_collision values are preserved. No server collision
box, player motion, reach, equipment or camera behavior is changed.

The solid head, torso, arms, legs and both chest segments have separate
lattice boundaries. Joint-side node samples against torso are filtered;
same-side Inner/Outer and torso/chest attachment overlaps are excluded.
Skin overlays do not create duplicate colliders. Covered chest regions
are omitted without disabling the remaining body.

Self-contact uses existing weighted XPBD contact constraints with discrete
samples at 25%, 50%, 75% of the previous-to-predicted movement when the
motion threshold is exceeded. This is bounded temporal sampling, not
exact moving-triangle CCD. Up to 128 model contacts are selected per
iteration; the configured per-pair limit applies at each sampled instant.
The new friction response reduces relative tangential velocity at active
contacts, using inverse-mass weighting and a bounded impulse estimate.

Block collision queries actual world-space collision VoxelShapes and their
AABBs, not full block cubes. A render-entry-relative transform removes
camera transforms from the model-to-world frame. Surface nodes and
triangle centroids sweep against static boxes, then project weighted
contacts in model coordinates with XPBD. The previous render frame is
used in the first substep. Queries are bounded to 8-block extents and
128 boxes, with a 128-contact cap. Restitution remains zero.

The independent CollisionBoundsTest passed 18 directional point sweeps,
slab empty-space/escape tests, affine plane transform and joint filter
checks with javac --release 17. WorldContactTest also passed weighted plane projection, a moving-frame
sweep and an isolated normal/tangential velocity response using the actual
ContactConstraint and WorldContactGenerator (Java 17). The Forge adapter,
full combined solver integration, full-body motion, performance and visual
results are not verified. Model sampling can miss edge-edge contacts;
moving block shapes and render-time interpolation can still produce
penetration. Debug contact visualization and exact continuous surface
collision are follow-ups. Neither render overlays nor equipped items have
independent world collision in this version.
