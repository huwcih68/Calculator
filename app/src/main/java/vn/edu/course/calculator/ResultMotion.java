package vn.edu.course.calculator;

import android.animation.Animator;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import java.util.ArrayList;
import java.util.List;

/** Presentation only: calculation, history and accessible text commit synchronously. */
final class ResultMotion {
    private final AnimatedNumberDisplay expression, result;
    private final View equals;
    private final EnergyPulseView energy;
    private final SpringAnimation bounce = new SpringAnimation(new FloatValueHolder(1f));
    private final float density;
    private AnimatorSet timeline;
    private final Runnable finishBounce = this::finishBounce;
    private void finishBounce() {
        bounce.cancel(); result.setScaleX(1f); result.setScaleY(1f);
    }
    private final Runnable startBounce = () -> {
        bounce.setStartValue(1f).setStartVelocity(3.3f).animateToFinalPosition(1f);
    };
    ResultMotion(AnimatedNumberDisplay expression, AnimatedNumberDisplay result, View equals) {
        this.expression = expression; this.result = result; this.equals = equals;
        density = result.getResources().getDisplayMetrics().density;
        energy = new EnergyPulseView((ViewGroup) equals.getRootView().findViewById(R.id.main));
        bounce.setSpring(new SpringForce(1f).setStiffness(1500f).setDampingRatio(0.6f));
        bounce.setMinimumVisibleChange(0.0005f);
        bounce.addUpdateListener((a, value, velocity) -> {
            result.setScaleX(value); result.setScaleY(value);
        });
    }
    void render(String input, String output, boolean evaluated, boolean error,
                boolean reveal, boolean animate, boolean clear) {
        stop();
        boolean moving = animate && MotionSettings.enabled(result.getContext());
        expression.showText(input, moving && !reveal, false);
        ValueAnimator digits = result.prepareText(output, moving && !error, clear);
        expression.setPivotX(expression.getWidth());
        result.setPivotX(result.getWidth()); result.setPivotY(result.getHeight() * 0.5f);
        if (!moving || !reveal) {
            expression.setAlpha(evaluated ? 0.6f : 1f);
            expression.setScaleX(evaluated ? 0.9f : 1f); expression.setScaleY(evaluated ? 0.9f : 1f);
            expression.setTranslationY(evaluated ? -10f * density : 0f);
            if (digits != null) digits.start();
            return;
        }
        List<Animator> tracks = new ArrayList<>();
        if (error) {
            tracks.add(ObjectAnimator.ofFloat(result, View.TRANSLATION_X,
                    0f, -4f * density, 4f * density, -3f * density, 2f * density, -density, 0f).setDuration(320));
        } else {
            energy.play(equals);
            if (digits != null) { digits.setStartDelay(70); digits.setDuration(250); tracks.add(digits); }
            addLift(tracks, View.TRANSLATION_Y, -10f * density);
            addLift(tracks, View.ALPHA, 0.6f);
            addLift(tracks, View.SCALE_X, 0.9f); addLift(tracks, View.SCALE_Y, 0.9f);
            result.postDelayed(startBounce, 260);
            result.postDelayed(finishBounce, 420);
        }
        timeline = new AnimatorSet(); timeline.playTogether(tracks); timeline.start();
    }
    private void addLift(List<Animator> tracks, android.util.Property<View, Float> property, float end) {
        ObjectAnimator track = ObjectAnimator.ofFloat(expression, property, end);
        track.setStartDelay(40); track.setDuration(180);
        track.setInterpolator(new PathInterpolator(0.215f, 0.61f, 0.355f, 1f)); tracks.add(track);
    }
    void stop() {
        result.removeCallbacks(startBounce); result.removeCallbacks(finishBounce); bounce.cancel(); energy.stop();
        if (timeline != null) { timeline.cancel(); timeline.removeAllListeners(); timeline = null; }
        expression.settle(); result.settle();
        expression.animate().cancel(); result.animate().cancel();
        expression.setTranslationY(0f); expression.setScaleX(1f); expression.setScaleY(1f); expression.setAlpha(1f);
        result.setTranslationX(0f); result.setTranslationY(0f); result.setScaleX(1f); result.setScaleY(1f); result.setAlpha(1f);
    }
    void dispose() { stop(); }
    boolean isRunning() { return timeline != null && timeline.isRunning() || bounce.isRunning() || energy.isRunning(); }
}
