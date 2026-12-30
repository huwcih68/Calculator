package vn.edu.course.calculator;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import java.util.ArrayList;
import java.util.List;

/** Per-pointer touch feedback; native click/long-click semantics never wait for animation. */
final class KeyFeedback {
    private final ViewGroup root;
    private final List<Key> keys = new ArrayList<>();
    private boolean disposed;

    KeyFeedback(ViewGroup root) {
        this.root = root;
    }

    boolean motionEnabled() { return !disposed && MotionSettings.enabled(root.getContext()); }

    @SuppressLint("ClickableViewAccessibility")
    void bind(CircularCalculatorButton button, Runnable action) {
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
        final CircularCalculatorButton button;
        final FloatValueHolder scale = new FloatValueHolder(1f);
        final SpringAnimation spring = new SpringAnimation(scale);
        ValueAnimator compression;
        ValueAnimator illumination;
        final boolean equalsKey;
        int pointer = -1;
        boolean touchClick;

        Key(CircularCalculatorButton button) {
            this.button = button;
            equalsKey = button.getId() == R.id.buttonEquals;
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
            button.setPressure(Math.min(1f, Math.max(0f, (1f - value) * 12.5f)));
        }

        void press() {
            cancelAnimations();
            if (!motionEnabled()) { restoreVisuals(); return; }
            if (equalsKey) button.setEnergy(1f);
            compression = ValueAnimator.ofFloat(button.getScaleX(), equalsKey ? 0.90f : 0.92f);
            compression.setDuration(equalsKey ? 85 : 75);
            compression.setInterpolator(new DecelerateInterpolator());
            compression.addUpdateListener(animation -> apply((float) animation.getAnimatedValue()));
            compression.start();
        }

        void release(boolean completed) {
            cancelAnimations();
            if (equalsKey) button.setEnergy(0f);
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
                    button.setEnergy(t);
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
            button.setPressure(0f);
            scale.setValue(1f);
            if (equalsKey) button.setEnergy(0f);
        }
    }
}
