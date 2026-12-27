package io.github.toprakesen.okey;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

import java.util.List;

/** Keçe: the calm pause screen. One wide gold key, the other choices as small tiles, two fine gold lines along the edge. */
final class KecePause extends Slant {
    private final String title, state, accent;
    private final List<Item> items;
    private final Shader gold = new LinearGradient(0, 120, 0, 182, new int[]{0xFFF9DA92, 0xFFE9B550, 0xFFD39630}, new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP);
    private static final float[] ROWS = {120, 196, 264};

    KecePause(Context c, Sounds sounds, Audio audio, int theme, View table, String title, String state, String accent, List<Item> items) {
        super(c, sounds, audio, theme, table, 560, 360);
        this.title = title;
        this.state = state;
        this.accent = accent;
        this.items = items;
        setContentDescription(title);
    }

    private float right(float y, float h, float gap) { return Math.min(edge(y), edge(y + h)) - gap; }

    private float cellWidth(int row) { return (right(ROWS[row], 64, row == 2 ? 59 : 34) - 44 - in - 18) / 2; }

    @Override void arrange() {
        hits.add(new Hit(30, 114, right(120, 62, 34), 188, 0, items.get(0), items.get(0).act));
        for (int i = 1; i < items.size(); i++) {
            int row = (i + 1) / 2;
            float w = cellWidth(row), x = 44 + in + (i - 1) % 2 * (w + 18);
            hits.add(new Hit(x - 9, ROWS[row], x + w, ROWS[row] + 66, 0, items.get(i), items.get(i).act));
        }
        soundHits(346, 400, 404, 462, 244 + in, right(404, 50, 34), right(462, 50, 55));
    }

    @Override void paint(Canvas c, float q) {
        c.save();
        c.translate(-(1 - out(q / 0.78f)) * (xb + 64), 0);
        drawShade(c, 0, 52);
        drawCloth(c);
        edgeLine(c, 0, 3, out((q - 0.12f) / 0.7f), true);
        edgeLine(c, -9, 1.2f, out((q - 0.26f) / 0.7f), false);
        drawGlint(c, 0);
        fill.setColor(0xFF000000);
        fill.setShader(new LinearGradient(44, 0, edge(338) - 34, 0, 0x8CE8B04B, 0x00E8B04B, Shader.TileMode.CLAMP));
        c.drawRect(44 + in, 338, edge(338) - 34, 339.5f, fill);
        fill.setShader(null);

        part(c, q, 0, a -> {
            write(c, title, 44 + in, 66, 48, Look.MEDIUM, TileArt.withAlpha(0xFFFFFFFF, a));
            float w = write(c, state, 46 + in, 98, 20, Typeface.DEFAULT, TileArt.withAlpha(0xFFCFDEDA, a));
            if (accent != null) write(c, accent, 52 + in + w, 98, 20, Look.MEDIUM, TileArt.withAlpha(Look.GOLD, a));
            if (edge(96) > 540) drawFan(c, q, a);
        });
        part(c, q, 1, a -> drawMain(c, a));
        for (int row = 1; row <= 2; row++) {
            final int r = row;
            if (items.size() > row * 2 - 1) part(c, q, row + 1, a -> { drawCell(c, r * 2 - 1, r, 0, a); if (items.size() > r * 2) drawCell(c, r * 2, r, 1, a); });
        }
        float off = audio.sound() ? 1 : 0.38f;
        part(c, q, 4, a -> {
            write(c, "Ses", 44 + in, 381, 20, Look.MEDIUM, TileArt.withAlpha(0xFFFFFFFF, a));
            drawSwitch(c, 244 + in, 358, a);
            write(c, audio.sound() ? "Açık" : "Kapalı", 318 + in, 381, 19, Typeface.DEFAULT, TileArt.withAlpha(0xFFC3D4D0, a));
        });
        part(c, q, 5, a -> {
            write(c, "Kahvehane uğultusu", 44 + in, 431, 20, Look.MEDIUM, TileArt.withAlpha(0xFFFFFFFF, a * off));
            drawLevels(c, false, 244 + in, right(404, 50, 34), 404, a);
        });
        part(c, q, 6, a -> {
            write(c, "Müzik", 44 + in, 489, 20, Look.MEDIUM, TileArt.withAlpha(0xFFFFFFFF, a * off));
            drawLevels(c, true, 244 + in, right(462, 50, 55), 462, a);
        });
        c.restore();
    }

