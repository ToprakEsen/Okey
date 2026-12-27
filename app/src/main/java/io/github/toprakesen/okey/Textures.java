package io.github.toprakesen.okey;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.Random;

/** Cloth, wood grain, the table's wooden edge and the rack. Slow to paint: draw them once into a bitmap. */
final class Textures {
    private static Bitmap weave;

    private Textures() { }

    /** The table top: cloth, or planks for the wooden theme. */
    static void table(Canvas c, float w, float h, int theme) {
        Paint p = new Paint();
        p.setShader(new RadialGradient(w / 2, h * 0.42f, Math.max(w, h) * 0.75f, Themes.felt(theme), new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        if (Themes.wooden(theme)) {
            int planks = 6;
            for (int i = 0; i < planks; i++) {
                RectF r = new RectF(0, h * i / planks, w, h * (i + 1) / planks);
                grain(c, r, 40 + i, 0.7f);
                p.setShader(null);
                p.setColor(0x33000000);
                c.drawRect(0, r.bottom - h * 0.002f, w, r.bottom, p);
            }
            return;
        }
        p.setShader(new BitmapShader(weave(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
        c.drawRect(0, 0, w, h, p);
    }

    /** Fine crossed threads with some noise, repeated over the cloth. */
    private static synchronized Bitmap weave() {
        if (weave != null) return weave;
        int n = 128;
        int[] px = new int[n * n];
        Random rnd = new Random(7);
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++) {
                int v = ((x + y) % 4 < 2 ? 5 : -5) + (((x - y) & 7) == 0 ? -4 : 0) + rnd.nextInt(19) - 9;
                px[y * n + x] = (Math.min(255, Math.abs(v) * 2) << 24) | (v > 0 ? 0xFFFFFF : 0);
            }
        weave = Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888);
        return weave;
    }

    /** The wooden edge around the table, with its shadow on the cloth. */
    static void frame(Canvas c, float w, float h, int rack) {
        float e = h * 0.0085f, rad = h * 0.03f;
        RectF in = new RectF(e, e, w - e, h - e);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(e * 2.4f);
        p.setColor(0x99000000);
        p.setMaskFilter(new BlurMaskFilter(e * 1.6f, BlurMaskFilter.Blur.NORMAL));
        c.drawRoundRect(in, rad, rad, p);
        Path edge = new Path();
        edge.setFillType(Path.FillType.EVEN_ODD);
        edge.addRect(0, 0, w, h, Path.Direction.CW);
        edge.addRoundRect(in, rad, rad, Path.Direction.CW);
        int[] col = Themes.rack(rack);
        p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, w, h, new int[]{col[0], col[1], col[0]}, null, Shader.TileMode.CLAMP));
        c.drawPath(edge, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, e * 0.16f));
        p.setColor(0x59FFE2B0);
        c.drawRoundRect(in, rad, rad, p);
    }

    /** Long, nearly parallel lines that bend together, dark and light. */
    static void grain(Canvas c, RectF r, long seed, float strength) {
        Random rnd = new Random(seed);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        float h = r.height(), w = r.width(), phase = rnd.nextFloat() * 6;
        int lines = Math.max(10, Math.round(h / 4.5f));
        c.save();
        c.clipRect(r);
        for (int i = 0; i < lines; i++) {
            float y = r.top + h * (i + rnd.nextFloat()) / lines;
            boolean light = rnd.nextInt(4) == 0;
            int a = (int) ((light ? 10 + rnd.nextInt(16) : 14 + rnd.nextInt(38)) * strength);
            p.setColor((a << 24) | (light ? 0xFFE0B0 : 0x1E0D02));
            p.setStrokeWidth(Math.max(0.8f, h * (0.003f + rnd.nextFloat() * 0.009f)));
            Path path = new Path();
            float rel = (y - r.top) / h, x0 = r.left + (rnd.nextInt(3) == 0 ? rnd.nextFloat() * w * 0.7f : 0);
            float x1 = rnd.nextInt(3) == 0 ? x0 + (r.right - x0) * (0.3f + rnd.nextFloat() * 0.6f) : r.right;
            for (int k = 0; k <= 24; k++) {
                float x = x0 + (x1 - x0) * k / 24, u = (x - r.left) / w;
                float yy = y + h * 0.035f * (float) (Math.sin(u * 7 + phase + rel * 2) + 0.5 * Math.sin(u * 17 + phase * 2 + rel * 3));
                if (k == 0) path.moveTo(x, yy); else path.lineTo(x, yy);
            }
            c.drawPath(path, p);
        }
        c.restore();
    }

