package io.github.toprakesen.okey;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

import java.util.List;

/**
 * Karma: leaning rows on the cloth, a gold and a red cut along the edge, tiles and splinters floating
 * beside it. Used as the pause screen (over the blurred table) and as the main menu.
 */
final class KarmaMenu extends Slant {
    private static final float STEP = 52.5f, TOP = 124, LEAN = (float) Math.tan(Math.toRadians(2));
    /** Beside the edge: y, distance from it, size, angle; the first two are tiles, the others splinters. */
    private static final float[][] BITS = {
            {58, 62, 0.82f, 14}, {284, 74, 1.12f, -11}, {118, 34, 11, -15}, {96, 30, 13, 60}, {250, 40, 17, -25}, {338, 34, 12, 40}, {455, 36, 20, -10}};
    private static final float[][] SHAPES = {{0, -1, 0.8f, 0.8f, -0.9f, 0.4f}, {0, -1, 0.8f, 0.8f, -0.9f, 0.4f}, {-0.2f, -1, 1, 0.3f, -0.7f, 0.9f}, {0, -1, 1, 0.6f, -0.7f, 0.7f}, {0, -1, 0.8f, 0.9f, -0.9f, 0.2f}};
    private static final int[] SHAPE_COLORS = {0xFFF6EFDC, 0xFFE8B04B, 0xFFF6EFDC, Look.RED, 0xFFF6EFDC};
    /** What the floating tiles show, one after the other. */
    private static final String[] FACES = {"7", "*", "4", "11", "1", "13"};
    private static final int[] FACE_COLORS = {0xFF1C5DB3, 0xFF1F7A45, Look.RED, 0xFF24282B, 0xFFD98200, 0xFF1C5DB3};
    private static final long TURN_EVERY = 3600, TURN = 560;

    private final String title, state, accent;
    private final List<Item> items, small;
    private final boolean home;
    private final TileArt art = new TileArt();
    private final Paint copy = new Paint();
    private final int theme;
    private final long born = android.os.SystemClock.uptimeMillis();
    private Bitmap scene;
    private Item chosen;
    private String foot = "";
    private Runnable onFoot;
    private long lastRow;
    private boolean sliding;

    /** The pause screen over a game. */
    KarmaMenu(Context c, Sounds sounds, Audio audio, int theme, View table, String title, String state, String accent, List<Item> items) {
        this(c, sounds, audio, theme, table, title, state, accent, items, null);
    }

    /** The main menu: small = the keys along the bottom. */
    KarmaMenu(Context c, Sounds sounds, int theme, String title, String state, String accent, List<Item> items, List<Item> small) {
        this(c, sounds, null, theme, null, title, state, accent, items, small);
    }

    private KarmaMenu(Context c, Sounds sounds, Audio audio, int theme, View table, String title, String state, String accent, List<Item> items, List<Item> small) {
        super(c, sounds, audio, theme, table, 620, 320);
        this.theme = theme;
        this.title = Look.up(title);
        this.state = state;
        this.accent = accent;
        this.items = items;
        this.small = small;
        home = small != null;
        chosen = items.get(0);
        chosen.on = 1;
        setContentDescription(title);
    }

    /** The line at the bottom right of the main menu (version, updates). */
    void foot(String s, Runnable tap) { foot = s; onFoot = tap; invalidate(); }

    private float rowY(int i) { return TOP + i * STEP; }

    private float rowLeft(int i) { return in + (W < 1080 ? 40 + i * 7 : 44 + i * 13); }

    private float rowRight(int i) { return edge(rowY(i) + 25) - (W < 1080 ? 100 : 140); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        if (!home || w == 0 || h == 0) return;
        scene = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Textures.table(new Canvas(scene), w, h, theme);
    }

