# Wedge chest geometry

F8 > Chest > Chest shape = Wedge (default) or Rect (previous V3).
Wedge is a truncated right-triangle footprint, not a collapsed triangle:
the narrow root lies on the torso front plane, the medial edge is straight
and the arm-side edge opens toward the front. The two sides have their
own root pivots and no shared center attachment. A finite width avoids
zero-volume tetrahedra. Root width defaults to 22% of front width, arm
clearance to 25% of the torso half-width. The root is clamped inside the
available torso width and height. Size and Auto Aspect determine front
width and height; Depth ratio controls projection; Outer tilt shears the
front downward while leaving the root fixed. No separate Root depth is
needed since the root is on the surface, not embedded. Fullness is
controlled by the existing size/aspect/depth settings. XL may still
contact arms away from the root.

Wedge uses one continuous lattice per side, regardless of size, without
Inner. Rect retains Inner Threshold, Inner Tilt, overlap and gap controls.
Wedge hides these inactive controls. The previous scalar profiles retain
their settings, with Wedge as the new default if the shape key is absent.

Cube supports the optional tapered coordinate map and its analytic
volume. The lattice generates actual tapered nodes, tetrahedra and rest
lengths. Wedge roots touch the torso without intersecting solid volumes;
the old rotated-box overlap algorithm is not used. Every rear node is
attached to the corresponding torso lattice position with three hard
attachment axes. Rendering omits the root face, clips the torso opening
with actual planar faces and binds coincident seam vertices to the torso.
Parent lattice planes are included in root-edge mesh cuts. Segmented UV
keeps its upper torso source bounds; alternative modes remain available,
but the tapered non-affine maps are sampled instead of split at clamp
planes. UV color matching at the root can still differ when torso pixels
lie outside the selected source band.

The existing depth-based Jiggle, arm-priority contact, self/block collision,
and XL collision budget use the actual new lattice. No new server gameplay
or hitboxes. WedgeShapeTest passed 756 shapes and 56,700 inverse samples
in Java 17, including planar faces and root clearance. WedgeVolumeTest
passed 144 grids and 21,024 positive tetrahedra, matching analytic volume.
WedgeLatticeTest compiled the production Cube, LatticeGenerator and XPBD
solver, passing 16 single-wedge cases and 1,920 solver steps, with correct
mass, node budget and finite loaded positions. All 24 compiled source
blob hashes matched the committed versions. WedgeIntegrationTest adds
eight paired-root/UV cases to the smoke suite; that integrated test,
the complete Forge build and RunClient remain unexecuted. Terminal GitHub
DNS resolution failed; there is no claim of a successful mod build.
