# Native visual review
Round 1: inspected portrait/landscape captures. Confirmed perfect circles and uninterrupted two-cell capsules. Landscape whitespace follows from fitting five circular rows without changing the key map. Identified that normal wall-clock captures can miss short waves when emulator execution stalls.

Round 2: added a frozen 120ms pulse pixel test outside the equals bounds. Software Canvas test rendered the effect; GPU screenshot comparison exposed a black emulator application surface, so hardware captures require restarting the AVD with SwiftShader. Final implementation uses a measured root effect View to avoid key clipping. The deterministic fixture waits for layout before calculating its center, so system-bar padding is included correctly. Canvas frames confirm two concentric stroke waves and radial glow. GPU screenshot verification remains inconclusive in this environment.

Test synchronization: Android posts native performClick after ACTION_UP. Touch instrumentation now drains the event queue before checking the resulting model text.

Final review: inspected the centered 120ms Canvas capture in Dark Mode after waiting for effect-layer layout. Both outline waves share the equals center and remain visible outside the button; glow remains subtle. Dark motion/layout suite passed 14/14. Light suite passed 13 cases, with the frame-timing assertion passing its isolated retest after replacing its sleep with bounded polling. Native GPU screenshots remain inconclusive; no physical-device FPS claim is made.
