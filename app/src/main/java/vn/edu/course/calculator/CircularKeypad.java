package vn.edu.course.calculator;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.GridLayout;

/** Measures the existing 4 x 5 key map with a single diameter and a single gap. */
public final class CircularKeypad extends GridLayout {
    private int diameter, gap, originX, originY;
    public CircularKeypad(Context context, AttributeSet attrs) { super(context, attrs); }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec), height = MeasureSpec.getSize(heightSpec);
        int w = Math.max(0, width - getPaddingLeft() - getPaddingRight());
        int h = Math.max(0, height - getPaddingTop() - getPaddingBottom());
        gap = Math.min(Math.round(10 * getResources().getDisplayMetrics().density), Math.min(w / 20, h / 25));
        // Reserve 5% for spring overshoot; any remaining letterbox space is unavoidable with circles.
        diameter = Math.max(0, (int) Math.floor(Math.min((w - 3f * gap) / 4.06f, (h - 4f * gap) / 5.06f)));
        originX = getPaddingLeft() + (w - (4 * diameter + 3 * gap)) / 2;
        originY = getPaddingTop() + (h - (5 * diameter + 4 * gap)) / 2;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            int keyWidth = child.getId() == R.id.buttonClear || child.getId() == R.id.button0
                    ? 2 * diameter + gap : diameter;
            child.measure(MeasureSpec.makeMeasureSpec(keyWidth, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(diameter, MeasureSpec.EXACTLY));
        }
        setMeasuredDimension(width, height);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (int i = 0; i < getChildCount(); i++) {
            int row = i < 3 ? 0 : i < 15 ? 1 + (i - 3) / 4 : 4;
            int column = i < 3 ? (i == 0 ? 0 : i + 1) : i < 15 ? (i - 3) % 4 : (i == 15 ? 0 : i - 14);
            View child = getChildAt(i);
            int x = originX + column * (diameter + gap), y = originY + row * (diameter + gap);
            child.layout(x, y, x + child.getMeasuredWidth(), y + diameter);
        }
    }
}
