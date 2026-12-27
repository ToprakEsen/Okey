package io.github.toprakesen.okey;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

import java.util.List;
import java.util.Random;

import io.github.toprakesen.okey.game.Cup;
import io.github.toprakesen.okey.game.Review;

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

    /** A golden cup, h high, standing on y. */
    static void trophy(Canvas c, Path p, Paint paint, float x, float y, float h) {
        float w = h * 0.32f, top = y - h, rim = h * 0.07f, bowl = top + h * 0.56f;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(h * 0.055f);
        paint.setColor(0xFFD9A33A);
        for (int d = -1; d <= 1; d += 2) {
            p.reset();
            p.moveTo(x + d * w * 0.9f, top + h * 0.1f);
            p.cubicTo(x + d * w * 1.9f, top + h * 0.06f, x + d * w * 1.6f, top + h * 0.42f, x + d * w * 0.6f, top + h * 0.42f);
            c.drawPath(p, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFF4C24F);
        p.reset();
        p.moveTo(x - w, top);
        p.lineTo(x + w, top);
        p.cubicTo(x + w, top + h * 0.34f, x + w * 0.5f, bowl, x + w * 0.16f, bowl);
        p.lineTo(x + w * 0.12f, y - h * 0.18f);
        p.lineTo(x - w * 0.12f, y - h * 0.18f);
        p.lineTo(x - w * 0.16f, bowl);
        p.cubicTo(x - w * 0.5f, bowl, x - w, top + h * 0.34f, x - w, top);
        p.close();
        c.drawPath(p, paint);
        paint.setColor(0x59FFFFFF);
        p.reset();
        p.moveTo(x - w * 0.72f, top + rim * 1.4f);
        p.lineTo(x - w * 0.42f, top + rim * 1.4f);
        p.lineTo(x - w * 0.3f, top + h * 0.4f);
        p.close();
        c.drawPath(p, paint);
        paint.setColor(0xFFFFE3A6);
        c.drawRoundRect(x - w * 1.08f, top - rim * 0.3f, x + w * 1.08f, top + rim * 0.7f, rim / 2, rim / 2, paint);
        paint.setColor(0xFFB9791F);
        c.drawRoundRect(x - w * 0.5f, y - h * 0.2f, x + w * 0.5f, y - h * 0.12f, rim / 2, rim / 2, paint);
        paint.setColor(0xFF6B431C);
        c.drawRoundRect(x - w * 0.8f, y - h * 0.13f, x + w * 0.8f, y, rim / 2, rim / 2, paint);
    }

    /** Small picture of a menu key: 0 calendar with today's number, 1 cup. */
    static final class Icon extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final int kind;
        private final String text;

        Icon(Context c, int kind, String text) {
            super(c);
            this.kind = kind; this.text = text;
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            p.setTextAlign(Paint.Align.CENTER);
        }

        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight()), x = getWidth() / 2f, y = getHeight() / 2f;
            if (kind == 1) { trophy(c, path, p, x, y + s * 0.44f, s * 0.88f); return; }
            float w = s * 0.4f, top = y - s * 0.4f, bottom = y + s * 0.42f;
            p.setColor(0xFFF7F1E3);
            c.drawRoundRect(x - w, top, x + w, bottom, s * 0.1f, s * 0.1f, p);
            p.setColor(0xFFD0514A);
            c.drawRoundRect(x - w, top, x + w, top + s * 0.26f, s * 0.1f, s * 0.1f, p);
            c.drawRect(x - w, top + s * 0.13f, x + w, top + s * 0.26f, p);
            p.setColor(0xFFE9E2D0);
            for (int d = -1; d <= 1; d += 2) c.drawRoundRect(x + d * w * 0.5f - s * 0.035f, top - s * 0.06f, x + d * w * 0.5f + s * 0.035f, top + s * 0.1f, s * 0.03f, s * 0.03f, p);
            p.setColor(0xFF22252A);
            p.setTextSize(s * 0.4f);
            c.drawText(text, x, bottom - s * 0.13f, p);
        }
    }

    /** The tables of every round from left to right, and the cup. */
    static final class Bracket extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF r = new RectF();
        private final AvatarArt art = new AvatarArt();
        private final Cup cup;
        private final String me;
        private final int face;

        Bracket(Context c, Cup cup, String me, int face) {
            super(c);
            this.cup = cup; this.me = me; this.face = face;
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            p.setTextAlign(Paint.Align.CENTER);
        }

        private void person(Canvas c, String name, float x, float y, float rad, boolean dim, float width) {
            boolean mine = Cup.ME.equals(name);
            art.portrait(c, x, y, rad, name, mine ? face : -1, mine ? GOLD : 0xFF6D8C94);
            if (dim) { p.setColor(0xB3141B1C); c.drawCircle(x, y, rad * 1.02f, p); }
            String s = mine ? me : name;
            p.setTextSize(rad * 0.72f);
            float w = p.measureText(s);
            if (w > width) p.setTextSize(rad * 0.72f * width / w);
            p.setColor(dim ? 0x66FFFFFF : mine ? GOLD : 0xE6FFFFFF);
            c.drawText(s, x, y + rad * 1.75f, p);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), head = h * 0.085f, gap = w * 0.022f;
            float[] cols = {0.3f, 0.3f, 0.24f, 0.16f};
            float x0 = 0;
            for (int k = 0; k < 4; k++) {
                float cw = w * cols[k] - gap;
                p.setColor(cup.running() && cup.round == k ? GOLD : 0x99FFFFFF);
                p.setTextSize(head * 0.62f);
                c.drawText(k < 3 ? Cup.ROUNDS[k] : "Kupa", x0 + cw / 2, head * 0.7f, p);
                List<String> now = cup.rounds.size() > k ? cup.rounds.get(k) : null, next = cup.rounds.size() > k + 1 ? cup.rounds.get(k + 1) : null;
                if (k == 3) {
                    boolean won = now != null;
                    trophy(c, path, p, x0 + cw / 2, h * (won ? 0.55f : 0.72f), h * 0.36f);
                    if (won) person(c, now.get(0), x0 + cw / 2, h * 0.71f, h * 0.085f, false, cw);
                    break;
                }
                int tables = 4 >> k;
                float slot = (h - head) / tables, bh = Math.min(slot * 0.88f, h * 0.3f);
                for (int t = 0; t < tables; t++) {
                    float cy = head + slot * (t + 0.5f);
                    r.set(x0, cy - bh / 2, x0 + cw, cy + bh / 2);
                    float round = Look.slanted ? 0 : bh * 0.2f;
                    p.setColor(Look.slanted ? Look.ink(0xE6) : 0x59000000);
                    c.drawRoundRect(r, round, round, p);
                    boolean live = cup.running() && cup.round == k && t == 0;
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(live ? h * 0.008f : h * 0.004f);
                    p.setColor(live ? GOLD : 0x33FFFFFF);
                    c.drawRoundRect(r, round, round, p);
                    // on to the next round: two tables meet in one
                    float nx = x0 + cw + gap, ny = head + (h - head) / Math.max(1, tables / 2) * ((k == 2 ? 0 : t / 2) + 0.5f);
                    p.setStrokeWidth(h * 0.005f);
                    p.setColor(0x40FFFFFF);
                    c.drawLine(x0 + cw, cy, x0 + cw + gap / 2, cy, p);
                    c.drawLine(x0 + cw + gap / 2, cy, x0 + cw + gap / 2, ny, p);
                    c.drawLine(x0 + cw + gap / 2, ny, nx, ny, p);
                    p.setStyle(Paint.Style.FILL);
                    float step = cw / 4, rad = Math.min(step * 0.36f, bh * 0.28f);
                    for (int i = 0; i < 4; i++) {
                        float x = x0 + step * (i + 0.5f), y = cy - rad * 0.4f;
                        if (now != null) { String n = now.get(t * 4 + i); person(c, n, x, y, rad, next != null && !next.contains(n), step * 0.86f); continue; }
                        p.setColor(0x1FFFFFFF);
                        y = cy;
                        c.drawCircle(x, y, rad, p);
                        p.setColor(0x80FFFFFF);
                        p.setTextSize(rad);
                        c.drawText("?", x, y + rad * 0.36f, p);
                    }
                }
                x0 += cw + gap;
            }
        }
    }

    /** What the hand was worth turn by turn, against what was needed. */
    static final class Progress extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final List<Review.Step> steps;

        Progress(Context c, List<Review.Step> steps) {
            super(c);
            this.steps = steps;
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            p.setTextAlign(Paint.Align.CENTER);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), dp = getResources().getDisplayMetrics().density, base = h - 18 * dp, top = 16 * dp;
            int n = steps.size(), max = 1;
            for (Review.Step s : steps) max = Math.max(max, Math.max(s.value, s.bar));
            float step = Math.min(w / n, 46 * dp), x = (w - step * n) / 2;
            for (Review.Step s : steps) {
                float y = base - (base - top) * s.value / max, need = base - (base - top) * s.bar / max, bw = step * 0.56f, cx = x + step / 2;
                p.setColor(s.value >= s.bar || s.openedHere ? 0xFF5CC48E : GOLD);
                c.drawRoundRect(cx - bw / 2, Math.min(y, base - 2 * dp), cx + bw / 2, base, 4 * dp, 4 * dp, p);
                p.setColor(0xB3FFFFFF);
                c.drawRect(x, need - 0.75f * dp, x + step, need + 0.75f * dp, p);
                p.setTextSize(11 * dp);
                boolean inside = base - y > 34 * dp; // away from the line
                p.setColor(inside ? 0xFF1C1408 : 0xFFFFFFFF);
                c.drawText(Integer.toString(s.value), cx, inside ? base - 7 * dp : y - 4 * dp, p);
                p.setColor(0x99FFFFFF);
                c.drawText(Integer.toString(s.round), cx, h - 4 * dp, p);
                x += step;
            }
        }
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
