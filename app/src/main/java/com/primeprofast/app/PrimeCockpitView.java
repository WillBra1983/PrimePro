package com.primeprofast.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.ActivityNotFoundException;
import android.content.Intent;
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
import android.net.Uri;
import android.view.MotionEvent;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.Surface;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.Insets;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.ArrayList;
import java.util.Locale;

final class PrimeCockpitView extends View implements SensorEventListener {
    private static native double[] start(int stage, int laps, boolean manual, int car, int parts);
    private static native double[] spec(int car, int parts);
    private static native void step(double[] race, double steering, double throttle, double brake, boolean clutch, double seconds);
    private static native void shift(double[] race, int gear, boolean clutch, boolean accelerating);
    private static native void gateAt(int gear, double[] handle);
    private static native void gateMove(double[] handle, double x, double y);
    private static native int gateGear(double[] handle);
    static native double tilt(double horizontal, double neutral);
    private static native int project(double[] race, float[] road, double[] actors);
    private static native boolean projectFeature(double[] race, double metres, double lateral, float[] point);

    private static final String[] TRACKS = {"Costa Azul", "Curva da Serra", "Vale do Cedro",
        "Mirante do Sol", "Travessia da Costa", "Circuito da Montanha"};
    private static final String[] TERRAIN_NAMES = {"Litoral · Leve", "Serra · Difícil", "Vale · Leve",
        "Mirante · Média", "Enseadas · Média", "Montanha · Difícil"};
    private static final int[] RIVALS = {0xFFDE503A, 0xFF408DCD, 0xFFE4AC3C};
    private static final int[] TERRAIN = {0xFF615D42, 0xFF4D5D43, 0xFF576646,
        0xFF74694D, 0xFF666047, 0xFF53574D};
    private static final int ROWS = 66;
    private static final long COUNTDOWN_MS = 3000;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final Rect textureSource = new Rect();
    private final RectF textureDestination = new RectF();
    private final Paint texturePaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Bitmap landscapeTexture;
    private final float[] road = new float[ROWS * 4];
    private final double[] actors = new double[32 * 5];
    private final float[] signPoint = new float[3];
    private final RectF signPlate = new RectF();
    private final RectF powerBox = new RectF(), modeBox = new RectF(), centerBox = new RectF();
    private final RectF brakeBox = new RectF();
    private final RectF clutchBox = new RectF(), gateBox = new RectF();
    private final double[] gate = new double[2];
    private FrameLayout sceneHost;
    private Button menuButton;
    private ScrollView menu;
    private FrameLayout flyover;
    private Runnable exitRace;
    private Runnable closeGarage;
    private Insets safe = Insets.NONE;
    private final SensorManager sensors;
    private final Sensor motion;
    private final SharedPreferences records;
    private final RaceSponsors sponsors;
    private final Bitmap[] scenery;
    private final Bitmap[] rivalArt = new Bitmap[4];
    private final JSONArray cars, catalog;
    private final Bitmap[] partArt;
    private final RectF rewardImage = new RectF();
    private final Bitmap tree, dash, driver;
    private double[] race;
    private int stage, laps = 2, steeringId = -1, powerId = -1, brakeId = -1, clutchId = -1, gateId = -1, counted, rotation = -1;
    private int car, parts;
    private float anchor, steering, gateOffsetX, gateOffsetY;
    private double gravity, neutral;
    private long lastFrame, giftMessage, startAt;
    private boolean manual, official, showSetupOnLayout = true;
    private boolean racing, resultShown, useTilt, listening, hasGravity, centered;

    PrimeCockpitView(Context context) {
        super(context);
        sensors = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        Sensor preferred = sensors == null ? null : sensors.getDefaultSensor(Sensor.TYPE_GRAVITY);
        motion = preferred != null || sensors == null ? preferred : sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        useTilt = motion != null;
        records = context.getSharedPreferences("prime_cockpit", Context.MODE_PRIVATE);
        sponsors = new RaceSponsors(context);
        JSONObject garage = garageCatalog();
        cars = garage.optJSONArray("cars");
        catalog = garage.optJSONArray("parts");
        partArt = new Bitmap[catalog == null ? 0 : catalog.length()];
        for (int i = 0; i < partArt.length; i++) {
            JSONObject part = catalog.optJSONObject(i);
            if (part != null) partArt[i] = load(part.optString("image"));
        }
        car = Math.max(0, Math.min(2, records.getInt("garage_car", 0)));
        parts = records.getInt("garage_parts", 0) & 255;
        for (int i = 0; i < rivalArt.length; ++i) rivalArt[i] = load("rival-" + i + ".png");
        Bitmap coast = load("road.jpg");
        landscapeTexture = coast;
        scenery = new Bitmap[] {coast, load("track-0.jpg"), load("track-1.jpg"),
                load("track-2.jpg"), coast, load("track-3.jpg")};
        tree = load("road-tree.png");
        dash = load("cockpit.png");
        driver = load("race-driver.png");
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

    private JSONObject garageCatalog() {
        try (InputStream stream = getContext().getAssets().open("arcade/garage.json");
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int count;
            while ((count = stream.read(buffer)) != -1) output.write(buffer, 0, count);
            return new JSONObject(new String(output.toByteArray(), StandardCharsets.UTF_8));
        } catch (IOException | JSONException ignored) { return new JSONObject(); }
    }

    private float dp(float n) { return n * getResources().getDisplayMetrics().density; }

    private void reset(int index) {
        stage = index;
        race = start(index, laps, manual, car, parts);
        racing = resultShown = false;
        counted = 0;
        giftMessage = 0;
        pausar();
    }

    void acoplarMenu(FrameLayout host, Runnable exit) {
        sceneHost = host;
        exitRace = exit;
        menuButton = new Button(getContext(), null, android.R.attr.borderlessButtonStyle);
        menuButton.setText("☰");
        menuButton.setTextColor(Color.WHITE);
        menuButton.setTextSize(22);
        menuButton.setContentDescription("Menu da corrida");
        menuButton.setPadding(0, 0, 0, 0);
        menuButton.setOnClickListener(v -> mostrarPistas());
        host.addView(menuButton, new FrameLayout.LayoutParams((int) dp(54), (int) dp(50), Gravity.TOP | Gravity.LEFT));
    }

    boolean menuAberto() { return menu != null; }

    boolean voltarDaGaragem() {
        if (flyover != null) {
            finishFlyover();
            mostrarPistas();
            return true;
        }
        if (closeGarage == null) return false;
        closeGarage.run();
        return true;
    }

    private void fecharMenu() {
        if (menu == null) return;
        sceneHost.removeView(menu);
        menu = null;
        menuButton.setVisibility(VISIBLE);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);
    }

