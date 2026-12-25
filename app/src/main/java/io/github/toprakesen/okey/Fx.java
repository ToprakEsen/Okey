package io.github.toprakesen.okey;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

import java.util.Random;

/** Small drawn views for the result card, the statistics page and the settings. */
final class Fx {
    static final int GOLD = TileArt.GOLD;

    private Fx() { }

    /** A star with four long points, for sparkles. */
    static void sparkle(Canvas c, Path p, Paint paint, float x, float y, float r) {
        float k = r * 0.16f;
        p.reset();
        p.moveTo(x, y - r);
        p.lineTo(x + k, y - k);
        p.lineTo(x + r, y);
        p.lineTo(x + k, y + k);
        p.lineTo(x, y + r);
        p.lineTo(x - k, y + k);
        p.lineTo(x - r, y);
        p.lineTo(x - k, y - k);
        p.close();
        c.drawPath(p, paint);
    }

    static void crown(Canvas c, Path p, Paint paint, float x, float base, float w) {
        float h = w * 0.62f;
        p.reset();
        p.moveTo(x - w / 2, base);
        p.lineTo(x - w * 0.56f, base - h * 0.8f);
        p.lineTo(x - w * 0.24f, base - h * 0.42f);
        p.lineTo(x, base - h);
        p.lineTo(x + w * 0.24f, base - h * 0.42f);
        p.lineTo(x + w * 0.56f, base - h * 0.8f);
        p.lineTo(x + w / 2, base);
        p.close();
        paint.setColor(0xFFF4C24F);
        c.drawPath(p, paint);
        paint.setColor(0xFFB9791F);
        c.drawRect(x - w / 2, base - h * 0.14f, x + w / 2, base, paint);
    }

    /** Paper rain; stops by itself. */
    static final class Confetti extends View {
        private static final int[] COL = {0xFFE8B04B, 0xFF5BC0BE, 0xFFE07A5F, 0xFF9D8DF1, 0xFF7BD389, 0xFFF7F1E3};
        private final float[][] bits; // x, delay, speed, sway, phase, size, spin
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final long start = SystemClock.uptimeMillis();
        private static final float SECONDS = 5f;

        Confetti(Context c, int count) {
            super(c);
            Random rnd = new Random();
            bits = new float[count][];
            for (int i = 0; i < count; i++)
                bits[i] = new float[]{rnd.nextFloat(), rnd.nextFloat() * 1.6f, 0.34f + rnd.nextFloat() * 0.3f, 0.01f + rnd.nextFloat() * 0.03f,
                        rnd.nextFloat() * 6, 0.012f + rnd.nextFloat() * 0.012f, 2 + rnd.nextFloat() * 5};
        }

        @Override protected void onDraw(Canvas c) {
            float t = (SystemClock.uptimeMillis() - start) / 1000f, w = getWidth(), h = getHeight();
            if (t > SECONDS) return;
            for (int i = 0; i < bits.length; i++) {
                float[] b = bits[i];
                float age = t - b[1];
                if (age < 0) continue;
                float y = -0.05f + age * b[2] + age * age * 0.03f;
                if (y > 1.05f) continue;
                float x = b[0] + (float) Math.sin(age * 2.4 + b[4]) * b[3], s = b[5] * h;
                c.save();
                c.translate(x * w, y * h);
                c.rotate(age * b[6] * 40);
                c.scale(1f, 0.25f + 0.75f * (float) Math.abs(Math.cos(age * b[6]))); // turning over in the air
                p.setColor(TileArt.withAlpha(COL[i % COL.length], Math.min(1f, (SECONDS - t))));
                c.drawRect(-s / 2, -s * 0.35f, s / 2, s * 0.35f, p);
                c.restore();
            }
            postInvalidateOnAnimation();
        }
    }

    /** One face or two partners; win: slowly turning rays behind it; crown: for the winner of the game. */
    static final class Portrait extends View {
        private final AvatarArt art = new AvatarArt();
        private final TileArt tiles = new TileArt();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF r = new RectF();
        /** Seats to show; none: a fan of closed tiles (nobody won). */
        private final int[] seats;
        private final String[] names;
        private final int mine;
        private final boolean win, crown;