    private interface Part { void draw(float a); }

    private static void part(Canvas c, float q, int i, Part p) {
        float a = out((q - 0.26f - 0.06f * i) / 0.4f);
        if (a <= 0) return;
        c.save();
        c.translate(-(1 - a) * 30, 0);
        p.draw(a);
        c.restore();
    }

    private void drawMain(Canvas c, float a) {
        Item it = items.get(0);
        boolean press = down != null && down.item == it;
        float l = 44 + in, r = right(120, 62, 34);
        c.save();
        if (press) c.scale(0.985f, 0.985f, (l + r) / 2, 151);
        fill.setColor(TileArt.withAlpha(0x59000000, a));
        box.set(l + 2, 126, r - 2, 187);
        c.drawRoundRect(box, 31, 31, fill);
        fill.setColor(0xFF000000);
        fill.setAlpha(Math.round(255 * a));
        fill.setShader(gold);
        box.set(l, 120, r, 182);
        c.drawRoundRect(box, 31, 31, fill);
        fill.setShader(null);
        if (press) { fill.setColor(0x26000000); c.drawRoundRect(box, 31, 31, fill); }
        fill.setColor(TileArt.withAlpha(cloth[0], a));
        c.drawCircle(l + 31, 151, 23, fill);
        path.reset();
        path.moveTo(l + 25, 141);
        path.lineTo(l + 25, 161);
        path.lineTo(l + 41, 151);
        path.close();
        fill.setColor(TileArt.withAlpha(0xFFF6CF7C, a));
        c.drawPath(path, fill);
        write(c, it.name, l + 70, 160.5f, 27, Look.MEDIUM, TileArt.withAlpha(0xFF241804, a));
        c.restore();
    }

    private void drawCell(Canvas c, int i, int row, int col, float a) {
        Item it = items.get(i);
        boolean press = down != null && down.item == it;
        float w = cellWidth(row), x = 44 + in + col * (w + 18), y = ROWS[row];
        if (press) {
            fill.setColor(0x17FFFFFF);
            box.set(x - 9, y, x + w, y + 64);
            c.drawRoundRect(box, 18, 18, fill);
        }
        c.save();
        c.translate(x + 19.5f, y + 32 - (press ? 4 : 0));
        if (press) c.rotate(-5);
        c.translate(-19.5f, -25);
        drawTile(c, a);
        if (a > 0.5f) drawIcon(c, it);
        c.restore();
        float size = Math.min(23, 23 * (w - 60) / width(it.name, 23, Look.MEDIUM));
        write(c, it.name, x + 54, it.small == null ? y + 40 : y + 31, size, Look.MEDIUM, TileArt.withAlpha(0xFFFFFFFF, a));
        if (it.small != null) write(c, it.small, x + 54, y + 52, 17, Typeface.DEFAULT, TileArt.withAlpha(0xFFB9CDC8, a));
    }

    /** Three tiles opening like a hand, swaying a little. */
    private void drawFan(Canvas c, float q, float a) {
        float k = out((q - 0.55f) / 0.4f), t = now / 1000f, x = edge(20) - 118;
        String[] f = {"7", "8", "*"};
        int[] col = {Look.RED, 0xFF1C5DB3, 0xFF1F7A45}, deg = {-24, 24, 0};
        for (int i = 0; i < 3; i++) {
            c.save();
            c.translate(x, 20);
            c.rotate(deg[i] * k + (calm ? 0 : (float) Math.sin(t * 0.9f + i) * 1.6f), 0, 110);
            c.translate(-23, i == 2 ? -5 : 0);
            c.scale(1.2f, 1.2f);
            drawTile(c, a);
            if (a > 0.5f) drawFace(c, f[i], col[i]);
            c.restore();
        }
    }
}
