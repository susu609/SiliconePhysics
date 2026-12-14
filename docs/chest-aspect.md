# V3 automatic aspect ratio

F8 > Chest > Auto aspect ratio is enabled by default. Disable it to use
the original manual Height / width setting. The shape table is piecewise
linear: size 1 = 1x0.5, 2 = 2x1.5, 4 = 4x4, 6 = 5.5x6, 8 = 7x8,
10 = 8x10, 12 = 9x12, 14 = 10x14. Size still controls V3 depth and Inner
threshold; no V4 growth curve is restored.

Important: the chest pair has separate left/right attachment pivots,
not a common pivot at the torso center. Each Outer rotates around its
own upper rear center. An Inner has its own side-specific pivot; an
extended Outer attaches to the Inner on the same side. Neither side
is welded to the other, and jiggle state stays independent. The center
line is only a reference for mirrored placement and spacing. Zero-angle
cuboids may canonicalize their unused rotation pivot to zero in Cube;
their geometric anchors remain separate.

ChestAspectTest passed 57 quarter-pixel sizes with javac --release 17.
Integrated V3 geometry/pivot regression assertions are added but have not
been run here. Forge build and visual validation remain pending.
