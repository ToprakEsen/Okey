package io.github.toprakesen.okey;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

import io.github.toprakesen.okey.game.Jokers;
import io.github.toprakesen.okey.game.Tile;

/** Draws okey tiles: an ivory face with a thick bottom edge, the number, and a dot under it. */
final class TileArt {
    static final int[] INK = {0xFFD0312D, 0xFFE2930A, 0xFF1F6FD1, 0xFF22252A};
    static final int GOLD = 0xFFE8B04B;

    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint face = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint num = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint backInk = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r2 = new RectF();
    private final Path star = new Path();

    TileArt() {
        shadow.setColor(0x55000000);
        edge.setColor(0xFFCBB993);
        face.setColor(0xFFF7F1E3);
        shine.setColor(0x66FFFFFF);
        num.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        num.setTextAlign(Paint.Align.CENTER);
        ring.setStyle(Paint.Style.STROKE);
        backInk.setStyle(Paint.Style.STROKE);
        backInk.setColor(0x33A0875A);
    }

    private void body(Canvas c, RectF r, float alpha) {
        float rad = r.width() * 0.13f;
        float depth = r.height() * 0.07f;
        int a = (int) (alpha * 255);
        shadow.setAlpha((int) (0x55 * alpha));
        edge.setAlpha(a); face.setAlpha(a); shine.setAlpha((int) (0x66 * alpha));
        r2.set(r.left + depth * 0.4f, r.top + depth * 1.2f, r.right + depth * 0.4f, r.bottom + depth * 1.2f);
        c.drawRoundRect(r2, rad, rad, shadow);
        c.drawRoundRect(r, rad, rad, edge);
        r2.set(r.left, r.top, r.right, r.bottom - depth);
        c.drawRoundRect(r2, rad, rad, face);
        r2.set(r.left + r.width() * 0.12f, r.top + r.height() * 0.035f, r.right - r.width() * 0.12f, r.top + r.height() * 0.075f);
        c.drawRoundRect(r2, rad, rad, shine);
    }

    /** A face-up tile. glow: gold rim (okey); lifted: selected. */
    void face(Canvas c, RectF r, Tile t, Jokers j, boolean glow, boolean selected, float alpha) {
        if (t.fake) faceOf(c, r, -1, 0, glow, selected, alpha);
        else faceOf(c, r, t.color, t.num, glow, selected, alpha);
    }

    void faceOf(Canvas c, RectF r, int color, int number, boolean glow, boolean selected, float alpha) {
        body(c, r, alpha);
        float w = r.width(), h = r.height(), depth = h * 0.07f;
        int a = (int) (alpha * 255);
        if (color < 0) {
            // false joker: a green star
            drawStar(c, r.centerX(), r.top + (h - depth) * 0.47f, w * 0.34f, 0xFF2E7D4F, a);
        } else {
            num.setColor(INK[color]);
            num.setAlpha(a);
            num.setTextSize(h * (number >= 10 ? 0.44f : 0.5f));
            num.setTextScaleX(number >= 10 ? 0.86f : 1f);
            float base = r.top + (h - depth) * 0.58f;
            c.drawText(Integer.toString(number), r.centerX(), base, num);
            dot.setColor(INK[color]);
            dot.setAlpha(a);
            c.drawCircle(r.centerX(), r.top + (h - depth) * 0.8f, w * 0.085f, dot);
        }
        float rad = w * 0.13f;
        if (glow) {
            ring.setColor(GOLD);
            ring.setAlpha(a);
            ring.setStrokeWidth(w * 0.07f);
            r2.set(r.left + w * 0.035f, r.top + w * 0.035f, r.right - w * 0.035f, r.bottom - depth - w * 0.02f);
            c.drawRoundRect(r2, rad, rad, ring);
        }
        if (selected) {
            ring.setColor(0xFF3FD0B0);
            ring.setAlpha(a);
            ring.setStrokeWidth(w * 0.09f);
            c.drawRoundRect(r, rad, rad, ring);
        }
    }

    /** Green "+" badge on the top-right corner: this tile can be added to a meld on the table (işlek). */
    void islekBadge(Canvas c, RectF r) {
        float rad = r.width() * 0.2f;
        float cx = r.right - rad * 0.55f, cy = r.top + rad * 0.55f;
        dot.setColor(0xFF0B2E2A);
        dot.setAlpha(255);
        c.drawCircle(cx, cy, rad * 1.16f, dot);
        dot.setColor(0xFF3FB27F);
        c.drawCircle(cx, cy, rad, dot);
        float arm = rad * 0.55f, th = rad * 0.24f;
        dot.setColor(0xFFFFFFFF);
        c.drawRect(cx - arm, cy - th / 2, cx + arm, cy + th / 2, dot);
        c.drawRect(cx - th / 2, cy - arm, cx + th / 2, cy + arm, dot);
    }

    /** A tile with any short text instead of a number (menu logo). */
    void faceText(Canvas c, RectF r, int color, String s) {
        body(c, r, 1f);
        float w = r.width(), h = r.height(), depth = h * 0.07f;
        num.setColor(INK[color]);
        num.setAlpha(255);
        num.setTextSize(h * 0.5f);
        num.setTextScaleX(1f);
        c.drawText(s, r.centerX(), r.top + (h - depth) * 0.6f, num);
        dot.setColor(INK[color]);
        dot.setAlpha(255);
        c.drawCircle(r.centerX(), r.top + (h - depth) * 0.81f, w * 0.075f, dot);
    }

    /** A face-down tile. */
    void back(Canvas c, RectF r, float alpha) {
        body(c, r, alpha);
        float w = r.width(), h = r.height();
        backInk.setStrokeWidth(w * 0.05f);
        r2.set(r.left + w * 0.2f, r.top + h * 0.16f, r.right - w * 0.2f, r.bottom - h * 0.24f);
        c.drawRoundRect(r2, w * 0.1f, w * 0.1f, backInk);
    }

    private void drawStar(Canvas c, float cx, float cy, float rad, int color, int alpha) {
        star.reset();
        for (int i = 0; i < 10; i++) {
            double ang = -Math.PI / 2 + i * Math.PI / 5;
            float rr = i % 2 == 0 ? rad : rad * 0.45f;
            float x = cx + (float) Math.cos(ang) * rr, y = cy + (float) Math.sin(ang) * rr;
            if (i == 0) star.moveTo(x, y); else star.lineTo(x, y);
        }
        star.close();
        dot.setColor(color);
        dot.setAlpha(alpha);
        c.drawPath(star, dot);
    }

    static int seatColor(int seat) {
        switch (seat) {
            case 0: return 0xFFE8B04B;
            case 1: return 0xFF5BC0BE;
            case 2: return 0xFFE07A5F;
            default: return 0xFF9D8DF1;
        }
    }

    static int withAlpha(int color, float a) {
        return Color.argb((int) (Color.alpha(color) * a), Color.red(color), Color.green(color), Color.blue(color));
    }
}
