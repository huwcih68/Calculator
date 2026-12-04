package vn.edu.course.calculator;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.graphics.Color;
import androidx.core.graphics.ColorUtils;

import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

/** Drawn under transparent operator buttons. Two unequal metaballs join with tangent Bezier handles. */
public final class LiquidOperatorIndicator extends View {
    private final Paint wellPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint liquidPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path bridge = new Path();
    private final RectF[] wells = {new RectF(), new RectF(), new RectF(), new RectF()};
    private final FloatValueHolder squash = new FloatValueHolder(1f);
    private final SpringAnimation settle = new SpringAnimation(squash);
    private View[] keys;
    private ValueAnimator travel;
    private int selected = -1;
    private float headY, tailY, radius, centerX;
    private float merge = 1f;
    private boolean hasGeometry;
    private boolean cancelling;
    private final float corner;
    private final int wellColor;

    public LiquidOperatorIndicator(Context context, AttributeSet attrs) {
        super(context, attrs);
        setClickable(false);
        wellColor = context.getColor(R.color.calc_primary_container);
        corner = getResources().getDimension(R.dimen.calc_key_radius);
        wellPaint.setColor(wellColor);
        liquidPaint.setColor(context.getColor(R.color.calc_liquid));
        settle.setSpring(new SpringForce(1f).setStiffness(500f).setDampingRatio(0.65f));
        settle.setMinimumVisibleChange(0.001f);
        settle.setMinValue(0.85f).setMaxValue(1.055f);
        settle.addUpdateListener((animation, value, velocity) -> invalidate());
    }

