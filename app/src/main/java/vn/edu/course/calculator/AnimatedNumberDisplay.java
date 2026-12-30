package vn.edu.course.calculator;

import android.animation.ValueAnimator;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.animation.DecelerateInterpolator;

import androidx.appcompat.widget.AppCompatTextView;

import java.util.ArrayList;
import java.util.List;

/** TextView semantics with a Canvas renderer. Only literal old/new glyphs are drawn: no numeric tween. */
public final class AnimatedNumberDisplay extends AppCompatTextView {
    private final TextPaint ink = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint.FontMetrics metrics = new Paint.FontMetrics();
    private final List<Glyph> glyphs = new ArrayList<>();
    private ValueAnimator rolling;
    private String displayed = "";
    private String previous = "";
    private float maxSize;
    private float progress = 1f;
    private float baseline;
    private float lineHeight;
    private float digitWidth;
    private float contentLeft;
    private float contentWidth;
    private static final String DIGITS = "0123456789";
    private boolean clearing;
    private boolean preparing;

    public AnimatedNumberDisplay(Context context, AttributeSet attrs) {
        super(context, attrs);
        maxSize = getTextSize();
        setFontFeatureSettings("'tnum' 1");
        rebuild();
    }

    void setDisplaySize(int dimension) {
        float size = getResources().getDimension(dimension);
        if (maxSize == size) return;
        maxSize = size;
        rebuild();
    }

