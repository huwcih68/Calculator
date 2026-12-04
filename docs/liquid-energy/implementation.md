# Circular keyboard and Liquid Energy reveal

CircularKeypad measures the existing 4-column/5-row map using one diameter and one gap. Width and height constraints both participate. C and 0 retain two-cell spans: width = 2D + G, height = D. A small perimeter reserve accommodates spring overshoot. Landscape necessarily leaves horizontal space because height limits all five rows of circles.

CircularCalculatorButton retains MaterialButton click, long-click and accessibility semantics, removes default minimum sizes/insets/padding, uses corner size H/2, and draws Be Vietnam Pro glyphs centered by actual text bounds. KeyFeedback animates the entire key uniformly with one spring value for both axes. Equals compresses to 0.90 in 85ms, gets a thin light ring, stronger release spring and a fading highlight. Other keys compress to 0.92 in 75ms. Native clicks remain the only calculation trigger; canceled gestures never click.

EnergyPulseView is a non-interactive Canvas View attached above the keypad at the root, with an elevation greater than the keys. It is measured by the root and does not intercept input or accessibility focus. It draws two stroke-only waves and a RadialGradient glow. The first wave runs 0?340ms to 1.85R; the second runs 60?400ms to 1.55R. Glow ends at 300ms and the effect layer becomes invisible at 420ms. Screen edges are the physical output boundary; keypad and key bounds do not clip the effect. Paints and geometry buffers are retained.

ResultMotion reuses the existing AnimatedNumberDisplay. Final engine output and accessibility text commit immediately. Expression lift/fade/scale runs 40?220ms; literal old/new glyphs roll during 70?320ms; a right-pivoted spring bounce runs from 260ms and settles at 420ms. Invalid calculations show the existing localized message and a 320ms horizontal shake without a success pulse. Editing, clear, repeated equals, rotation, lifecycle stop and disabling system animation cancel obsolete presentation work.

Verification artifacts are under app/build/reports/liquid-energy. FPS, perceptual timing on physical high-refresh devices and a complete manual TalkBack navigation pass are not inferred from instrumentation.