        Portrait(Context c, String[] names, int mine, boolean win, boolean crown, int... seats) {
            super(c);
            this.names = names; this.mine = mine; this.win = win; this.crown = crown; this.seats = seats;
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), x = w / 2, y = h / 2;
            if (seats.length == 0) {
                float th = h * 0.62f, tw = th / 1.36f;
                for (int i = -1; i <= 1; i++) {
                    c.save();
                    c.rotate(i * 13, x, y + th);
                    r.set(x - tw / 2, y - th / 2, x + tw / 2, y + th / 2);
                    tiles.back(c, r, 1f);
                    c.restore();
                }
                return;
            }
            float rad = Math.min(w / (seats.length == 2 ? 3.7f : 2f), h / 2) * (win || crown ? 0.72f : 0.96f);
            if (crown) y += rad * 0.2f;
            if (win) {
                float turn = SystemClock.uptimeMillis() % 24000 / 24000f * 360;
                p.setColor(0xFF000000);
                float big = h * 0.62f;
                p.setShader(new android.graphics.RadialGradient(x, y, big, new int[]{0x80F4C24F, 0x66F4C24F, 0x00F4C24F}, new float[]{0f, 0.55f, 1f}, android.graphics.Shader.TileMode.CLAMP));
                for (int i = 0; i < 12; i++) {
                    c.save();
                    c.rotate(turn + i * 30, x, y);
                    path.reset();
                    path.moveTo(x, y);
                    path.lineTo(x - big * 0.13f, y - big);
                    path.lineTo(x + big * 0.13f, y - big);
                    path.close();
                    c.drawPath(path, p);
                    c.restore();
                }
                p.setShader(null);
                postInvalidateDelayed(33);
            }
            for (int i = seats.length - 1; i >= 0; i--) {
                int s = seats[i];
                float px = seats.length == 2 ? x + (i == 0 ? -1 : 1) * rad * 0.84f : x;
                p.setColor(0x59000000);
                c.drawCircle(px, y + rad * 0.07f, rad * 1.03f, p);
                art.portrait(c, px, y, rad, names[s], s == 0 ? mine : -1, TileArt.seatColor(s));
                if (crown) crown(c, path, p, px, y - rad * 0.9f, rad * 0.85f);
            }
        }
    }

    /** How many games of a kind were won, as a ring with the percentage in it. */
    static final class Ring extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final int won, played, color;

        Ring(Context c, int won, int played, int color) {
            super(c);
            this.won = won; this.played = played; this.color = color;
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            p.setTextAlign(Paint.Align.CENTER);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), rad = Math.min(w, h) * 0.42f, x = w / 2, y = h / 2;
            r.set(x - rad, y - rad, x + rad, y + rad);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(rad * 0.2f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0x26FFFFFF);
            c.drawCircle(x, y, rad, p);
            if (won > 0) {
                p.setColor(color);
                c.drawArc(r, -90, 360f * won / played, false, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(played == 0 ? 0x80FFFFFF : 0xFFFFFFFF);
            p.setTextSize(rad * 0.56f);
            c.drawText(played == 0 ? "–" : "%" + Math.round(100f * won / played), x, y + rad * 0.2f, p);
        }
    }

    /** A medal on a ribbon; grey until it is earned. */
    static final class Badge extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final String mark;
        private final boolean done;

        Badge(Context c, String mark, boolean done) {
            super(c);
            this.mark = mark; this.done = done;
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            p.setTextAlign(Paint.Align.CENTER);
        }

        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight()), x = getWidth() / 2f, y = getHeight() / 2f - s * 0.1f, rad = s * 0.36f;
            for (int d = -1; d <= 1; d += 2) {
                p.setColor(done ? (d < 0 ? 0xFFB23A3A : 0xFFD0514A) : 0x26FFFFFF);
                path.reset();
                path.moveTo(x + d * rad * 0.1f, y + rad * 0.6f);
                path.lineTo(x + d * rad * 0.75f, y + rad * 0.5f);
                path.lineTo(x + d * rad * 0.95f, y + rad * 1.6f);
                path.lineTo(x + d * rad * 0.55f, y + rad * 1.35f);
                path.lineTo(x + d * rad * 0.25f, y + rad * 1.62f);
                path.close();
                c.drawPath(path, p);
            }
            p.setColor(done ? 0xFFB9791F : 0xFF3A4445);
            c.drawCircle(x, y, rad, p);
            p.setColor(done ? 0xFFF4C872 : 0xFF4D595A);
            c.drawCircle(x, y, rad * 0.86f, p);
            p.setColor(done ? 0xFFE0A33F : 0xFF434E4F);
            c.drawCircle(x, y, rad * 0.7f, p);
            p.setColor(done ? 0xFF3A2407 : 0x80FFFFFF);
            p.setTextSize(rad * 0.72f);
            float tw = p.measureText(mark);
            if (tw > rad * 1.2f) p.setTextSize(rad * 0.72f * rad * 1.2f / tw);
            c.drawText(mark, x, y + p.getTextSize() * 0.36f, p);
        }
    }

    /** Thin bar that is filled up to a fraction. */
    static final class Bar extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float k;
        private final int color;

        Bar(Context c, float k, int color) { super(c); this.k = Math.max(0, Math.min(1, k)); this.color = color; }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            p.setColor(0x26FFFFFF);
            c.drawRoundRect(0, 0, w, h, h / 2, h / 2, p);
            p.setColor(color);
            if (k > 0) c.drawRoundRect(0, 0, Math.max(h, w * k), h, h / 2, h / 2, p);
        }
    }

    /** One of the faces the human can choose. */
    static final class Face extends View {
        private final AvatarArt art = new AvatarArt();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int index;

        Face(Context c, int index) {
            super(c);
            this.index = index;
            setContentDescription(AvatarArt.describe(index));
            p.setStyle(Paint.Style.STROKE);
        }

        @Override public void setSelected(boolean on) { super.setSelected(on); invalidate(); }

        @Override protected void onDraw(Canvas c) {
            float x = getWidth() / 2f, y = getHeight() / 2f, rad = Math.min(x, y) * 0.8f;
            art.portrait(c, x, y, rad, "", index, isSelected() ? GOLD : 0xFF6D7F82);
            if (!isSelected()) return;
            p.setColor(0xFFFFE3A6);
            p.setStrokeWidth(rad * 0.09f);
            c.drawCircle(x, y, rad * 1.13f, p);
        }
    }
}
