package io.github.toprakesen.okey;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * What the themes are drawn with. Everything lies on a stage of 1200 by 540 units; S turns units into
 * pixels. There is one current shape (p): rr, poly, circ and the like set it, fill and stroke use it.
 */
class Ink {
    static final int W = 1200, H = 540;
    /** Where text stands: from its left end, centred, up to its right end. */
    static final int LEFT = 0, MID = 1, RIGHT = 2;
    static final Locale TR = new Locale("tr");
    static final int WHITE = 0xFFFFFFFF, GOLD = 0xFFE8B04B;
    /** Paint of the numbers: red, yellow, blue, black. */
    static final int[] INK = {0xFFC9201C, 0xFFE08A00, 0xFF1659BD, 0xFF1D1F22};

    static final Typeface SANS = Typeface.DEFAULT, MED = Typeface.create("sans-serif-medium", Typeface.NORMAL),
            BOLD = Typeface.create(Typeface.DEFAULT, Typeface.BOLD), COND = Typeface.create("sans-serif-condensed", Typeface.BOLD),
            SERIF = Typeface.create(Typeface.SERIF, Typeface.BOLD);
    /** Handwriting, and thick poster letters; both come with the app. */
    static Typeface HAND = SERIF, FAT = COND;

    static void fonts(Context c) {
        if (FAT != COND) return;
        HAND = c.getResources().getFont(R.font.patrick_hand);
        FAT = c.getResources().getFont(R.font.anton);
    }

    Canvas g;
    float S = 1;
    /** Seconds. still: nothing moves (animations are switched off in Android). */
    double now;
    boolean still;
    /** What can be seen, in units: more than the stage when the screen has another shape. */
    float x0, y0, x1 = W, y1 = H;

    /** Opacity of everything drawn; save and restore keep it too. */
    float ga = 1;
    private final float[] kept = new float[64];
    private int depth;

