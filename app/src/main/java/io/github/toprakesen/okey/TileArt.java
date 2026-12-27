package io.github.toprakesen.okey;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.LruCache;

import io.github.toprakesen.okey.game.Jokers;
import io.github.toprakesen.okey.game.Tile;

/**
 * Draws okey tiles like the real ones: a thick ivory block with bevelled edges and a soft shine, the
 * number and the dot under it engraved and filled with paint. Each tile is painted once per size into
 * a bitmap (blur and gradients are too slow for every frame) and then only copied.
 */
final class TileArt {
    static final int[] INK = {0xFFC9211E, 0xFFE08600, 0xFF1759B8, 0xFF1D1F23};
    static final int GOLD = 0xFFE8B04B;
    private static final int GREEN = 0xFF1F7A45;

    /** Index into Themes.TILES, for every tile in the app. */
    static int style;
    /** Per style: paint of the numbers (black is light grey on dark tiles), three shades of the face, three of the side. */
    private static final int[][] INKS = {INK, {0xFFC9211E, 0xFFE08600, 0xFF1759B8, 0xFF1D1F23}, {0xFFFF6F61, 0xFFFFC043, 0xFF6DB3FF, 0xFFE6E8EA}};
    private static final int[][] FACE = {{0xFFFFFDF5, 0xFFF8F0DC, 0xFFEBDDBD}, {0xFFFFFFFF, 0xFFF7F9FB, 0xFFE3E8ED}, {0xFF4C545E, 0xFF3B424B, 0xFF2C323A}};
    private static final int[][] SIDE = {{0xFFE9DCBC, 0xFFCDB98C, 0xFF9A8354}, {0xFFDDE3E9, 0xFFB9C2CB, 0xFF87929D}, {0xFF2C323A, 0xFF1F242A, 0xFF12151A}};

    /** Themes.TILES: every theme has tiles of its own (Art). */
    static final int THEMED = 3;
    /** Whose tiles; -1 = of the theme in use. */
    int theme = -1;
    /** The next tile gets the edge of the okey (only THEMED). */
    boolean rim;
    boolean themed() { return style == THEMED; }
    private int whose() { return theme >= 0 ? theme : Look.skin; }

    /** Larger numbers without the dot, easier to read. */
    boolean big;
    /** For tiles in flight, whose size changes every frame: reuse a few sizes instead of painting each. */
    boolean moving;
    /** Pixels per unit of the canvas, so that the kept pictures are as fine as the screen. */
    float zoom = 1;

