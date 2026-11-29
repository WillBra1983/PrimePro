package com.primeprofast.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.Locale;

final class PrimeCockpitView extends View implements SensorEventListener {
    private static native double[] start(int stage);
    private static native void step(double[] race, double steering, double throttle, double seconds);
    private static native double tilt(double horizontal, double neutral);
    private static native int project(double[] race, float[] road, double[] actors);

    private static final String[] TRACKS = {"Costa Azul", "Curva da Serra", "Vale do Cedro",
        "Mirante do Sol", "Travessia da Costa", "Circuito da Montanha"};
    private static final int[] RIVALS = {0xFFDE503A, 0xFF408DCD, 0xFFE4AC3C};
    private static final int[] TERRAIN = {0xFF615D42, 0xFF4D5D43, 0xFF576646,
        0xFF74694D, 0xFF666047, 0xFF53574D};
    private static final int[] POWER_COLORS = {0xFF24805B, 0xFF2A9A67, 0xFF43B873, 0xFF66D587, 0xFF9CEFA3};
    private static final int ROWS = 66;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final float[] road = new float[ROWS * 4];
    private final double[] actors = new double[32 * 5];
    private final RectF powerBox = new RectF(), modeBox = new RectF(), centerBox = new RectF();
    private final SensorManager sensors;
    private final Sensor motion;
    private final SharedPreferences records;
    private final Bitmap[] scenery;
    private final Bitmap tree, dash;
    private double[] race;
    private int stage, steeringId = -1, powerId = -1, counted, rotation = -1;
    private float anchor, steering, power;
    private double gravity, neutral;
    private long lastFrame, turboMessage;
    private boolean racing, resultShown, useTilt, listening, hasGravity, centered;

    PrimeCockpitView(Context context) {
        super(context);
        sensors = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        Sensor preferred = sensors == null ? null : sensors.getDefaultSensor(Sensor.TYPE_GRAVITY);
        motion = preferred != null || sensors == null ? preferred : sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        useTilt = motion != null;
        records = context.getSharedPreferences("prime_cockpit", Context.MODE_PRIVATE);
        Bitmap coast = load("road.jpg");
        scenery = new Bitmap[] {coast, load("track-0.jpg"), load("track-1.jpg"),
                load("track-2.jpg"), coast, load("track-3.jpg")};
        tree = load("road-tree.png");
        dash = load("cockpit.png");
        setClickable(true);
        setFocusable(true);
        setContentDescription("Corrida Prima");
        reset(0);
    }

    private Bitmap load(String asset) {
        try (InputStream stream = getContext().getAssets().open("arcade/" + asset)) {
            return BitmapFactory.decodeStream(stream);
        } catch (IOException ignored) { return null; }
    }

    private float dp(float n) { return n * getResources().getDisplayMetrics().density; }

    private void reset(int index) {
        stage = index;
        race = start(index);
        racing = resultShown = false;
        counted = 0;
        turboMessage = 0;
        pausar();
    }

    void repetirFase() { reset(stage); }

    void pausar() {
        racing = false;
        lastFrame = 0;
        steering = power = 0;
        steeringId = powerId = -1;
        centered = false;
        invalidate();
    }

    void mostrarPistas() {
        pausar();
        int unlocked = Math.min(TRACKS.length - 1, records.getInt("unlocked", 0));
        String[] choices = new String[unlocked + 1];
        for (int i = 0; i <= unlocked; i++) {
            long time = records.getLong("best_" + i, 0);
            choices[i] = TRACKS[i] + (time == 0 ? "" : "   " + formatTime(time));
        }
        new AlertDialog.Builder(getContext()).setTitle("Pistas").setItems(choices, (d, i) -> reset(i))
            .setNegativeButton("Fechar", null).show();
    }