    /** Returns an unstarted animator so the reveal coordinator can own the entire timeline. */
    ValueAnimator prepareText(String value, boolean animate, boolean clear) {
        if (value.equals(displayed) && !clear) return null;
        settle();
        previous = displayed;
        displayed = value;
        preparing = true;
        super.setText(value);
        preparing = false;
        clearing = clear;
        progress = animate && MotionSettings.enabled(getContext()) ? 0f : 1f;
        rebuild();
        if (progress == 1f) return null;
        rolling = ValueAnimator.ofFloat(0f, 1f);
        rolling.setDuration(getResources().getInteger(clear
                ? R.integer.motion_clear_ms : R.integer.motion_digit_roll_ms));
        rolling.setInterpolator(null);
        rolling.addUpdateListener(animation -> {
            progress = (float) animation.getAnimatedValue();
            invalidate();
        });
        rolling.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                progress = 1f;
                previous = displayed;
                clearing = false;
                rebuild();
            }
        });
        return rolling;
    }

    void showText(String value, boolean animate, boolean clear) {
        ValueAnimator animator = prepareText(value, animate, clear);
        if (animator != null) animator.start();
    }

    // Keep external TextView.setText calls (including tests/accessibility tooling) in sync.
    @Override protected void onTextChanged(CharSequence text, int start, int before, int count) {
        super.onTextChanged(text, start, before, count);
        if (glyphs != null && !preparing) {
            displayed = text.toString();
            previous = displayed;
            progress = 1f;
            rebuild();
        }
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuild();
    }

    @android.annotation.SuppressLint("RtlHardcoded") // Compare the resolved absolute gravity, not the relative END flag.
    private void rebuild() {
        if (ink == null || maxSize == 0f) return;
        ink.set(getPaint());
        ink.setTextSize(maxSize);
        digitWidth = 0f;
        for (int i = 0; i < 10; i++) digitWidth = Math.max(digitWidth, ink.measureText(DIGITS, i, i + 1));
        float availableWidth = Math.max(1, getWidth() - getPaddingLeft() - getPaddingRight());
        float availableHeight = Math.max(1, getHeight() - getPaddingTop() - getPaddingBottom());
        // Fit the old and target strings together, so nothing clips during a digit transition.
        float width = Math.max(textWidth(displayed), textWidth(previous));
        ink.getFontMetrics(metrics);
        float fit = Math.min(1f, Math.min(availableWidth / Math.max(1, width),
                availableHeight / Math.max(1, metrics.bottom - metrics.top)));
        float size = Math.max(1f, maxSize * fit);
        // Expose the fitted paint size to TextView/accessibility consumers as well.
        super.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        ink.setTextSize(size);
        digitWidth *= size / maxSize;
        ink.getFontMetrics(metrics);
        lineHeight = metrics.descent - metrics.ascent;
        boolean bottom = (getGravity() & Gravity.VERTICAL_GRAVITY_MASK) == Gravity.BOTTOM;
        baseline = bottom ? getHeight() - getPaddingBottom() - metrics.bottom
                : getPaddingTop() + (availableHeight - metrics.bottom - metrics.top) * 0.5f;
        boolean right = (Gravity.getAbsoluteGravity(getGravity(), getLayoutDirection())
                & Gravity.HORIZONTAL_GRAVITY_MASK) == Gravity.RIGHT;
        float newX = right ? getWidth() - getPaddingRight() - textWidth(displayed) : getPaddingLeft();
        contentLeft = newX;
        contentWidth = textWidth(displayed);
        float oldX = right ? getWidth() - getPaddingRight() - textWidth(previous) : getPaddingLeft();
        glyphs.clear();
        int count = Math.max(previous.length(), displayed.length());
        for (int i = 0; i < count; i++) {
            int oldIndex = right ? i - count + previous.length() : i;
            int newIndex = right ? i - count + displayed.length() : i;
            String oldGlyph = oldIndex >= 0 && oldIndex < previous.length()
                    ? previous.substring(oldIndex, oldIndex + 1) : "";
            String newGlyph = newIndex >= 0 && newIndex < displayed.length()
                    ? displayed.substring(newIndex, newIndex + 1) : "";
            float oldAdvance = textWidth(oldGlyph), newAdvance = textWidth(newGlyph);
            glyphs.add(new Glyph(oldGlyph, newGlyph,
                    oldX + (oldAdvance - ink.measureText(oldGlyph)) * 0.5f,
                    newX + (newAdvance - ink.measureText(newGlyph)) * 0.5f));
            oldX += oldAdvance;
            newX += newAdvance;
        }
        invalidate();
    }

    private float textWidth(String value) {
        float width = 0f;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            width += c >= '0' && c <= '9' ? digitWidth : ink.measureText(value, i, i + 1);
        }
        return width;
    }

    @Override protected void onDraw(Canvas canvas) {
        if (displayed.isEmpty() && previous.isEmpty()) {
            return;
        }
        int save = canvas.save();
        canvas.clipRect(getPaddingLeft(), getPaddingTop(), getWidth() - getPaddingRight(),
                getHeight() - getPaddingBottom());
        if (clearing && progress < 1f) {
            float scale = 1f - 0.15f * (float) Math.sin(Math.PI * progress);
            canvas.scale(scale, scale, getWidth() * 0.5f, baseline - lineHeight * 0.4f);
        }
        ink.setColor(getCurrentTextColor());
        for (int i = 0; i < glyphs.size(); i++) {
            Glyph glyph = glyphs.get(i);
            if (glyph.oldText.equals(glyph.newText)) {
                ink.setAlpha(255);
                canvas.drawText(glyph.newText, glyph.newX, baseline, ink);
                continue;
            }
            float delay = Math.min(i * 0.072f, 0.4f);
            float t = Math.max(0f, Math.min(1f, (progress - delay) / (1f - delay)));
            t = 1f - (1f - t) * (1f - t) * (1f - t);
            ink.setAlpha((int) (255 * (1f - t)));
            canvas.drawText(glyph.oldText, glyph.oldX, baseline - lineHeight * t * 0.7f, ink);
            ink.setAlpha((int) (255 * t));
            canvas.drawText(glyph.newText, glyph.newX, baseline + lineHeight * (1f - t) * 0.7f, ink);
        }
        ink.setAlpha(255);
        canvas.restoreToCount(save);
    }

    void settle() {
        if (rolling != null) {
            rolling.cancel();
            rolling.removeAllUpdateListeners();
            rolling.removeAllListeners();
            rolling = null;
        }
        progress = 1f;
        clearing = false;
        previous = displayed;
        if (glyphs != null) rebuild();
    }

    boolean isRolling() { return rolling != null && rolling.isRunning(); }

    /** Actual Canvas text bounds, in local coordinates (also useful for layout regression checks). */
    void getGlyphBounds(RectF out) {
        out.set(contentLeft, baseline + metrics.top, contentLeft + contentWidth, baseline + metrics.bottom);
    }

    @Override protected void onDetachedFromWindow() {
        settle();
        super.onDetachedFromWindow();
    }

    private static final class Glyph {
        final String oldText, newText;
        final float oldX, newX;

        Glyph(String oldText, String newText, float oldX, float newX) {
            this.oldText = oldText;
            this.newText = newText;
            this.oldX = oldX;
            this.newX = newX;
        }
    }
}