    private static final float PAD = 0.14f; // room for the shadow around the tile, in tile widths
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(32 << 20) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };

    private final Paint copy = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r2 = new RectF();

    TileArt() { ring.setStyle(Paint.Style.STROKE); }

    /** A face-up tile. glow: gold rim (okey); selected: blue rim. */
    void face(Canvas c, RectF r, Tile t, Jokers j, boolean glow, boolean selected, float alpha) {
        if (t.fake) faceOf(c, r, -1, 0, glow, selected, alpha);
        else faceOf(c, r, t.color, t.num, glow, selected, alpha);
    }

    void faceOf(Canvas c, RectF r, int color, int number, boolean glow, boolean selected, float alpha) {
        rim = glow;
        stamp(c, r, color < 0 ? "*" : Integer.toString(number), color, alpha);
        rim = false;
        float w = r.width(), depth = depth(r.height()), rad = w * 0.15f;
        int a = (int) (alpha * 255);
        if (glow && !themed()) {
            ring.setColor(GOLD);
            ring.setAlpha(a);
            ring.setStrokeWidth(w * 0.07f);
            r2.set(r.left + w * 0.035f, r.top + w * 0.035f, r.right - w * 0.035f, r.bottom - depth - w * 0.02f);
            c.drawRoundRect(r2, rad, rad, ring);
        }
        if (selected) selectRing(c, r, a);
    }

    private void selectRing(Canvas c, RectF r, int alpha) {
        float w = r.width();
        ring.setColor(0xFF3FD0F0);
        ring.setAlpha(alpha);
        ring.setStrokeWidth(w * 0.09f);
        drawEdge(c, r, 0);
    }

    private final Path edge = new Path();
    /** The outline of a tile, o further out. */
    private void drawEdge(Canvas c, RectF r, float o) {
        if (themed()) {
            Art.edge(edge, r.left, r.top, r.width(), r.height(), whose(), o);
            c.drawPath(edge, ring);
            return;
        }
        float rad = r.width() * 0.15f + Math.max(0, o);
        c.drawRoundRect(r.left - o, r.top - o, r.right + o, r.bottom + o, rad, rad, ring);
    }

    /** The okey turned over on the rack. */
    void turned(Canvas c, RectF r, boolean selected) {
        back(c, r, 1f);
        if (selected) selectRing(c, r, 255);
    }

    /** A tile with any short text instead of a number (menu logo). */
    void faceText(Canvas c, RectF r, int color, String s) { stamp(c, r, s, color, 1f); }

    /** A face-down tile: plain ivory, like a real one. */
    void back(Canvas c, RectF r, float alpha) { stamp(c, r, "", 0, alpha); }

    // ------------------------------------------------------------------ painting

    private static float depth(float h) { return h * 0.085f; }

    void stamp(Canvas c, RectF r, String label, int color, float alpha) {
        int w = Math.max(8, Math.round(r.width() * zoom));
        if (moving) w = (w + 39) / 40 * 40;
        int h = Math.round(w * r.height() / r.width());
        boolean large = big && !label.isEmpty() && Character.isDigit(label.charAt(0));
        String key = label + '/' + color + '/' + (themed() ? THEMED + whose() * 2 + (rim ? 1 : 0) : style) + '/' + large + '/' + w + 'x' + h;
        Bitmap b = CACHE.get(key);
        if (b == null) {
            if (themed()) {
                float pad = w * PAD;
                b = Bitmap.createBitmap(Math.round(w + pad * 2), Math.round(h + pad * 2), Bitmap.Config.ARGB_8888);
                Canvas on = new Canvas(b);
                on.translate(pad, pad);
                Art.tile(on, w, whose(), label, color, large, rim);
            } else b = paint(w, h, label, color, large, style >= 0 && style < FACE.length ? style : 0);
            CACHE.put(key, b);
        }
        float pad = r.width() * PAD;
        r2.set(r.left - pad, r.top - pad, r.right + pad, r.bottom + pad);
        copy.setAlpha((int) (alpha * 255));
        c.drawBitmap(b, null, r2, copy);
    }

    private static Bitmap paint(int w, int h, String label, int color, boolean large, int style) {
        boolean dark = style == 2;
        int[] ink = INKS[style];
        float pad = w * PAD, depth = depth(h), rad = w * 0.15f;
        Bitmap b = Bitmap.createBitmap(Math.round(w + pad * 2), Math.round(h + pad * 2), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.translate(pad, pad);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF r = new RectF();

        // soft shadow on the table
        p.setColor(0x80000000);
        p.setMaskFilter(new BlurMaskFilter(w * 0.055f, BlurMaskFilter.Blur.NORMAL));
        r.set(w * 0.03f, h * 0.06f, w * 1.02f, h + w * 0.045f);
        c.drawRoundRect(r, rad, rad, p);
        p.setMaskFilter(null);
        p.setColor(0xFF000000); // opaque again: the gradients below take their alpha from it

        // the block: its lower side shows how thick it is
        p.setShader(new LinearGradient(0, h - depth * 2.2f, 0, h, SIDE[style], new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        r.set(0, 0, w, h);
        c.drawRoundRect(r, rad, rad, p);

        // the face, lit from the upper left
        float fh = h - depth;
        RectF face = new RectF(0, 0, w, fh);
        p.setShader(new LinearGradient(0, 0, w * 0.7f, fh, FACE[style], new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(face, rad, rad, p);

        // slightly hollow middle, then a shine over the top
        Path clip = new Path();
        clip.addRoundRect(face, rad, rad, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        p.setShader(new RadialGradient(w * 0.5f, fh * 0.52f, fh * 0.62f, new int[]{0x14A08040, 0x0AA08040, 0x00A08040}, new float[]{0f, 0.7f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(face, p);
        p.setShader(new LinearGradient(0, 0, 0, fh * 0.42f, dark ? 0x26FFFFFF : 0x73FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        r.set(-w * 0.35f, -fh * 0.42f, w * 1.15f, fh * 0.4f);
        c.drawOval(r, p);
        c.restore();

        // bevel: light on the upper left edge, shade on the lower right
        float bw = Math.max(1f, w * 0.032f);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(bw);
        p.setShader(new LinearGradient(0, 0, w, fh, dark ? new int[]{0x59FFFFFF, 0x14FFFFFF, 0x80000000} : style == 1 ? new int[]{0xF2FFFFFF, 0x33FFFFFF, 0x59607080} : new int[]{0xF2FFFFFF, 0x33FFFFFF, 0x59806438}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        r.set(bw / 2, bw / 2, w - bw / 2, fh - bw / 2);
        c.drawRoundRect(r, rad - bw / 2, rad - bw / 2, p);

        if (label.equals("*")) {
            // false joker: a star in a ring
            float cx = w / 2f, cy = fh * 0.48f, sr = w * 0.35f;
            int green = dark ? 0xFF63D592 : GREEN;
            engrave(c, ringPath(cx, cy, sr, sr * 0.88f), green, w, dark);
            engrave(c, star(cx, cy, sr * 0.72f), green, w, dark);
        } else if (!label.trim().isEmpty()) {
            Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
            t.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            t.setTextSize(h);
            Path g = new Path();
            t.getTextPath(label, 0, label.length(), 0, 0, g);
            RectF gb = new RectF();
            g.computeBounds(gb, true);
            // same height for every number; two digits are squeezed to fit the tile
            float gh = fh * (large ? 0.6f : 0.42f), k = gh / (h * 0.711f), kx = Math.min(k, w * (large ? 0.82f : 0.7f) / gb.width());
            float cy = fh * (large ? 0.5f : 0.36f);
            android.graphics.Matrix m = new android.graphics.Matrix();
            m.setTranslate(-gb.centerX(), h * 0.711f / 2);
            m.postScale(kx, k);
            m.postTranslate(w / 2f, cy);
            g.transform(m);
            engrave(c, g, ink[color], w, dark);
            if (!large) {
                float my = fh * 0.79f;
                Path mark = new Path();
                mark.addCircle(w / 2f, my, w * 0.115f, Path.Direction.CW);
                engrave(c, mark, ink[color], w, dark);
            }
        }
        return b;
    }

    /** A groove filled with paint: light catches its lower lip, its upper wall throws a shadow on the ink. */
    private static void engrave(Canvas c, Path shape, int ink, float w, boolean dark) {
        float off = Math.max(0.7f, w * 0.014f);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL_AND_STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(w * 0.012f);
        Path moved = new Path();
        shape.offset(off * 0.8f, off * 1.1f, moved);
        p.setColor(dark ? 0x33FFFFFF : 0xE6FFFFFF);
        c.drawPath(moved, p);
        int layer = c.saveLayer(null, null);
        p.setColor(Color.rgb(Color.red(ink) * 45 / 100, Color.green(ink) * 45 / 100, Color.blue(ink) * 45 / 100));
        c.drawPath(shape, p);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
        shape.offset(off * 0.7f, off, moved);
        p.setColor(ink);
        c.drawPath(moved, p);
        c.restoreToCount(layer);
    }

    private static Path ringPath(float cx, float cy, float outer, float inner) {
        Path p = new Path();
        p.addCircle(cx, cy, outer, Path.Direction.CW);
        p.addCircle(cx, cy, inner, Path.Direction.CCW); // the other way round: a hole
        return p;
    }

    private static Path star(float cx, float cy, float rad) {
        Path star = new Path();
        for (int i = 0; i < 10; i++) {
            double ang = -Math.PI / 2 + i * Math.PI / 5;
            float rr = i % 2 == 0 ? rad : rad * 0.45f;
            float x = cx + (float) Math.cos(ang) * rr, y = cy + (float) Math.sin(ang) * rr;
            if (i == 0) star.moveTo(x, y); else star.lineTo(x, y);
        }
        star.close();
        return star;
    }
    /** Fits a meld on the table (işlek): a glowing green rim and a small tab with an arrow towards the table; gold when it takes an okey. */
    void islekMark(Canvas c, RectF r, float pulse, boolean okey) {
        float w = r.width();
        ring.setColor(okey ? 0xFFFFC234 : 0xFF4FD37A);
        for (int i = 3; i >= 1; i--) {
            ring.setAlpha((int) ((26 + 26 * pulse) * (4 - i) / 2f));
            ring.setStrokeWidth(w * 0.05f * i);
            drawEdge(c, r, w * 0.02f * i);
        }
        ring.setAlpha(255);
        ring.setStrokeWidth(w * 0.045f);
        drawEdge(c, r, -w * 0.01f);
        // the tab sits on the top edge
        float tw = w * 0.21f, th = w * 0.115f, cx = r.centerX(), cy = r.top + w * 0.01f;
        dot.setColor(okey ? 0xFFB0720C : 0xFF1E8A48);
        dot.setAlpha(255);
        r2.set(cx - tw, cy - th, cx + tw, cy + th);
        c.drawRoundRect(r2, th, th, dot);
        ring.setStrokeWidth(w * 0.025f);
        c.drawRoundRect(r2, th, th, ring);
        ring.setColor(0xFFFFFFFF);
        ring.setStrokeWidth(w * 0.042f);
        ring.setStrokeCap(Paint.Cap.ROUND);
        float a = th * 0.62f;
        c.drawLine(cx - a, cy + a * 0.5f, cx, cy - a * 0.5f, ring);
        c.drawLine(cx, cy - a * 0.5f, cx + a, cy + a * 0.5f, ring);
        ring.setStrokeCap(Paint.Cap.BUTT);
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
