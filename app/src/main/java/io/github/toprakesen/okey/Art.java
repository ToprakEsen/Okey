package io.github.toprakesen.okey;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.LruCache;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Each theme's own tiles and profile icons. Their pictures are lists of drawing steps in res/raw/art.txt,
 * written by tools/art/record.js; only the numbers on the tiles are drawn here. Slow: the results are kept
 * as bitmaps by TileArt and here.
 */
final class Art extends Ink {
    static final int ICONS = 10;
    private static final Art IT = new Art();
    private static final Map<String, String> STEPS = new HashMap<>();
    private static final String[][] NAMES = new String[Skin.NAMES.length][ICONS];

    static void load(Context c) {
        if (!STEPS.isEmpty()) return;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(c.getResources().openRawResource(R.raw.art), StandardCharsets.UTF_8))) {
            for (String s; (s = in.readLine()) != null; ) {
                int e = s.indexOf('=');
                STEPS.put(s.substring(0, 3), s.substring(e + 1));
                if (s.charAt(0) == 'i') NAMES[s.charAt(1) - '0'][s.charAt(2) - '0'] = s.substring(4, e);
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The theme in use. */
    static int now() { return Look.skin; }

    static String iconName(int theme, int i) { return NAMES[theme][i]; }

    // ------------------------------------------------------------------ tiles, 100 units wide and 136 high

    private static final int[][] INKS = {{0xFFC01F18, 0xFFDB7C00, 0xFF1553A8, 0xFF1E1A18}, {0xFFC5281F, 0xFFDE8400, 0xFF1C62BE, 0xFF20272A}, {0xFFB3261A, 0xFFD97C00, 0xFF1C5CA8, 0xFF21160F},
            {0xFFC4271A, 0xFFDB8000, 0xFF1A55BE, 0xFF1B1D24}, {0xFFD0312B, 0xFFD98200, 0xFF1F66C4, 0xFF1B1F21}, {0xFFE3203A, 0xFFFFAE00, 0xFF1B6BE0, 0xFF140820}, {0xFFE4001B, 0xFFEE8E00, 0xFF1660D0, 0xFF0B0B0D}, {0xFFD4141F, 0xFFCB6E00, 0xFF1249C2, 0xFF14161B}};
    /** Height of the face; the number: middle, height, width; both as parts of the face. */
    private static final double[] FACE = {124.44, 124.44, 124.44, 124.44, 127.84, 125.8, 126.48, 124.44};
    private static final double[][] NUM = {{.365, .455, 74}, {.375, .41, 70}, {.355, .41, 72}, {.37, .41, 66}, {.375, .44, 74}, {.375, .45, 66}, {.355, .47, 70}, {.375, .47, 74}};

    /** label: a number, a letter of OKEY, "*" (false okey), "" (back) or " " (nothing on it). c: moved to its corner. */
    static void tile(Canvas c, float w, int theme, String label, int color, boolean large, boolean rim) {
        Art a = IT;
        a.g = c;
        a.ga = 1;
        a.shades();
        c.save();
        c.scale(w / 100, w / 100);
        boolean plain = label.equals(" ");
        int col = color < 0 || plain ? 3 : color;
        String key = "t" + theme + (label.isEmpty() ? "-" : label.equals("*") ? "*" : col);
        a.play(STEPS.get(key), 0, 0, plain ? null : () -> a.number(theme, label, INKS[theme][col], large), large || plain);
        if (rim) a.play(STEPS.get("t" + theme + "!"), 0, 0, null, false);
        c.restore();
    }

    /** The outline of a tile of w by h, o further out; in the shape of the theme. */
    static void edge(Path to, float x, float y, float w, float h, int theme, float o) {
        to.rewind();
        if (theme == Skin.MASKE) {
            to.moveTo(x + w * .02f - o, y + w * .04f - o);
            to.lineTo(x + w * .985f + o, y - o);
            to.lineTo(x + w + o, y + h - w * .03f + o);
            to.lineTo(x - o, y + h + o);
            to.close();
        } else if (theme == Skin.OTAG) {
            IT.steps(x - o, y - o, w + o * 2, h + o * 2, w * .035, 2);
            to.set(IT.p);
        } else {
            float r = w * (theme == Skin.KAHVE || theme == Skin.KECE ? .2f : theme == Skin.CINI ? .13f : theme == Skin.SERIT ? .17f : theme == Skin.ROBOT ? .16f : .09f) + o;
            to.addRoundRect(x - o, y - o, x + w + o, y + h + o, r, r, Path.Direction.CW);
        }
    }

    private void number(int theme, String s, int ink, boolean large) {
        double fh = FACE[theme], h = fh * (large ? .6 : NUM[theme][1]), max = large ? 82 : NUM[theme][2], y = fh * (large ? .5 : NUM[theme][0]);
        switch (theme) {
            case Skin.KAHVE:
                if (!lines(s, 50, y, h, max)) break;
                for (int i = 0; i < 3; i++) {
                    save();
                    if (i != 1) move(i == 0 ? 1.12 : .72, i == 0 ? 1.76 : 1.04);
                    strokeLines(i == 0 ? white(.95) : i == 1 ? dark(ink, .4) : ink, i == 2 ? .86 : 1);
                    restore();
                }
                return;
            case Skin.OTAG:
                if (!stitches(s, 50, y, h, max)) break;
                carve(ink);
                return;
            case Skin.ROBOT:
                if (!bars(s, 50, y, h, max)) break;
                carve(ink);
                return;
            case Skin.CINI: letters(s, 50, y, h, max, SERIF); carve(ink); return;
            case Skin.SERIT: letters(s, 50, y, h, max, BOLD); fill(ink); return;
            // these two have moved to the middle of the number already
            case Skin.TUHAF:
                letters(s, 0, y - fh * NUM[theme][0], h, max, FAT);
                if (ink != INKS[Skin.TUHAF][3]) stroke(INKS[Skin.TUHAF][3], 8.5);
                fill(ink);
                return;
            case Skin.MASKE:
                letters(s, 0, y - fh * NUM[theme][0], h, max, FAT);
                save(); move(3, 3); fill(black(.18)); restore();
                fill(ink);
                return;
        }
        letters(s, 50, y, h, max, BOLD);
        carve(ink);
    }

    private static int dark(int c, double k) { return Look.mix(0xFF000000, c, (float) k); }

    /** The current shape engraved: light lip, dark wall, paint. */
    private void carve(int ink) {
        save(); move(1.12, 1.54); fill(white(.9)); restore();
        fill(dark(ink, .45));
        save(); move(.7, .98); fill(ink); restore();
    }

    /** Letters as the current shape: all of one height, squeezed to fit. */
    private void letters(String s, double cx, double cy, double h, double max, Typeface f) {
        tp.setTypeface(f);
        tp.setTextSize(100);
        RectF b = new RectF();
        tp.getTextPath("8", 0, 1, 0, 0, p);
        p.computeBounds(b, true);
        float low = b.bottom, high = b.height();
        p.rewind();
        tp.getTextPath(s, 0, s.length(), 0, 0, p);
        p.computeBounds(b, true);
        Matrix m = new Matrix();
        m.setTranslate(-b.centerX(), high / 2 - low);
        m.postScale((float) Math.min(h / high, max / b.width()), (float) (h / high));
        m.postTranslate((float) cx, (float) cy);
        p.transform(m);
    }

    /** Kahvehane's numbers: the way of the router bit, in a box of 60 by 100 (width, path). */
    private static final Map<Character, Object[]> ROUTED = new HashMap<>();
    static {
        Object[] all = {'0', 60, "M30 0C68 0 68 100 30 100C-8 100-8 0 30 0Z", '1', 30, "M4 24L28 2L28 100", '2', 60, "M4 28C4-8 56-8 56 27C56 52 16 72 4 100L58 100",
                '3', 58, "M5 17C16-8 54-4 53 24C52 42 38 47 24 47C42 47 57 54 57 73C57 106 14 108 2 82", '4', 62, "M44 100L44 2L2 69L62 69",
                '5', 58, "M53 1L13 1L9 45C24 33 57 36 57 67C57 106 15 107 3 84", '6', 60, "M49 3C20 10 3 40 3 68C3 111 57 111 57 68C57 32 14 32 4 60", '7', 56, "M2 1L56 1C40 30 26 62 23 100",
                '8', 60, "M30 47C-1 41 2 0 30 0C58 0 61 41 30 47C-8 54-7 100 30 100C67 100 68 54 30 47Z", '9', 60, "M11 97C40 90 57 60 57 32C57-11 3-11 3 32C3 68 46 68 56 40",
                'O', 60, "M30 0C68 0 68 100 30 100C-8 100-8 0 30 0Z", 'K', 56, "M4 0L4 100M54 0L4 58M22 40L54 100", 'E', 50, "M50 0L4 0L4 100L50 100M4 49L42 49", 'Y', 60, "M2 0L30 50L58 0M30 50L30 100"};
        for (int i = 0; i < all.length; i += 3) ROUTED.put((Character) all[i], new Object[]{all[i + 1], all[i + 2]});
    }
    private final Path way = new Path();
    private double wayX, wayY, wayU, wayV;

    private boolean lines(String s, double cx, double cy, double h, double max) {
        double wide = -33;
        for (char q : s.toCharArray()) { if (!ROUTED.containsKey(q)) return false; wide += (Integer) ROUTED.get(q)[0] + 33; }
        way.rewind();
        double x = -wide / 2;
        for (char q : s.toCharArray()) {
            path((String) ROUTED.get(q)[1]);
            way.addPath(p, (float) x, -50);
            x += (Integer) ROUTED.get(q)[0] + 33;
        }
        wayX = cx; wayY = cy; wayU = Math.min(h / 120, max / (wide + 20)); wayV = h / 120;
        return true;
    }

    private void strokeLines(int c, double k) {
        save();
        move(wayX, wayY); zoom(wayU, wayV);
        p.set(way);
        stroke(c, 20 * k);
        restore();
    }

    /** Otağ's numbers, seven stitches high. */
    private static final String STITCH = "0123456789OKEY";
    private static final String[][] STITCHES = {{".XX.", "X..X", "X..X", "X..X", "X..X", "X..X", ".XX."}, {".X", "XX", ".X", ".X", ".X", ".X", ".X"}, {"XXXX", "X..X", "...X", ".XXX", "XX..", "X..X", "XXXX"},
            {"XXXX", "...X", "...X", ".XXX", "...X", "...X", "XXXX"}, {"X..X", "X..X", "X..X", "XXXX", "...X", "...X", "...X"}, {"XXXX", "X...", "X...", "XXXX", "...X", "...X", "XXXX"},
            {"XXXX", "X...", "X...", "XXXX", "X..X", "X..X", "XXXX"}, {"XXXX", "X..X", "...X", "..XX", "..X.", "..X.", "..X."}, {"XXXX", "X..X", "X..X", "XXXX", "X..X", "X..X", "XXXX"},
            {"XXXX", "X..X", "X..X", "XXXX", "...X", "...X", "XXXX"}, {".XX.", "X..X", "X..X", "X..X", "X..X", "X..X", ".XX."}, {"X..X", "X..X", "X.X.", "XX..", "X.X.", "X..X", "X..X"},
            {"XXXX", "X...", "X...", "XXX.", "X...", "X...", "XXXX"}, {"X...X", "X...X", ".X.X.", "..X..", "..X..", "..X..", "..X.."}};

    private boolean stitches(String s, double cx, double cy, double h, double max) {
        double cols = (s.length() - 1) * .75;
        for (char q : s.toCharArray()) { if (STITCH.indexOf(q) < 0) return false; cols += STITCHES[STITCH.indexOf(q)][0].length(); }
        double sy = h / 7, sx = Math.min(sy * 1.12, max / (cols + .3)), x = cx - (cols + .3) * sx / 2;
        p.rewind();
        for (char q : s.toCharArray()) {
            String[] m = STITCHES[STITCH.indexOf(q)];
            for (int j = 0; j < 7; j++) for (int i = 0; i < m[0].length(); i++) if (m[j].charAt(i) == 'X') {
                double l = x + i * sx, t = cy - h / 2 + j * sy - sy * .12;
                p.addRect((float) l, (float) t, (float) (l + sx * 1.3), (float) (t + sy * 1.16), Path.Direction.CW);
            }
            x += (m[0].length() + .75) * sx;
        }
        return true;
    }

    // ------------------------------------------------------------------ profile icons

    /** Colour of the frame in the drawing (0: lamps of all colours), and how large an icon is beside a round face. */
    private static final int[] FRAME = {0xFFFBEFD2, 0xFFE8B04B, 0xFFE0A02F, 0xFF1B9AA0, 0xFFF0C56F, 0xFFFFD320, 0xFFE4001B, 0};
    private static final float[] SIZE = {1.04f, 1.02f, 1, .96f, 1, .95f, .86f, 1};
    private static final float ROOM = 1.46f;
    private static final LruCache<String, Bitmap> KEPT = new LruCache<String, Bitmap>(16 << 20) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };
    private static final Paint COPY = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final RectF AT = new RectF();
    private static final Matrix CTM = new Matrix();

    /** frame: another colour for it (whose it is), 0 = the theme's. */
    @SuppressWarnings("deprecation")
    static void icon(Canvas c, float x, float y, float r, int theme, int i, int frame) {
        c.getMatrix(CTM);
        float half = r * SIZE[theme] * ROOM;
        int px = Math.max(32, Math.min(1024, ((int) (CTM.mapRadius(half * 2)) + 15) / 16 * 16));
        String key = theme + "/" + i + "/" + frame + "/" + px;
        Bitmap b = KEPT.get(key);
        if (b == null) {
            b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
            Art a = IT;
            a.g = new Canvas(b);
            a.ga = 1;
            a.shades();
            a.g.translate(px / 2f, px / 2f);
            a.g.scale(px / 2f / ROOM, px / 2f / ROOM);
            a.play(STEPS.get("i" + theme + i), FRAME[theme], frame, null, false);
            KEPT.put(key, b);
        }
        AT.set(x - half, y - half, x + half, y + half);
        c.drawBitmap(b, null, AT, COPY);
    }

    // ------------------------------------------------------------------ playing the steps

    /** Until the first clip the colour from becomes to (0 = stays). number: draws at the step N; stop: nothing comes after it. */
    private void play(String steps, int from, int to, Runnable number, boolean stop) {
        int level = g.save();
        boolean frame = to != 0;
        float blur = 0, bx = 0, by = 0;
        for (int a = 0, e; a < steps.length(); a = e + 1) {
            e = steps.indexOf('|', a);
            if (e < 0) e = steps.length();
            char op = steps.charAt(a);
            if (op == 'P') { path(steps.substring(a + 1, e)); continue; }
            String[] v = e == a + 1 ? new String[0] : steps.substring(a + 1, e).split(" ");
            switch (op) {
                case '(': g.save(); break;
                case ')': g.restore(); break;
                case 't': move(d(v[0]), d(v[1])); break;
                case 'r': turn(d(v[0])); break;
                case 'z': zoom(d(v[0]), d(v[1])); break;
                case 'k': g.skew((float) d(v[0]), 0); break;
                case 'c': clip(); frame = false; break;
                case 'd': sp.setPathEffect(v.length < 2 ? null : new DashPathEffect(new float[]{(float) d(v[0]), (float) d(v[1])}, 0)); break;
                case 'h': blur = (float) d(v[0]); bx = (float) d(v[1]); by = (float) d(v[2]); break;
                case 'x': if (v[0].equals("w")) weave(); else if (v[0].equals("o")) woof(); else tone(d(v[1])); break;
                case 'u':
                    if (v[3].equals("0")) txt(v[5].replace('_', ' '), d(v[0]), d(v[1]), d(v[2]), color(v[4], frame, from, to), MID, FAT);
                    else outline(v[5].replace('_', ' '), d(v[0]), d(v[1]), d(v[2]), color(v[4], frame, from, to), MID, FAT, d(v[3]));
                    break;
                case 'b': box(d(v[0]), d(v[1]), d(v[2]), d(v[3]), color(v[4], frame, from, to)); break;
                case 'f':
                    if (blur > 0) {
                        fp.setMaskFilter(new BlurMaskFilter(blur * .8f, BlurMaskFilter.Blur.NORMAL));
                        save(); move(bx, by); fill(black(.5)); restore();
                        fp.setMaskFilter(null);
                        blur = 0;
                    }
                    if (v.length > 1) fill(shader(v, 0)); else fill(color(v[0], frame, from, to));
                    break;
                case 's': if (v.length > 2) stroke(shader(v, 1), d(v[0])); else stroke(color(v[1], frame, from, to), d(v[0])); break;
                case 'N':
                    if (number != null) number.run();
                    if (stop) a = e = steps.length();
                    break;
                default: throw new IllegalStateException("step " + op);
            }
        }
        sp.setPathEffect(null);
        g.restoreToCount(level);
    }

    private static double d(String s) { return Double.parseDouble(s); }
    private static int color(String s, boolean frame, int from, int to) { int c = Integer.parseUnsignedInt(s, 16); return frame && (c == from || from == 0 && c >>> 24 == 255 && c != 0xFF0A0B10) ? to : c; }

    /** l x y x y or o x y r r, then the colours. */
    private Shader shader(String[] v, int i) {
        int[] c = new int[v.length - i - 4];
        for (int k = 0; k < c.length; k++) c[k] = Integer.parseUnsignedInt(v[i + 4 + k], 16);
        double a = d(v[i].substring(1)), b = d(v[i + 1]), e = d(v[i + 2]), f = d(v[i + 3]);
        return v[i].charAt(0) == 'l' ? lgx(a, b, e, f, c) : rg(a, b, e, f, c);
    }

    static Path shape(String s) { IT.path(s); return new Path(IT.p); }

    private String src;
    private int at;

    private boolean more() {
        while (at < src.length() && (src.charAt(at) == ' ' || src.charAt(at) == ',')) at++;
        if (at >= src.length()) return false;
        char c = src.charAt(at);
        return c == '-' || c == '.' || c >= '0' && c <= '9';
    }

    private float num() {
        more();
        int a = at;
        boolean point = false;
        if (src.charAt(at) == '-') at++;
        for (; at < src.length(); at++) {
            char c = src.charAt(at);
            if (c == '.' && !point) point = true; else if (c < '0' || c > '9') break;
        }
        return Float.parseFloat(src.substring(a, at));
    }

    /**
     * Sets the current shape. The path language of SVG as far as it is needed, and R x y w h r (round rectangle),
     * E x y a b (oval), U x y r from to (part of a circle), T scale x y (for what comes after it).
     */
    private void path(String s) {
        src = s;
        at = 0;
        p.rewind();
        Path into = p;
        Matrix put = null;
        // where the pen is, the last control point, the start of the outline
        float x = 0, y = 0, cx = 0, cy = 0, sx = 0, sy = 0;
        char op = ' ', last = ' ';
        while (more() || at < src.length()) {
            if (!more()) op = src.charAt(at++); else if (op == 'M') op = 'L';
            switch (op) {
                case 'M': x = sx = num(); y = sy = num(); into.moveTo(x, y); break;
                case 'L': x = num(); y = num(); into.lineTo(x, y); break;
                case 'l': x += num(); y += num(); into.lineTo(x, y); break;
                case 'Q': cx = num(); cy = num(); x = num(); y = num(); into.quadTo(cx, cy, x, y); break;
                case 'q': cx = x + num(); cy = y + num(); x += num(); y += num(); into.quadTo(cx, cy, x, y); break;
                case 't': {
                    boolean on = last == 'q' || last == 't' || last == 'Q';
                    cx = on ? 2 * x - cx : x; cy = on ? 2 * y - cy : y;
                    x += num(); y += num();
                    into.quadTo(cx, cy, x, y);
                    break;
                }
                case 'C': { float a = num(), b = num(); cx = num(); cy = num(); x = num(); y = num(); into.cubicTo(a, b, cx, cy, x, y); break; }
                case 'S': {
                    boolean on = last == 'C' || last == 'S';
                    float a = on ? 2 * x - cx : x, b = on ? 2 * y - cy : y;
                    cx = num(); cy = num(); x = num(); y = num();
                    into.cubicTo(a, b, cx, cy, x, y);
                    break;
                }
                case 'A': { float rx = num(), ry = num(); num(); boolean big = num() != 0, right = num() != 0; float a = num(), b = num(); arcTo(into, x, y, rx, ry, big, right, a, b); x = a; y = b; break; }
                case 'Z': into.close(); x = sx; y = sy; break;
                case 'R': { float a = num(), b = num(), w = num(), h = num(), r = num(); into.addRoundRect(a, b, a + w, b + h, r, r, Path.Direction.CW); break; }
                case 'E': { float a = num(), b = num(), w = num(), h = num(); into.addOval(a - w, b - h, a + w, b + h, Path.Direction.CW); break; }
                case 'U': { float a = num(), b = num(), r = num(), f = num(), to = num(); into.addArc(a - r, b - r, a + r, b + r, (float) Math.toDegrees(f), (float) Math.toDegrees(to - f)); break; }
                case 'T': {
                    if (put != null) p.addPath(into, put);
                    float k = num();
                    put = new Matrix();
                    put.setScale(k, k);
                    put.postTranslate(num(), num());
                    into = new Path();
                    break;
                }
                default: throw new IllegalStateException("path " + op);
            }
            last = op;
        }
        if (put != null) p.addPath(into, put);
    }

    private static void arcTo(Path p, double x, double y, double rx, double ry, boolean big, boolean right, double x1, double y1) {
        // in a space where the ellipse is a circle of radius 1
        double dx = (x - x1) / 2 / rx, dy = (y - y1) / 2 / ry, d = dx * dx + dy * dy;
        if (d == 0) return;
        if (d > 1) { rx *= Math.sqrt(d); ry *= Math.sqrt(d); dx /= Math.sqrt(d); dy /= Math.sqrt(d); d = 1; }
        double k = Math.sqrt(Math.max(0, (1 - d) / d)) * (big == right ? -1 : 1), cx = k * dy, cy = -k * dx;
        double a = Math.atan2(dy - cy, dx - cx), sweep = Math.atan2(-dy - cy, -dx - cx) - a;
        if (right && sweep < 0) sweep += 2 * Math.PI; else if (!right && sweep > 0) sweep -= 2 * Math.PI;
        double mx = cx * rx + (x + x1) / 2, my = cy * ry + (y + y1) / 2;
        p.arcTo((float) (mx - rx), (float) (my - ry), (float) (mx + rx), (float) (my + ry), (float) Math.toDegrees(a), (float) Math.toDegrees(sweep), false);
    }
}
