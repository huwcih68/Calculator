package vn.edu.course.calculator;

import android.app.Instrumentation;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ResultLayoutInstrumentedTest {
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();

    @Test public void portraitResultStaysOutsideKeypad() throws Exception {
        checkResult(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, Configuration.ORIENTATION_PORTRAIT);
    }

    @Test public void landscapeResultStaysOutsideKeypad() throws Exception {
        checkResult(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, Configuration.ORIENTATION_LANDSCAPE);
    }

    private void checkResult(int requested, int expected) throws Exception {
        Intent intent = new Intent(instrumentation.getTargetContext(), MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        MainActivity initial = (MainActivity) instrumentation.startActivitySync(intent);
        instrumentation.runOnMainSync(() -> initial.setRequestedOrientation(requested));
        AtomicReference<MainActivity> current = new AtomicReference<>();
        long deadline = SystemClock.uptimeMillis() + 5000;
        while (current.get() == null && SystemClock.uptimeMillis() < deadline) {
            instrumentation.waitForIdleSync();
            instrumentation.runOnMainSync(() -> {
                for (android.app.Activity candidate : ActivityLifecycleMonitorRegistry.getInstance()
                        .getActivitiesInStage(Stage.RESUMED)) {
                    if (candidate instanceof MainActivity
                            && candidate.getResources().getConfiguration().orientation == expected) {
                        current.set((MainActivity) candidate);
                    }
                }
            });
            if (current.get() == null) SystemClock.sleep(40);
        }
        MainActivity activity = current.get();
        assertNotNull("Activity must be resumed in requested orientation", activity);
        try {
            instrumentation.runOnMainSync(() -> {
                activity.findViewById(R.id.buttonClear).performClick();
                activity.findViewById(R.id.button8).performClick();
                activity.findViewById(R.id.buttonMultiply).performClick();
                activity.findViewById(R.id.button7).performClick();
                activity.findViewById(R.id.buttonEquals).performClick();
            });
            SystemClock.sleep(450);
            instrumentation.waitForIdleSync();
            instrumentation.runOnMainSync(() -> {
                View root = activity.getWindow().getDecorView();
                Bitmap frame = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
                root.draw(new Canvas(frame));
                try (FileOutputStream output = new FileOutputStream(new File(
                        activity.getExternalFilesDir(null), "result-layout-" + expected + ".png"))) {
                    frame.compress(Bitmap.CompressFormat.PNG, 100, output);
                } catch (java.io.IOException e) {
                    throw new AssertionError(e);
                } finally {
                    frame.recycle();
                }
                TextView result = activity.findViewById(R.id.resultText);
                assertEquals("56", result.getText().toString());
                Rect resultBounds = bounds(result);
                Rect keys = bounds(activity.findViewById(R.id.keypad));
                assertFalse("Result " + resultBounds + " overlaps keypad " + keys,
                        Rect.intersects(resultBounds, keys));
                Rect visible = new Rect();
                assertTrue(result.getGlobalVisibleRect(visible));
                assertEquals("Result must be fully visible", resultBounds, visible);
                android.graphics.RectF glyphBounds = new android.graphics.RectF();
                ((AnimatedNumberDisplay) result).getGlyphBounds(glyphBounds);
                assertTrue("Canvas text must fit vertically: " + glyphBounds,
                        glyphBounds.top >= -0.5f && glyphBounds.bottom <= result.getHeight() + 0.5f);
                assertTrue("Canvas text must fit horizontally: " + glyphBounds,
                        glyphBounds.left >= -0.5f && glyphBounds.right <= result.getWidth() + 0.5f);
                assertTrue("Expression must retain space", activity.findViewById(R.id.expressionText).getHeight() > 0);
            });
        } finally {
            instrumentation.runOnMainSync(activity::finish);
        }
    }

    private static Rect bounds(View view) {
        int[] location = new int[2];
        view.getLocationOnScreen(location);
        return new Rect(location[0], location[1], location[0] + view.getWidth(), location[1] + view.getHeight());
    }
}
