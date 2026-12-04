package vn.edu.course.calculator;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewGroup;
import androidx.core.graphics.ColorUtils;

/** Non-interactive root effect layer, above keys; keypad bounds cannot clip either wave. */
public final class EnergyPulseView extends View {
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ViewGroup host;
    private final int[] keyLocation = new int[2], hostLocation = new int[2];
    private ValueAnimator clock;
    private float cx, cy, radius, elapsed = 420f;
    private final float density;
    EnergyPulseView(ViewGroup host) {
        super(host.getContext()); this.host = host;
        density = host.getResources().getDisplayMetrics().density;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setClickable(false); setFocusable(false); setElevation(16f * density);
        host.addView(this, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setVisibility(INVISIBLE);
        ring.setStyle(Paint.Style.STROKE); ring.setStrokeWidth(2f * density);
        ring.setColor(ColorUtils.blendARGB(host.getContext().getColor(R.color.calc_primary), Color.WHITE, 0.3f));
    }
    void play(View key) {
        stop();
        key.getLocationInWindow(keyLocation); getLocationInWindow(hostLocation);
        cx = keyLocation[0] - hostLocation[0] + key.getWidth() * key.getScaleX() / 2f;
        cy = keyLocation[1] - hostLocation[1] + key.getHeight() * key.getScaleY() / 2f;
        radius = key.getHeight() / 2f;
        int color = host.getContext().getColor(R.color.calc_primary);
        glow.setShader(new RadialGradient(cx, cy, Math.max(1f, radius * 1.8f),
                new int[]{ColorUtils.setAlphaComponent(color, 0), ColorUtils.setAlphaComponent(color, 55),
                        ColorUtils.setAlphaComponent(color, 0)}, new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
        setVisibility(VISIBLE);
        clock = ValueAnimator.ofFloat(0f, 420f); clock.setDuration(420); clock.setInterpolator(null);
        clock.addUpdateListener(a -> { elapsed = (float) a.getAnimatedValue(); postInvalidateOnAnimation(); });
        clock.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator a) { setVisibility(INVISIBLE); }
        });
        clock.start();
    }
    @Override protected void onDraw(Canvas canvas) {
        float g = Math.min(1f, elapsed / 300f);
        if (g < 1f) {
            int save = canvas.save();
            float scale = 0.8f + 0.35f * (1f - (1f - g) * (1f - g));
            canvas.scale(scale, scale, cx, cy); glow.setAlpha((int) (255 * (1f - g)));
            canvas.drawCircle(cx, cy, radius * 1.8f, glow); canvas.restoreToCount(save);
        }
        wave(canvas, elapsed / 340f, 1.85f, 0.7f);
        wave(canvas, (elapsed - 60f) / 340f, 1.55f, 0.4f);
    }
    private void wave(Canvas canvas, float t, float expansion, float alpha) {
        if (t < 0f || t >= 1f) return;
        float ease = 1f - (1f - t) * (1f - t) * (1f - t);
        ring.setAlpha((int) (255 * alpha * (1f - t) * (1f - t)));
        canvas.drawCircle(cx, cy, radius * (1f + (expansion - 1f) * ease), ring);
    }
    boolean isRunning() { return clock != null && clock.isRunning(); }
    void stop() {
        if (clock != null) { clock.cancel(); clock.removeAllUpdateListeners(); clock.removeAllListeners(); clock = null; }
        elapsed = 420f; setVisibility(INVISIBLE);
    }
}