    void bind(View divide, View multiply, View subtract, View add) {
        keys = new View[]{divide, multiply, subtract, add};
        for (View key : keys) key.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> geometry());
        geometry();
    }

    private void geometry() {
        if (keys == null || keys[0].getWidth() == 0) return;
        cancelTravel();
        settle.cancel();
        squash.setValue(1f);
        for (int i = 0; i < keys.length; i++) {
            View key = keys[i];
            wells[i].set(key.getLeft(), key.getTop(), key.getRight(), key.getBottom());
        }
        centerX = wells[0].centerX();
        radius = Math.min(wells[0].width(), wells[0].height()) * 0.38f;
        hasGeometry = true;
        snap();
    }

    void select(int index, boolean animate) {
        if (index == selected) return;
        int old = selected;
        selected = index;
        cancelTravel();
        settle.cancel();
        squash.setValue(1f);
        if (!hasGeometry || index < 0) { invalidate(); return; }
        if (old < 0 || !animate || !MotionSettings.enabled(getContext())) { snap(); return; }
        // Capture BOTH current endpoints: mid-flight reversal preserves the liquid silhouette.
        final float fromHead = headY;
        final float fromTail = tailY;
        final float target = wells[index].centerY();
        travel = ValueAnimator.ofFloat(0f, 1f);
        travel.setDuration(getResources().getInteger(R.integer.motion_liquid_travel_ms));
        travel.setInterpolator(null);
        travel.addUpdateListener(animation -> {
            float t = (float) animation.getAnimatedValue();
            float h = Math.min(1f, t / 0.74f);
            float tail = Math.max(0f, (t - 0.16f) / 0.84f);
            h = 1f - (1f - h) * (1f - h) * (1f - h);
            tail = tail * tail * (3f - 2f * tail);
            headY = fromHead + (target - fromHead) * h;
            tailY = fromTail + (target - fromTail) * tail;
            merge = t;
            invalidate();
        });
        travel.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (cancelling) return;
                headY = tailY = target;
                merge = 1f;
                squash.setValue(0.94f);
                settle.setStartValue(0.94f).setStartVelocity(2.8f);
                settle.animateToFinalPosition(1f);
            }
        });
        travel.start();
    }

    private void cancelTravel() {
        if (travel != null) {
            cancelling = true;
            travel.cancel();
            travel.removeAllUpdateListeners();
            travel.removeAllListeners();
            travel = null;
            cancelling = false;
        }
    }

    private void snap() {
        if (selected >= 0 && hasGeometry) headY = tailY = wells[selected].centerY();
        merge = 1f;
        invalidate();
    }

    void stop() {
        cancelTravel();
        settle.cancel();
        squash.setValue(1f);
        snap();
    }

    int selectedIndex() { return selected; }
    boolean isMoving() { return travel != null && travel.isRunning() || settle.isRunning(); }

    @Override protected void onDraw(Canvas canvas) {
        if (!hasGeometry || keys == null) return;
        for (int i = 0; i < wells.length; i++) {
            int save = canvas.save();
            canvas.scale(keys[i].getScaleX(), keys[i].getScaleY(), wells[i].centerX(), wells[i].centerY());
            wellPaint.setColor(keys[i].isPressed() ? ColorUtils.blendARGB(wellColor, Color.WHITE, 0.1f) : wellColor);
            canvas.drawRoundRect(wells[i], wells[i].height() / 2f, wells[i].height() / 2f, wellPaint);
            canvas.restoreToCount(save);
        }
        if (selected < 0) return;
        int save = canvas.save();
        canvas.clipRect(wells[0].left, wells[0].top, wells[3].right, wells[3].bottom);
        canvas.scale(1f / squash.getValue(), squash.getValue(), centerX, headY);
        float distance = Math.abs(headY - tailY);
        float stretch = Math.min(1f, distance / Math.max(1f, radius * 3f));
        float headRadius = radius * (1f - 0.16f * stretch);
        // Tail loses volume as it catches the leading lobe, then merges into the head.
        float tailRadius = radius * (1f - 0.58f * stretch) * (0.88f + 0.12f * merge);
        canvas.drawCircle(centerX, headY, headRadius, liquidPaint);
        if (distance > 0.5f) {
            canvas.drawCircle(centerX, tailY, tailRadius, liquidPaint);
            metaball(canvas, tailY, tailRadius, headY, headRadius);
        }
        canvas.restoreToCount(save);
    }

    private void metaball(Canvas canvas, float y1, float r1, float y2, float r2) {
        double d = Math.abs(y2 - y1);
        if (d <= Math.abs(r1 - r2) || d < 0.5) return;
        double direction = y2 > y1 ? Math.PI / 2 : -Math.PI / 2;
        double u1 = 0, u2 = 0;
        if (d < r1 + r2) {
            u1 = Math.acos(clamp((r1 * r1 + d * d - r2 * r2) / (2 * r1 * d)));
            u2 = Math.acos(clamp((r2 * r2 + d * d - r1 * r1) / (2 * r2 * d)));
        }
        double tangent = Math.acos(clamp((r1 - r2) / d));
        double blend = 0.52;
        double a1 = direction + u1 + (tangent - u1) * blend;
        double b1 = direction - u1 - (tangent - u1) * blend;
        double a2 = direction + Math.PI - u2 - (Math.PI - u2 - tangent) * blend;
        double b2 = direction - Math.PI + u2 + (Math.PI - u2 - tangent) * blend;
        float x1a = x(r1, a1), y1a = y1 + y(r1, a1);
        float x1b = x(r1, b1), y1b = y1 + y(r1, b1);
        float x2a = x(r2, a2), y2a = y2 + y(r2, a2);
        float x2b = x(r2, b2), y2b = y2 + y(r2, b2);
        float handle = (float) (Math.min(1.25, Math.hypot(x2a - x1a, y2a - y1a) / (r1 + r2))
                * Math.min(1, d * 2 / (r1 + r2)));
        float h1 = r1 * handle, h2 = r2 * handle;
        bridge.rewind();
        bridge.moveTo(x1a, y1a);
        bridge.cubicTo(x1a + y(h1, a1), y1a - (x(h1, a1) - centerX),
                x2a - y(h2, a2), y2a + (x(h2, a2) - centerX), x2a, y2a);
        bridge.lineTo(x2b, y2b);
        bridge.cubicTo(x2b + y(h2, b2), y2b - (x(h2, b2) - centerX),
                x1b - y(h1, b1), y1b + (x(h1, b1) - centerX), x1b, y1b);
        bridge.close();
        canvas.drawPath(bridge, liquidPaint);
    }

    private static double clamp(double n) { return Math.max(-1, Math.min(1, n)); }
    private float x(float r, double a) { return centerX + (float) Math.cos(a) * r; }
    private static float y(float r, double a) { return (float) Math.sin(a) * r; }

    @Override protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }
}