    void pausar() {
        racing = false;
        lastFrame = startAt = 0;
        steering = 0;
        steeringId = powerId = brakeId = clutchId = gateId = -1;
        centered = false;
        invalidate();
    }

    void mostrarPistas() {
        if (menu != null || sceneHost == null) return;
        pausar();
        showSetupOnLayout = false;
        Context theme = new ContextThemeWrapper(getContext(), android.R.style.Theme_Material);
        LinearLayout form = new LinearLayout(theme);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding((int) dp(24), (int) dp(12), (int) dp(24), (int) dp(16));
        TextView heading = new TextView(theme);
        heading.setText("Corrida Prima");
        heading.setTextSize(24);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setPadding(0, 0, 0, (int) dp(8));
        form.addView(heading);
        String[] tracks = new String[TRACKS.length];
        for (int i = 0; i < tracks.length; i++) tracks[i] = TRACKS[i] + "  ·  " + TERRAIN_NAMES[i];
        Spinner track = choice(form, "Local", tracks, stage);
        Spinner time = choice(form, "Voltas", new String[] {"1 volta", "2 voltas", "3 voltas", "4 voltas", "5 voltas"}, laps - 1);
        Spinner gearbox = choice(form, "Câmbio", new String[] {"Automático", "Manual"}, manual ? 1 : 0);
        Spinner mode = choice(form, "Modo", new String[] {"Teste", "Corrida Real"}, official ? 1 : 0);
        TextView build = new TextView(theme);
        build.setPadding(0, (int) dp(12), 0, 0);
        form.addView(build);
        TextView leaderboard = new TextView(theme);
        leaderboard.setPadding(0, (int) dp(12), 0, 0);
        form.addView(leaderboard);
        Runnable refresh = () -> {
            boolean real = mode.getSelectedItemPosition() == 1;
            if (cars != null && cars.optJSONObject(car) != null) {
                build.setText(cars.optJSONObject(car).optString("name") + "  ·  " + Integer.bitCount(parts) + " peças equipadas");
            }
            leaderboard.setText(real ? rankingText(ranking(track.getSelectedItemPosition(),
                time.getSelectedItemPosition() + 1, gearbox.getSelectedItemPosition() == 1)) : "Teste sem registro de resultados");
        };
        AdapterView.OnItemSelectedListener changed = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { refresh.run(); }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        };
        for (Spinner select : new Spinner[] {track, time, gearbox, mode}) select.setOnItemSelectedListener(changed);
        refresh.run();
        LinearLayout actions = new LinearLayout(theme);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, (int) dp(8), 0, 0);
        menuAction(actions, "Largada", () -> {
            laps = time.getSelectedItemPosition() + 1;
            manual = gearbox.getSelectedItemPosition() == 1;
            official = mode.getSelectedItemPosition() == 1;
            reset(track.getSelectedItemPosition());
            fecharMenu();
            showFlyover();
        });
        if (cars != null && cars.length() == 3 && catalog != null && catalog.length() == 8)
            menuAction(actions, "Garagem", () -> mostrarGaragem(refresh));
        menuAction(actions, "Retomar", this::fecharMenu);
        menuAction(actions, "Sair", exitRace);
        form.addView(actions, 1);
        if (!sponsors.sponsors().isEmpty()) {
            LinearLayout sponsorActions = new LinearLayout(theme);
            Button directory = new Button(theme);
            directory.setAllCaps(false);
            directory.setText("Patrocinadores");
            directory.setOnClickListener(v -> showSponsors());
            sponsorActions.addView(directory);
            form.addView(sponsorActions, 2);
        }
        menuButton.setVisibility(GONE);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        attachMenu(menuPage(form));
    }

    private ScrollView menuPage(LinearLayout form) {
        ScrollView page = new ScrollView(form.getContext());
        page.setBackgroundColor(0xFF162323);
        page.setFillViewport(true);
        page.setClickable(true);
        page.addView(form);
        return page;
    }

    private void showFlyover() {
        RaceSponsors.Track info = sponsors.track(stage);
        if (info == null || sceneHost == null) return;
        Bitmap photo = load(info.asset);
        if (photo == null) return;
        FrameLayout intro = new FrameLayout(getContext());
        intro.setClickable(true);
        RaceFlyoverView view = new RaceFlyoverView(getContext(), photo, TRACKS[stage], info);
        intro.addView(view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Button skip = new Button(new ContextThemeWrapper(getContext(), android.R.style.Theme_Material));
        skip.setAllCaps(false);
        skip.setText("Pular");
        skip.setOnClickListener(v -> finishFlyover());
        FrameLayout.LayoutParams corner = new FrameLayout.LayoutParams((int) dp(88), (int) dp(48), Gravity.BOTTOM | Gravity.RIGHT);
        corner.rightMargin = safe.right + (int) dp(14);
        corner.bottomMargin = safe.bottom + (int) dp(10);
        intro.addView(skip, corner);
        flyover = intro;
        menuButton.setVisibility(GONE);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        sceneHost.addView(intro, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        intro.postDelayed(() -> { if (flyover == intro) finishFlyover(); }, view.duration());
    }

    private void finishFlyover() {
        if (flyover == null) return;
        sceneHost.removeView(flyover);
        flyover = null;
        menuButton.setVisibility(VISIBLE);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);
    }

    private void showSponsors() {
        ScrollView setup = menu;
        if (setup == null) return;
        sceneHost.removeView(setup);
        Context theme = setup.getContext();
        LinearLayout page = new LinearLayout(theme);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding((int) dp(24), (int) dp(16), (int) dp(24), (int) dp(20));
        TextView heading = new TextView(theme);
        heading.setText("Patrocinadores");
        heading.setTextSize(24);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        page.addView(heading);
        Button back = new Button(theme);
        back.setAllCaps(false);
        back.setText("Voltar");
        back.setOnClickListener(v -> voltarDaGaragem());
        page.addView(back, new LinearLayout.LayoutParams((int) dp(96), (int) dp(48)));
        for (RaceSponsors.Sponsor sponsor : sponsors.sponsors()) {
            TextView entry = new TextView(theme);
            entry.setText(sponsor.name + (sponsor.demo ? "\nDemonstração" : ""));
            entry.setTextSize(17);
            entry.setPadding(0, (int) dp(14), 0, 0);
            page.addView(entry);
            LinearLayout actions = new LinearLayout(theme);
            if (sponsor.site != null) addSponsorLink(actions, "Abrir site", sponsor.site);
            if (sponsor.contact != null) addSponsorLink(actions, "Contato", sponsor.contact);
            page.addView(actions);
            addSponsorImage(page, sponsor.logo, 220, null);
            addSponsorImage(page, sponsor.facade(), 520, "Fachada da " + sponsor.name);
        }
        closeGarage = () -> {
            sceneHost.removeView(menu);
            closeGarage = null;
            attachMenu(setup);
        };
        attachMenu(menuPage(page));
    }

    private void addSponsorLink(LinearLayout parent, String label, Uri link) {
        Button button = new Button(parent.getContext());
        button.setAllCaps(false);
        button.setText(label);
        button.setOnClickListener(v -> {
            try { getContext().startActivity(new Intent(Intent.ACTION_VIEW, link)); }
            catch (ActivityNotFoundException unavailable) {
                Toast.makeText(getContext(), "Nenhum navegador disponível", Toast.LENGTH_SHORT).show();
            }
        });
        parent.addView(button, new LinearLayout.LayoutParams((int) dp(132), (int) dp(48)));
    }

    private void addSponsorImage(LinearLayout parent, Bitmap image, int maxWidth, String description) {
        if (image == null) return;
        int available = getWidth() - safe.left - safe.right - (int) dp(48);
        int width = Math.max(1, Math.min((int) dp(maxWidth), available > 0 ? available : (int) dp(maxWidth)));
        int height = Math.max(1, Math.round(width * image.getHeight() / (float) image.getWidth()));
        ImageView preview = new ImageView(parent.getContext());
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setImageBitmap(image);
        if (description == null) preview.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        else preview.setContentDescription(description);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(width, height);
        layout.topMargin = (int) dp(10);
        parent.addView(preview, layout);
    }

    private void attachMenu(ScrollView page) {
        menu = page;
        placeMenu();
        sceneHost.addView(menu, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void mostrarGaragem(Runnable refreshSetup) {
        ScrollView setup = menu;
        sceneHost.removeView(setup);
        Context theme = setup.getContext();
        LinearLayout form = new LinearLayout(theme);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding((int) dp(24), (int) dp(12), (int) dp(24), (int) dp(20));
        TextView title = new TextView(theme);
        title.setText("Garagem");
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        form.addView(title);
        String[] names = new String[cars.length()];
        for (int i = 0; i < names.length; i++) names[i] = cars.optJSONObject(i).optString("name");
        Spinner vehicle = choice(form, "Carro", names, car);
        ImageView preview = new ImageView(theme);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        form.addView(preview, new LinearLayout.LayoutParams((int) dp(245), (int) dp(126)));
        TextView description = new TextView(theme), stats = new TextView(theme), list = new TextView(theme);
        stats.setPadding(0, (int) dp(8), 0, (int) dp(14));
        list.setText("Depósito de peças");
        list.setTypeface(Typeface.DEFAULT_BOLD);
        form.addView(description);
        form.addView(stats);
        form.addView(list);
        CheckBox[] boxes = new CheckBox[catalog.length()];
        for (int i = 0; i < boxes.length; i++) {
            JSONObject part = catalog.optJSONObject(i);
            CheckBox box = new CheckBox(theme);
            box.setText(part.optString("name") + "  ·  Depósito: " + records.getInt("deposit_" + i, 0)
                    + "\n" + part.optString("detail"));
            box.setMinHeight((int) dp(46));
            box.setChecked((parts & (1 << i)) != 0);
            boxes[i] = box;
            LinearLayout row = new LinearLayout(theme);
            row.setGravity(Gravity.CENTER_VERTICAL);
            ImageView icon = new ImageView(theme);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setImageBitmap(partArt[i]);
            icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams iconLayout = new LinearLayout.LayoutParams((int) dp(54), (int) dp(54));
            iconLayout.rightMargin = (int) dp(8);
            row.addView(icon, iconLayout);
            row.addView(box, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            form.addView(row);
        }
        Runnable refresh = () -> {
            int index = Math.max(0, vehicle.getSelectedItemPosition());
            JSONObject selected = cars.optJSONObject(index);
            preview.setImageBitmap(rivalArt[selected.optInt("sprite", 0) % rivalArt.length]);
            preview.setContentDescription(names[index]);
            description.setText(selected.optString("detail"));
            double[] original = spec(index, 0), tuned = spec(index, partMask(boxes));
            stats.setText(garageStats(original, tuned));
        };
        vehicle.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { refresh.run(); }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        for (CheckBox box : boxes) box.setOnCheckedChangeListener((button, value) -> refresh.run());
        closeGarage = () -> {
            sceneHost.removeView(menu);
            closeGarage = null;
            attachMenu(setup);
            refreshSetup.run();
        };
        LinearLayout actions = new LinearLayout(theme);
        menuAction(actions, "Aplicar", () -> {
            int nextCar = Math.max(0, vehicle.getSelectedItemPosition()), nextParts = partMask(boxes);
            if (car != nextCar || parts != nextParts) {
                car = nextCar;
                parts = nextParts;
                records.edit().putInt("garage_car", car).putInt("garage_parts", parts).apply();
                reset(stage);
            }
            voltarDaGaragem();
        });
        menuAction(actions, "Voltar", this::voltarDaGaragem);
        form.addView(actions, 1);
        refresh.run();
        attachMenu(menuPage(form));
    }

    private static int partMask(CheckBox[] boxes) {
        int mask = 0;
        for (int i = 0; i < boxes.length; i++) if (boxes[i].isChecked()) mask |= 1 << i;
        return mask;
    }

    private static String garageStats(double[] base, double[] tuned) {
        return String.format(Locale.getDefault(),
                "Máxima: %.0f → %.0f km/h\n0–100 estimado: %.1f → %.1f s\nAderência: %.0f%% → %.0f%%"
                    + "\nDesaceleração-base: %.1f → %.1f m/s²\nAlcance extra do salto: +%.0f → +%.0f m\nLimite extra no acostamento: +%.0f → +%.0f km/h",
                base[0] * 3.6, tuned[0] * 3.6, 100 / 3.6 / base[1], 100 / 3.6 / tuned[1],
                base[2] * 100, tuned[2] * 100, base[3], tuned[3], base[6] > 1 ? 10.0 : 0.0, tuned[6] > 1 ? 10.0 : 0.0,
                base[7] * 3.6, tuned[7] * 3.6);
    }

    private void menuAction(LinearLayout parent, String label, Runnable action) {
        Button button = new Button(parent.getContext());
        button.setAllCaps(false);
        button.setText(label);
        button.setOnClickListener(v -> action.run());
        parent.addView(button, new LinearLayout.LayoutParams(0, (int) dp(49), 1));
    }

    private void placeMenu() {
        if (menu != null) menu.setPadding(safe.left, safe.top, safe.right, safe.bottom);
        if (menuButton != null) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) menuButton.getLayoutParams();
            lp.leftMargin = safe.left + (int) dp(6);
            lp.topMargin = safe.top + (int) dp(6);
            menuButton.setLayoutParams(lp);
        }
    }

    private Spinner choice(LinearLayout form, String title, String[] options, int selected) {
        TextView label = new TextView(form.getContext());
        label.setText(title);
        form.addView(label);
        Spinner choice = new Spinner(form.getContext());
        choice.setContentDescription(title);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(form.getContext(), android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        choice.setAdapter(adapter);
        choice.setSelection(selected);
        form.addView(choice, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) dp(46)));
        return choice;
    }

    private String rankingKey(int track, int duration, boolean manual) {
        return "ranking_laps_v1_" + track + "_" + duration + "_" + (manual ? "manual" : "auto") + "_" + car + "_" + parts;
    }

    private ArrayList<Integer> ranking(int track, int duration, boolean manual) {
        ArrayList<Integer> distances = new ArrayList<>();
        try {
            JSONArray data = new JSONArray(records.getString(rankingKey(track, duration, manual), "[]"));
            for (int i = 0; i < Math.min(5, data.length()); ++i) {
                int metres = data.optInt(i, 0);
                if (metres > 0) distances.add(metres);
            }
        } catch (JSONException ignored) {}
        return distances;
    }

    private static String rankingText(ArrayList<Integer> ranking) {
        if (ranking.isEmpty()) return "Ranking local · Nenhuma corrida registrada";
        StringBuilder text = new StringBuilder("Ranking local");
        for (int i = 0; i < ranking.size(); ++i)
            text.append("\n").append(i + 1).append(". ").append(formatTime(ranking.get(i)));
        return text.toString();
    }

    private void finish() {
        if (resultShown) return;
        resultShown = true;
        pausar();
        int metres = (int) Math.round(race[0]);
        int elapsedMs = (int) Math.round(race[1] * 1000);
        String stats = "Voltas: " + laps + "\nTempo total: " + formatTime(elapsedMs)
            + "\nMelhor volta: " + formatTime(Math.round(race[24] * 1000))
            + "\nPrimos coletados: " + (int) race[9];
        if (official) {
            ArrayList<Integer> top = ranking(stage, laps, manual);
            if (elapsedMs > 0) {
                top.add(elapsedMs);
                top.sort(Integer::compare);
                if (top.size() > 5) top.remove(top.size() - 1);
                records.edit().putString(rankingKey(stage, laps, manual), new JSONArray(top).toString()).apply();
            }
            stats += "\nPosição na prova: " + (int) race[12] + " de " + (int) race[18] + "\n\n" + rankingText(top);
        } else stats += "\nVelocidade média: " + Math.round(race[0] * 3.6 / Math.max(1, race[1])) + " km/h\nTeste não registrado";
        final String summary = stats;
        post(() -> {
            if (!isAttachedToWindow() || !resultShown) return;
            new AlertDialog.Builder(getContext()).setTitle(official ? "Corrida Real" : "Fim do teste")
                .setMessage(summary)
                .setNegativeButton("Repetir", (d, which) -> reset(stage))
                .setPositiveButton("Configurar", (d, which) -> mostrarPistas()).show();
        });
    }

    private static String formatTime(long ms) {
        return String.format(Locale.ROOT, "%d:%02d.%03d", ms / 60000, (ms / 1000) % 60, ms % 1000);
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        layoutControls(w, h);
        if (w <= h && racing) pausar();
        if (showSetupOnLayout && w > h) post(() -> {
            if (showSetupOnLayout && isAttachedToWindow()) mostrarPistas();
        });
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, Math.max(0, h - (int) dp(190)), w, h)));
    }

    @Override public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        safe = WindowInsetsCompat.toWindowInsetsCompat(insets, this).getInsets(
                WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.captionBar());
        layoutControls(getWidth(), getHeight());
        placeMenu();
        return super.onApplyWindowInsets(insets);
    }

    private void layoutControls(int w, int h) {
        float width = Math.min(dp(96), w * .22f), y = h - safe.bottom - dp(12);
        float right = w - safe.right - dp(12), left = safe.left + dp(12);
        powerBox.set(right - width, y - dp(66), right, y);
        brakeBox.set(right - 2 * width - dp(8), powerBox.top, right - width - dp(8), y);
        float gateWidth = Math.min(dp(155), w * .25f), gateBottom = powerBox.top - dp(8);
        float gateHeight = Math.min(Math.min(dp(144), h * .43f), Math.max(dp(48), gateBottom - safe.top - dp(70)));
        gateBox.set(right - gateWidth, gateBottom - gateHeight, right, gateBottom);
        modeBox.set(left, y - dp(45), left + dp(84), y);
        centerBox.set(left, y - dp(96), left + dp(84), y - dp(51));
        clutchBox.set(left + dp(90), y - dp(140), left + dp(182), y - dp(74));
        invalidate();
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
                gateId = -1;
                if (!racing) {
                    recenter();
                    racing = true;
                    lastFrame = 0;
                    if (race[1] == 0) startAt = SystemClock.uptimeMillis() + COUNTDOWN_MS;
                }
            } else if (brakeBox.contains(x, y)) {
                if (brakeId < 0) brakeId = id;
            } else if (manual && clutchBox.contains(x, y) && clutchId < 0) {
                clutchId = id;
            } else if (manual && gateBox.contains(x, y)) {
                if (gateId < 0 && clutchId >= 0 && powerId < 0) {
                    gateAt((int) race[15], gate);
                    float dx = x - gateX(gate[0]), dy = y - gateY(gate[1]);
                    if (dx * dx + dy * dy <= dp(23) * dp(23)) {
                        gateId = id;
                        gateOffsetX = dx;
                        gateOffsetY = dy;
                    }
                }
            } else if (motion != null && modeBox.contains(x, y)) {
                useTilt = !useTilt;
                steering = 0;
                steeringId = -1;
                recenter();
            } else if (useTilt && centerBox.contains(x, y)) recenter();
            else if (!useTilt && steeringId < 0) { steeringId = id; anchor = x; }
        } else if (action == MotionEvent.ACTION_MOVE) {
            int lever = gateId < 0 ? -1 : e.findPointerIndex(gateId);
            if (lever >= 0) {
                for (int history = 0; history < e.getHistorySize(); ++history)
                    moveGate(e.getHistoricalX(lever, history), e.getHistoricalY(lever, history));
                moveGate(e.getX(lever), e.getY(lever));
            }
            int pilot = steeringId < 0 ? -1 : e.findPointerIndex(steeringId);
            if (pilot >= 0) steering = Math.max(-1, Math.min(1, (e.getX(pilot) - anchor) / Math.max(dp(42), getWidth() * .16f)));
        } else if (action == MotionEvent.ACTION_CANCEL) {
            steeringId = powerId = brakeId = clutchId = gateId = -1;
            steering = 0;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
            int id = e.getPointerId(index);
            if (id == steeringId) { steeringId = -1; steering = 0; }
            if (id == powerId) powerId = -1;
            if (id == brakeId) brakeId = -1;
            if (id == gateId) {
                moveGate(e.getX(index), e.getY(index));
                int prior = (int) race[15];
                shift(race, gateGear(gate), clutchId >= 0, powerId >= 0);
                if (prior != (int) race[15]) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                gateId = -1;
            }
            if (id == clutchId) clutchId = gateId = -1;
        }
        if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) && getParent() != null)
            getParent().requestDisallowInterceptTouchEvent(false);
        invalidate();
        return true;
    }

    private float gateX(double x) { return gateBox.left + (float) x * gateBox.width(); }
    private float gateY(double y) { return gateBox.top + (float) y * gateBox.height(); }

    private void moveGate(float x, float y) {
        gateMove(gate, (x - gateOffsetX - gateBox.left) / gateBox.width(),
                (y - gateOffsetY - gateBox.top) / gateBox.height());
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
        if (racing && now >= startAt) {
            double direction = useTilt ? (centered && hasGravity ? tilt(gravity, neutral) : 0) : steering;
            long frameStart = Math.max(lastFrame, startAt);
            step(race, direction, powerId >= 0 ? 1 : 0, brakeId >= 0 ? 1 : 0, clutchId >= 0,
                lastFrame == 0 ? 0 : (now - frameStart) / 1000.0);
            if (counted < (int) race[9]) {
                counted = (int) race[9];
                int part = (int) race[19];
                if (part >= 0) {
                    giftMessage = now + 2450;
                    if (official) {
                        String key = "deposit_" + part;
                        int count = records.getInt(key, 0);
                        if (count < Integer.MAX_VALUE) records.edit().putInt(key, count + 1).apply();
                    }
                } else giftMessage = 0;
            }
            if (race[11] != 0) finish();
        }
        lastFrame = now;
        int count = project(race, road, actors);
        drawCourse(canvas, w, h);
        drawBirds(canvas, w, h);
        drawStartLine(canvas, w, h);
        drawSponsorSigns(canvas, w, h);
        for (int i = 0; i < count; i++) drawActor(canvas, i * 5, w, h, now);
        drawDashboard(canvas, w, h, now);
        if (racing) postInvalidateOnAnimation();
    }

    private void drawCourse(Canvas c, int w, int h) {
        c.drawColor(0xFF54686A);
        Bitmap hills = scenery[stage];
        boolean coastal = road[3] > 0;
        if (hills != null) {
            int sourceHeight = (stage == 0 || stage == 4) ? (int) (hills.getHeight() * .79f) : hills.getHeight();
            float height = h * .43f;
            float width = Math.max(w * 1.25f, height * hills.getWidth() / sourceHeight);
            float farCenter = road[(ROWS - 1) * 4];
            float shoreNear = coastal ? Math.max(0, 1 - road[3] / 10) : 0;
            float heading = (float) (race[4] * .20 + race[3] * .035);
            float framing = Math.max(.05f, Math.min(.95f, .38f + .40f * shoreNear + heading + .38f * (farCenter - .5f)));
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
            drawSurfaceTexture(c, 0, w, y1, 0, w, y2, band + row, 0,
                Math.min(.54f, r2 / dp(100)));
            if (coastal) {
                float shore1 = x1 + r1 * road[a + 3], shore2 = x2 + r2 * road[b + 3];
                float limit = Math.max(w + 2, Math.max(shore1 + r1, shore2 + r2));
                bank(c, shore1 - r1 * .37f, shore2 - r2 * .37f, limit, y1, y2, 0xFFAB9777);
                bank(c, shore1, shore2, limit, y1, y2, 0xFF69898B);
                bank(c, shore1 + r1 * .55f, shore2 + r2 * .55f, limit, y1, y2, 0xFF537982);
                bank(c, shore1 + r1 * 1.20f, shore2 + r2 * 1.20f, limit + Math.max(r1, r2), y1, y2, 0xFF456873);
                drawSurfaceTexture(c, shore1 + r1 * .12f, limit, y1,
                    shore2 + r2 * .12f, limit, y2, band + row, 1, Math.min(.65f, .20f + r2 / dp(190)));
                if ((band + row) % 7 < 5) {
                    float tide = .06f + .05f * (float) Math.sin(race[1] * 1.5 + (band + row) * .47);
                    strip(c, shore1 + r1 * tide, y1, r1 * .015f,
                        shore2 + r2 * tide, y2, r2 * .015f, 0xA4E6E3D4);
                }
                if ((band + row) % 9 == 2) {
                    strip(c, shore1 + r1 * .65f, y1, r1 * .22f,
                        shore2 + r2 * .86f, y2, r2 * .24f, 0x287DD0CE);
                }
            }
            strip(c, x1, y1, r1 * 1.05f, x2, y2, r2 * 1.05f, 0xFFAE9875);
            strip(c, x1, y1, r1, x2, y2, r2, alt ? 0xFF353B3D : 0xFF383E40);
            drawSurfaceTexture(c, x1 - r1, x1 + r1, y1, x2 - r2, x2 + r2, y2,
                band + row, 2, Math.min(.82f, .24f + r2 / dp(195)));
            for (int sign = -1; sign <= 1; sign += 2) {
                strip(c, x1 + sign * r1 * .98f, y1, r1 * .016f, x2 + sign * r2 * .98f, y2, r2 * .016f, 0xFFDED8BA);
                if (alt) strip(c, x1 + sign * r1 / 3, y1, r1 * .012f, x2 + sign * r2 / 3, y2, r2 * .012f, 0xFFD9D7C9);
            }
            if (row > 0 && (stage == 1 || stage == 5 || coastal && road[a + 3] < 3.6f && road[b + 3] < 3.6f)) {
                int side = stage == 1 ? -1 : 1;
                float rail1 = x1 + side * r1 * 1.12f, rail2 = x2 + side * r2 * 1.12f;
                if ((band + row) % 3 == 0) {
                    paint.setColor(0xFF545956);
                    c.drawRect(rail2 - r2 * .014f, y2 - r2 * .14f, rail2 + r2 * .014f, y2, paint);
                }
                strip(c, rail1, y1 - r1 * .14f, r1 * .021f,
                    rail2, y2 - r2 * .14f, r2 * .021f, alt ? 0xFFC6C4B8 : 0xFF9B9D95);
            }
            int side = (band + row) % 2 == 0 ? -1 : 1;
            if (tree != null && (band + row) % 11 == 0 && row > 0
                    && (!coastal || side < 0 || road[b + 3] > 2.25f)) {
                int treeIndex = (band + row) / 11;
                float size = (.98f + (treeIndex * 7 % 5) * .13f) * r2;
                float x = x2 + side * r2 * (1.52f + (treeIndex * 7 % 4) * .16f);
                paint.setColor(Color.WHITE);
                c.drawBitmap(tree, null, new RectF(x - size * .43f, y2 - size * .95f, x + size * .57f, y2 + size * .05f), paint);
            }
        }
    }

    private void drawBirds(Canvas canvas, int w, int h) {
        double time = race[1];
        paint.setColor(0x9D25373D);
        paint.setStrokeWidth(dp(.8f));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStyle(Paint.Style.STROKE);
        for (int bird = 0; bird < 4; bird++) {
            double crossing = (time * .049 + stage * .14 + .12) % 1.0;
            float x = (float) ((crossing * 1.4 - .20) * w - bird * dp(17) - race[4] * w * .035);
            float y = h * .19f + dp(bird * 4) + (float) Math.sin(time * 1.1 + bird) * dp(3);
            float wing = dp(4.8f - bird * .35f);
            float flap = (float) Math.sin(time * 11 + bird * 1.7) * wing * .66f;
            path.reset();
            path.moveTo(x - wing, y + flap);
            path.quadTo(x - wing * .45f, y - wing * .30f, x, y);
            path.quadTo(x + wing * .45f, y - wing * .30f, x + wing, y + flap);
            canvas.drawPath(path, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    private void drawSurfaceTexture(Canvas canvas, float leftFar, float rightFar, float yFar,
                                    float leftNear, float rightNear, float yNear, int band, int surface, float alpha) {
        if (landscapeTexture == null || yNear <= yFar + .2f || rightNear <= leftNear) return;
        int frame = band & 15;
        float u = surface == 0 ? 0 : surface == 1 ? .78f : 0;
        float width = surface == 0 ? .36f : surface == 1 ? .20f : 1;
        float v = surface == 0 ? .59f : surface == 1 ? .52f : .84f;
        float step = surface == 2 ? .009f : .006f;
        int imageWidth = landscapeTexture.getWidth(), imageHeight = landscapeTexture.getHeight();
        int top = (int) ((v + (15 - frame) * step) * imageHeight);
        textureSource.set((int) (u * imageWidth), top, (int) ((u + width) * imageWidth),
            Math.min(imageHeight, top + Math.max(1, (int) (step * imageHeight))));
        float left = Math.min(leftFar, leftNear), right = Math.max(rightFar, rightNear);
        textureDestination.set(left, yFar, right, yNear);
        path.reset();
        path.moveTo(leftFar, yFar);
        path.lineTo(rightFar, yFar);
        path.lineTo(rightNear, yNear);
        path.lineTo(leftNear, yNear);
        path.close();
        canvas.save();
        canvas.clipPath(path);
        texturePaint.setAlpha(Math.round(255 * alpha));
        canvas.drawBitmap(landscapeTexture, textureSource, textureDestination, texturePaint);
        canvas.restore();
    }

    private void drawSponsorSigns(Canvas c, int w, int h) {
        RaceSponsors.Track track = sponsors.track(stage);
        if (track == null) return;
        float span = Math.min(w, h * 1.65f);
        for (RaceSponsors.Placement placement : track.placements) {
            if (!projectFeature(race, placement.metres, placement.lateral(), signPoint)) continue;
            float x = w / 2f + (signPoint[0] - .5f) * span, y = signPoint[1] * h;
            float size = signPoint[2] * span;
            if (size < 17) continue;
            if (placement.storefront()) {
                drawStorefront(c, x, y, size, placement.sponsor.facade());
                continue;
            }
            float half = size * (placement.gantry() ? .79f : .33f);
            float top = y - size * (placement.gantry() ? .60f : .32f);
            float bottom = top + size * (placement.gantry() ? .17f : .19f);
            paint.setColor(0xFF8C9591);
            float support = Math.max(1, size * .017f);
            float left = x - half * .94f, right = x + half * .94f;
            c.drawRect(left - support, bottom, left + support, y, paint);
            c.drawRect(right - support, bottom, right + support, y, paint);
            signPlate.set(x - half, top, x + half, bottom);
            RaceFlyoverView.plate(c, paint, signPlate, placement.sponsor);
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

    private void drawStartLine(Canvas c, int w, int h) {
        if (!projectFeature(race, 0, 0, signPoint)) return;
        float span = Math.min(w, h * 1.65f), size = signPoint[2] * span;
        float x = w / 2f + (signPoint[0] - .5f) * span - size * .67f, y = signPoint[1] * h;
        float tile = size * 1.34f / 14, height = Math.max(1, size * .034f);
        for (int row = 0; row < 2; row++) for (int i = 0; i < 14; i++) {
            paint.setColor((row + i) % 2 == 0 ? 0xFFEDEDE4 : 0xFF24262A);
            float top = y - row * height;
            c.drawRect(x + i * tile, top - height, x + (i + 1) * tile, top, paint);
        }
    }

    private void drawStorefront(Canvas c, float x, float y, float size, Bitmap facade) {
        if (facade == null) return;
        float left = x - size * .48f, right = x + size * .48f, top = y - size * .48f;
        for (int side = -1; side <= 1; side += 2) {
            float bx = side < 0 ? left - size * .47f : right;
            float bh = size * (side < 0 ? .92f : .72f);
            paint.setColor(side < 0 ? 0xFF414C4D : 0xFF62584F);
            c.drawRect(bx, y - bh, bx + size * .47f, y, paint);
            paint.setColor(0xF7BAB999);
            for (int floor = 1; floor < 5; ++floor) for (int column = 0; column < 3; ++column) {
                float window = bx + size * (.068f + column * .13f), sill = y - bh + bh * floor * .16f;
                c.drawRect(window, sill, window + size * .06f, sill + size * .047f, paint);
            }
        }
        paint.setColor(Color.WHITE);
        paint.setFilterBitmap(true);
        signPlate.set(left, top, right, y);
        c.drawBitmap(facade, null, signPlate, paint);
    }

    private void drawActor(Canvas c, int i, int w, int h, long now) {
        float viewSpan = Math.min(w, h * 1.65f);
        float x = w / 2f + ((float) actors[i] - .5f) * viewSpan;
        float y = (float) actors[i + 1] * h, span = (float) actors[i + 2] * viewSpan;
        int kind = (int) actors[i + 3], value = (int) actors[i + 4];
        if (kind == 1) {
            c.save();
            c.scale(1, .49f, x, y);
            label(c, Integer.toString(value), x, y, Math.max(dp(6), span * .27f), 0xFFE5DFC7);
            c.restore();
        } else if (kind == 2 || kind == 5) {
            float r = Math.max(dp(2), span * .077f), cy = y - r * (2.45f + (float) Math.sin(now / 260.0) * .2f);
            paint.setColor(0x45000000);
            c.drawOval(x - r, y - r * .22f, x + r, y + r * .22f, paint);
            paint.setColor(kind == 5 ? 0xE8FFD180 : 0xC447F0C6);
            c.drawCircle(x, cy, r * 1.19f, paint);
            paint.setColor(kind == 5 ? 0xFF784413 : 0xFF125C54);
            c.drawCircle(x, cy, r, paint);
            label(c, Integer.toString(value), x, cy, r * (kind == 5 ? .72f : 1), Color.WHITE);
        } else if (kind == 3) {
            float r = span * .23f, height = r * .95f;
            paint.setColor(0x67000000);
            c.drawOval(x - r * 1.07f, y - height * .19f, x + r * 1.07f, y + height * .12f, paint);
            Bitmap sprite = rivalArt[value % rivalArt.length];
            if (sprite != null) {
                float carHeight = Math.min(r * 1.2f, r * 2 * sprite.getHeight() / sprite.getWidth());
                paint.setColor(Color.WHITE);
                c.drawBitmap(sprite, null, new RectF(x - r, y - carHeight, x + r, y), paint);
                if (driver != null && r > dp(9)) {
                    float headX = x - r * .32f + r * .04f * (float) Math.sin(race[1] * 2 + value);
                    float top = y - carHeight * .86f + (value % 4 == 2 ? carHeight * .10f : 0);
                    paint.setAlpha(172);
                    c.drawBitmap(driver, null, new RectF(headX - r * .14f, top, headX + r * .14f, top + carHeight * .22f), paint);
                    paint.setAlpha(255);
                }
                return;
            }
            int color = RIVALS[value % RIVALS.length];
            strip(c, x, y - height, r * .56f, x, y - height * .45f, r * .94f, color);
            strip(c, x, y - height * .89f, r * .48f, x, y - height * .58f, r * .70f, 0xFF26383F);
            paint.setColor(color);
            c.drawRoundRect(x - r, y - height * .57f, x + r, y - height * .10f, r * .10f, r * .10f, paint);
            paint.setColor(0xFFFF644F);
            c.drawRect(x - r * .88f, y - height * .49f, x - r * .54f, y - height * .34f, paint);
            c.drawRect(x + r * .54f, y - height * .49f, x + r * .88f, y - height * .34f, paint);
            paint.setColor(0xFF161B1E);
            c.drawRect(x - r * .93f, y - height * .21f, x - r * .72f, y, paint);
            c.drawRect(x + r * .72f, y - height * .21f, x + r * .93f, y, paint);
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
        control(c, powerBox, "Acelerar", powerId >= 0);
        control(c, brakeBox, "Frear", brakeId >= 0);
        if (manual) {
            control(c, clutchBox, "Embreagem", clutchId >= 0);
            drawGate(c);
        }
        if (motion != null) {
            control(c, modeBox, useTilt ? "Inclinar" : "Toque", useTilt);
            if (useTilt) control(c, centerBox, "Centrar", false);
        }
        int gear = (int) race[15];
        String gearText = gear == 0 ? "N" : (manual ? "M" : "A") + gear;
        label(c, gearText + "   ·   " + Math.round(race[2] * 3.6) + " km/h", w / 2f, h - safe.bottom - dp(90), dp(16),
            race[5] > 0 ? 0xFF92F5D7 : Color.WHITE);
        paint.setColor(0xD5101D23);
        float hudWidth = Math.min(w - dp(20), dp(326));
        c.drawRoundRect((w - hudWidth) / 2, safe.top + dp(9), (w + hudWidth) / 2, safe.top + dp(64), dp(6), dp(6), paint);
        label(c, TRACKS[stage] + "  ·  " + (official ? "Corrida Real" : "Teste"), w / 2f, safe.top + dp(22), dp(14), 0xFFBFE6DC);
        String metrics = (official ? (int) race[12] + "/" + (int) race[18] + "   ·   " : "")
            + "Volta " + (int) race[22] + "/" + (int) race[13] + "   ·   " + formatTime(Math.round(race[1] * 1000));
        label(c, metrics, w / 2f, safe.top + dp(47), dp(15), Color.WHITE);
        if (racing && race[20] > 0) drawLeap(c, w, h, now);
        if (racing && now < giftMessage && race[19] >= 0) drawReward(c, w - safe.right - dp(27), safe.top + dp(29), now);
        if (racing && race[6] > .55)
            label(c, "Contato", w / 2f, dp(108), dp(14), 0xFFFFAE89);
        if (racing && Math.abs(race[3]) > 1.02)
            label(c, "Fora da pista", w / 2f, h - safe.bottom - dp(113), dp(14), 0xFFFFD190);
        if (racing && startAt > 0 && now - startAt < 650) {
            long seconds = (startAt - now + 999) / 1000;
            label(c, now < startAt ? Long.toString(seconds) : "VAI!", w / 2f, h * .5f,
                dp(44), now < startAt ? 0xFFFFD190 : 0xFF92F5D7);
        }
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

    private void drawReward(Canvas c, float x, float y, long now) {
        int part = (int) race[19];
        if (part < 0 || part >= partArt.length || partArt[part] == null) return;
        float angle = (2450 - giftMessage + now) * .30f;
        float turn = (float) Math.cos(Math.toRadians(angle));
        float half = dp(17);
        rewardImage.set(-half, -half, half, half);
        c.save();
        c.translate(x, y);
        c.scale(Math.copySign(Math.max(.23f, Math.abs(turn)), turn), 1);
        paint.setColor(Color.WHITE);
        c.drawBitmap(partArt[part], null, rewardImage, paint);
        c.restore();
    }

    private void drawLeap(Canvas c, int w, int h, long now) {
        float x = w / 2f, y = h * .44f;
        paint.setStrokeWidth(dp(2));
        for (int i = 0; i < 20; ++i) {
            double direction = i * Math.PI / 10;
            float dx = (float) Math.cos(direction) * w * .58f, dy = (float) Math.sin(direction) * h * .65f;
            float start = .32f + ((now / 17 + i * 7) % 17) * .028f;
            paint.setColor(i % 2 == 0 ? 0xB8FFF2CA : 0x8DFFA63F);
            c.drawLine(x + dx * start, y + dy * start, x + dx * (start + .24f), y + dy * (start + .24f), paint);
        }
        label(c, "+" + Math.round(race[21] - race[20]) + " / " + Math.round(race[21]) + " m", x, y, dp(28), 0xFFFFE6A8);
    }

    private void drawGate(Canvas c) {
        paint.setColor(0xE81A2326);
        c.drawRoundRect(gateBox, dp(8), dp(8), paint);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(dp(4));
        paint.setColor(clutchId >= 0 && powerId < 0 ? 0xFF7A9F94 : 0xFF526461);
        c.drawLine(gateX(.18), gateY(.5), gateX(.82), gateY(.5), paint);
        for (int column = 0; column < 3; ++column) {
            double x = .18 + column * .32;
            c.drawLine(gateX(x), gateY(.18), gateX(x), gateY(column == 2 ? .50 : .82), paint);
        }
        int engaged = (int) race[15];
        float radius = Math.min(dp(13), gateBox.height() * .11f);
        for (int gear = 0; gear <= 5; ++gear) {
            double x = gear == 0 ? .50 : .18 + ((gear - 1) / 2) * .32;
            double y = gear == 0 ? .50 : gear % 2 == 1 ? .18 : .82;
            if (gear == engaged) {
                paint.setColor(gear == 0 ? 0x70FFD690 : 0x7090FDC7);
                c.drawCircle(gateX(x), gateY(y), radius + dp(4), paint);
            }
            paint.setColor(gear == engaged ? (gear == 0 ? 0xFFFFD690 : 0xFF90FDC7) : 0xFF283639);
            c.drawCircle(gateX(x), gateY(y), radius, paint);
            label(c, gear == 0 ? "N" : Integer.toString(gear), gateX(x), gateY(y), dp(12),
                    gear == engaged ? 0xFF10211A : Color.WHITE);
        }
        if (gateId >= 0) {
            paint.setColor(0xFFEDF5EF);
            c.drawCircle(gateX(gate[0]), gateY(gate[1]), dp(6), paint);
        }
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