    @Override void arrange() {
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            hits.add(new Hit(0, rowY(i), rowRight(i) + 50, rowY(i) + STEP, LEAN, it, it.act));
        }
        if (audio != null) soundHits(400, 136 + in, 402, 460, 254 + in, Math.min(edge(402), edge(452)) - 34, edge(460) - 55);
        if (home) {
            for (int i = 0; i < small.size(); i++) {
                float w = smallWidth(), x = 40 + in + i * w;
                hits.add(new Hit(x, 456, x + w, 522, 0, small.get(i), small.get(i).act));
            }
            hits.add(new Hit(edge(500) + 20, 480, W, 540, 0, null, () -> { if (onFoot != null) { sounds.click(); onFoot.run(); } }));
        }
    }

    private float smallWidth() { return (edge(470) - 34 - 40 - in) / small.size(); }

    @Override void chosen(Item i) { if (items.contains(i)) chosen = i; }

    @Override boolean lively() { return sliding || !calm && ((now - born) % TURN_EVERY < TURN || (now - born + TURN_EVERY / 2) % TURN_EVERY < TURN); }

    @Override void paint(Canvas c, float q) {
        long dt = lastRow == 0 ? 0 : Math.min(34, now - lastRow);
        lastRow = now;
        sliding = false;
        for (Item it : items) {
            float to = it == chosen ? 1 : 0;
            if (it.on == to) continue;
            it.on = to > it.on ? Math.min(1, it.on + dt / 150f) : Math.max(0, it.on - dt / 110f);
            sliding |= it.on != to;
        }
        if (home) {
            c.save();
            c.scale(1 / u, 1 / u);
            if (scene != null) c.drawBitmap(scene, 0, 0, copy);
            c.restore();
            drawLogo(c, q);
        }
        float far = xb + 120;
        // the edge comes in as three cuts, the cloth last
        layer(c, out(q / 0.34f), far, () -> {
            drawShade(c, 8, 60);
            side(15, 17);
            fill.setColor(Look.RED);
            c.drawPath(path, fill);
        });
        layer(c, out((q - 0.05f) / 0.36f), far, () -> { drawGoldSide(c, 13, 3.5f); });
        layer(c, back((q - 0.11f) / 0.38f, 0.55f), far, () -> {
            drawCloth(c);
            c.save();
            side(0, 0);
            c.clipPath(path);
            Look.star(path, edge(230) - 120, 226, 215, 88, 14);
            fill.setColor(0x0CFFFFFF);
            c.drawPath(path, fill);
            float y = home ? 440 : 392;
            path.reset();
            path.moveTo(-10, y + 14);
            path.lineTo(edge(y) + 10, y - 20);
            path.lineTo(edge(543) + 10, 543);
            path.lineTo(-10, 543);
            path.close();
            fill.setColor(TileArt.withAlpha(dark, 0.5f));
            c.drawPath(path, fill);
            c.restore();
            edgeLine(c, -9, 1.2f, 1, false);
        });
        drawGlint(c, 7);
        drawBits(c, q);
        drawTitle(c, q);
        for (int i = 0; i < items.size(); i++) if (items.get(i) != chosen) drawRow(c, i, q);
        drawRow(c, items.indexOf(chosen), q);
        if (audio != null) drawSound(c, q);
        if (home) drawSmall(c, q);
    }

    private static void layer(Canvas c, float a, float far, Runnable draw) {
        c.save();
        c.translate(-(1 - a) * far, 0);
        draw.run();
        c.restore();
    }

    private void drawTitle(Canvas c, float q) {
        float x = (q - 0.26f) / 0.28f, a = clamp(x * 5);
        if (a <= 0) return;
        c.save();
        c.translate(-(1 - back(x, 1.3f)) * 260, 0);
        c.save();
        c.rotate(-4, 42, 85);
        float size = Math.min(62, 62 * Math.min(300, edge(30) - 100 - in) / width(title, 62, Look.HEAD));
        write(c, title, 45 + in, 78, size, Look.HEAD, TileArt.withAlpha(dark, a));
        write(c, title, 42 + in, 74, size, Look.HEAD, TileArt.withAlpha(Look.CREAM, a));
        c.restore();
        c.rotate(-2, 47, 100);
        float w = write(c, state, 47 + in, 107, 19, Typeface.DEFAULT, TileArt.withAlpha(0xFFCFDEDA, a));
        if (accent != null) write(c, accent, 53 + in + w, 107, 19, Look.MEDIUM, TileArt.withAlpha(Look.GOLD, a));
        c.restore();
    }

    private void drawRow(Canvas c, int i, float q) {
        Item it = items.get(i);
        float x = (q - 0.34f - 0.055f * i) / 0.27f, a = clamp(x * 5);
        if (a <= 0) return;
        boolean press = down != null && down.item == it;
        float s = it.on == 0 ? 0 : back(it.on, it == chosen ? 1.6f : 0), l = rowLeft(i), r = rowRight(i), strong = clamp(it.on * 3);
        c.save();
        c.translate(-(1 - back(x, 1.1f)) * 420, rowY(i));
        c.rotate(-2, 0, 25);
        fill.setColor(0xFF000000);
        fill.setAlpha(Math.round(255 * a));
        fill.setShader(new LinearGradient(0, 0, r, 0, TileArt.withAlpha(dark, 0.55f), TileArt.withAlpha(dark, 0.88f), Shader.TileMode.CLAMP));
        slab(-30, 3, r, 47, 16, 0);
        c.drawPath(path, fill);
        fill.setShader(null);
        if (strong > 0) {
            float wide = r + 52 * s + (press ? 8 : 0);
            fill.setColor(TileArt.withAlpha(Look.RED, strong * a));
            slab(-30, 16, wide + 14, 55, 12, 23);
            c.drawPath(path, fill);
            fill.setColor(0xFF000000);
            fill.setAlpha(Math.round(255 * strong * a));
            if (press) fill.setColor(TileArt.withAlpha(0xFFFFF6DF, strong));
            else fill.setShader(new LinearGradient(0, 0, wide, 0, new int[]{0xFFD99A33, 0xFFF2C063, 0xFFF9DA92}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            slab(-30, 0, wide, 50, 18, 0);
            c.drawPath(path, fill);
            fill.setShader(null);
        }
        c.save();
        c.translate(l + 16.5f, 25);
        c.rotate(press ? 5 : -9 * s);
        float k = 0.846f * (1 + 0.32f * s - (press ? 0.14f : 0));
        c.scale(k, k);
        c.translate(-19.5f, -24);
        drawTile(c, a);
        if (a > 0.5f) drawIcon(c, it);
        c.restore();
        float size = W < 1080 ? 30 : 32, tx = l + 48 + 12 * s;
        String name = Look.up(it.name);
        float w = write(c, name, tx, 36.5f, size, Look.HEAD, TileArt.withAlpha(Look.mix(0xFFFFFFFF, Look.INK, strong), a));
        if (it.small != null) {
            float room = r - 20 - (tx + w + 12);
            float full = width(it.small, 18, Typeface.DEFAULT);
            // a long remark gets smaller, and is left out where there is no room for it
            if (room > full * 0.72f) write(c, it.small, tx + w + 12, 33, Math.min(18, 18 * room / full), Typeface.DEFAULT, TileArt.withAlpha(Look.mix(0xFFB9CDC8, 0xFF4A3410, strong), a));
        }
        c.restore();
    }

    /** A plate from the left border; its right end is cut, its upper left corner may start lower. */
    private void slab(float l, float t, float r, float b, float cut, float drop) {
        path.reset();
        path.moveTo(l, t + drop);
        path.lineTo(r - cut, t);
        path.lineTo(r, b);
        path.lineTo(l, b);
        path.close();
    }

    private void drawSound(Canvas c, float q) {
        float[] a = new float[3];
        for (int i = 0; i < 3; i++) a[i] = out((q - 0.6f - 0.05f * i) / 0.3f);
        float dx = -(1 - a[0]) * 40 + in;
        write(c, "Ses", 44 + dx, 434, 20, Look.MEDIUM, TileArt.withAlpha(0xFFFFFFFF, a[0]));
        drawSwitch(c, 44 + dx, 459, a[0]);
        float off = audio.sound() ? 1 : 0.38f;
        dx = -(1 - a[1]) * 40 + in;
        write(c, "Kahvehane", 142 + dx, 423, 19, Look.MEDIUM, TileArt.withAlpha(0xFFFFFFFF, a[1] * off));
        write(c, "uğultusu", 142 + dx, 444, 19, Look.MEDIUM, TileArt.withAlpha(0xFFFFFFFF, a[1] * off));
        drawLevels(c, false, 254 + dx, Math.min(edge(402), edge(452)) - 34, 402, a[1]);
        dx = -(1 - a[2]) * 40 + in;
        write(c, "Müzik", 142 + dx, 490, 19, Look.MEDIUM, TileArt.withAlpha(0xFFFFFFFF, a[2] * off));
        drawLevels(c, true, 254 + dx, edge(460) - 55, 460, a[2]);
    }

    private void drawSmall(Canvas c, float q) {
        float w = smallWidth();
        text.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < small.size(); i++) {
            float a = out((q - 0.6f - 0.04f * i) / 0.3f), x = 40 + in + i * w - (1 - a) * 40;
            boolean press = down != null && down.item == small.get(i);
            fill.setColor(TileArt.withAlpha(press ? 0xFFF2C063 : 0x26FFFFFF, a));
            Look.plate(path, x + 2, 466, x + w - 4, 510, 12);
            c.drawPath(path, fill);
            String s = Look.up(small.get(i).name);
            float size = Math.min(21, 21 * (w - 34) / width(s, 21, Look.HEAD));
            write(c, s, x + w / 2 - 1, 488 + size * 0.36f, size, Look.HEAD, TileArt.withAlpha(press ? Look.INK : 0xFFFFFFFF, a));
        }
        float a = out((q - 0.7f) / 0.3f), l = edge(500) + 40, room = W - l - 24;
        float size = Math.min(17, 17 * room / width(foot, 17, Typeface.DEFAULT));
        write(c, foot, l + room / 2, 514, size, Typeface.DEFAULT, TileArt.withAlpha(0xA6FFFFFF, a));
        text.setTextAlign(Paint.Align.LEFT);
    }

    private final RectF px = new RectF();

    /** O K E Y on four big tiles to the right of the edge. */
    private void drawLogo(Canvas c, float q) {
        float l = edge(250) + 96, r = W - 34, w = Math.min(122, (r - l) / 4.2f), t = (now - born) / 1000f;
        float[] tilt = {-9, 6, -5, 8}, up = {14, -26, 22, -12};
        String[] s = {"O", "K", "E", "Y"};
        c.save();
        c.scale(1 / u, 1 / u);
        fill.setColor(0x14FFFFFF);
        Look.star(path, (l + r) / 2 * u, 262 * u, (r - l) * 0.62f * u, (r - l) * 0.27f * u, 9 + (calm ? 0 : t * 1.5f));
        c.drawPath(path, fill);
        for (int i = 0; i < 4; i++) {
            float a = back((q - 0.3f - 0.07f * i) / 0.4f, 1.3f), sway = calm ? 0 : (float) Math.sin(t * 1.1f + i * 1.7f);
            float cx = l + (r - l) * (i + 0.5f) / 4 + (1 - a) * 420, cy = 256 + up[i] + sway * 5;
            c.save();
            c.rotate(tilt[i] + sway * 1.8f, cx * u, cy * u);
            px.set((cx - w / 2) * u, (cy - w * 0.68f) * u, (cx + w / 2) * u, (cy + w * 0.68f) * u);
            art.faceText(c, px, i, s[i]);
            c.restore();
        }
        c.restore();
    }

    /** Tiles and splinters beside the edge: they fly in, then float; the tiles turn over now and then. */
    private void drawBits(Canvas c, float q) {
        float t = (now - born) / 1000f;
        for (int i = 0; i < BITS.length; i++) {
            if (home && i < 2) continue; // the menu has its big tiles
            float[] b = BITS[i];
            float x = (q - 0.36f - 0.03f * i) / 0.34f, a = back(x, 1.4f), al = clamp(x * 4);
            if (al <= 0) continue;
            float sway = calm ? 0 : (float) Math.sin(t * (1.1f + i * 0.13f) + i * 1.9f), roll = calm ? 0 : (float) Math.cos(t * (0.8f + i * 0.09f) + i);
            boolean tile = i < 2;
            c.save();
            c.translate(edge(b[0]) + b[1] * a + roll * (tile ? 4 : 5), b[0] - (1 - a) * 70 + sway * (tile ? 9 : 7));
            c.rotate((1 - a) * -120 + b[3] + sway * (tile ? 7 : 16));
            float k = 0.3f + 0.7f * a;
            if (tile) {
                long since = now - born + (i == 0 ? TURN_EVERY / 2 : 0), n = since / TURN_EVERY;
                float turn = calm ? 1 : clamp(since % TURN_EVERY / (float) TURN);
                // the turn at the start of each round brings up the next face
                int face = (int) ((n * 2 + i + (turn < 0.5f ? FACES.length - 2 : 0)) % FACES.length);
                float flat = calm || turn >= 1 ? 1 : Math.max(0.05f, Math.abs((float) Math.cos(Math.PI * turn)));
                c.scale(b[2] * k * flat, b[2] * k);
                c.translate(-19.5f, -24);
                fill.setColor(TileArt.withAlpha(0x80000000, al));
                box.set(4, 5, 43, 53);
                c.drawRoundRect(box, 7.5f, 7.5f, fill);
                drawTile(c, al);
                if (al > 0.5f) drawFace(c, FACES[face], FACE_COLORS[face]);
            } else {
                float z = b[2] * k;
                splinter(SHAPES[i - 2], z, 3, 4);
                fill.setColor(TileArt.withAlpha(0x73000000, al));
                c.drawPath(path, fill);
                splinter(SHAPES[i - 2], z, 0, 0);
                fill.setColor(TileArt.withAlpha(SHAPE_COLORS[i - 2], al));
                c.drawPath(path, fill);
            }
            c.restore();
        }
    }

    private void splinter(float[] p, float z, float dx, float dy) {
        path.reset();
        path.moveTo(p[0] * z + dx, p[1] * z + dy);
        path.lineTo(p[2] * z + dx, p[3] * z + dy);
        path.lineTo(p[4] * z + dx, p[5] * z + dy);
        path.close();
    }
}
