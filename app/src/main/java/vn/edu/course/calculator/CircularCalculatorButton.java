package vn.edu.course.calculator;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.Gravity;
import com.google.android.material.button.MaterialButton;

/** Material accessibility/click semantics with exact stadium geometry and optical glyph centering. */
public final class CircularCalculatorButton extends MaterialButton {
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect bounds = new Rect();
    private float energy;
    public CircularCalculatorButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        setMinWidth(0); setMinHeight(0); setMinimumWidth(0); setMinimumHeight(0);
        setInsetTop(0); setInsetBottom(0);
        setPadding(0, 0, 0, 0); setIncludeFontPadding(false);
        setGravity(Gravity.CENTER); setStateListAnimator(null);
        setRippleColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.TRANSPARENT));
    }
    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        setShapeAppearanceModel(getShapeAppearanceModel().toBuilder().setAllCornerSizes(h / 2f).build());
        setPivotX(w / 2f); setPivotY(h / 2f);
    }
    void setEnergy(float value) { energy = value; invalidate(); }
    @Override protected void onDraw(Canvas canvas) {
        ink.set(getPaint()); ink.setColor(getCurrentTextColor());
        ink.setTextSize(Math.min(getTextSize(), getHeight() * 0.43f));
        String text = getText().toString();
        ink.getTextBounds(text, 0, text.length(), bounds);
        canvas.drawText(text, getWidth() / 2f - bounds.exactCenterX(),
                getHeight() / 2f - bounds.exactCenterY(), ink);
        if (energy > 0f) {
            ink.setStyle(Paint.Style.STROKE);
            ink.setStrokeWidth(getResources().getDisplayMetrics().density * 1.5f);
            ink.setColor(android.graphics.Color.WHITE); ink.setAlpha((int) (energy * 170));
            float inset = ink.getStrokeWidth();
            canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, getHeight() / 2f - inset, ink);
        }
    }
}
