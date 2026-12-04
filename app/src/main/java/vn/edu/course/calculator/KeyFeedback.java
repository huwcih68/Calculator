package vn.edu.course.calculator;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;

import androidx.core.graphics.ColorUtils;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/** Per-pointer touch feedback; native click/long-click semantics never wait for animation. */
final class KeyFeedback {
    private final ViewGroup root;
    private final List<Key> keys = new ArrayList<>();
    private final Runnable visualChanged;
    private boolean disposed;

    KeyFeedback(ViewGroup root, Runnable visualChanged) {
        this.root = root;
        this.visualChanged = visualChanged;
    }

    boolean motionEnabled() { return !disposed && MotionSettings.enabled(root.getContext()); }

    @SuppressLint("ClickableViewAccessibility")
    void bind(Button button, Runnable action) {
        Key key = new Key(button);
        keys.add(key);
        button.setStateListAnimator(null);
        button.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    key.pointer = event.getPointerId(0);
                    key.touchClick = false;
                    key.haptic();
                    key.press();
                    break;
                case MotionEvent.ACTION_MOVE:
                    int index = event.findPointerIndex(key.pointer);
                    int slop = ViewConfiguration.get(view.getContext()).getScaledTouchSlop();
                    if (key.pointer != -1 && (index < 0 || event.getX(index) < -slop
                            || event.getX(index) > view.getWidth() + slop
                            || event.getY(index) < -slop || event.getY(index) > view.getHeight() + slop)) {
                        key.cancelGesture(event);
                    }
                    break;
                case MotionEvent.ACTION_POINTER_UP:
                    if (event.getPointerId(event.getActionIndex()) == key.pointer) key.cancelGesture(event);
                    break;
                case MotionEvent.ACTION_UP:
                    if (key.pointer == -1) return true;
                    key.pointer = -1;
                    key.touchClick = true;
                    key.release(true);
                    break;
                case MotionEvent.ACTION_CANCEL:
                    key.pointer = -1;
                    key.touchClick = false;
                    key.release(false);
                    break;
                default:
                    break;
            }
            return false;
        });
        button.setOnClickListener(view -> {
            if (!key.touchClick) {
                key.haptic();
                key.press();
                key.release(true);
            }
            key.touchClick = false;
            action.run();
        });
    }

    void stop() { for (Key key : keys) key.reset(); }

    void finishAnimations() {
        for (Key key : keys) {
            int pointer = key.pointer;
            boolean touchClick = key.touchClick;
            boolean pressed = key.button.isPressed();
            key.reset();
            key.pointer = pointer;
            key.touchClick = touchClick;
            key.button.setPressed(pressed);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    void dispose() {
        stop();
        disposed = true;
        for (Key key : keys) {
            key.button.setOnTouchListener(null);
            key.button.setOnClickListener(null);
        }
        keys.clear();
    }

    private final class Key {
        final Button button;
        final FloatValueHolder scale = new FloatValueHolder(1f);
        final SpringAnimation spring = new SpringAnimation(scale);
        final ColorStateList originalTint, pressedTint;
        final float elevation;
        ValueAnimator compression;
        ValueAnimator illumination;
        final boolean equalsKey;
        int pointer = -1;
        boolean touchClick;

        Key(Button button) {
            this.button = button;
            equalsKey = button.getId() == R.id.buttonEquals;
            elevation = button.getElevation();
            originalTint = ((MaterialButton) button).getBackgroundTintList();
            int color = originalTint == null ? Color.TRANSPARENT : originalTint.getDefaultColor();
            // Transparent operator wells are drawn by the indicator, keep their glyph layer transparent.
            pressedTint = ColorStateList.valueOf(Color.alpha(color) == 0 ? Color.TRANSPARENT
                    : ColorUtils.blendARGB(color, Color.WHITE, 0.10f));
            spring.setSpring(new SpringForce(1f).setStiffness(500f).setDampingRatio(0.65f));
            spring.setMinValue(0.88f).setMaxValue(equalsKey ? 1.065f : 1.045f);
            spring.setMinimumVisibleChange(0.0005f);
            spring.addUpdateListener((animation, value, velocity) -> apply(value));
        }

        void haptic() {
            // No IGNORE_GLOBAL_SETTING flag: honor system and per-view haptic preferences.
            button.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        }

        void apply(float value) {
            scale.setValue(value);
            button.setScaleX(value);
            button.setScaleY(value);
            button.setElevation(elevation * Math.max(0.15f, Math.min(1f, (value - 0.90f) / 0.10f)));
            visualChanged.run();
        }

        void press() {
            cancelAnimations();
            if (!motionEnabled()) { restoreVisuals(); return; }
            ((MaterialButton) button).setBackgroundTintList(pressedTint);
            if (equalsKey) ((CircularCalculatorButton) button).setEnergy(1f);
            compression = ValueAnimator.ofFloat(button.getScaleX(), equalsKey ? 0.90f : 0.92f);
            compression.setDuration(equalsKey ? 85 : 75);
            compression.setInterpolator(new DecelerateInterpolator());
            compression.addUpdateListener(animation -> apply((float) animation.getAnimatedValue()));
            compression.start();
        }

        void release(boolean completed) {
            cancelAnimations();
            ((MaterialButton) button).setBackgroundTintList(originalTint);
            if (equalsKey) ((CircularCalculatorButton) button).setEnergy(0f);
            if (!motionEnabled()) { restoreVisuals(); return; }
            // Preserve the current scale when rapid taps reverse the spring; native clicks commit immediately.
            float start = button.getScaleX();
            apply(start);
            spring.getSpring().setStiffness(equalsKey ? 850f : 500f)
                    .setDampingRatio(completed ? (equalsKey ? 0.55f : 0.65f) : 1f);
            spring.setStartValue(start).setStartVelocity(completed ? (equalsKey ? 5.2f : 3.7f) : 0f);
            if (completed && equalsKey) {
                illumination = ValueAnimator.ofFloat(1f, 0f);
                illumination.setDuration(180);
                illumination.addUpdateListener(a -> {
                    float t = (float) a.getAnimatedValue();
                    ((CircularCalculatorButton) button).setEnergy(t);
                    ((MaterialButton) button).setBackgroundTintList(ColorStateList.valueOf(
                            ColorUtils.blendARGB(originalTint.getDefaultColor(), Color.WHITE, 0.16f * t)));
                });
                illumination.start();
            }
            spring.animateToFinalPosition(1f);
        }

        void cancelGesture(MotionEvent source) {
            pointer = -1;
            touchClick = false;
            MotionEvent cancel = MotionEvent.obtain(source);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            button.onTouchEvent(cancel); // Cancel native click and pending long-press as well.
            cancel.recycle();
            release(false);
        }

        void cancelAnimations() {
            spring.cancel();
            if (illumination != null) { illumination.cancel(); illumination.removeAllUpdateListeners(); illumination = null; }
            if (compression != null) {
                compression.cancel();
                compression.removeAllUpdateListeners();
                compression = null;
            }
        }

        void reset() {
            pointer = -1;
            touchClick = false;
            button.setPressed(false);
            restoreVisuals();
        }

        void restoreVisuals() {
            cancelAnimations();
            button.setScaleX(1f);
            button.setScaleY(1f);
            button.setElevation(elevation);
            scale.setValue(1f);
            if (equalsKey) ((CircularCalculatorButton) button).setEnergy(0f);
            ((MaterialButton) button).setBackgroundTintList(originalTint);
            visualChanged.run();
        }
    }
}
