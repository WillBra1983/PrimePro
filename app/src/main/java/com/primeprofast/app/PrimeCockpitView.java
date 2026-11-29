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
import android.os.Build;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.Locale;

final class PrimeCockpitView extends View {
    private static native double[] start(int stage);
    private static native void step(double[] race, double steering, double pedal, double seconds);
    private static native int project(double[] race, float[] road, double[] actors);

    private static final String[] TRACKS = {"Costa Azul", "Curva da Serra", "Vale do Cedro",
        "Mirante do Sol", "Travessia da Costa", "Circuito da Montanha"};
    private static final int[] RIVALS = {0xFFDE503A, 0xFF408DCD, 0xFFE4AC3C};
    private static final int ROWS = 66;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final float[] road = new float[ROWS * 3];
    private final double[] actors = new double[32 * 5];
    private final RectF brake = new RectF(), gas = new RectF();
    private final SharedPreferences records;
    private final Bitmap[] scenery;
    private final Bitmap tree, dash;
    private double[] race;
    private int stage, steeringId = -1, gasId = -1, brakeId = -1, counted;
    private float anchor, steering;
    private long lastFrame, turboMessage;
    private boolean racing, resultShown;

    PrimeCockpitView(Context context) {
        super(context);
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
        steering = 0;
        steeringId = gasId = brakeId = -1;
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
        racing = false;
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
        float size = Math.min(dp(68), w * .22f), y = h - dp(12);
        brake.set(dp(12), y - size, dp(12) + size, y);
        gas.set(w - dp(12) - size, y - size, w - dp(12), y);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, Math.max(0, h - (int) dp(190)), w, h)));
    }

    @Override public boolean performClick() {
        super.performClick();
        if (race[11] != 0) reset(stage);
        racing = true;
        lastFrame = 0;
        invalidate();
        return true;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked(), index = e.getActionIndex();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            if (!racing) performClick();
            int id = e.getPointerId(index);
            float x = e.getX(index), y = e.getY(index);
            if (brake.contains(x, y) && brakeId < 0) brakeId = id;
            else if (gas.contains(x, y) && gasId < 0) gasId = id;
            else if (steeringId < 0) { steeringId = id; anchor = x; }
        } else if (action == MotionEvent.ACTION_MOVE) {
            int pilot = e.findPointerIndex(steeringId);
            if (pilot >= 0) steering = Math.max(-1, Math.min(1, (e.getX(pilot) - anchor) / Math.max(dp(42), getWidth() * .16f)));
        } else if (action == MotionEvent.ACTION_CANCEL) {
            steeringId = gasId = brakeId = -1;
            steering = 0;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
            int id = e.getPointerId(index);
            if (id == steeringId) { steeringId = -1; steering = 0; }
            if (id == gasId) gasId = -1;
            if (id == brakeId) brakeId = -1;
        }
        if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) && getParent() != null)
            getParent().requestDisallowInterceptTouchEvent(false);
        return true;
    }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        long now = SystemClock.uptimeMillis();
        if (racing) {
            step(race, steering, brakeId >= 0 ? -1 : gasId >= 0 ? 1 : 0,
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
        if (hills != null) {
            int sourceHeight = stage == 0 || stage == 4 ? (int) (hills.getHeight() * .79f) : hills.getHeight();
            float height = h * .43f;
            float width = Math.max(w, height * hills.getWidth() / sourceHeight);
            float left = (w - width) * (0.5f + .35f * road[195]);
            paint.setColor(Color.WHITE);
            c.drawBitmap(hills, new Rect(0, 0, hills.getWidth(), sourceHeight), new RectF(left, 0, left + width, height), paint);
        }
        int band = (int) (race[0] / 5);
        for (int row = ROWS - 2; row >= 0; row--) {
            int a = (row + 1) * 3, b = row * 3;
            float x1 = road[a] * w, y1 = road[a + 1] * h, r1 = road[a + 2] * w * .7f;
            float x2 = road[b] * w, y2 = road[b + 1] * h, r2 = road[b + 2] * w * .7f;
            boolean alt = ((band + row) & 2) == 0;
            paint.setColor(alt ? 0xFF4A6040 : 0xFF526744);
            c.drawRect(0, y1 - 1, w, y2 + 1, paint);
            strip(c, x1, y1, r1 * 1.05f, x2, y2, r2 * 1.05f, 0xFFAE9875);
            strip(c, x1, y1, r1, x2, y2, r2, alt ? 0xFF353B3D : 0xFF383E40);
            for (int sign = -1; sign <= 1; sign += 2) {
                strip(c, x1 + sign * r1 * .98f, y1, r1 * .016f, x2 + sign * r2 * .98f, y2, r2 * .016f, 0xFFDED8BA);
                if (alt) strip(c, x1 + sign * r1 / 3, y1, r1 * .012f, x2 + sign * r2 / 3, y2, r2 * .012f, 0xFFD9D7C9);
            }
            if (tree != null && (band + row) % 11 == 0 && row > 2) {
                float size = 1.24f * r2;
                float x = x2 + ((band + row) % 2 == 0 ? -1 : 1) * r2 * 1.58f;
                paint.setColor(Color.WHITE);
                c.drawBitmap(tree, null, new RectF(x - size * .43f, y2 - size * .95f, x + size * .57f, y2 + size * .05f), paint);
            }
        }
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
        float x = (float) actors[i] * w, y = (float) actors[i + 1] * h, span = (float) actors[i + 2] * w;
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
        pedal(c, brake, "Freio", brakeId >= 0);
        pedal(c, gas, "Acelerar", gasId >= 0);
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
            label(c, race[1] == 0 ? "Iniciar corrida" : "Continuar", w / 2f, h * .50f, dp(16), Color.WHITE);
        }
    }

    private void pedal(Canvas c, RectF rect, String title, boolean active) {
        paint.setColor(active ? 0xFF227B6D : 0xE0263338);
        c.drawRoundRect(rect, dp(6), dp(6), paint);
        label(c, title, rect.centerX(), rect.centerY(), dp(12), Color.WHITE);
    }

    private void label(Canvas c, String text, float x, float y, float size, int color) {
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(size);
        paint.setColor(color);
        c.drawText(text, x, y - (paint.ascent() + paint.descent()) / 2, paint);
    }

    @Override protected void onDetachedFromWindow() { pausar(); super.onDetachedFromWindow(); }
}
