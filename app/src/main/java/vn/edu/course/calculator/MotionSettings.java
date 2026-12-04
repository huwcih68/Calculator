package vn.edu.course.calculator;

import android.animation.ValueAnimator;
import android.content.Context;
import android.provider.Settings;

/** Read at interaction boundaries, never in onDraw. Haptics use the platform's own policy. */
final class MotionSettings {
    private MotionSettings() { }

    static boolean enabled(Context context) {
        return ValueAnimator.areAnimatorsEnabled()
                && Settings.Global.getFloat(context.getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f;
    }
}
