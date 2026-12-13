# Segmented chest UV

V3 absolute pixel geometry is retained; the V4 growth curve is removed.
The new Segmented mode samples the front torso face from the actual
base/jacket UV layout. The default source is rows 1 through 5, zero-based,
of the 12-row torso face, with half-texel margins. The source end is
limited to row 9 exclusive; no source follows the geometric chest size.

Inner maps the torso-local X/Y projection, clamped to the side and source
band. Outer uses its own inverse cuboid X/Y coordinates. All Outer faces
share this local projection, so top/bottom and side edges stay continuous
and repeat the appropriate edge texels rather than sample lower clothing.
Within one model pixel of the parent box, blend back toward the Inner
projection using smoothstep of the outside distance. The blend is exact
at the parent's boundary in rest-space UV arithmetic, but the rendered
seam is interpolated on the mesh and is not guaranteed seamless. A torso
point outside the source band cannot match the unmodified torso UV exactly.

The base and jacket are independently sampled from their actual UV
regions; no generated texture, alpha changes or per-frame texture upload.
Segmented chest patches use at most one-pixel spacing for the transition.
The existing mesh budget still applies. Legacy modes are unchanged.

F8 > Chest: Texture mode = Segmented; UV source Y = 1; UV source height = 5.
The coupled upper limit is Y + height <= 9. Existing adaptive profiles
without either source key migrate to Segmented once saved; alternatives
can still be selected and saved. V4 growth_curve is removed on Apply.

Validation: SegmentedUVTest passed 12,960 standalone projection cases
with javac --release 17. Integrated mesh regression assertions were
added but not executed here. Actual visual quality, asymmetric textures,
deformed seams, render cost and Forge build/RunClient remain unverified.
