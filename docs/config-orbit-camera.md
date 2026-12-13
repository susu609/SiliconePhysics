# In-world F8 orbit camera

Open F8 while controlling the local player. The screen temporarily selects
third-person rendering and initializes an independent camera facing the
player. Drag the center region with the left mouse button to orbit; scroll
there to zoom. Right panel scrolling still changes settings pages. Reset
camera or double-click the center to return to the opening angle and zoom.

The orbit state uses 0.55 degrees per GUI pixel horizontally, 0.45 vertically,
pitch limits +/-65 degrees and a zoom range of 1.5–8 blocks. Camera motion
uses exponential frame-time smoothing. The camera aims at 56% of current
entity bounding-box height above interpolated feet and reuses vanilla
Camera.getMaxZoom for block clipping. No entity yaw, pitch, movement,
server gameplay or physics force is changed by camera input.

Apply/Revert and tab changes do not reset the orbit. Screen removal
(including Close/ESC or replacement) restores the previous camera type
and discards temporary camera state. Player/world changes invalidate the
session; spectator or non-local camera views are excluded. Only the
center region owns orbit input; a drag beginning on a slider stays a slider
drag. No global mouse interception. Vanilla HUD visibility is unchanged.

The dependency-free ConfigOrbitCameraTest covers initialization, angle
limits, wrapping, zoom, reset and frame-rate-independent smoothing.
Forge compilation, actual camera clipping and F8 lifecycle still require
in-game verification.

Validation: ConfigOrbitCameraTest compiled with javac --release 17 and passed,
including 1,000 successive drag/advance steps, 30 vs 144 FPS smoothing and
fast drag direction. The tested source hashes match the committed blobs.