    final Path p = new Path();
    final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG), sp = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    final Paint bp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    final RectF q = new RectF();
    final TileArt art = new TileArt();
    final AvatarArt faces = new AvatarArt();
    /** Who sits at the table, and the human's face. */
    String[] name = {"Sen", "", "", ""};
    int avatar;

    Ink() {
        sp.setStyle(Paint.Style.STROKE);
        sp.setStrokeCap(Paint.Cap.ROUND);
        sp.setStrokeJoin(Paint.Join.ROUND);
    }

    // ------------------------------------------------------------------ numbers and colours

    static double cl(double x) { return x < 0 ? 0 : x > 1 ? 1 : x; }
    static double out(double x) { x = 1 - cl(x); return 1 - x * x * x; }
    static double io(double x) { x = cl(x); return x * x * (3 - 2 * x); }
    static double mix(double a, double b, double k) { return a + (b - a) * k; }
    static String up(String s) { return s.toUpperCase(TR); }

    static int rgba(int r, int g, int b, double a) { return (int) Math.round(255 * cl(a)) << 24 | r << 16 | g << 8 | b; }
    static int white(double a) { return rgba(255, 255, 255, a); }
    static int black(double a) { return (int) Math.round(255 * cl(a)) << 24; }
    /** A colour with another opacity. */
    static int at(int c, double a) { return c & 0xFFFFFF | (int) Math.round(255 * cl(a)) << 24; }
    private int seen(int c) { return ga >= 1 ? c : c & 0xFFFFFF | Math.round((c >>> 24) * Math.max(0, ga)) << 24; }

    /** The same "random" numbers every time. */
    static final class Rnd {
        private long r;
        Rnd(long seed) { r = seed; }
        double n() { r = r * 16807 % 2147483647; return r / 2147483647.0; }
    }

    // ------------------------------------------------------------------ canvas

    /** From here on the stage lies in the middle of a screen (or picture) of w by h pixels. */
    void begin(Canvas c, float w, float h) {
        g = c;
        S = Math.min(w / W, h / H);
        x0 = -(w / S - W) / 2;
        y0 = -(h / S - H) / 2;
        x1 = W - x0;
        y1 = H - y0;
        ga = 1;
        depth = 0;
        c.scale(S, S);
        c.translate(-x0, -y0);
    }

    void save() { g.save(); kept[Math.min(depth++, 63)] = ga; }
    void restore() { g.restore(); ga = kept[Math.min(--depth, 63)]; }
    void move(double x, double y) { g.translate((float) x, (float) y); }
    /** Clockwise, radians. */
    void turn(double a) { g.rotate((float) Math.toDegrees(a)); }
    void zoom(double x, double y) { g.scale((float) x, (float) y); }
    /** Leans to the right. */
    void lean(double k) { g.skew((float) -k, 0); }
    void clip() { g.clipPath(p); }

    // ------------------------------------------------------------------ shapes

    void m(double x, double y) { p.moveTo((float) x, (float) y); }
    void l(double x, double y) { p.lineTo((float) x, (float) y); }
    void b(double a, double b, double c, double d, double e, double f) { p.cubicTo((float) a, (float) b, (float) c, (float) d, (float) e, (float) f); }
    void qd(double a, double b, double c, double d) { p.quadTo((float) a, (float) b, (float) c, (float) d); }

    void rr(double x, double y, double w, double h, double r) {
        p.rewind();
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        p.addRoundRect((float) x, (float) y, (float) (x + w), (float) (y + h), (float) r, (float) r, Path.Direction.CW);
    }

    void circ(double x, double y, double r) { p.rewind(); p.addCircle((float) x, (float) y, (float) Math.max(0, r), Path.Direction.CW); }
    void oval(double x, double y, double rx, double ry) { p.rewind(); p.addOval((float) (x - rx), (float) (y - ry), (float) (x + rx), (float) (y + ry), Path.Direction.CW); }

    /** Part of a circle, from a0 to a1 (radians, clockwise). */
    void arc(double x, double y, double r, double a0, double a1) {
        p.rewind();
        p.addArc((float) (x - r), (float) (y - r), (float) (x + r), (float) (y + r), (float) Math.toDegrees(a0), (float) Math.toDegrees(a1 - a0));
    }

    void poly(double... v) {
        p.rewind();
        for (int i = 0; i < v.length; i += 2) if (i == 0) m(v[0], v[1]); else l(v[i], v[i + 1]);
        p.close();
    }

    void para(double x, double y, double w, double h, double k) { poly(x, y, x + w - k, y, x + w, y + h, x + k, y + h); }
    void star(double x, double y, double r) { star(x, y, r, .42, 0, 5); }
    void star(double x, double y, double r, double k, double rot, int n) {
        p.rewind();
        for (int i = 0; i < n * 2; i++) {
            double a = i * Math.PI / n - Math.PI / 2 + rot, d = i % 2 == 1 ? r * k : r;
            if (i == 0) m(x + d * Math.cos(a), y + d * Math.sin(a)); else l(x + d * Math.cos(a), y + d * Math.sin(a));
        }
        p.close();
    }

    private static final Map<String, Path> OUTLINES = new HashMap<>();
    /** The current shape from the path language of SVG. */
    void svg(String s) {
        Path o = OUTLINES.get(s);
        if (o == null) OUTLINES.put(s, o = Art.shape(s));
        p.set(o);
    }

    private static final String DIGITS = "0123456789OKEY";
    private static final String[] SEGMENTS = {"abcdef", "bc", "abged", "abgcd", "fgbc", "afgcd", "afgedc", "abc", "abcdefg", "abcdfg", "abcdef", "efk", "afged", "fgbcd"};

    /** A number of seven wide bars as the current shape, h high and at most max wide; false: not a number. */
    boolean bars(String s, double cx, double cy, double h, double max) {
        double wide = -15;
        for (char c : s.toCharArray()) { if (DIGITS.indexOf(c) < 0) return false; wide += c == '1' ? 39 : 75; }
        double v = h / 100, u = Math.min(v, max / wide), x = -wide / 2, t = 22, e = 1.2, k = t * .36, m = t / 2;
        p.rewind();
        for (char c : s.toCharArray()) {
            String on = SEGMENTS[DIGITS.indexOf(c)];
            double a = x, b = x + (c == '1' ? 24 : 60);
            boolean mid = on.indexOf('g') >= 0;
            double top = c == '1' || c == '4' || c == 'Y' || c == 'K' ? 0 : k + e, low = c == '1' || c == '4' || c == '7' || c == 'K' ? 100 : 100 - k - e;
            for (char q : on.toCharArray()) switch (q) {
                case 'a': bar(cx, cy, u, v, a + k + e, 0, b - k - e, 0, b - e * .4, k, b - t - e, t, a + t + e, t, a + e * .4, k); break;
                case 'd': bar(cx, cy, u, v, a + k + e, 100, b - k - e, 100, b - e * .4, 100 - k, b - t - e, 100 - t, a + t + e, 100 - t, a + e * .4, 100 - k); break;
                case 'g': bar(cx, cy, u, v, a + m + e, 50, a + t + e, 50 - m * .94, b - t - e, 50 - m * .94, b - m - e, 50, b - t - e, 50 + m * .94, a + t + e, 50 + m * .94); break;
                case 'k':
                    bar(cx, cy, u, v, b - 20, 0, b + 4, 0, a + t + 22, 50, a + t + e, 50);
                    bar(cx, cy, u, v, a + t + e, 50, a + t + 22, 50, b + 4, 100, b - 20, 100);
                    break;
                default:
                    int d = q == 'f' || q == 'e' ? 1 : -1;
                    double o = d > 0 ? a : b;
                    if (q == 'f' || q == 'b') bar(cx, cy, u, v, o, top, o + d * t, top > 0 ? t + e : 0, o + d * t, mid ? 50 - m - e : 50 - e, o + d * m * .9, 50 - e, o, 50 - e);
                    else bar(cx, cy, u, v, o, low, o + d * t, low < 100 ? 100 - t - e : 100, o + d * t, mid ? 50 + m + e : 50 + e, o + d * m * .9, 50 + e, o, 50 + e);
            }
            x = b + 15;
        }
        return true;
    }
    private void bar(double cx, double cy, double u, double v, double... a) {
        for (int i = 0; i < a.length; i += 2) if (i == 0) m(cx + a[0] * u, cy + (a[1] - 50) * v); else l(cx + a[i] * u, cy + (a[i + 1] - 50) * v);
        p.close();
    }

    // ------------------------------------------------------------------ paint

    void fill(int c) { fp.setShader(null); fp.setColor(seen(c)); g.drawPath(p, fp); }
    void fill(Shader s) { fp.setColor(seen(0xFF000000)); fp.setShader(s); g.drawPath(p, fp); fp.setShader(null); }
    void stroke(int c, double w) { sp.setShader(null); sp.setColor(seen(c)); sp.setStrokeWidth((float) w); g.drawPath(p, sp); }
    void stroke(Shader s, double w) { sp.setColor(seen(0xFF000000)); sp.setShader(s); sp.setStrokeWidth((float) w); g.drawPath(p, sp); sp.setShader(null); }

    void box(double x, double y, double w, double h, int c) { fp.setShader(null); fp.setColor(seen(c)); g.drawRect((float) x, (float) y, (float) (x + w), (float) (y + h), fp); }
    void box(double x, double y, double w, double h, Shader s) { fp.setColor(seen(0xFF000000)); fp.setShader(s); g.drawRect((float) x, (float) y, (float) (x + w), (float) (y + h), fp); fp.setShader(null); }
    void dot(double x, double y, double r, int c) { fp.setShader(null); fp.setColor(seen(c)); g.drawCircle((float) x, (float) y, (float) Math.max(0, r), fp); }
    void line(double x, double y, double a, double b, int c, double w) { sp.setShader(null); sp.setColor(seen(c)); sp.setStrokeWidth((float) w); g.drawLine((float) x, (float) y, (float) a, (float) b, sp); }
    /** The whole screen, also beyond the stage. */
    void all(int c) { box(x0 - 2, y0 - 2, x1 - x0 + 4, y1 - y0 + 4, c); }
    void all(Shader s) { box(x0 - 2, y0 - 2, x1 - x0 + 4, y1 - y0 + 4, s); }
    void allPath() { p.rewind(); p.addRect(x0 - 2, y0 - 2, x1 + 2, y1 + 2, Path.Direction.CW); }

    void blend(PorterDuff.Mode m) { fp.setXfermode(m == null ? null : new PorterDuffXfermode(m)); }

    private final Map<Long, Shader> shades = new HashMap<>();

    private static long mixIn(long h, double v) { return h * 1000003 + Double.doubleToLongBits(v) * 31 + (Double.doubleToLongBits(v) >>> 32); }

    private Shader shade(int kind, double a, double b, double c, double d, int[] col) {
        long k = mixIn(mixIn(mixIn(mixIn(kind, a), b), c), d);
        for (int x : col) k = k * 1000003 + x;
        Shader s = shades.get(k);
        if (s != null) return s;
        s = kind == 0 ? new LinearGradient((float) a, (float) b, (float) c, (float) d, col, null, Shader.TileMode.CLAMP)
                : new RadialGradient((float) a, (float) b, (float) Math.max(.1, d), col, stops(col.length, c / d), Shader.TileMode.CLAMP);
        if (shades.size() > 300) shades.clear();
        shades.put(k, s);
        return s;
    }

    private static float[] stops(int n, double from) {
        float[] f = new float[n];
        for (int i = 0; i < n; i++) f[i] = (float) (from + (1 - from) * i / (n - 1));
        return f;
    }

    /** From y0 down to y1. */
    Shader lg(double ya, double yb, int... c) { return shade(0, 0, ya, 0, yb, c); }
    Shader lgx(double xa, double ya, double xb, double yb, int... c) { return shade(0, xa, ya, xb, yb, c); }
    Shader rg(double x, double y, double r0, double r1, int... c) { return shade(1, x, y, r0, r1, c); }

    // ------------------------------------------------------------------ text

    double wid(String s, double size, Typeface f) { tp.setTypeface(f); tp.setTextSize((float) size); return tp.measureText(s); }

    double txt(String s, double x, double y, double size, int col) { return txt(s, x, y, size, col, MID, SANS, 0); }
    double txt(String s, double x, double y, double size, int col, int al, Typeface f) { return txt(s, x, y, size, col, al, f, 0); }

    /** max: at most so wide (smaller letters then); 0 = any width. Returns the width. */
    double txt(String s, double x, double y, double size, int col, int al, Typeface f, double max) {
        double w = wid(s, size, f);
        if (max > 0 && w > max) { size *= max / w; w = wid(s, size, f); }
        tp.setStyle(Paint.Style.FILL);
        tp.setColor(seen(col));
        g.drawText(s, (float) (al == LEFT ? x : al == MID ? x - w / 2 : x - w), (float) y, tp);
        return w;
    }

    /** The outline of letters. */
    void outline(String s, double x, double y, double size, int col, int al, Typeface f, double width) {
        double w = wid(s, size, f);
        tp.setStyle(Paint.Style.STROKE);
        tp.setStrokeJoin(Paint.Join.ROUND);
        tp.setStrokeWidth((float) width);
        tp.setColor(seen(col));
        g.drawText(s, (float) (al == LEFT ? x : al == MID ? x - w / 2 : x - w), (float) y, tp);
        tp.setStyle(Paint.Style.FILL);
    }

    /** One line, or two smaller ones when it would get too small; y is the baseline of a single line. */
    void two(String s, double x, double y, double size, int col, Typeface f, double max) {
        double w = wid(s, size, f);
        int cut = -1;
        if (w > max * 1.18)
            for (int i = s.indexOf(' '); i >= 0; i = s.indexOf(' ', i + 1)) if (cut < 0 || Math.abs(i - s.length() / 2) < Math.abs(cut - s.length() / 2)) cut = i;
        if (cut < 0) { txt(s, x, y, size, col, LEFT, f, max); return; }
        double z = Math.min(size * .84, size * max / Math.max(1, Math.max(wid(s.substring(0, cut), size, f), wid(s.substring(cut + 1), size, f))));
        txt(s.substring(0, cut), x, y - z * .56, z, col, LEFT, f);
        txt(s.substring(cut + 1), x, y + z * .52, z, col, LEFT, f);
    }

    /** Centred, on one line or two. */
    void middle(String s, double x, double y, double size, int col, Typeface f, double max) {
        if (s == null || s.isEmpty()) return;
        double w = wid(s, size, f);
        int cut = -1;
        if (w > max) for (int i = s.indexOf(' '); i >= 0; i = s.indexOf(' ', i + 1)) if (cut < 0 || Math.abs(i - s.length() / 2) < Math.abs(cut - s.length() / 2)) cut = i;
        if (cut < 0) { txt(s, x, y, size, col, MID, f, max); return; }
        txt(s.substring(0, cut), x, y, size, col, MID, f, max);
        txt(s.substring(cut + 1), x, y + size * 1.25, size, col, MID, f, max);
    }

    double twoWidth(String s, double size, Typeface f, double max) {
        double w = wid(s, size, f);
        return w > max * 1.18 ? Math.min(max, w * .5 + size * 2) : Math.min(max, w);
    }

    // ------------------------------------------------------------------ tiles

    void tile(double x, double y, double w, String s, int c) { tile(x, y, w, s, c, 0, 1, 0, false, -1); }
    void tile(double x, double y, double w, String s, int c, double deg, double a) { tile(x, y, w, s, c, deg, a, 0, false, -1); }

    /** rim: colour of an edge, 0 = none; flip: how far it is turned over (0 to 1), -1 = it is not. */
    void tile(double x, double y, double w, String s, int c, double deg, double a, int rim, boolean back, double flip) {
        double h = w * 1.36;
        a *= ga;
        if (a <= 0 || w <= 0) return;
        g.save();
        move(x, y);
        if (deg != 0) g.rotate((float) deg);
        if (flip >= 0) zoom(Math.max(.04, Math.abs(Math.cos(flip * Math.PI))), 1);
        q.set((float) (-w / 2), (float) (-h / 2), (float) (w / 2), (float) (h / 2));
        art.zoom = S;
        art.rim = rim != 0;
        art.stamp(g, q, back ? "" : s, c, (float) Math.min(1, a));
        art.rim = false;
        g.restore();
        if (rim != 0 && !art.themed()) {
            save();
            move(x, y);
            if (deg != 0) g.rotate((float) deg);
            rr(-w / 2 + w * .035, -h / 2 + w * .035, w * .93, h * .915 - w * .06, w * .13);
            stroke(rim, w * .07);
            restore();
        }
    }

    /** A tile with an icon or a short word on it. */
    void itile(double x, double y, double w, String k, int col, double deg, double a, int rim) {
        tile(x, y, w, " ", 0, deg, a, rim, false, -1);
        save();
        move(x, y);
        g.rotate((float) deg);
        ga *= a;
        if (icon(k) == null) txt(k, 0, w * .13, w * (k.length() > 2 ? .42 : .56), col, MID, BOLD);
        else ico(k, 0, -w * .12, w * .62, col, 2.4);
        dot(0, w * .42, w * .08, col);
        restore();
    }
    void itile(double x, double y, double w, String k, int col, double deg) { itile(x, y, w, k, col, deg, 1, 0); }

    // ------------------------------------------------------------------ people

    void person(double x, double y, double r, int seat) { person(x, y, r, seat, TileArt.seatColor(seat), 0x59000000); }

    void person(double x, double y, double r, int seat, int ring, int inner) {
        face(x, y, r, name[seat], seat == 0 ? avatar : icons() && (ring != 0 || inner != 0) ? AvatarArt.FACES + iconOf(seat) : -1, TileArt.seatColor(seat), ring, inner, seat * 1.7);
    }

    /** The human has an icon of the theme, so the rivals have some too: no two alike. */
    boolean icons() { return avatar >= AvatarArt.FACES; }
    private int iconOf(int seat) {
        int taken = 1 << avatar - AvatarArt.FACES;
        for (int i = 1; ; i++) {
            int k = faces.iconFor(name[i], taken);
            if (i == seat) return k;
            taken |= 1 << k;
        }
    }

    /** One of the faces the human can choose. */
    void look(double x, double y, double r, int mine, int ring, int inner) { face(x, y, r, "", mine, TileArt.seatColor(0), ring, inner, mine * .9); }

    private void face(double x, double y, double r, String n, int mine, int shirt, int ring, int inner, double off) {
        faces.eyes = !still && (now + off) % 3.7 < .13 ? .12f : 1;
        boolean layer = ga < 1;
        if (layer) g.saveLayerAlpha((float) (x - r - 1), (float) (y - r - 1), (float) (x + r + 1), (float) (y + r + 1), Math.round(255 * Math.max(0, ga)));
        faces.portrait(g, (float) x, (float) y, (float) r, n, mine, shirt, ring, inner);
        if (layer) g.restore();
        faces.eyes = 1;
    }

    void ring(double x, double y, double r, double k, int col, double w, int bg) {
        if (bg != 0) { circ(x, y, r); stroke(bg, w); }
        if (k <= 0) return;
        if (k >= 1) circ(x, y, r); else arc(x, y, r, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * k);
        stroke(col, w);
    }

    void pair(double x, double y, double r) { person(x - r * .94, y, r, 3); person(x + r * .94, y, r, 2); }

    // ------------------------------------------------------------------ cloth, wood, dots

    private static BitmapShader felt, dots;

    static BitmapShader repeat(Bitmap b) {
        BitmapShader s = new BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        Matrix m = new Matrix();
        m.setScale(.5f, .5f);
        s.setLocalMatrix(m);
        return s;
    }

    /** Short hairs over the current shape. */
    void weave() {
        if (felt == null) {
            Bitmap b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
            t.setStrokeWidth(1.4f);
            Rnd r = new Rnd(7);
            for (int i = 0; i < 2600; i++) {
                double a = r.n() * 6.3, l = 3 + r.n() * 6, x = r.n() * 256, y = r.n() * 256;
                t.setColor(r.n() < .5 ? rgba(215, 240, 230, r.n() * .07) : black(r.n() * .13));
                c.drawLine((float) x, (float) y, (float) (x + Math.cos(a) * l), (float) (y + Math.sin(a) * l), t);
            }
            felt = repeat(b);
        }
        fill(felt);
    }

    /** A rectangle whose corners are n steps of size s. */
    void steps(double x, double y, double w, double h, double s, int n) {
        double r = x + w, b = y + h, q = n * s;
        p.rewind();
        m(x + q, y); l(r - q, y);
        for (int i = 0; i < n; i++) { l(r - (n - i) * s, y + (i + 1) * s); l(r - (n - i - 1) * s, y + (i + 1) * s); }
        l(r, b - q);
        for (int i = 0; i < n; i++) { l(r - (i + 1) * s, b - (n - i) * s); l(r - (i + 1) * s, b - (n - i - 1) * s); }
        l(x + q, b);
        for (int i = 0; i < n; i++) { l(x + (n - i) * s, b - (i + 1) * s); l(x + (n - i - 1) * s, b - (i + 1) * s); }
        l(x, y + q);
        for (int i = 0; i < n; i++) { l(x + (i + 1) * s, y + (n - i) * s); l(x + (i + 1) * s, y + (n - i - 1) * s); }
        p.close();
    }

    private static BitmapShader threads;
    /** Warp and weft over the current shape. */
    void woof() {
        if (threads == null) {
            Bitmap b = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            Paint t = new Paint();
            t.setColor(black(.1)); c.drawRect(0, 0, 8, 1.5f, t); c.drawRect(0, 4, 8, 5.5f, t);
            t.setColor(rgba(255, 240, 210, .07)); c.drawRect(0, 2, 8, 3.5f, t); c.drawRect(0, 6, 8, 7.5f, t);
            t.setColor(black(.07)); c.drawRect(0, 0, 1, 4, t); c.drawRect(4, 4, 5, 8, t);
            threads = repeat(b);
        }
        fill(threads);
    }

    /** Printed dots over the current shape. */
    void tone(double a) {
        if (dots == null) {
            Bitmap b = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
            t.setColor(rgba(18, 6, 31, .32));
            c.drawCircle(6, 6, 3.4f, t);
            c.drawCircle(18, 18, 3.4f, t);
            dots = repeat(b);
        }
        float old = ga;
        ga *= a;
        fill(dots);
        ga = old;
    }

    /** A board with grain. Slow: into a kept picture (cached, still life) when it is drawn every frame. */
    void wood(double x, double y, double w, double h, double r, int seed, double k, int... c) {
        save();
        rr(x, y, w, h, r);
        fill(lg(y, y + h, c));
        clip();
        Rnd rnd = new Rnd(seed * 977L + 5);
        double n = Math.max(8, h / 3.4);
        for (int i = 0; i < n; i++) {
            double yy = y + h * (i + rnd.n()) / n;
            boolean light = rnd.n() < .25;
            double ph = rnd.n() * 6, a = rnd.n();
            p.rewind();
            for (int j = 0; j <= 24; j++) {
                double xx = x + w * j / 24, v = yy + Math.sin(j * .32 + ph) * 2.6 + Math.sin(j * .8 + ph);
                if (j == 0) m(xx, v); else l(xx, v);
            }
            stroke(light ? rgba(255, 222, 170, (.04 + a * .08) * k) : rgba(30, 12, 2, (.06 + a * .16) * k), .6 + rnd.n() * 1.7);
        }
        restore();
    }

    /** A soft shadow under a round rectangle. */
    void shade(double x, double y, double w, double h, double r, double a, double d) {
        for (int e : new int[]{10, 5, 1}) { rr(x - e / 2., y - e / 2. + d, w + e, h + e, r + e / 2.); fill(black(a)); }
    }

    void dots(double a, double b, double y, int c) { for (double x = a; x < b; x += 7) dot(x, y, 1.1, c); }

    // ------------------------------------------------------------------ icons, 24 units

    private static final Map<String, Path> ICONS = new HashMap<>();
    private static final String[][] SHAPES = {
            {"play", "M 8 5 L 8 19 L 19 12 Z"}, {"bars", "M 5 19 L 5 14 M 12 19 L 12 5 M 19 19 L 19 10"},
            {"book", "M 12 7 C 10 5.5 7 5 4 5.5 L 4 18 C 7 17.5 10 18 12 19.5 C 14 18 17 17.5 20 18 L 20 5.5 C 17 5 14 5.5 12 7 L 12 19"},
            {"again", "A 12 12 7.5 45 315 M 19.5 3.5 L 19.5 7.5 L 15.5 7.5"},
            {"share", "O 6.5 12 2.6 O 17.5 5.8 2.6 O 17.5 18.2 2.6 M 8.8 10.7 L 15.2 7.1 M 8.8 13.3 L 15.2 16.9"},
            {"home", "M 4 11.5 L 12 4.5 L 20 11.5 M 6.5 10 L 6.5 19 L 17.5 19 L 17.5 10"},
            {"gear", "O 12 12 3.2 O 12 12 6.6 M 18.8 12 L 21.4 12 M 16.8 16.8 L 18.6 18.6 M 12 18.8 L 12 21.4 M 7.2 16.8 L 5.4 18.6 M 5.2 12 L 2.6 12 M 7.2 7.2 L 5.4 5.4 M 12 5.2 L 12 2.6 M 16.8 7.2 L 18.6 5.4"},
            {"person", "O 12 8 4 M 4.5 19.5 C 5 12.5 19 12.5 19.5 19.5"},
            {"brush", "M 19.5 4.5 L 11 13 M 10.5 13 C 7 12 6 15 6 16.5 C 6 18 5 19 4 19.5 C 8 21 12 18.5 11 13.5"},
            {"note", "O 7.2 17 2.6 O 16.8 15 2.6 M 9.8 17 L 9.8 6.5 L 19.4 4.5 L 19.4 15"},
            {"q", "M 8.5 9 C 8.5 4.5 15.5 4.5 15.5 9 C 15.5 12 12 11.5 12 15 M 12 18.8 L 12 19"}, {"back", "M 14.5 5 L 7.5 12 L 14.5 19"},
            {"cards", "M 4 7 L 12 7 L 12 18 L 4 18 Z M 12 7 L 20 7 L 20 18 L 12 18"},
            {"cup", "M 7 4 L 17 4 L 17 9 C 17 16 7 16 7 9 Z M 7 6 C 2 5 3 11 7.5 11.5 M 17 6 C 22 5 21 11 16.5 11.5 M 12 14 L 12 19 M 8 19.5 L 16 19.5"}};

    static Path icon(String k) {
        if (ICONS.isEmpty()) for (String[] s : SHAPES) {
            Path o = new Path();
            String[] t = s[1].split(" ");
            for (int i = 0; i < t.length; ) {
                char c = t[i++].charAt(0);
                int n = c == 'Z' ? 0 : c == 'O' ? 3 : c == 'A' ? 5 : c == 'C' ? 6 : 2;
                float[] v = new float[n];
                for (int j = 0; j < n; j++) v[j] = Float.parseFloat(t[i++]);
                switch (c) {
                    case 'M': o.moveTo(v[0], v[1]); break;
                    case 'L': o.lineTo(v[0], v[1]); break;
                    case 'C': o.cubicTo(v[0], v[1], v[2], v[3], v[4], v[5]); break;
                    case 'O': o.addCircle(v[0], v[1], v[2], Path.Direction.CW); break;
                    case 'A': o.addArc(v[0] - v[2], v[1] - v[2], v[0] + v[2], v[1] + v[2], v[3], v[4]); break;
                    default: o.close();
                }
            }
            ICONS.put(s[0], o);
        }
        return ICONS.get(k);
    }

    void ico(String k, double x, double y, double s, int col, double lw) {
        Path i = icon(k);
        if (i == null) { txt(k, x, y + s * .3, s * (k.length() > 2 ? .6 : .85), col, MID, BOLD); return; }
        save();
        move(x - s / 2, y - s / 2);
        zoom(s / 24, s / 24);
        sp.setShader(null);
        sp.setColor(seen(col));
        sp.setStrokeWidth((float) lw);
        if (k.equals("play")) { fp.setShader(null); fp.setColor(seen(col)); g.drawPath(i, fp); }
        g.drawPath(i, sp);
        restore();
    }

    // ------------------------------------------------------------------ ornaments

    void trophy(double x, double y, double s) { trophy(x, y, s, 0xFFF4C24F, 0xFFD9A33A, 0xFF8A5522); }

    void trophy(double x, double y, double s, int c1, int c2, int c3) {
        save();
        move(x, y);
        zoom(s / 46, s / 46);
        for (int e = -1; e < 2; e += 2) { circ(e * 15, -10, 7); stroke(c2, 3.4); }
        p.rewind();
        m(-15, -21); l(15, -21); qd(14, 3, 3, 6); l(3, 17); l(-3, 17); l(-3, 6); qd(-14, 3, -15, -21);
        fill(c1);
        box(-9, -18, 4, 14, white(.45));
        box(-11, 16, 22, 6, c3);
        restore();
    }

    /** Beams around a point. */
    void rays(double cx, double cy, int n, double rot, int col, double r) {
        p.rewind();
        for (int i = 0; i < n; i++) {
            double a = rot + i * 2 * Math.PI / n, d = Math.PI / n * (.45 + .35 * Math.sin(i * 2.7));
            m(cx, cy); l(cx + Math.cos(a - d / 2) * r, cy + Math.sin(a - d / 2) * r); l(cx + Math.cos(a + d / 2) * r, cy + Math.sin(a + d / 2) * r); p.close();
        }
        fill(col);
    }

    /** A lamp swinging on its cord, with its light. */
    void lamp(double x, double len, double top) {
        double a = still ? 0 : Math.sin(now * 1.55) * .05, xx = x + Math.sin(a) * len, yy = top + Math.cos(a) * len;
        blend(PorterDuff.Mode.SCREEN);
        fp.setShader(new RadialGradient((float) (xx + 20), (float) (yy + 60), 460, new int[]{rgba(255, 196, 110, .42), rgba(240, 160, 70, .14), rgba(240, 150, 60, 0)}, new float[]{0, .35f, 1}, Shader.TileMode.CLAMP));
        fp.setColor(seen(0xFF000000));
        g.drawRect(x0, y0, x1, y1, fp);
        fp.setShader(null);
        blend(null);
        line(x, Math.min(top, y0 - 4), xx, yy, 0xFF17110C, 3);
        save();
        move(xx, yy);
        turn(-a);
        oval(0, 25, 14, 9);
        fill(0xFFFFE2A0);
        p.rewind();
        m(-9, -6); l(9, -6); qd(18, 8, 44, 25); l(-44, 25); qd(-18, 8, -9, -6);
        fill(lg(-6, 26, 0xFFD79A3C, 0xFF8A5519, 0xFF5E360C));
        box(-43, 24, 86, 2, rgba(255, 226, 160, .8));
        restore();
    }

    private void glass() {
        p.rewind();
        m(-17, -56); b(-18, -38, -8, -34, -10, -24); b(-12, -14, -18, -10, -12, 1); l(12, 1); b(18, -10, 12, -14, 10, -24); b(8, -34, 18, -38, 17, -56);
        p.close();
    }

    void teaGlass(double x, double y, double s) {
        save();
        move(x, y);
        zoom(s, s);
        oval(-3, 8, 44, 10); fill(black(.28));
        oval(0, 4, 38, 9); fill(0xFFE9E2D2);
        oval(0, 3, 30, 6.5); fill(0xFFB8473A);
        oval(0, 2.5, 24, 5); fill(0xFFF3ECDC);
        glass(); fill(white(.16));
        save();
        glass(); clip();
        box(-20, -46, 40, 50, lg(-46, 2, 0xFFC8481A, 0xFF8E2408, 0xFF6A1704));
        box(-12, -54, 3, 52, white(.35));
        restore();
        glass(); stroke(white(.55), 1.2);
        if (!still) for (int j = 0; j < 4; j++) {
            double k = (now * .24 + j * .25) % 1;
            p.rewind();
            for (int n = 0; n <= 8; n++) {
                double xx = (j - 1.5) * 6 + Math.sin(now * 1.5 + j * 2 + n * .45) * (2.5 + 4 * k), yy = -60 - 50 * k - n * 4;
                if (n == 0) m(xx, yy); else l(xx, yy);
            }
            stroke(rgba(255, 250, 240, .24 * Math.sin(Math.PI * k)), 4 + 6 * k);
        }
        restore();
    }

    void confetti(double cx, double cy, double t, int... cols) {
        if (still || t < 0 || t > 3.4) return;
        Rnd r = new Rnd(5);
        for (int i = 0; i < 46; i++) {
            double a = r.n() * 6.3, v = 120 + r.n() * 260;
            save();
            ga *= cl(3.4 - t);
            move(cx + Math.cos(a) * v * Math.min(t, 1.6) * .8, cy + Math.sin(a) * v * t * .6 + 130 * t * t);
            turn(t * 4 + i);
            box(-5, -3, 10, 6, cols[i % cols.length]);
            restore();
        }
    }

    /** Three tiles held like cards; o: how far they are spread, h: 1 = lifted. */
    void fan(Object[] f, double x, double y, double w, double o, double h) {
        double br = still ? 0 : Math.sin(now * 1.1 + x) * .04;
        for (int j : new int[]{0, 2, 1}) {
            int e = j - 1;
            double k = o + br + h * .18;
            tile(x + e * w * .95 * k, y + Math.abs(e) * 4 - h * 8, w, (String) f[j * 2], (Integer) f[j * 2 + 1], e * 11 * k, 1);
        }
    }

    // ------------------------------------------------------------------ pictures that are kept

    /** The table behind a screen, small and soft; as large as the view. */
    Bitmap blur;
    private final Map<String, Bitmap> pics = new HashMap<>();

    void drop() { pics.clear(); shades.clear(); }
    void shades() { shades.clear(); }

    private static final ColorMatrixColorFilter GREY = grey();
    private static ColorMatrixColorFilter grey() { android.graphics.ColorMatrix m = new android.graphics.ColorMatrix(); m.setSaturation(.12f); return new ColorMatrixColorFilter(m); }

    void blurred(double dark, boolean grey) {
        if (blur != null) {
            q.set(x0, y0, x1, y1);
            bp.setAlpha(255);
            bp.setColorFilter(grey ? GREY : null);
            g.drawBitmap(blur, null, q, bp);
            bp.setColorFilter(null);
        }
        if (dark > 0) all(black(dark));
    }

    /** Draws once into a picture as large as the screen, then only copies it. */
    void cached(String key, Runnable draw) { still(key, x0, y0, x1 - x0, y1 - y0, draw); }

    /** Draws a part of the stage once, then only copies it. */
    void still(String key, double x, double y, double w, double h, Runnable draw) {
        key = key + '/' + S;
        Bitmap b = pics.get(key);
        if (b == null) {
            b = Bitmap.createBitmap(Math.max(1, (int) Math.ceil(w * S)), Math.max(1, (int) Math.ceil(h * S)), Bitmap.Config.ARGB_8888);
            Canvas old = g;
            float a = ga;
            g = new Canvas(b);
            ga = 1;
            g.scale(S, S);
            move(-x, -y);
            draw.run();
            g = old;
            ga = a;
            pics.put(key, b);
        }
        q.set((float) x, (float) y, (float) x + b.getWidth() / S, (float) y + b.getHeight() / S);
        bp.setAlpha(Math.round(255 * Math.max(0, Math.min(1, ga))));
        g.drawBitmap(b, null, q, bp);
    }

    /** Moves in from (dx, dy) while a goes from 0 to 1. */
    void part(double a, double dx, double dy, Runnable draw) {
        if (a <= 0) return;
        save();
        ga *= a;
        move((1 - a) * dx, (1 - a) * dy);
        draw.run();
        restore();
    }

    /** The logo: O K E Y, whose tiles turn over from time to time. t: seconds since the screen came. */
    void word(double x, double y, double w, double gap, double t, boolean down, double... rot) {
        String[] a = {"O", "K", "E", "Y"}, b = {"7", "8", "9", "*"};
        for (int i = 0; i < 4; i++) {
            double k = (t - 3) % 9, f = still || t < 3 ? 0 : io((k - i * .15) / .5) - io((k - 4.2 - i * .15) / .5);
            boolean num = f > .5;
            tile(down ? x : x + i * gap, (down ? y + i * gap : y) - Math.sin(Math.PI * f) * 12, w, num ? b[i] : a[i], num ? 0 : i, rot[i], 1, 0, false, num ? 1 - f : f);
        }
    }
}