    /** The rack: a grained board with a shelf under each row (shelves: their upper edges). */
    static void rack(Canvas c, RectF r, float rad, int rack, float shelfH, float... shelves) {
        int[] col = Themes.rack(rack);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xA6000000);
        p.setMaskFilter(new BlurMaskFilter(Math.max(1f, r.height() * 0.035f), BlurMaskFilter.Blur.NORMAL));
        RectF s = new RectF(r);
        s.offset(0, r.height() * 0.015f);
        c.drawRoundRect(s, rad, rad, p);
        p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, new int[]{col[0], col[1], col[2]}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, p);
        p.setShader(null);
        Path clip = new Path();
        clip.addRoundRect(r, rad, rad, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        grain(c, r, 11, 1f);
        for (float y : shelves) {
            // the tiles' own shade on the board, the slot they stand in, and the lit lip in front of it
            p.setShader(new LinearGradient(0, y - shelfH * 3, 0, y, 0x00000000, 0x4D000000, Shader.TileMode.CLAMP));
            c.drawRect(r.left, y - shelfH * 3, r.right, y, p);
            p.setShader(new LinearGradient(0, y, 0, y + shelfH, 0xB3000000, 0x59000000, Shader.TileMode.CLAMP));
            c.drawRect(r.left, y, r.right, y + shelfH, p);
            p.setShader(null);
            p.setColor(0x59FFE2B0);
            c.drawRect(r.left, y + shelfH, r.right, y + shelfH * 1.3f, p);
        }
        c.restore();
        p.setStyle(Paint.Style.STROKE);
        float line = Math.max(1f, r.height() * 0.008f);
        p.setStrokeWidth(line);
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, new int[]{0x8CFFE8C0, 0x26FFE8C0, 0x73000000}, null, Shader.TileMode.CLAMP));
        s.set(r.left + line / 2, r.top + line / 2, r.right - line / 2, r.bottom - line / 2);
        c.drawRoundRect(s, rad, rad, p);
    }

    private static Bitmap felt;

    /** Short fibres of the cloth, light and dark. */
    static synchronized Bitmap grain() {
        if (felt != null) return felt;
        int n = 256;
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStrokeWidth(1.6f);
        Random r = new Random(7);
        for (int i = 0; i < 2600; i++) {
            p.setColor(r.nextBoolean() ? Math.round(r.nextFloat() * 19) << 24 | 0xD8F0E8 : Math.round(r.nextFloat() * 33) << 24);
            double a = r.nextFloat() * Math.PI * 2;
            float x = r.nextFloat() * n, y = r.nextFloat() * n, l = 3 + r.nextFloat() * 6, dx = (float) Math.cos(a) * l, dy = (float) Math.sin(a) * l;
            for (int ox = -n; ox <= n; ox += n) for (int oy = -n; oy <= n; oy += n) c.drawLine(x + ox, y + oy, x + ox + dx, y + oy + dy, p);
        }
        return felt = b;
    }

    // how things move: x from 0 to 1

    static float clamp(float x) { return Math.max(0, Math.min(1, x)); }

    static float out(float x) { x = 1 - clamp(x); return 1 - x * x * x; }

    static float back(float x, float k) { x = clamp(x) - 1; return 1 + (k + 1) * x * x * x + k * x * x; }
}
