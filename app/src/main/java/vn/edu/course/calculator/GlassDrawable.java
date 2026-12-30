package vn.edu.course.calculator;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

/** A glass capsule. All lenses sample the same wallpaper in root coordinates. */
final class GlassDrawable extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF frame = new RectF();
    private final RectF inner = new RectF();
    private final float dp;
    private final int tint;
    private final int rim;
    private final int shade;
    private final int glint;
    private final int selection;
    private final boolean operator;
    private final Matrix transform = new Matrix();
    private final int[] location = new int[2];
    private Shader highlights, coating;
    private BitmapShader sample;
    private Shader lens;
    private float pressure;
    private int alpha = 255;
    private boolean pressed, focused, selected;

    GlassDrawable(Context context, int tint) {
        this.tint = tint;
        dp = context.getResources().getDisplayMetrics().density;
        rim = context.getColor(R.color.glass_rim);
        shade = context.getColor(R.color.glass_shade);
        glint = context.getColor(R.color.glass_glint);
        selection = context.getColor(R.color.glass_selection);
        operator = tint == context.getColor(R.color.glass_operator);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(2.8f * dp);
        edge.setShadowLayer(dp * 5f, 0, dp * 3f, context.getColor(R.color.glass_shadow));
    }

    void bind(View view, View root, Bitmap wallpaper) {
        sample = new BitmapShader(wallpaper, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        if (Build.VERSION.SDK_INT >= 33) lens = Optics.create(view.getContext());
        // Insets, rotation and multi-window can move a key without changing its size.
        root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            view.getLocationInWindow(location);
            int x = location[0], y = location[1];
            root.getLocationInWindow(location);
            transform.setScale(root.getWidth() / (float) wallpaper.getWidth(),
                    root.getHeight() / (float) wallpaper.getHeight());
            transform.postTranslate(location[0] - x, location[1] - y);
            if (lens == null) {
                transform.postScale(1.14f, 1.14f, view.getWidth() / 2f, view.getHeight() / 2f);
            }
            sample.setLocalMatrix(transform);
            if (Build.VERSION.SDK_INT >= 33) {
                Optics.update(lens, sample, view.getWidth(), view.getHeight(), pressure);
            }
            view.invalidate();
        });
    }

    void setPressure(float value) {
        if (pressure == value) return;
        pressure = value;
        if (Build.VERSION.SDK_INT >= 33 && lens != null) {
            ((RuntimeShader) lens).setFloatUniform("pressure", value);
        }
        invalidateSelf();
    }

    @Override protected void onBoundsChange(@NonNull Rect bounds) {
        if (bounds.isEmpty()) return;
        frame.set(bounds);
        frame.inset(dp * .6f, dp * .6f);
        inner.set(frame);
        inner.inset(dp * 1.7f, dp * 1.7f);
        edge.setShader(new LinearGradient(0, 0, bounds.width() * .56f, bounds.height(),
                new int[]{0x94ffffff, 0x08ffffff, 0x02ffffff, 0x60ffffff},
                new float[]{0, .26f, .72f, 1}, Shader.TileMode.CLAMP));
        coating = new LinearGradient(0, 0, 0, bounds.height(),
                new int[]{glint, 0x05ffffff, 0x00ffffff, shade, glint},
                new float[]{0, .28f, .68f, .91f, 1}, Shader.TileMode.CLAMP);
        highlights = new LinearGradient(0, 0, bounds.width() * .66f, bounds.height(),
                new int[]{Color.WHITE, rim, 0x30ffffff, rim, Color.WHITE},
                new float[]{0, .24f, .54f, .88f, 1}, Shader.TileMode.CLAMP);
    }

    @Override public boolean isStateful() { return true; }

    @Override protected boolean onStateChange(@NonNull int[] states) {
        boolean down = false, focus = false, active = false;
        for (int state : states) {
            if (state == android.R.attr.state_pressed) down = true;
            if (state == android.R.attr.state_focused) focus = true;
            if (state == android.R.attr.state_selected) active = true;
        }
        if (pressed == down && focused == focus && selected == active) return false;
        pressed = down;
        focused = focus;
        selected = active;
        invalidateSelf();
        return true;
    }

    @Override public void draw(@NonNull Canvas canvas) {
        if (frame.isEmpty()) return;
        float radius = frame.height() * .5f;
        paint.setStyle(Paint.Style.FILL);
        if (sample != null) {
            paint.setShader(lens != null && canvas.isHardwareAccelerated() ? lens : sample);
            // Leave the moving operator selection visible underneath the lens.
            paint.setAlpha(operator ? alpha / 2 : alpha);
            canvas.drawRoundRect(frame, radius, radius, paint);
            paint.setShader(null);
        }
        int fill = selected ? selection : tint;
        paint.setColor(fill);
        paint.setAlpha(Color.alpha(fill) * alpha / 255);
        canvas.drawRoundRect(frame, radius, radius, paint);
        paint.setShader(coating);
        paint.setAlpha(alpha);
        canvas.drawRoundRect(frame, radius, radius, paint);
        paint.setShader(null);
        if (pressed || pressure > 0) {
            paint.setColor(Color.WHITE);
            paint.setAlpha(Math.round((pressed ? .17f : .09f * pressure) * alpha));
            canvas.drawRoundRect(frame, radius, radius, paint);
        }
        edge.setAlpha(alpha);
        canvas.drawRoundRect(inner, inner.height() / 2f, inner.height() / 2f, edge);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp * (focused ? 2.5f : 1.15f));
        paint.setShader(focused ? null : highlights);
        paint.setColor(focused ? 0xff398cff : Color.WHITE);
        paint.setAlpha(alpha);
        canvas.drawRoundRect(frame, radius, radius, paint);
        paint.setShader(null);
    }

    @Override public void setAlpha(int value) { alpha = value; invalidateSelf(); }
    @Override public int getAlpha() { return alpha; }
    @Override public void setColorFilter(@Nullable ColorFilter filter) {
        paint.setColorFilter(filter);
        invalidateSelf();
    }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

    @RequiresApi(33)
    private static final class Optics {
        private static String source;

        static Shader create(Context context) {
            if (source == null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                        context.getResources().openRawResource(R.raw.glass_lens), StandardCharsets.UTF_8))) {
                    source = reader.lines().collect(Collectors.joining("\n"));
                } catch (java.io.IOException e) {
                    throw new IllegalStateException(e);
                }
            }
            return new RuntimeShader(source);
        }

        static void update(Shader shader, BitmapShader bitmap, int w, int h, float pressure) {
            RuntimeShader runtime = (RuntimeShader) shader;
            runtime.setInputShader("backdrop", bitmap);
            runtime.setFloatUniform("halfSize", w / 2f, h / 2f);
            runtime.setFloatUniform("pressure", pressure);
        }
    }
}
