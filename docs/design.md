# Architecture and status

The first implementation is a standalone XPBD foundation, not yet an in-game effect.
Units: blocks, seconds, mass proportional to physical volume. Material values are game-tuning estimates.
Each solid cube receives a budgeted volumetric lattice, tetrahedra, unique stretch edges and soft pose targets. The renderer-neutral mesh preserves interpolated UVs and reconstructs face normals.
Explicit joint pairs avoid welding adjacent independent limbs. Duplicate/flat geometry is classified, but overlapping solid union and overlay binding are not implemented.
Remaining: Minecraft adapter and render hook, model layer extraction, interpolated pose samples, world collision generation, lifecycle hooks, joint inference, visual test and profiling.
No gameplay or hitbox changes. No build result is claimed.
