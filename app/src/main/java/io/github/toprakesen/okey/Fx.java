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
import io.github.toprakesen.okey.game.League;
import io.github.toprakesen.okey.game.Review;
import io.github.toprakesen.okey.game.Trip;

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

    /** A five-pointed star. */
    static void star(Canvas c, Path p, Paint paint, float x, float y, float r) {
        p.reset();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5, d = i % 2 == 0 ? r : r * 0.46;
            float px = x + (float) (Math.cos(a) * d), py = y + (float) (Math.sin(a) * d);
            if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
        }
        p.close();
        c.drawPath(p, paint);
    }

    /** Sefer: the map of Türkiye with the road and its towns; a tap chooses one. */
    static final class Road extends View {
        private static final double[] THRACE = {26.05, 40.75, 26.35, 41.25, 26.35, 41.72, 26.65, 41.98, 27.4, 42.08, 28.0, 41.98, 28.2, 41.55, 29.1, 41.23, 29.0, 41.02, 28.2, 41.02, 27.5, 40.98, 27.2, 40.68, 26.75, 40.42, 26.2, 40.05, 26.3, 40.35, 26.75, 40.62};
        private static final double[] ANATOLIA = {29.13, 41.2, 30.3, 41.2, 31.4, 41.33, 32.3, 41.75, 33.3, 42.02, 34.2, 41.95, 35.1, 42.08, 35.5, 41.65, 36.1, 41.68, 36.5, 41.3, 37.3, 41.12, 38.4, 40.95, 39.7, 41.02, 40.5, 41.08, 41.5, 41.52,
                42.5, 41.5, 43.4, 41.2, 43.7, 40.3, 44.55, 39.95, 44.8, 39.65, 44.35, 38.95, 44.45, 38.1, 44.75, 37.2, 43.5, 37.25, 42.4, 37.12, 41.2, 37.08, 40.0, 36.82, 38.8, 36.7, 37.5, 36.65, 36.65, 36.82, 36.45, 36.2, 36.1, 35.85, 35.9, 36.35,
                36.18, 36.7, 35.6, 36.58, 34.7, 36.78, 33.9, 36.2, 32.8, 36.05, 32.0, 36.52, 31.0, 36.85, 30.6, 36.85, 30.4, 36.28, 29.6, 36.18, 28.9, 36.7, 28.0, 36.68, 27.35, 37.02, 27.15, 37.75, 26.35, 38.25, 27.0, 38.45, 26.8, 39.2, 26.15, 39.5,
                26.2, 40.0, 27.0, 40.42, 27.9, 40.38, 28.9, 40.38, 29.0, 40.65, 29.4, 40.75, 29.05, 40.95};
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path(), land = new Path();
        private final Trip trip;
        /** The first town of the road that is shown. */
        private final int from;
        private final java.util.function.IntConsumer onPick;
        int chosen;
        private float s, x0, y0;

        Road(Context c, Trip trip, int road, int chosen, java.util.function.IntConsumer onPick) {
            super(c);
            from = road * Trip.ROAD;
            this.trip = trip; this.chosen = chosen; this.onPick = onPick;
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            p.setTextAlign(Paint.Align.CENTER);
            setClickable(true);
            setContentDescription("Sefer haritası");
        }

        private float x(double lon) { return x0 + (float) ((lon - 26) * 0.79 * s); }
        private float y(double lat) { return y0 + (float) ((42.1 - lat) * s); }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            s = (float) Math.min(w * 0.93 / (18.8 * 0.79), h * 0.92 / 6.3);
            x0 = (w - (float) (18.8 * 0.79) * s) / 2;
            y0 = (h - 6.3f * s) / 2;
            land.reset();
            for (double[] l : new double[][]{THRACE, ANATOLIA}) {
                for (int i = 0; i < l.length; i += 2) if (i == 0) land.moveTo(x(l[0]), y(l[1])); else land.lineTo(x(l[i]), y(l[i + 1]));
                land.close();
            }
        }

        @Override protected void onDraw(Canvas c) {
            float u = s / 35f; // about one dp on a phone
            u = Math.max(u, getResources().getDisplayMetrics().density * 0.8f);
            android.graphics.CornerPathEffect soft = new android.graphics.CornerPathEffect(5 * u);
            p.setPathEffect(soft);
            p.setColor(Look.slanted ? Look.ink(0xD0) : 0x4D000000);
            c.drawPath(land, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.4f * u);
            p.setColor(0x80F4C872);
            c.drawPath(land, p);
            p.setPathEffect(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x5979B8D8); // Van and Tuz
            c.drawOval(x(42.6), y(38.95), x(43.25), y(38.42), p);
            c.drawOval(x(33.2), y(38.98), x(33.55), y(38.5), p);

            int open = trip.open(), n = from + Trip.ROAD;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = from + 1; i < n; i++) { // the road bends a little to one side, then to the other
                Trip.Stop a = Trip.STOPS[i - 1], b = Trip.STOPS[i];
                float ax = x(a.lon), ay = y(a.lat), bx = x(b.lon), by = y(b.lat), k = i % 2 == 0 ? 0.13f : -0.13f;
                path.reset();
                path.moveTo(ax, ay);
                path.quadTo((ax + bx) / 2 + (by - ay) * k, (ay + by) / 2 - (bx - ax) * k, bx, by);
                boolean gone = i < open;
                p.setStrokeWidth((gone ? 3.2f : 2.2f) * u);
                p.setColor(gone ? GOLD : 0x73FFFFFF);
                p.setPathEffect(gone ? null : new android.graphics.DashPathEffect(new float[]{4 * u, 6 * u}, 0));
                c.drawPath(path, p);
            }
            p.setPathEffect(null);
            p.setStyle(Paint.Style.FILL);
            for (int i = from; i < n; i++) {
                Trip.Stop t = Trip.STOPS[i];
                float x = x(t.lon), y = y(t.lat), r = 10.5f * u;
                boolean can = i < open, now = i == chosen;
                if (now) { p.setColor(0x59F4C872); c.drawCircle(x, y, r * 1.75f, p); }
                p.setColor(now ? 0xFFFFFFFF : can ? 0xFF3A2708 : 0xFF2A3136);
                c.drawCircle(x, y, r * 1.18f, p);
                p.setColor(trip.passed(i) ? GOLD : can ? 0xFFF7F1E3 : 0xFF6B777E);
                c.drawCircle(x, y, r, p);
                p.setColor(can ? 0xFF2A1B08 : 0xFFD5DCE0);
                p.setTextSize(11.5f * u);
                c.drawText(Integer.toString(i - from + 1), x, y + 4.1f * u, p);
                p.setTextSize(11.5f * u);
                // stars and name below the town, above it where the road is crowded
                boolean up = t.town.equals("İstanbul"), side = t.town.equals("Malatya"), tight = from > 0 && s < 30 * getResources().getDisplayMetrics().density;
                float ny = up ? y - r * 1.5f : side && !tight ? y + 2 * u : y + r * 2.35f, half = p.measureText(t.town) / 2;
                float nx = side && !tight ? x + r * 1.6f + half : Math.max(half + u, Math.min(getWidth() - half - u, x));
                p.setShadowLayer(2.5f * u, 0, 0, 0xE6000000);
                p.setColor(now ? 0xFFFFE3A6 : can ? 0xFFFFFFFF : 0xA6FFFFFF);
                if (!tight || now) c.drawText(t.town, nx, ny, p); // on a small map the numbers have to do
                else ny -= 9 * u;
                p.clearShadowLayer();
                if (trip.stars(i) > 0) for (int k = 0; k < 3; k++) {
                    p.setColor(trip.has(i, k) ? 0xFFFFD257 : 0x59FFFFFF);
                    star(c, path, p, nx + (k - 1) * 9.5f * u, up || side && !tight ? ny - 14.5f * u : ny + 7.5f * u, 4.6f * u);
                }
            }
        }

        @Override public boolean onTouchEvent(android.view.MotionEvent e) {
            if (e.getActionMasked() == android.view.MotionEvent.ACTION_UP) {
                int best = -1;
                double near = s * 1.1;
                for (int i = from; i < from + Trip.ROAD; i++) {
                    double d = Math.hypot(e.getX() - x(Trip.STOPS[i].lon), e.getY() - y(Trip.STOPS[i].lat));
                    if (d < near) { near = d; best = i; }
                }
                if (best >= 0) { chosen = best; invalidate(); onPick.accept(best); }
            }
            return true;
        }
    }

    /** The three at the table with their names; with partners the one in the middle is the own. */
    static final class Faces extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final AvatarArt art = new AvatarArt();
        private final String[] rivals;
        private final boolean partners;

        Faces(Context c, String[] rivals, boolean partners) {
            super(c);
            this.rivals = rivals; this.partners = partners;
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth() / 3f, h = getHeight(), r = h * 0.42f;
            if (w < h * 2.35f) { // a narrow card: the names stand below
                p.setTextAlign(Paint.Align.CENTER);
                for (int i = 0; i < 3; i++) {
                    boolean own = partners && i == 1;
                    art.portrait(c, w * (i + 0.5f), h * 0.32f, h * 0.3f, rivals[i], -1, own ? GOLD : 0xFF6D8C94);
                    p.setTextSize(h * 0.29f);
                    p.setColor(own ? GOLD : 0xFFFFFFFF);
                    c.drawText(own ? rivals[i] + " (eş)" : rivals[i], w * (i + 0.5f), h * 0.95f, p);
                }
                return;
            }
            for (int i = 0; i < 3; i++) {
                boolean own = partners && i == 1;
                art.portrait(c, w * i + r * 1.1f, h / 2, r, rivals[i], -1, own ? GOLD : 0xFF6D8C94);
                String s = rivals[i];
                float x = w * i + r * 2.45f, size = h * 0.36f;
                p.setTextSize(size);
                float room = w - r * 2.6f, tw = p.measureText(s);
                if (tw > room) p.setTextSize(size * room / tw);
                p.setColor(own ? GOLD : 0xFFFFFFFF);
                c.drawText(s, x, h * (own ? 0.46f : 0.63f), p);
                if (own) { p.setTextSize(size * 0.8f); c.drawText("eşin", x, h * 0.84f, p); }
            }
        }
    }

    /** The league: everybody with a place, a face, the tables won and the points; green goes up, red goes down. */
    static final class Standings extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final AvatarArt art = new AvatarArt();
        private final League league;
        private final List<League.Row> rows;
        private final String me;
        private final int face;

        Standings(Context c, League league, String me, int face) {
            super(c);
            this.league = league; this.me = me; this.face = face;
            rows = league.table();
            p.setTypeface(Look.slanted ? Look.HEAD : Look.MEDIUM);
            StringBuilder b = new StringBuilder("Lig tablosu");
            for (int i = 0; i < rows.size(); i++) b.append(", ").append(i + 1).append(". ").append(rows.get(i).me() ? me : rows.get(i).name).append(' ').append(rows.get(i).points()).append(" puan");
            setContentDescription(b);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight() / (rows.size() + 0.9f), y = h * 0.9f, round = Look.slanted ? 0 : h * 0.24f;
            float win = w * 0.76f, sum = w * 0.95f, size = h * 0.56f;
            p.setTextSize(h * 0.44f);
            p.setColor(0x99FFFFFF);
            p.setTextAlign(Paint.Align.RIGHT);
            c.drawText("Birincilik", win + p.measureText("Bir"), h * 0.6f, p);
            c.drawText("Puan", sum, h * 0.6f, p);
            for (int i = 0; i < rows.size(); i++, y += h) {
                League.Row r = rows.get(i);
                int move = league.move(i + 1);
                float mid = y + h / 2, line = mid + size * 0.36f;
                p.setColor(r.me() ? Look.slanted ? Look.ink(0xFF) : 0x59F4C872 : Look.slanted ? Look.ink(i % 2 == 0 ? 0xD8 : 0xB8) : i % 2 == 0 ? 0x59000000 : 0x40000000);
                c.drawRoundRect(0, y + h * 0.04f, w, y + h * 0.96f, round, round, p);
                if (r.me() && Look.slanted) { p.setColor(Look.key()[0] & 0xFFFFFF | 0x80000000); c.drawRect(0, y + h * 0.04f, w, y + h * 0.96f, p); }
                if (move != 0) {
                    p.setColor(move > 0 ? 0xFF5CC48E : 0xFFE0685E);
                    c.drawRoundRect(0, y + h * 0.04f, w * 0.012f, y + h * 0.96f, round / 2, round / 2, p);
                }
                p.setTextSize(size);
                p.setTextAlign(Paint.Align.CENTER);
                p.setColor(r.me() ? 0xFFFFE3A6 : move > 0 ? 0xFF9BE5BC : move < 0 ? 0xFFFFB0A9 : 0xD9FFFFFF);
                c.drawText(Integer.toString(i + 1), w * 0.06f, line, p);
                art.portrait(c, w * 0.14f, mid, h * 0.4f, r.me() ? League.ME : r.name, r.me() ? face : -1, r.me() ? GOLD : 0xFF6D8C94);
                p.setTextAlign(Paint.Align.LEFT);
                p.setColor(r.me() ? 0xFFFFE3A6 : 0xFFFFFFFF);
                String s = r.me() ? me : r.name;
                float room = win - w * 0.24f, tw = p.measureText(s);
                if (tw > room) p.setTextSize(size * room / tw);
                c.drawText(s, w * 0.195f, line, p);
                p.setTextSize(size);
                p.setTextAlign(Paint.Align.RIGHT);
                p.setColor(0xBFFFFFFF);
                c.drawText(Integer.toString(r.first()), win, line, p);
                p.setColor(r.me() ? 0xFFFFE3A6 : 0xFFFFFFFF);
                c.drawText(Integer.toString(r.points()), sum, line, p);
            }
        }
    }

    /** A computer player's face. */
    static final class Rival extends View {
        private final AvatarArt art = new AvatarArt();
        private final String name;
        Rival(Context c, String name) { super(c); this.name = name; }
        @Override protected void onDraw(Canvas c) { art.portrait(c, getWidth() / 2f, getHeight() / 2f, Math.min(getWidth(), getHeight()) * .46f, name, -1, 0xFF6D8C94); }
    }

    /** One star, earned or not. */
    static final class Star extends View {
        /** Three in a row. */
        static View three(Context c, int n, int size) {
            android.widget.LinearLayout l = new android.widget.LinearLayout(c);
            l.setGravity(android.view.Gravity.CENTER);
            for (int i = 0; i < 3; i++) l.addView(new Star(c, i < n), new android.widget.LinearLayout.LayoutParams(size, size));
            return l;
        }

        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final boolean on;

        Star(Context c, boolean on) { super(c); this.on = on; }

        @Override protected void onDraw(Canvas c) {
            float r = Math.min(getWidth(), getHeight()) * 0.46f;
            p.setStyle(on ? Paint.Style.FILL : Paint.Style.STROKE);
            p.setStrokeWidth(r * 0.14f);
            p.setColor(on ? 0xFFFFD257 : 0x99FFFFFF);
            star(c, path, p, getWidth() / 2f, getHeight() / 2f, r);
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
