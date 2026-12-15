# Chest contact priority and optimization

Arm/Inner and arm/Outer contact projection and velocity/friction response
use zero arm mobility and full chest mobility, in both sample directions.
This preserves the arm animation against direct chest contact without
changing its mass or world/other-body collisions. Indirect influence
through torso and other constraints can still occur. Chest/chest contacts
are symmetric and independent side pivots remain unchanged.

F8 > Performance > Adaptive collision / XL mesh is enabled by default.
At size above 8 pixels or more than 256 simulation nodes, candidate
generation uses at most 32 nodes and 24 triangle-centroids per region per
direction, one intermediate time sample and one refresh per XPBD substep.
Other sizes use 64 nodes, 48 centroids, three intermediate times and up to
two refreshes. Full target triangles remain intact for winding tests.
Contacts are reused across other solver iterations; the velocity pass
deduplicates reused contact objects. World contact candidates also get a
cheap swept AABB rejection. XL world contacts are limited to 64.
The option can be disabled to restore the previous sampling cadence.
Large Outer meshes use the configured mesh spacing instead of forcibly
subdividing at 1 pixel; Inner and lattice subdivision are retained.
Reduced samples and coarser mesh trade contact/UV precision for cost.

F8 > Jiggle > Mesh follow strength defaults to 80%. Mid-depth offsets
are increased with sqrt(response), and active pose compliance decreases
according to that strength. Rear nodes keep zero offsets. The input
response reserves intensity headroom rather than clipping at high drive;
maximum target travel can now be set to 5 pixels (existing 2 px default).
Actual shape is still governed by XPBD and collision. Old V3 dimensions,
independent chest pivots, skin source regions and vanilla gameplay remain.

OptimizationPolicyTest passed 4,096 sample-cap cases plus refresh counts,
arm mobility, response weights, follow compliance and intensity headroom
on Java 17. ChestContactPriorityTest passed eight contact position/velocity
cases (four mass values and both contact directions) using the modified
ContactConstraint, with original arm position/velocity and mass preserved.
The isolated PoseConstraint test increased one-node displacement in one
projection from 0.0671 to 0.8245 px at follow 80%; it is not a full mesh
or full solver result. Thirteen compiled Java source blob hashes matched
the committed files. This is not a measured FPS improvement or a complete
collision/render integration test. Forge compilation and RunClient are
pending because a full checkout and Gradle are unavailable here.
