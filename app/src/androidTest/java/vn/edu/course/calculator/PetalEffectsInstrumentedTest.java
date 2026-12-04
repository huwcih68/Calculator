package vn.edu.course.calculator;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.KeyEvent;
import android.view.InputDevice;
import android.view.KeyCharacterMap;
import android.view.View;
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class PetalEffectsInstrumentedTest {
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private final Set<Long> originalHistory = new HashSet<>();
    private MainActivity activity;
    private String animatorScale;
    private HistoryStore store;

    @Before public void setUp() throws Exception {
        animatorScale = shell("settings get global animator_duration_scale").trim();
        shell("settings put global animator_duration_scale 1");
        shell("am start -W -n vn.edu.course.calculator/.MainActivity");
        instrumentation.waitForIdleSync();
        activity = resumed();
        assertNotNull(activity);
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, Configuration.ORIENTATION_PORTRAIT);
        store = HistoryStore.get(activity);
        for (HistoryStore.Entry entry : history()) originalHistory.add(entry.id);
        click(R.id.buttonClear);
        SystemClock.sleep(900);
    }

    @After public void tearDown() throws Exception {
        try {
            if (activity != null) instrumentation.runOnMainSync(() -> activity.finish());
            if (store != null) {
                Set<Long> created = new HashSet<>();
                for (HistoryStore.Entry entry : history()) {
                    if (!originalHistory.contains(entry.id)) created.add(entry.id);
                }
                CountDownLatch deleted = new CountDownLatch(1);
                store.delete(created, deleted::countDown, error -> deleted.countDown());
                assertTrue(deleted.await(10, TimeUnit.SECONDS));
            }
        } finally {
            if (animatorScale != null) shell("null".equals(animatorScale)
                    ? "settings delete global animator_duration_scale"
                    : "settings put global animator_duration_scale " + animatorScale);
        }
    }

    @Test public void touchCancellationAndRapidInputKeepCorrectState() throws Exception {
        touch(R.id.button7, MotionEvent.ACTION_DOWN);
        SystemClock.sleep(140);
        instrumentation.runOnMainSync(() -> {
            View key = activity.findViewById(R.id.button7);
            assertEquals(0.92f, key.getScaleX(), 0.015f);
        });
        capture("petals-pressed");
        touch(R.id.button7, MotionEvent.ACTION_CANCEL);
        SystemClock.sleep(200);
        assertText(R.id.expressionText, "");
        instrumentation.runOnMainSync(() ->
                assertEquals(1f, activity.findViewById(R.id.button7).getScaleX(), 0.01f));

        // A real touch completes once, while its release animation is still running.
        touch(R.id.button2, MotionEvent.ACTION_DOWN);
        SystemClock.sleep(90);
        touch(R.id.button2, MotionEvent.ACTION_UP);
        instrumentation.waitForIdleSync();
        assertText(R.id.expressionText, "2");
        click(R.id.buttonAdd);
        click(R.id.button3);
        click(R.id.buttonEquals);
        assertText(R.id.resultText, "5");
        SystemClock.sleep(210);
        capture("petals-result");
        // Edit before the result effect finishes, then clear and immediately type again.
        click(R.id.button4);
        click(R.id.button5);
        assertText(R.id.expressionText, "45");
        assertText(R.id.resultText, "");
        click(R.id.buttonClear);
        assertText(R.id.expressionText, "");
        SystemClock.sleep(160);
        capture("petals-clear");
        click(R.id.button6);
        click(R.id.button7);
        assertText(R.id.expressionText, "67");
        SystemClock.sleep(1000);
        instrumentation.runOnMainSync(() -> {
            assertEquals(1f, activity.findViewById(R.id.button2).getScaleX(), 0.001f);
            assertEquals(0f, activity.findViewById(R.id.resultText).getTranslationY(), 0.001f);
        });
        click(R.id.buttonEquals);
        SystemClock.sleep(1000);
        assertText(R.id.resultText, "67");
        instrumentation.runOnMainSync(() ->
                assertEquals(1f, activity.findViewById(R.id.resultText).getAlpha(), 0.001f));
    }

    @Test public void rotationDuringResultAnimationRetainsResultAndAllKeysWork() throws Exception {
        click(R.id.button8);
        click(R.id.buttonMultiply);
        click(R.id.button7);
        click(R.id.buttonEquals);
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, Configuration.ORIENTATION_LANDSCAPE);
        assertText(R.id.expressionText, "8×7");
        assertText(R.id.resultText, "56");
        instrumentation.runOnMainSync(() -> assertNotNull(activity.findViewById(R.id.buttonHistory)));
        click(R.id.buttonAdd);
        click(R.id.button1);
        click(R.id.buttonEquals);
        assertText(R.id.resultText, "57");
        SystemClock.sleep(210);
        capture("petals-landscape");
        click(R.id.buttonClear);
        click(R.id.button9);
        assertText(R.id.expressionText, "9");
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, Configuration.ORIENTATION_PORTRAIT);
        assertText(R.id.expressionText, "9");
        assertText(R.id.resultText, "");
    }

    @Test public void disabledSystemAnimationsStillShowResultImmediately() throws Exception {
        shell("settings put global animator_duration_scale 0");
        SystemClock.sleep(250);
        click(R.id.button6);
        click(R.id.buttonDivide);
        click(R.id.button2);
        click(R.id.buttonEquals);
        assertText(R.id.resultText, "3");
        instrumentation.runOnMainSync(() -> {
            View result = activity.findViewById(R.id.resultText);
            assertEquals(1f, result.getAlpha(), 0.001f);
            assertEquals(0f, result.getTranslationY(), 0.001f);
            assertEquals(1f, activity.findViewById(R.id.buttonEquals).getScaleX(), 0.001f);
        });
        click(R.id.buttonClear);
        click(R.id.button1);
        assertText(R.id.expressionText, "1");
    }

    @Test public void hardwareKeyboardSupportsDigitsOperatorsDeleteAndEquals() {
        sendKey(KeyEvent.KEYCODE_8);
        sendKey(KeyEvent.KEYCODE_NUMPAD_MULTIPLY);
        sendKey(KeyEvent.KEYCODE_7);
        sendKey(KeyEvent.KEYCODE_ENTER);
        assertText(R.id.expressionText, "8×7");
        assertText(R.id.resultText, "56");

        sendKey(KeyEvent.KEYCODE_ESCAPE);
        sendKey(KeyEvent.KEYCODE_1);
        sendKey(KeyEvent.KEYCODE_2);
        sendKey(KeyEvent.KEYCODE_DEL);
        assertText(R.id.expressionText, "1");
        sendKey(KeyEvent.KEYCODE_EQUALS);
        assertText(R.id.resultText, "1");
    }

    @Test public void calculatorHandlesDeleteNegativeErrorsLongValuesAndRepeatedEquals() {
        click(R.id.button1);
        click(R.id.button2);
        click(R.id.buttonDelete);
        assertText(R.id.expressionText, "1");
        click(R.id.buttonClear);

        click(R.id.buttonSubtract);
        click(R.id.button3);
        click(R.id.buttonEquals);
        assertText(R.id.resultText, "-3");
        click(R.id.buttonEquals);
        assertText(R.id.resultText, "-3");

        click(R.id.buttonClear);
        click(R.id.button1);
        click(R.id.buttonDivide);
        click(R.id.button0);
        click(R.id.buttonEquals);
        assertText(R.id.resultText, activity.getString(R.string.error_divide_zero));

        click(R.id.buttonClear);
        for (int digit : new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 0,
                1, 2, 3, 4, 5, 6, 7, 8, 9, 0}) {
            int id = activity.getResources().getIdentifier("button" + digit, "id", activity.getPackageName());
            click(id);
        }
        click(R.id.buttonEquals);
        assertText(R.id.resultText, "12345678901234567890");
        instrumentation.runOnMainSync(() -> {
            TextView result = activity.findViewById(R.id.resultText);
            android.graphics.RectF bounds = new android.graphics.RectF();
            ((AnimatedNumberDisplay) result).getGlyphBounds(bounds);
            assertTrue("Long values must fit", bounds.left >= -0.5f && bounds.right <= result.getWidth() + 0.5f);
            assertTrue(result.getWidth() > 0);
        });
    }

    @Test public void elasticReleaseOvershootsAndPointerCancellationNeverClicks() throws Exception {
        final float[] peak = {1f};
        View key = activity.findViewById(R.id.button8);
        android.view.ViewTreeObserver.OnPreDrawListener sample = () -> {
            peak[0] = Math.max(peak[0], key.getScaleX());
            return true;
        };
        instrumentation.runOnMainSync(() -> key.getViewTreeObserver().addOnPreDrawListener(sample));
        try {
            touch(R.id.button8, MotionEvent.ACTION_DOWN);
            waitForCompression(R.id.button8, 0.92f);
            instrumentation.runOnMainSync(() -> assertEquals(0.92f, key.getScaleX(), 0.01f));
            touch(R.id.button8, MotionEvent.ACTION_UP);
            assertText(R.id.expressionText, "8");
            SystemClock.sleep(800);
            instrumentation.runOnMainSync(() -> {
                assertTrue("Physical release should overshoot", peak[0] > 1.015f);
                assertTrue("Overshoot must stay subtle", peak[0] <= 1.046f);
                assertEquals(1f, key.getScaleX(), 0.001f);
            });
            touch(R.id.button8, MotionEvent.ACTION_DOWN);
            touch(R.id.button8, MotionEvent.ACTION_CANCEL);
            assertText(R.id.expressionText, "8");
        } finally {
            instrumentation.runOnMainSync(() -> key.getViewTreeObserver().removeOnPreDrawListener(sample));
        }
    }

    @Test public void rapidOperatorReversalsAndDeletionKeepExactFinalValues() throws Exception {
        click(R.id.button1);
        for (int id : new int[]{R.id.buttonAdd, R.id.buttonDivide, R.id.buttonMultiply,
                R.id.buttonSubtract, R.id.buttonDivide, R.id.buttonAdd}) {
            click(id);
            SystemClock.sleep(32);
        }
        instrumentation.runOnMainSync(() -> {
            LiquidOperatorIndicator indicator = activity.findViewById(R.id.operatorIndicator);
            assertEquals(3, indicator.selectedIndex());
            assertTrue(indicator.isMoving());
        });
        capture("motion-liquid-reversal");
        // Delete the operators during travel, then enter and edit without waiting for any reveal.
        for (int i = 0; i < 6; i++) click(R.id.buttonDelete);
        click(R.id.button2);
        click(R.id.button3);
        click(R.id.button4);
        click(R.id.buttonDelete);
        assertText(R.id.expressionText, "123");
        click(R.id.buttonMultiply);
        click(R.id.button7);
        click(R.id.buttonEquals);
        assertText(R.id.resultText, "861");
        click(R.id.buttonAdd);
        click(R.id.button9);
        click(R.id.buttonEquals);
        assertText(R.id.resultText, "870");
        SystemClock.sleep(450);
        capture("motion-result-settled");
        click(R.id.buttonClear);
        assertText(R.id.resultText, "0");
        SystemClock.sleep(450);
        instrumentation.runOnMainSync(() -> {
            assertFalse(((AnimatedNumberDisplay) activity.findViewById(R.id.resultText)).isRolling());
            assertEquals(-1, ((LiquidOperatorIndicator) activity.findViewById(R.id.operatorIndicator)).selectedIndex());
        });
    }

    @Test public void twoSimultaneousKeysCommitOnceEach() {
        instrumentation.runOnMainSync(() -> {
            android.view.ViewGroup keypad = activity.findViewById(R.id.keypad);
            View first = activity.findViewById(R.id.button2);
            View second = activity.findViewById(R.id.button3);
            MotionEvent.PointerProperties[] properties = new MotionEvent.PointerProperties[2];
            MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[2];
            for (int i = 0; i < 2; i++) {
                properties[i] = new MotionEvent.PointerProperties();
                properties[i].id = i;
                properties[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
                coords[i] = new MotionEvent.PointerCoords();
                View target = i == 0 ? first : second;
                coords[i].x = (target.getLeft() + target.getRight()) * 0.5f;
                coords[i].y = (target.getTop() + target.getBottom()) * 0.5f;
                coords[i].pressure = 1f;
                coords[i].size = 1f;
            }
            long down = SystemClock.uptimeMillis();
            pointerEvent(keypad, down, MotionEvent.ACTION_DOWN, 1, properties, coords);
            pointerEvent(keypad, down, MotionEvent.ACTION_POINTER_DOWN | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                    2, properties, coords);
            pointerEvent(keypad, down, MotionEvent.ACTION_POINTER_UP, 2, properties, coords);
            properties[0] = properties[1];
            coords[0] = coords[1];
            pointerEvent(keypad, down, MotionEvent.ACTION_UP, 1, properties, coords);
        });
        assertText(R.id.expressionText, "23");
    }

    @Test public void reducedMotionDuringRevealSettlesAllComponents() throws Exception {
        click(R.id.button9);
        click(R.id.buttonMultiply);
        click(R.id.button9);
        click(R.id.buttonEquals);
        shell("settings put global animator_duration_scale 0");
        SystemClock.sleep(400);
        instrumentation.waitForIdleSync();
        assertText(R.id.resultText, "81");
        instrumentation.runOnMainSync(() -> {
            View result = activity.findViewById(R.id.resultText);
            assertEquals(1f, result.getAlpha(), 0.001f);
            assertEquals(1f, result.getScaleX(), 0.001f);
            assertEquals(0f, result.getTranslationY(), 0.001f);
            assertFalse(((AnimatedNumberDisplay) result).isRolling());
            assertFalse(((LiquidOperatorIndicator) activity.findViewById(R.id.operatorIndicator)).isMoving());
        });
        click(R.id.buttonClear);
        for (int id : new int[]{R.id.button6, R.id.buttonDivide, R.id.button2, R.id.buttonEquals}) {
            touch(id, MotionEvent.ACTION_DOWN);
            touch(id, MotionEvent.ACTION_UP);
        }
        assertText(R.id.resultText, "3");
    }

    @Test public void circularGeometryAndCapsulesSurviveRotation() throws Exception {
        verifyCircularGeometry();
        capture("circular-portrait");
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, Configuration.ORIENTATION_LANDSCAPE);
        verifyCircularGeometry();
        capture("circular-landscape");
    }

    private void verifyCircularGeometry() {
        instrumentation.runOnMainSync(() -> {
            android.view.ViewGroup keys = activity.findViewById(R.id.keypad);
            View seven = activity.findViewById(R.id.button7);
            View eight = activity.findViewById(R.id.button8);
            View four = activity.findViewById(R.id.button4);
            int diameter = seven.getWidth();
            int gap = eight.getLeft() - seven.getRight();
            assertTrue(diameter > 0);
            assertEquals(gap, four.getTop() - seven.getBottom());
            for (int i = 0; i < keys.getChildCount(); i++) {
                View key = keys.getChildAt(i);
                assertEquals(diameter, key.getHeight());
                boolean capsule = key.getId() == R.id.buttonClear || key.getId() == R.id.button0;
                assertEquals(capsule ? 2 * diameter + gap : diameter, key.getWidth());
                com.google.android.material.button.MaterialButton material =
                        (com.google.android.material.button.MaterialButton) key;
                assertEquals(diameter / 2f, material.getShapeAppearanceModel().getTopLeftCornerSize()
                        .getCornerSize(new android.graphics.RectF(0, 0, key.getWidth(), key.getHeight())), 0.01f);
                assertEquals(key.getWidth() / 2f, key.getPivotX(), 0.01f);
                assertEquals(key.getHeight() / 2f, key.getPivotY(), 0.01f);
                assertTrue(key.getLeft() >= 0 && key.getRight() <= keys.getWidth());
                assertTrue(key.getTop() >= 0 && key.getBottom() <= keys.getHeight());
            }
        });
    }

    @Test public void equalsCompressionCancellationAndEnergyFrames() throws Exception {
        click(R.id.button1); click(R.id.button2); click(R.id.button8);
        click(R.id.buttonMultiply); click(R.id.button1); click(R.id.button6);
        touch(R.id.buttonEquals, MotionEvent.ACTION_DOWN);
        SystemClock.sleep(120);
        instrumentation.runOnMainSync(() -> {
            View key = activity.findViewById(R.id.buttonEquals);
            assertEquals(0.90f, key.getScaleX(), 0.01f);
            assertEquals(key.getScaleX(), key.getScaleY(), 0.0001f);
        });
        capture("equals-compression");
        touch(R.id.buttonEquals, MotionEvent.ACTION_CANCEL);
        assertText(R.id.resultText, "");
        SystemClock.sleep(250);
        touch(R.id.buttonEquals, MotionEvent.ACTION_DOWN);
        SystemClock.sleep(100);
        touch(R.id.buttonEquals, MotionEvent.ACTION_UP);
        assertText(R.id.resultText, "2048");
        SystemClock.sleep(110); capture("equals-double-pulse");
        SystemClock.sleep(170); capture("equals-result-bounce");
        SystemClock.sleep(200); capture("equals-settled");
        click(R.id.buttonEquals); click(R.id.buttonClear); click(R.id.button9);
        assertText(R.id.expressionText, "9");
        assertText(R.id.resultText, "");
    }

    private Bitmap captureCanvasFrame() {
        AtomicReference<Bitmap> frame = new AtomicReference<>();
        instrumentation.runOnMainSync(() -> {
            View decor = activity.getWindow().getDecorView();
            Bitmap bitmap = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
            decor.draw(new Canvas(bitmap)); frame.set(bitmap);
        });
        return frame.get();
    }

    @Test public void pulseActuallyRendersOutsideEqualsBounds() throws Exception {
        AtomicReference<EnergyPulseView> effect = new AtomicReference<>();
        final int[] rect = new int[4];
        instrumentation.runOnMainSync(() -> effect.set(new EnergyPulseView(activity.findViewById(R.id.main))));
        instrumentation.waitForIdleSync();
        Bitmap before = captureCanvasFrame();
        instrumentation.runOnMainSync(() -> {
            android.view.ViewGroup host = activity.findViewById(R.id.main);
            View key = activity.findViewById(R.id.buttonEquals);
            int[] position = new int[2]; key.getLocationOnScreen(position);
            rect[0] = position[0]; rect[1] = position[1]; rect[2] = key.getWidth(); rect[3] = key.getHeight();
            EnergyPulseView pulse = effect.get();
            try {
                pulse.play(key);
                java.lang.reflect.Field field = EnergyPulseView.class.getDeclaredField("clock");
                field.setAccessible(true);
                android.animation.ValueAnimator clock = (android.animation.ValueAnimator) field.get(pulse);
                clock.pause(); clock.setCurrentPlayTime(120);
                pulse.invalidate(); host.invalidate();
            } catch (Exception e) { throw new AssertionError(e); }
        });
        try {
            SystemClock.sleep(200);
            Bitmap after = captureCanvasFrame();
            assertNotNull(before); assertNotNull(after);
            int left = rect[0], top = rect[1], width = rect[2], height = rect[3], changed = 0;
            for (int y = Math.max(0, top - height / 2); y < Math.min(after.getHeight(), top + height * 3 / 2); y++) {
                for (int x = Math.max(0, left - width / 2); x < Math.min(after.getWidth(), left + width * 3 / 2); x++) {
                    if ((x < left || x >= left + width || y < top || y >= top + height)
                            && before.getPixel(x, y) != after.getPixel(x, y)) changed++;
                }
            }

            try (FileOutputStream output = new FileOutputStream(new File(activity.getExternalFilesDir(null),
                    "equals-energy-120ms.png"))) { after.compress(Bitmap.CompressFormat.PNG, 100, output); }
            java.lang.reflect.Field elapsed = EnergyPulseView.class.getDeclaredField("elapsed");
            elapsed.setAccessible(true);
            assertTrue("Canvas frame outside key: " + changed + " elapsed=" + elapsed.get(effect.get())
                    + " visible=" + effect.get().getVisibility() + " rect=" + java.util.Arrays.toString(rect) + " bounds=" + effect.get().getWidth() + "x" + effect.get().getHeight(), changed > 50);
            after.recycle();
        } finally {
            before.recycle();
            instrumentation.runOnMainSync(() -> effect.get().stop());
        }
    }

    private static void pointerEvent(View target, long down, int action, int count,
                                     MotionEvent.PointerProperties[] properties, MotionEvent.PointerCoords[] coords) {
        MotionEvent event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, count,
                properties, coords, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
        target.dispatchTouchEvent(event);
        event.recycle();
    }

    private void waitForCompression(int id, float target) {
        long deadline = SystemClock.uptimeMillis() + 1500;
        final boolean[] reached = {false};
        do {
            instrumentation.runOnMainSync(() -> reached[0] =
                    Math.abs(activity.findViewById(id).getScaleX() - target) < 0.005f);
            if (reached[0]) return;
            SystemClock.sleep(16);
        } while (SystemClock.uptimeMillis() < deadline);
        fail("Compression did not reach " + target);
    }

    private void click(int id) {
        instrumentation.runOnMainSync(() -> assertTrue(activity.findViewById(id).performClick()));
    }

    private void sendKey(int keyCode) {
        instrumentation.runOnMainSync(() -> {
            long now = SystemClock.uptimeMillis();
            KeyEvent event = new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0,
                    0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, 0, InputDevice.SOURCE_KEYBOARD);
            assertTrue(activity.dispatchKeyEvent(event));
        });
    }

    private void touch(int id, int action) {
        instrumentation.runOnMainSync(() -> {
            View view = activity.findViewById(id);
            long now = SystemClock.uptimeMillis();
            MotionEvent event = MotionEvent.obtain(now, now, action,
                    view.getWidth() * 0.35f, view.getHeight() * 0.4f, 0);
            view.dispatchTouchEvent(event);
            event.recycle();
        });
        // View posts its native performClick after ACTION_UP; drain that event before assertions.
        if (action == MotionEvent.ACTION_UP) instrumentation.waitForIdleSync();
    }

    private void assertText(int id, String expected) {
        instrumentation.runOnMainSync(() ->
                assertEquals(expected, ((TextView) activity.findViewById(id)).getText().toString()));
    }

    private MainActivity resumed() {
        AtomicReference<MainActivity> found = new AtomicReference<>();
        instrumentation.runOnMainSync(() -> {
            for (Activity candidate : ActivityLifecycleMonitorRegistry.getInstance()
                    .getActivitiesInStage(Stage.RESUMED)) {
                if (candidate instanceof MainActivity) found.set((MainActivity) candidate);
            }
        });
        return found.get();
    }

    private void rotate(int requested, int expected) {
        instrumentation.runOnMainSync(() -> activity.setRequestedOrientation(requested));
        long deadline = SystemClock.uptimeMillis() + 5000;
        do {
            instrumentation.waitForIdleSync();
            MainActivity current = resumed();
            if (current != null && current.getResources().getConfiguration().orientation == expected) {
                activity = current;
                SystemClock.sleep(180);
                return;
            }
            SystemClock.sleep(40);
        } while (SystemClock.uptimeMillis() < deadline);
        fail("Orientation did not change");
    }

    private List<HistoryStore.Entry> history() throws Exception {
        CountDownLatch completed = new CountDownLatch(1);
        AtomicReference<List<HistoryStore.Entry>> entries = new AtomicReference<>();
        store.read(value -> { entries.set(value); completed.countDown(); }, error -> completed.countDown());
        assertTrue(completed.await(10, TimeUnit.SECONDS));
        assertNotNull(entries.get());
        return entries.get();
    }

    private String shell(String command) throws Exception {
        try (InputStream stream = new ParcelFileDescriptor.AutoCloseInputStream(
                instrumentation.getUiAutomation().executeShellCommand(command))) {
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int length;
            while ((length = stream.read(buffer)) != -1) bytes.write(buffer, 0, length);
            return bytes.toString("UTF-8");
        }
    }

    private void capture(String name) throws Exception {
        if (!"true".equals(InstrumentationRegistry.getArguments().getString("capturePetals"))) return;
        AtomicReference<Bitmap> rendered = new AtomicReference<>();
        instrumentation.runOnMainSync(() -> {
            View decor = activity.getWindow().getDecorView();
            Bitmap frame = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
            decor.draw(new Canvas(frame));
            rendered.set(frame);
        });
        Bitmap bitmap = rendered.get();
        assertNotNull(bitmap);
        try (FileOutputStream output = new FileOutputStream(
                new File(activity.getExternalFilesDir(null), name + ".png"))) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output);
        } finally {
            bitmap.recycle();
        }
    }
}
