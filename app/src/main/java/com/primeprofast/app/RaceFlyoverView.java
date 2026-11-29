package com.primeprofast.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

final class RaceFlyoverView extends View {
    static final long LENGTH_MS = 6600;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Bitmap venue;
    private final String track;
    private final RaceSponsors.Track info;
    private final long start = SystemClock.uptimeMillis();
    private final long length;
    private final RectF shot = new RectF(), sign = new RectF();

    RaceFlyoverView(Context context, Bitmap venue, String track, RaceSponsors.Track info) {
        super(context);
        this.venue = venue;
        this.track = track;
        this.info = info;
        length = Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled() ? 2800 : LENGTH_MS;
        setContentDescription(track + " · " + info.district);
    }

    long duration() { return length; }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        double fraction = Math.min(1, (SystemClock.uptimeMillis() - start) / (double) length);
        float t = length < LENGTH_MS ? 0.72f : (float) fraction;
        float ease = t * t * (3 - 2 * t);
        c.drawColor(0xFF162829);
        if (venue != null) {
            float scale = Math.max(w / (float) venue.getWidth(), h / (float) venue.getHeight()) * (1.10f + .38f * ease);
            float dw = venue.getWidth() * scale, dh = venue.getHeight() * scale;
            float left = (w - dw) * (.10f + .82f * ease), top = (h - dh) * (.34f + .52f * ease);
            shot.set(left, top, left + dw, top + dh);
            paint.setColor(Color.WHITE);
            c.drawBitmap(venue, null, shot, paint);
            if (t >= .42f) for (RaceSponsors.FlyoverSign mark : info.flyoverSigns) {
                float sx = shot.left + shot.width() * mark.x, sy = shot.top + shot.height() * mark.y;
                float half = shot.width() * mark.width / 2, height = shot.height() * mark.height / 2;
                sign.set(sx - half, sy - height, sx + half, sy + height);
                plate(c, paint, sign, mark.sponsor);
            }
        }
        paint.setShader(new LinearGradient(0, h * .53f, 0, h,
            new int[] {0x00111F23, 0xD9101B20}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, h * .53f, w, h, paint);
        paint.setShader(null);
        title(c, t < .42f ? info.district : track, w / 2f, h * .85f,
            w / getResources().getDisplayMetrics().density < 540 ? 24 : 32);
        title(c, t < .42f ? "Vista da cidade" : "Circuito e arquibancadas", w / 2f, h * .93f, 15);
        if (fraction < 1 && length == LENGTH_MS) postInvalidateOnAnimation();
    }

    private void title(Canvas c, String text, float x, float y, float sp) {
        paint.setColor(Color.WHITE);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(sp * getResources().getDisplayMetrics().density);
        c.drawText(text, x, y, paint);
    }

    static void plate(Canvas c, Paint paint, RectF box, RaceSponsors.Sponsor sponsor) {
        paint.setColor(0xFFED9B41);
        c.drawRect(box, paint);
        float edge = Math.max(0.55f, box.height() * .07f);
        paint.setColor(0xFF192729);
        c.drawRect(box.left + edge, box.top + edge, box.right - edge, box.bottom - edge, paint);
        if (sponsor.logo != null) {
            paint.setColor(Color.BLACK);
            c.drawRect(box.left + edge, box.top + edge, box.right - edge, box.bottom - edge, paint);
            float scale = Math.min((box.width() - 2 * edge) / sponsor.logo.getWidth(),
                    (box.height() - 2 * edge) / sponsor.logo.getHeight());
            if (scale <= 0) return;
            float hw = sponsor.logo.getWidth() * scale / 2, hh = sponsor.logo.getHeight() * scale / 2;
            paint.setColor(Color.WHITE);
            paint.setFilterBitmap(true);
            c.drawBitmap(sponsor.logo, null, new RectF(box.centerX() - hw, box.centerY() - hh,
                    box.centerX() + hw, box.centerY() + hh), paint);
            return;
        }
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(0xFFFFF3DF);
        boolean tagline = !sponsor.tagline.isEmpty() && box.height() >= 28;
        paint.setTextSize(box.height() * (tagline ? .43f : .56f));
        float measured = paint.measureText(sponsor.mark);
        if (measured > box.width() * .88f) paint.setTextSize(paint.getTextSize() * box.width() * .88f / measured);
        float line = tagline ? box.top + box.height() * .44f : box.centerY();
        c.drawText(sponsor.mark, box.centerX(), line - (paint.ascent() + paint.descent()) / 2, paint);
        if (tagline) {
            paint.setColor(0xFFFFBC75);
            paint.setTextSize(box.height() * .23f);
            c.drawText(sponsor.tagline, box.centerX(), box.top + box.height() * .80f, paint);
        }
    }
}
