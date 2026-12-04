> Circular keyboard / Liquid Energy update: current component details and verification limits are documented in `docs/liquid-energy/implementation.md` and `docs/liquid-energy/verification.md`. The earlier motion notes below describe the pre-update implementation.

# Calculator motion implementation

All new UI code is Java + Android XML. Calculation remains in `CalculatorEngine`; motion consumes final strings and never interpolates numeric values or writes calculation state.

## Components

- `KeyFeedback`: per-key active pointer, 65 ms compression to 0.92, cached pressed tint, reduced elevation, platform keyboard haptics. Release uses AndroidX `SpringAnimation`, stiffness 500, damping 0.65, bounded to 1.045. Cancellation uses critical damping and cancels the native click/long-press. Independent keys support split touch. Click handlers run immediately.
- `LiquidOperatorIndicator`: a non-interactive Canvas layer below the keypad's transparent operator buttons. It draws the original wells and two variable-radius lobes joined by a cubic Bézier metaball bridge. A 300 ms linear clock drives separate head/tail easing; retargeting captures both live positions. A 500 / 0.65 spring supplies the final merge squash. The keyboard grid and touch targets retain their original positions.
- `AnimatedNumberDisplay`: an `AppCompatTextView` with final text/accessibility semantics and a custom clipped Canvas renderer. Each glyph has independent old/new characters and anchors. Unchanged glyphs do not roll; appended/deleted characters enter/leave independently. Input is left anchored to keep existing digits stationary. Results align to the original portrait/landscape edge. Clear contracts the display and shows 0. Text fits both width and height, including long exact results and localized error messages.
- `ResultMotion`: an `AnimatorSet` coordinates glyph rolling, equals ripple, expression lift/fade, result slide/fade and a 1.04 result bounce in 380 ms. Invalid calculations use the existing localized messages and a small 320 ms shake. A new interaction cancels the old reveal immediately.
- `MotionSettings`: interaction-boundary checks of the platform animator policy and global duration scale. The activity observes duration-scale changes while started and settles running animations when motion is disabled. Haptic preferences remain controlled by Android independently of visual motion.

## Theme, rendering and lifecycle

Be Vietnam Pro is bundled locally with its OFL license in assets. The supplied font lacks a `tnum` feature, so the Canvas renderer uses the maximum digit advance as a tabular fallback; non-digit glyphs retain natural widths. Theme fonts also apply to history. Violet liquid colors are defined separately in `values/colors.xml` and `values-night/colors.xml`.

Paint, Path, RectF, font metrics, glyph positions and spring holders are retained. `onDraw` creates no objects and does not schedule layout or read settings. Glyph structures and animator objects are created at interaction boundaries. Android's animation frame clock follows the active display refresh rate; no fixed frame timer or background drawing thread is used. Stop/detach cancels animators and springs; destroy removes touch listeners, restores the equals foreground, and releases the settings observer through the activity lifecycle.

The result retains its reserved 64sp height in both XML layouts, preserving the previous clipping fix. Tests use Canvas glyph bounds rather than TextView's unused internal text layout.

## Verification

Build and static checks: `gradlew.bat assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug`.

Device tests cover press/release overshoot, cancel, simultaneous keys, rapid operator reversal, editing/deleting while animations run, repeated equals, negative values, long values, error states, hardware keyboard, rotation, live motion disabling, history recall/copy, and history selection/deletion. The layout tests capture the actual rendered portrait and landscape views.

Verified on the Android 37 emulator: 10/10 JVM tests, 18/18 Android tests in Light Mode, and 11/11 motion/layout tests repeated in Dark Mode. Final Gradle build and Lint pass (0 errors; 13 remaining project/library warnings). Captures are under `app/build/reports/motion/`. An emulator System UI/launcher ANR initially stole window focus during the history suite; after dismissing those emulator dialogs, all history checks passed.

Device FPS must still be profiled on physical 60/90/120 Hz hardware; emulator timing is not a performance guarantee.
