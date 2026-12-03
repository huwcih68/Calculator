package vn.edu.course.calculator;

import android.annotation.SuppressLint;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;

import java.util.ArrayList;
import java.util.List;

/** Small, system-motion-aware touch feedback for calculator keys. */
final class KeyFeedback {
    private final ViewGroup root;
    private final float density;
    private final List<Key> keys = new ArrayList<>();
    private boolean disposed;

    KeyFeedback(ViewGroup root) {
        this.root = root;
        density = root.getResources().getDisplayMetrics().density;
    }

    boolean motionEnabled() {
        return !disposed && android.animation.ValueAnimator.areAnimatorsEnabled();
    }

    @SuppressLint("ClickableViewAccessibility")
    void bind(Button button, Runnable action) {
        Key key = new Key(button);
        keys.add(key);
        button.setStateListAnimator(null);
        button.setOnTouchListener((view, event) -> {
            if (!motionEnabled()) {
                key.reset();
                return false;
            }
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    key.releasedAt = -1000;
                    key.press();
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (event.getX() < 0 || event.getX() > view.getWidth()
                            || event.getY() < 0 || event.getY() > view.getHeight()) {
                        key.release(false);
                    }
                    break;
                case MotionEvent.ACTION_UP:
                    key.releasedAt = SystemClock.uptimeMillis();
                    key.release(true);
                    break;
                case MotionEvent.ACTION_CANCEL:
                    key.release(false);
                    break;
                default:
                    break;
            }
            return false;
        });
        button.setOnClickListener(view -> {
            if (motionEnabled() && SystemClock.uptimeMillis() - key.releasedAt >= 200) {
                key.press();
                key.release(true);
            }
            action.run();
        });
    }

    void stop() {
        for (Key key : keys) key.reset();
    }

    @SuppressLint("ClickableViewAccessibility")
    void dispose() {
        stop();
        disposed = true;
        for (Key key : keys) key.button.setOnTouchListener(null);
        keys.clear();
    }

    private final class Key {
        final Button button;
        long releasedAt = -1000;

        Key(Button button) {
            this.button = button;
        }

        void press() {
            button.animate().cancel();
            button.animate().scaleX(0.94f).scaleY(0.94f).translationY(density)
                    .setDuration(root.getResources().getInteger(R.integer.motion_key_press_ms))
                    .setInterpolator(new DecelerateInterpolator()).start();
        }

        void release(boolean completed) {
            button.animate().cancel();
            button.animate().scaleX(1f).scaleY(1f).translationY(0f)
                    .setDuration(root.getResources().getInteger(completed
                            ? R.integer.motion_key_release_ms : R.integer.motion_key_cancel_ms))
                    .setInterpolator(new DecelerateInterpolator()).start();
        }

        void reset() {
            button.animate().cancel();
            button.setScaleX(1f);
            button.setScaleY(1f);
            button.setTranslationY(0f);
        }
    }
}
