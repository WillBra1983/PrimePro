package com.primeprofast.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

final class RaceSponsors {
    static final class Sponsor {
        final String name, mark, tagline;
        final boolean demo;
        final Uri site, contact;
        final Bitmap logo;
        private final Bitmap facade;

        Sponsor(Context context, JSONObject row) throws JSONException {
            name = row.getString("name");
            mark = row.getString("mark");
            tagline = row.optString("tagline");
            demo = row.optBoolean("demo");
            site = https(row.optString("site"));
            contact = https(row.optString("contact"));
            logo = crop(image(context, row.optString("logo")), row.optJSONObject("logoCrop"));
            facade = image(context, row.optString("facade"));
        }

        Bitmap facade() { return facade; }
    }

    static final class Placement {
        final String kind;
        final double metres;
        final Sponsor sponsor;

        Placement(String kind, double metres, Sponsor sponsor) {
            this.kind = kind;
            this.metres = metres;
            this.sponsor = sponsor;
        }

        boolean gantry() { return kind.equals("gantry"); }
        boolean storefront() { return kind.equals("storefront"); }
        double lateral() { return storefront() ? -1.90 : gantry() ? 0 : kind.equals("left") ? -1.36 : 1.36; }
    }

    static final class FlyoverSign {
        final float x, y, width, height;
        final Sponsor sponsor;

        FlyoverSign(JSONObject row, Sponsor sponsor) throws JSONException {
            x = (float) row.getDouble("x");
            y = (float) row.getDouble("y");
            width = (float) row.getDouble("width");
            height = (float) row.getDouble("height");
            this.sponsor = sponsor;
        }
    }

    static final class Track {
        final String district, asset;
        final ArrayList<Placement> placements = new ArrayList<>();
        final ArrayList<Sponsor> sponsors = new ArrayList<>();
        final ArrayList<FlyoverSign> flyoverSigns = new ArrayList<>();

        Track(JSONObject row) throws JSONException {
            district = row.getString("district");
            asset = row.getString("asset");
        }
    }

    private final Map<Integer, Track> tracks = new LinkedHashMap<>();
    private final Map<String, Sponsor> sponsors = new LinkedHashMap<>();

    RaceSponsors(Context context) {
        try (InputStream input = context.getAssets().open("arcade/sponsors.json");
             ByteArrayOutputStream data = new ByteArrayOutputStream()) {
            byte[] block = new byte[2048];
            for (int n; (n = input.read(block)) != -1;) data.write(block, 0, n);
            JSONObject root = new JSONObject(new String(data.toByteArray(), StandardCharsets.UTF_8));
            JSONArray entries = root.getJSONArray("sponsors");
            for (int i = 0; i < entries.length(); i++) {
                JSONObject row = entries.getJSONObject(i);
                sponsors.put(row.getString("id"), new Sponsor(context, row));
            }
            JSONArray venues = root.getJSONArray("tracks");
            for (int i = 0; i < venues.length(); i++) {
                JSONObject row = venues.getJSONObject(i);
                Track track = new Track(row);
                JSONArray signs = row.getJSONArray("placements");
                for (int j = 0; j < signs.length(); j++) {
                    JSONObject sign = signs.getJSONObject(j);
                    Sponsor sponsor = sponsors.get(sign.getString("sponsor"));
                    String kind = sign.getString("kind");
                    if (sponsor == null || !(kind.equals("gantry") || kind.equals("left") || kind.equals("right")
                            || kind.equals("storefront"))) continue;
                    track.placements.add(new Placement(kind, sign.getDouble("metres"), sponsor));
                    if (!track.sponsors.contains(sponsor)) track.sponsors.add(sponsor);
                }
                JSONArray aerial = row.optJSONArray("flyoverSigns");
                for (int j = 0; aerial != null && j < aerial.length(); ++j) {
                    JSONObject sign = aerial.getJSONObject(j);
                    Sponsor sponsor = sponsors.get(sign.getString("sponsor"));
                    if (sponsor != null && track.sponsors.contains(sponsor))
                        track.flyoverSigns.add(new FlyoverSign(sign, sponsor));
                }
                tracks.put(row.getInt("stage"), track);
            }
        } catch (IOException | JSONException ignored) {}
    }

    Track track(int stage) { return tracks.get(stage); }
    List<Sponsor> sponsors() {
        LinkedHashSet<Sponsor> active = new LinkedHashSet<>();
        for (Track track : tracks.values()) active.addAll(track.sponsors);
        return new ArrayList<>(active);
    }

    private static Uri https(String value) {
        Uri link = Uri.parse(value);
        return "https".equals(link.getScheme()) && link.getHost() != null ? link : null;
    }

    private static Bitmap image(Context context, String asset) {
        if (asset.isEmpty()) return null;
        try (InputStream input = context.getAssets().open("arcade/" + asset)) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 2;
            return BitmapFactory.decodeStream(input, null, options);
        } catch (IOException ignored) { return null; }
    }

    private static Bitmap crop(Bitmap image, JSONObject bounds) {
        if (image == null || bounds == null) return image;
        int width = image.getWidth(), height = image.getHeight();
        int x = (int) Math.round(bounds.optDouble("x", 0) * width);
        int y = (int) Math.round(bounds.optDouble("y", 0) * height);
        int w = (int) Math.round(bounds.optDouble("width", 1) * width);
        int h = (int) Math.round(bounds.optDouble("height", 1) * height);
        if (x < 0 || y < 0 || w <= 0 || h <= 0 || w > width - x || h > height - y) return image;
        return Bitmap.createBitmap(image, x, y, w, h);
    }
}
