# Chest jiggle

V3 geometry and Segmented UV are unchanged. F8 > Jiggle exposes an
independent, optional damped spring driver per side. Existing whole-body
and regional forces remain in place. The driver samples inertia, gait and
side-specific animation, then drives depth-weighted pose offsets (Inner
retains the existing reduced response). The offsets affect PoseConstraint
only; original animated targets and seam constraints are unchanged.
The actual surface remains subject to XPBD material, volume and contact
constraints, so the configured maximum is target travel, not a guaranteed
mesh displacement.

Default: enabled, intensity 100%, frequency 2.5 Hz, damping ratio 40%,
target limit 2 px, sideways 40%, vertical 100%, depth 70%. Target travel
is also capped at half the actual outer depth. Test jiggle queues one
vertical pulse without changing player pose or persistent settings.
Controls are live and do not invalidate the lattice. Long frame gaps,
entity/world/template changes and disabled/paused simulation reset the
driver when rendering resumes. No gameplay or camera motion is changed.

ChestJiggleTest executed with javac --release 17: 81 combinations (19,440
bounded simulation steps), constant-input 30/144 FPS equivalence,
zero intensity, reset and impulse recovery. The default test impulse
peaked at 1.205 model pixels of target displacement without a restrictive
geometry cap, not mesh motion.
Forge build, runtime F8 and actual visual jiggle remain unverified.
