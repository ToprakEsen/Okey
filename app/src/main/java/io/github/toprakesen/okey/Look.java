package io.github.toprakesen.okey;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

import java.util.Locale;

/** The two interfaces of the app: Keçe (calm, round) and Karma (slanted slabs, bold narrow type), and what they are drawn with. */
final class Look {
    static final String[] NAMES = {"Keçe", "Karma"};
    /** Which one is used; chosen in the settings. */
    static boolean karma;

    static final Typeface HEAD = Typeface.create("sans-serif-condensed", Typeface.BOLD);
    static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    static final int CREAM = 0xFFFFFAEC, RED = 0xFFC62A22, INK = 0xFF1C1408, GOLD = 0xFFF4C872;
    static final int GOLD_TOP = 0xFFF9DA92, GOLD_LOW = 0xFFDFA23E;
    private static final Locale TR = new Locale("tr");

    private Look() { }

    /** Capitals, the Turkish way (i becomes İ). */
    static String up(String s) { return s.toUpperCase(TR); }

    /** Capitals in Karma only. */
    static String key(String s) { return karma ? up(s) : s; }

    static int mix(int a, int b, float k) {
        int out = 0;
        for (int sh = 0; sh < 32; sh += 8) {
            int x = a >>> sh & 255, y = b >>> sh & 255;
            out |= Math.round(x + (y - x) * k) << sh;
        }
        return out;
    }

    /** Matte cloth of a panel in the colour of the table: top, middle, bottom. */
    static int[] cloth(int theme) {
        int[] f = Themes.felt(theme);
        return new int[]{mix(f[0], 0xFF000000, 0.12f), mix(f[1], 0xFF000000, 0.07f), f[2]};
    }

    static int dark(int theme) { return mix(Themes.felt(theme)[2], 0xFF000000, 0.35f); }

    /** A leaning plate: both ends cut at the same slant. */
    static void plate(Path p, float l, float t, float r, float b, float lean) {
        p.reset();
        p.moveTo(l + lean, t);
        p.lineTo(r, t);
        p.lineTo(r - lean, b);
        p.lineTo(l, b);
        p.close();
    }

    static void star(Path p, float cx, float cy, float outer, float inner, float turn) {
        p.reset();
        for (int i = 0; i < 10; i++) {
            double a = Math.toRadians(i * 36 - 90 + turn);
            float k = i % 2 == 0 ? outer : inner, x = cx + k * (float) Math.cos(a), y = cy + k * (float) Math.sin(a);
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
    }

    /** Karma: background of keys, cards and rows. A red plate may lie under it, shifted. */
    static final class Slab extends Drawable {
        private final int top, bottom, stroke, under;
        private final float lean, shift, line;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private int alpha = 255;

        /** lean: how far the ends are cut, px; shift: how far the plate below sticks out (0 = none). */
        Slab(int top, int bottom, float lean, int under, float shift, int stroke, float line) {
            this.top = top;
            this.bottom = bottom;
            this.lean = lean;
            this.under = under;
            this.shift = shift;
            this.stroke = stroke;
            this.line = line;
        }

        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            float cut = Math.min(lean, b.height() * 0.6f);
            if (shift > 0) {
                p.setShader(null);
                p.setColor(under);
                p.setAlpha(alpha);
                plate(path, b.left + shift, b.top + shift, b.right, b.bottom, cut);
                c.drawPath(path, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF000000);
            p.setAlpha(alpha);
            p.setShader(new LinearGradient(0, b.top, 0, b.bottom, top, bottom, Shader.TileMode.CLAMP));
            plate(path, b.left, b.top, b.right - shift, b.bottom - shift, cut);
            c.drawPath(path, p);
            p.setShader(null);
            if (stroke != 0) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(line);
                p.setColor(stroke);
                c.drawPath(path, p);
                p.setStyle(Paint.Style.FILL);
            }
        }

        @Override public void setAlpha(int a) { alpha = a; invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Karma: one of several choices; the chosen one stands on a thick gold line. */
    static final class Under extends Drawable {
        private final boolean on;
        private final float dp;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();

        Under(boolean on, float dp) { this.on = on; this.dp = dp; }

        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            p.setColor(0x33FFFFFF);
            c.drawRect(b.left, b.bottom - dp * 3, b.right, b.bottom - dp * 1.6f, p);
            if (!on) return;
            p.setColor(0xFFF2C063);
            r.set(b.left, b.bottom - dp * 4, b.right, b.bottom - dp * 0.6f);
            c.drawRoundRect(r, dp * 2, dp * 2, p);
        }

        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /**
     * A card of matte cloth. Keçe: round, with two fine gold lines. Karma: cut corners and a gold and
     * a red stripe down its slanted left side.
     */
    static final class Sheet extends Drawable {
        private final int[] cloth;
        private final float dp;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF r = new RectF();

        Sheet(int theme, float dp) { cloth = cloth(theme); this.dp = dp; }

        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            p.setStyle(Paint.Style.FILL);
            Shader s = new LinearGradient(0, b.top, 0, b.bottom, cloth, null, Shader.TileMode.CLAMP);
            if (karma) {
                float lean = dp * 16;
                p.setColor(RED);
                plate(path, b.left, b.top, b.left + lean + dp * 20, b.bottom, lean);
                c.drawPath(path, p);
                p.setColor(0xFFE8B04B);
                plate(path, b.left + dp * 5, b.top, b.left + lean + dp * 20, b.bottom, lean);
                c.drawPath(path, p);
                p.setColor(0xFF000000);
                p.setShader(s);
                plate(path, b.left + dp * 11, b.top, b.right, b.bottom, lean);
                c.drawPath(path, p);
                p.setShader(null);
                return;
            }
            r.set(b);
            p.setColor(0xFF000000);
            p.setShader(s);
            c.drawRoundRect(r, dp * 24, dp * 24, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp * 1.4f);
            p.setColor(0xB3E8B04B);
            r.inset(dp * 0.7f, dp * 0.7f);
            c.drawRoundRect(r, dp * 23.3f, dp * 23.3f, p);
            p.setStrokeWidth(dp * 0.6f);
            p.setColor(0x59E8B04B);
            r.inset(dp * 4, dp * 4);
            c.drawRoundRect(r, dp * 19.3f, dp * 19.3f, p);
        }

        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
