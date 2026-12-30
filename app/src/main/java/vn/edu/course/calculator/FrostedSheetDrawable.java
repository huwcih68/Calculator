package vn.edu.course.calculator;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** The calculator behind the modal stays still. Capture once, then slide over the frosted image. */
final class FrostedSheetDrawable extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF pane = new RectF();
    private final BitmapShader frost;
    private final Matrix matrix = new Matrix();
    private final float scaleX, scaleY, radius, stroke;
    private final int tint;
    private final Shader rim;
    private int alpha = 255;

    FrostedSheetDrawable(View host) {
        float density = host.getResources().getDisplayMetrics().density;
        int width = Math.max(1, host.getWidth());
        int height = Math.max(1, host.getHeight());
        // Two filtered reductions smooth both numbers and key outlines, even on API 26.
        int w = Math.max(1, Math.round(width / (density * 22)));
        int h = Math.max(1, Math.round(height / (density * 22)));
        Bitmap image = Bitmap.createBitmap(w * 4, h * 4, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        canvas.scale(image.getWidth() / (float) width, image.getHeight() / (float) height);
        host.draw(canvas);
        Bitmap half = Bitmap.createScaledBitmap(image, w * 2, h * 2, true);
        Bitmap blurred = Bitmap.createScaledBitmap(half, w, h, true);
        frost = new BitmapShader(blurred, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        scaleX = width / (float) w;
        scaleY = height / (float) h;
        radius = host.getResources().getDimension(R.dimen.calc_sheet_radius);
        stroke = density * 1.25f;
        tint = host.getContext().getColor(R.color.glass_sheet);
        rim = new LinearGradient(0, 0, 0, radius * 3, host.getContext().getColor(R.color.glass_rim),
                0x00ffffff, Shader.TileMode.CLAMP);
        setOffset(0);
    }

    void setOffset(int y) {
        matrix.setScale(scaleX, scaleY);
        matrix.postTranslate(0, -y);
        frost.setLocalMatrix(matrix);
        invalidateSelf();
    }

    @Override protected void onBoundsChange(@NonNull Rect bounds) {
        pane.set(bounds);
        pane.inset(stroke / 2, stroke / 2);
        pane.bottom += radius;
    }

    @Override public void draw(@NonNull Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(frost);
        paint.setAlpha(alpha);
        canvas.drawRoundRect(pane, radius, radius, paint);
        paint.setShader(null);
        paint.setColor(tint);
        paint.setAlpha((tint >>> 24) * alpha / 255);
        canvas.drawRoundRect(pane, radius, radius, paint);
        paint.setShader(rim);
        paint.setAlpha(alpha);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        canvas.drawRoundRect(pane, radius, radius, paint);
    }

    @Override public void setAlpha(int value) { alpha = value; invalidateSelf(); }
    @Override public int getAlpha() { return alpha; }
    @Override public void setColorFilter(@Nullable ColorFilter filter) {
        paint.setColorFilter(filter);
        invalidateSelf();
    }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