    private void finish() {
        if (resultShown) return;
        resultShown = true;
        pausar();
        long time = Math.round(race[1] * 1000), best = records.getLong("best_" + stage, 0);
        int next = Math.min(TRACKS.length - 1, stage + 1);
        records.edit().putLong("best_" + stage, best == 0 ? time : Math.min(best, time))
            .putInt("unlocked", Math.max(next, records.getInt("unlocked", 0))).apply();
        post(() -> {
            if (!isAttachedToWindow() || !resultShown) return;
            AlertDialog.Builder result = new AlertDialog.Builder(getContext()).setTitle(TRACKS[stage])
                .setMessage("Posição: " + (int) race[12] + " de 4\nTempo: " + formatTime(time)
                    + "\nPrimos coletados: " + (int) race[9])
                .setNegativeButton("Rejogar", (d, which) -> reset(stage));
            if (next > stage) result.setPositiveButton("Próxima pista", (d, which) -> reset(next));
            result.show();
        });
    }

    private static String formatTime(long ms) {
        return String.format(Locale.ROOT, "%d:%02d.%01d", ms / 60000, (ms / 1000) % 60, (ms % 1000) / 100);
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float width = Math.min(dp(70), w * .22f), y = h - dp(12);
        float height = Math.min(dp(172), h * .58f);
        powerBox.set(w - dp(12) - width, y - height, w - dp(12), y);
        modeBox.set(dp(12), y - dp(45), dp(96), y);
        centerBox.set(dp(12), y - dp(96), dp(96), y - dp(51));
        if (w <= h && racing) pausar();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, Math.max(0, h - (int) dp(190)), w, h)));
    }

    @Override public boolean performClick() {
        return super.performClick();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (getWidth() <= getHeight()) return false;
        int action = e.getActionMasked(), index = e.getActionIndex();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            int id = e.getPointerId(index);
            float x = e.getX(index), y = e.getY(index);
            if (powerBox.contains(x, y) && powerId < 0) {
                if (race[11] != 0) reset(stage);
                powerId = id;
                setPower(y);
            } else if (motion != null && modeBox.contains(x, y)) {
                useTilt = !useTilt;
                steering = 0;
                steeringId = -1;
                recenter();
            } else if (useTilt && centerBox.contains(x, y)) recenter();
            else if (!useTilt && steeringId < 0) { steeringId = id; anchor = x; }
        } else if (action == MotionEvent.ACTION_MOVE) {
            int slider = powerId < 0 ? -1 : e.findPointerIndex(powerId);
            if (slider >= 0) setPower(e.getY(slider));
            int pilot = steeringId < 0 ? -1 : e.findPointerIndex(steeringId);
            if (pilot >= 0) steering = Math.max(-1, Math.min(1, (e.getX(pilot) - anchor) / Math.max(dp(42), getWidth() * .16f)));
        } else if (action == MotionEvent.ACTION_CANCEL) {
            steeringId = powerId = -1;
            steering = 0;
            power = 0;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
            int id = e.getPointerId(index);
            if (id == steeringId) { steeringId = -1; steering = 0; }
            if (id == powerId) powerId = -1;
        }
        if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) && getParent() != null)
            getParent().requestDisallowInterceptTouchEvent(false);
        invalidate();
        return true;
    }

    private float trackTop() { return powerBox.top + dp(36); }
    private float trackBottom() { return powerBox.bottom - dp(14); }

    private void setPower(float y) {
        float fraction = (trackBottom() - y) / Math.max(1, trackBottom() - trackTop());
        power = Math.round(Math.max(0, Math.min(1, fraction)) * 100) / 100f;
        if (power > 0 && !racing) {
            recenter();
            racing = true;
            lastFrame = 0;
        }
    }

    private void recenter() {
        centered = hasGravity;
        neutral = gravity;
    }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        if (w <= h) {
            canvas.drawColor(0xFF172729);
            label(canvas, "Vire o celular", w / 2f, h / 2f, dp(19), Color.WHITE);
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (racing) {
            double direction = useTilt ? (centered && hasGravity ? tilt(gravity, neutral) : 0) : steering;
            step(race, direction, power,
                lastFrame == 0 ? 0 : (now - lastFrame) / 1000.0);
            if (counted < (int) race[9]) { counted = (int) race[9]; turboMessage = now + 1100; }
            if (race[11] != 0) finish();
        }
        lastFrame = now;
        int count = project(race, road, actors);
        drawCourse(canvas, w, h);
        for (int i = 0; i < count; i++) drawActor(canvas, i * 5, w, h, now);
        drawDashboard(canvas, w, h, now);
        if (racing) postInvalidateOnAnimation();
    }

    private void drawCourse(Canvas c, int w, int h) {
        c.drawColor(0xFF54686A);
        Bitmap hills = scenery[stage];
        boolean coastal = road[3] > 0;
        if (hills != null) {
            int sourceHeight = coastal ? (int) (hills.getHeight() * .79f) : hills.getHeight();
            float height = h * .43f;
            float width = Math.max(w * 1.12f, height * hills.getWidth() / sourceHeight);
            float farCenter = road[(ROWS - 1) * 4];
            float shoreNear = coastal ? Math.max(0, 1 - road[3] / 10) : 0;
            float framing = Math.max(.08f, Math.min(.94f, .38f + .44f * shoreNear + .45f * (farCenter - .5f)));
            float left = (w - width) * framing;
            paint.setColor(Color.WHITE);
            c.drawBitmap(hills, new Rect(0, 0, hills.getWidth(), sourceHeight), new RectF(left, 0, left + width, height), paint);
        }
        int band = (int) (race[0] / 5);
        float viewSpan = Math.min(w, h * 1.65f);
        for (int row = ROWS - 2; row >= 0; row--) {
            int a = (row + 1) * 4, b = row * 4;
            float x1 = w / 2f + (road[a] - .5f) * viewSpan, y1 = road[a + 1] * h, r1 = road[a + 2] * viewSpan * .7f;
            float x2 = w / 2f + (road[b] - .5f) * viewSpan, y2 = road[b + 1] * h, r2 = road[b + 2] * viewSpan * .7f;
            boolean alt = ((band + row) & 2) == 0;
            paint.setColor(TERRAIN[stage]);
            c.drawRect(0, y1 - .4f, w, y2 + .4f, paint);
            if (coastal) {
                float shore1 = x1 + r1 * road[a + 3], shore2 = x2 + r2 * road[b + 3];
                float limit = Math.max(w + 2, Math.max(shore1 + r1, shore2 + r2));
                bank(c, shore1 - r1 * .37f, shore2 - r2 * .37f, limit, y1, y2, 0xFFAB9777);
                bank(c, shore1, shore2, limit, y1, y2, 0xFF69898B);
                bank(c, shore1 + r1 * .55f, shore2 + r2 * .55f, limit, y1, y2, 0xFF537982);
                bank(c, shore1 + r1 * 1.20f, shore2 + r2 * 1.20f, limit + Math.max(r1, r2), y1, y2, 0xFF456873);
                if ((band + row) % 7 < 5) {
                    float tide = .06f + .05f * (float) Math.sin(race[1] * 1.5 + (band + row) * .47);
                    strip(c, shore1 + r1 * tide, y1, r1 * .015f,
                        shore2 + r2 * tide, y2, r2 * .015f, 0xA4E6E3D4);
                }
            }
            strip(c, x1, y1, r1 * 1.05f, x2, y2, r2 * 1.05f, 0xFFAE9875);
            strip(c, x1, y1, r1, x2, y2, r2, alt ? 0xFF353B3D : 0xFF383E40);
            for (int sign = -1; sign <= 1; sign += 2) {
                strip(c, x1 + sign * r1 * .98f, y1, r1 * .016f, x2 + sign * r2 * .98f, y2, r2 * .016f, 0xFFDED8BA);
                if (alt) strip(c, x1 + sign * r1 / 3, y1, r1 * .012f, x2 + sign * r2 / 3, y2, r2 * .012f, 0xFFD9D7C9);
            }
            int side = (band + row) % 2 == 0 ? -1 : 1;
            if (tree != null && (band + row) % 11 == 0 && row > 0
                    && (!coastal || side < 0 || road[b + 3] > 2.25f)) {
                float size = 1.24f * r2;
                float x = x2 + side * r2 * 1.58f;
                paint.setColor(Color.WHITE);
                c.drawBitmap(tree, null, new RectF(x - size * .43f, y2 - size * .95f, x + size * .57f, y2 + size * .05f), paint);
            }
        }
    }

    private void bank(Canvas c, float left1, float left2, float right, float y1, float y2, int color) {
        if (left1 >= getWidth() && left2 >= getWidth()) return;
        strip(c, (left1 + right) / 2, y1 - .4f, (right - left1) / 2,
            (left2 + right) / 2, y2 + .4f, (right - left2) / 2, color);
    }

    private void strip(Canvas c, float x1, float y1, float r1, float x2, float y2, float r2, int color) {
        path.reset();
        path.moveTo(x1 - r1, y1);
        path.lineTo(x1 + r1, y1);
        path.lineTo(x2 + r2, y2);
        path.lineTo(x2 - r2, y2);
        path.close();
        paint.setColor(color);
        c.drawPath(path, paint);
    }

    private void drawActor(Canvas c, int i, int w, int h, long now) {
        float viewSpan = Math.min(w, h * 1.65f);
        float x = w / 2f + ((float) actors[i] - .5f) * viewSpan;
        float y = (float) actors[i + 1] * h, span = (float) actors[i + 2] * viewSpan;
        int kind = (int) actors[i + 3], value = (int) actors[i + 4];
        if (kind == 1) {
            c.save();
            c.scale(1, .49f, x, y);
            label(c, Integer.toString(value), x, y, Math.max(dp(6), span * .16f), 0xFFE5DFC7);
            c.restore();
        } else if (kind == 2) {
            float r = Math.max(dp(2), span * .077f), cy = y - r * (2.45f + (float) Math.sin(now / 260.0) * .2f);
            paint.setColor(0x45000000);
            c.drawOval(x - r, y - r * .22f, x + r, y + r * .22f, paint);
            paint.setColor(0xC447F0C6);
            c.drawCircle(x, cy, r * 1.19f, paint);
            paint.setColor(0xFF125C54);
            c.drawCircle(x, cy, r, paint);
            label(c, Integer.toString(value), x, cy, r, Color.WHITE);
        } else if (kind == 3) {
            float r = span * .23f, height = r * .95f;
            paint.setColor(0x67000000);
            c.drawOval(x - r * 1.07f, y - height * .19f, x + r * 1.07f, y + height * .12f, paint);
            strip(c, x, y - height, r * .56f, x, y - height * .45f, r * .94f, RIVALS[value]);
            strip(c, x, y - height * .89f, r * .48f, x, y - height * .58f, r * .70f, 0xFF26383F);
            paint.setColor(RIVALS[value]);
            c.drawRoundRect(x - r, y - height * .57f, x + r, y - height * .10f, r * .10f, r * .10f, paint);
            paint.setColor(0xFFFF644F);
            c.drawRect(x - r * .88f, y - height * .49f, x - r * .54f, y - height * .34f, paint);
            c.drawRect(x + r * .54f, y - height * .49f, x + r * .88f, y - height * .34f, paint);
            paint.setColor(0xFF161B1E);
            c.drawRect(x - r * .93f, y - height * .21f, x - r * .72f, y, paint);
            c.drawRect(x + r * .72f, y - height * .21f, x + r * .93f, y, paint);
        } else {
            float width = span * 1.35f, cell = width / 12, height = span * .055f;
            for (int j = 0; j < 12; j++) {
                paint.setColor(j % 2 == 0 ? 0xFFFFF4D8 : 0xFF20262B);
                c.drawRect(x - width / 2 + j * cell, y - height, x - width / 2 + (j + 1) * cell, y, paint);
            }
        }
    }

    private void drawDashboard(Canvas c, int w, int h, long now) {
        float height = Math.min(w * .42f, h * .37f);
        if (dash != null) {
            paint.setColor(Color.WHITE);
            c.save();
            c.rotate((float) race[4] * 2, w * .5f, h);
            c.drawBitmap(dash, null, new RectF(-w * .025f, h - height, w * 1.025f, h + dp(2)), paint);
            c.restore();
        } else {
            paint.setColor(0xFF151A1F);
            c.drawOval(-w * .22f, h - height * .8f, w * 1.22f, h + height, paint);
        }
        drawPower(c);
        if (motion != null) {
            control(c, modeBox, useTilt ? "Inclinar" : "Toque", useTilt);
            if (useTilt) control(c, centerBox, "Centrar", false);
        }
        label(c, Math.round(race[2] * 3.6) + " km/h", w / 2f, h - dp(22), dp(16),
            race[5] > 0 ? 0xFF92F5D7 : Color.WHITE);
        paint.setColor(0xD5101D23);
        c.drawRoundRect(dp(10), dp(9), w - dp(10), dp(64), dp(6), dp(6), paint);
        label(c, TRACKS[stage], w / 2f, dp(22), dp(14), 0xFFBFE6DC);
        String metrics = (int) race[12] + "/4   ·   " + formatTime((long) (race[1] * 1000)) + "   ·   "
            + Math.round(Math.max(0, race[13] - race[0])) + " m";
        label(c, metrics, w / 2f, dp(47), dp(15), Color.WHITE);
        if (racing && now < turboMessage)
            label(c, (int) race[10] + "  ·  Turbo", w / 2f, dp(84), dp(16), 0xFF91F9D9);
        if (racing && race[6] > .55)
            label(c, "Contato", w / 2f, dp(108), dp(14), 0xFFFFAE89);
        if (!racing && race[11] == 0) {
            paint.setColor(0xEE10252A);
            c.drawRoundRect(w / 2f - dp(87), h * .50f - dp(24), w / 2f + dp(87), h * .50f + dp(24), dp(6), dp(6), paint);
            label(c, race[1] == 0 ? "Largada" : "Pausado", w / 2f, h * .50f, dp(16), Color.WHITE);
        }
    }

    private void control(Canvas c, RectF rect, String title, boolean active) {
        paint.setColor(active ? 0xFF227B6D : 0xE0263338);
        c.drawRoundRect(rect, dp(6), dp(6), paint);
        label(c, title, rect.centerX(), rect.centerY(), dp(12), Color.WHITE);
    }

    private void drawPower(Canvas c) {
        paint.setColor(0xED192A2D);
        c.drawRoundRect(powerBox, dp(7), dp(7), paint);
        float left = powerBox.left + dp(14), right = powerBox.right - dp(14);
        float top = trackTop(), bottom = trackBottom();
        float fillTop = bottom - power * (bottom - top);
        float segment = (bottom - top) / POWER_COLORS.length;
        for (int i = 0; i < POWER_COLORS.length; ++i) {
            float end = bottom - i * segment, start = end - segment + dp(2);
            paint.setColor(0xFF31433D);
            c.drawRect(left, start, right, end, paint);
            if (fillTop < end) {
                paint.setColor(POWER_COLORS[i]);
                c.drawRect(left, Math.max(start, fillTop), right, end, paint);
            }
        }
        paint.setColor(0xFFE6F4E8);
        c.drawRoundRect(left - dp(4), fillTop - dp(2), right + dp(4), fillTop + dp(2), dp(2), dp(2), paint);
        label(c, Math.round(power * 100) + "%", powerBox.centerX(), powerBox.top + dp(18), dp(14), Color.WHITE);
    }

    private void label(Canvas c, String text, float x, float y, float size, int color) {
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(size);
        paint.setColor(color);
        c.drawText(text, x, y - (paint.ascent() + paint.descent()) / 2, paint);
    }

    private void listenForTilt(boolean enable) {
        if (motion == null || enable == listening) return;
        if (enable) listening = sensors.registerListener(this, motion, SensorManager.SENSOR_DELAY_GAME);
        else {
            sensors.unregisterListener(this);
            listening = hasGravity = centered = false;
        }
    }

    @Override public void onSensorChanged(SensorEvent event) {
        android.view.Display display = getDisplay();
        int nextRotation = display == null ? Surface.ROTATION_0 : display.getRotation();
        if (rotation != nextRotation) {
            rotation = nextRotation;
            hasGravity = centered = false;
        }
        double x = event.values[0], y = event.values[1];
        double horizontal = (rotation == Surface.ROTATION_90 ? y : rotation == Surface.ROTATION_270 ? -y
            : rotation == Surface.ROTATION_180 ? x : -x) / SensorManager.GRAVITY_EARTH;
        gravity = !hasGravity ? horizontal : gravity + (horizontal - gravity) * .25;
        hasGravity = true;
        if (!centered) recenter();
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        listenForTilt(getWindowVisibility() == VISIBLE);
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (isAttachedToWindow()) listenForTilt(visibility == VISIBLE);
    }

    @Override protected void onDetachedFromWindow() {
        listenForTilt(false);
        pausar();
        super.onDetachedFromWindow();
    }
}
