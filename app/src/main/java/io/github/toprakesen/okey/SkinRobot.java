package io.github.toprakesen.okey;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.HashMap;
import java.util.Map;

/** Robot: two robots, one gold and one chrome, before a pyramid of lights; turntables, a floor of lamps, letters made of dots. */
final class SkinRobot extends Skin {
    private static final int INKY = 0xFF08080D, SOFT = 0xFFB4BBC9, BRIGHT = 0xFFF4F7FA, SUN = 0xFFFFC83D, BROWN = 0xFF241503, MINT = 0xFF3DF09A, EDGE = 0xFF8793A0;
    private static final int[] LAMP = {0xFFFF3B45, 0xFFFF8A1F, 0xFFFFD23A, 0xFF3FE07C, 0xFF2FD3F5, 0xFF4C7DFF, 0xFFA45CFF, 0xFFFF4FBE};
    /** Whose it is: you, and the three rivals. */
    private static final int[] SEAT = {SUN, 0xFF2FD3F5, 0xFFFF5A6A, 0xFFA98BFF};
    private static final int[] TABS = {SUN, 0xFF2FD3F5, 0xFFFF4FBE, 0xFF3FE07C};
    private static final int[] CH = {0xFFFDFEFF, 0xFFC9D3DD, 0xFF7D8996, 0xFF2B323B, 0xFF9AA7B4, 0xFFF0F5F9, 0xFF8A96A3}, GO = {0xFFFFF6CF, 0xFFF7CB5C, 0xFFC0831F, 0xFF5E3606, 0xFFD99A2C, 0xFFFFE9A0, 0xFFA86E16};
    private static final int[][] METAL = {GO, CH, {0xFFFFE6E8, 0xFFFF8A94, 0xFFC62C3C, 0xFF4F0A14, 0xFFDC4A58, 0xFFFFC3C8, 0xFF9C1D2B}, {0xFFF1EBFF, 0xFFB9A2FF, 0xFF6B4BD0, 0xFF24145C, 0xFF8C6CEA, 0xFFDDD0FF, 0xFF4F35A6}};

    SkinRobot() {
        glow = SUN;
        okRim = 0xFFFFB71E;
        fits = 0xFF2FE387;
        bubble = BRIGHT;
        bubbleInk = INKY;
        mw = 41;
        fr = new int[]{SUN, 0xFF6E7986, 0x66000000};
    }

    @Override void place() {
        stock = at(46, 122, 48); ind = at(112, 122, 48); okey = at(164, 130, 34);
        al = at(76, 238, 50); at = at(1127, 190, 50);
        seat[0] = at(76, 382, 34);
        for (int i = 1; i < 4; i++) { seat[i] = at(232 + (3 - i) * 290, 38, 28); pile[i] = at(442 + (3 - i) * 290, 38, 36); }
        meld = at(212, 94, 828, 192);
        menu = at(12, 8, 56, 56); score = at(1070, 8, 120, 56);
        sort[0] = at(1072, 352, 114, 86); sort[1] = at(1072, 446, 114, 86);
        btnX = 1054; btnY = 306; btnH = 40; btnGap = 9;
    }

    private double time() { return still ? 1.6 : now; }

    // ------------------------------------------------------------------ lights

    /** The colours of the lamps, one after the other and round again; k: 0 to 1. */
    private static int hue(double k) {
        k = (k % 1 + 1) % 1 * LAMP.length;
        int i = (int) k;
        return Look.mix(LAMP[i % 8], LAMP[(i + 1) % 8], (float) (k - i));
    }
    private static int blend(int a, int b, double k) { return Look.mix(a, b, (float) cl(k)); }
    /** Slow waves; nothing here changes faster than about twice a second. */
    private double wave(double a, double s) { return .5 + .5 * Math.sin(time() * s + a); }
    private double[] eq(int n, double k, double o) {
        double[] v = new double[n];
        double t = time();
        for (int i = 0; i < n; i++) v[i] = cl(.2 + k * .8 * Math.abs(Math.sin(t * (1.5 + i * 7 % 5 * .21) + i * 1.9 + o) * Math.cos(t * .6 + i * .8 + o)));
        return v;
    }

    /** Letters of lamps, five by seven: every pair of digits is a row. */
    private static final Map<Character, String> LETTERS = new HashMap<>();
    static {
        String[] a = {"A0e11111f111111", "B1e11111e11111e", "C0e11101010110e", "D1e11111111111e", "E1f10101e10101f", "F1f10101e101010", "G0e11101711110f", "H1111111f111111", "I0e04040404040e", "J0702020202120c", "K11121418141211",
                "L1010101010101f", "M111b1515111111", "N11111915131111", "O0e11111111110e", "P1e11111e101010", "Q0e11111115120d", "R1e11111e141211", "S0f10100e01011e", "T1f040404040404", "U1111111111110e", "V11111111110a04", "W11111115151b11",
                "X11110a040a1111", "Y11110a04040404", "Z1f01020408101f", "00e11131519110e", "1040c040404040e", "20e11010608101f", "31f02040201110e", "402060a121f0202", "51f101e0101110e", "60608101e11110e", "71f010204080808", "80e11110e11110e",
                "90e11110f01020c", ".00000000000c0c", ",000000000c0408", ":000c0c000c0c00", "/01010204081010", "-0000001f000000", "+0004041f040400", "!04040404040004", "?0e110102040004", "·0000000c0c0000", "'04040800000000", " 00000000000000"};
        for (String s : a) LETTERS.put(s.charAt(0), s.substring(1));
    }
    private static final String MARKED = "ÇŞĞÖÜİ", PLAIN = "CSGOUI";
    /** Row and column of the dots they have more. */
    private static final int[][] MARKS = {{7, 2, 8, 1}, {7, 2, 8, 1}, {-3, 1, -3, 3, -2, 2}, {-2, 1, -2, 3}, {-2, 1, -2, 3}, {-2, 2}};

    private static double ledW(String s, double z) { return (s.length() * 6 - 1) * z; }
    private static boolean lit(String s) {
        for (char q : s.toCharArray()) if (!LETTERS.containsKey(q) && MARKED.indexOf(q) < 0) return false;
        return true;
    }

    private float[] dots = new float[512];
    private int dotN;
    private void put(double x, double y) {
        if (dotN + 2 > dots.length) dots = java.util.Arrays.copyOf(dots, dots.length * 2);
        dots[dotN++] = (float) x;
        dots[dotN++] = (float) y;
    }
    /** All the points at once, as round dots. */
    private void spray(double size, int c) {
        sp.setShader(null);
        sp.setColor(at(c, (c >>> 24) / 255. * Math.max(0, ga)));
        sp.setStrokeWidth((float) size);
        g.drawPoints(dots, 0, dotN, sp);
    }

    /** Lamps that spell s; (x, y): upper left corner, z: step. Only what lies between from and to. */
    private void led(String s, double x, double y, double z, int c, double from, double to, double halo) {
        dotN = 0;
        for (int i = 0; i < s.length(); i++) {
            double px = x + i * 6 * z;
            if (px + 5 * z < from || px > to) continue;
            char q = s.charAt(i);
            int e = MARKED.indexOf(q);
            String m = LETTERS.get(e < 0 ? q : PLAIN.charAt(e));
            if (m == null) continue;
            for (int j = 0; j < 7; j++) {
                int v = Integer.parseInt(m.substring(j * 2, j * 2 + 2), 16);
                for (int k = 0; k < 5; k++) if ((v >> 4 - k & 1) == 1) lamp(px, y, j, k, z, from, to);
            }
            if (e >= 0) for (int j = 0; j < MARKS[e].length; j += 2) lamp(px, y, MARKS[e][j], MARKS[e][j + 1], z, from, to);
        }
        if (dotN == 0) return;
        if (halo > 0) spray(z * 1.66, at(c, .2 * halo));
        spray(z * .96, c);
    }
    private void lamp(double px, double y, int j, int k, double z, double from, double to) {
        double x = px + (k + .5) * z;
        if (x >= from && x <= to) put(x, y + (j + .5) * z);
    }
    private void led(String s, double x, double y, double z, int c) { led(s, x, y, z, c, -1e6, 1e6, 1); }
    private void ledMid(String s, double x, double y, double z, int c) { led(s, x - ledW(s, z) / 2, y, z, c); }

    // ------------------------------------------------------------------ the robots; radius 1, looking at us

    private void s(String q, int c) { svg(q); fill(c); }
    private void s(String q, int c, int edge, double w) { svg(q); fill(c); stroke(edge, w); }
    private void mirrored(Runnable f) { f.run(); save(); zoom(-1, 1); f.run(); restore(); }
    private void plate(double x, double y, double w, double h, double r, int c) { rr(x, y, w, h, r); fill(c); }

    /** What a visor shows: running words, bars or eyes. */
    private void visor(double x0, double x1, double y0, double y1, String text, double[] bars, int c) {
        if (text != null) {
            double z = (y1 - y0) / 11.5, l = text.length() * 6 * z, o = time() * .55 % l;
            for (int k = 0; k < 3; k++) if (x0 - o + k * l < x1) led(text, x0 - o + k * l, (y0 + y1) / 2 - 3.5 * z, z, c, x0, x1, .8);
        } else if (bars != null) {
            double w = (x1 - x0) / bars.length, h = (y1 - y0) / 6;
            for (int i = 0; i < bars.length; i++) for (int j = 0, k = (int) Math.max(1, Math.round(bars[i] * 6)); j < k; j++) box(x0 + i * w + w * .12, y1 - (j + .86) * h, w * .76, h * .72, hue(.42 - j * .085));
        } else {
            double w = (x1 - x0) * .2, h = (y1 - y0) * .62, my = (y0 + y1) / 2;
            for (int e = -1; e < 2; e += 2) { rr((x0 + x1) / 2 + e * (x1 - x0) * .24 - w * .8, my - h * .5, w * 1.6, h, w * .4); stroke(at(c, .3), h * .3); fill(c); }
        }
    }

    private void record(double x, double y, double r, int c) {
        dot(x, y, r, 0xFF07080C);
        circ(x, y, r * .98); stroke(0xFF59636F, r * .09);
        circ(x, y, r * .8); stroke(0xFF343A44, r * .05);
        circ(x, y, r * .66); stroke(0xFF343A44, r * .05);
        dot(x, y, r * .42, c);
        dot(x, y, r * .1, 0xFF07080C);
    }

    private void jacket(int c) {
        svg("M-1.2 1.25C-1.16 .98-.72 .86-.34 .8L.34 .8C.72 .86 1.16 .98 1.2 1.25L1.2 1.7L-1.2 1.7Z");
        fill(lg(.78, 1.5, 0xFF3A3F4C, 0xFF1A1C25, 0xFF0B0C11)); stroke(0xFF05060A, .05);
        plate(-.3, .68, .6, .2, .06, 0xFF14161D);
        line(-.27, .73, .27, .73, 0xFF454C5A, .025);
        line(-.27, .8, .27, .8, 0xFF454C5A, .025);
        mirrored(() -> { svg("M.3 .84L.1 1.25L.1 1.7"); stroke(c, .045); svg("M.62 .9Q.86 1.0 .9 1.4"); stroke(at(c, .75), .035); });
    }

    /** Square: a jukebox with a wide window, records for ears. */
    private void krom(int[] m, int ear, String text, double[] bars, int c) {
        mirrored(() -> record(.8, -.02, .22, ear));
        String q = "M-.6 .72C-.76 .5-.78-.1-.7-.42C-.6-.76-.34-.86 0-.86C.34-.86 .6-.76 .7-.42C.78-.1 .76 .5 .6 .72L.38 .88L-.38 .88Z";
        svg(q); fill(lg(-.9, .9, m));
        fill(lgx(-.8, 0, .8, 0, black(.25), white(.28), white(0), black(.38)));
        stroke(0xFF11151B, .05);
        for (double x = -.16; x < .2; x += .16) line(x * .8, -.84, x * 1.25, -.46, at(m[3], .75), .045);
        s("M-.73-.34Q0-.5 .73-.34L.73 .2Q.42 .3 .16 .25L0 .14L-.16 .25Q-.42 .3-.73 .2Z", m[5], 0xFF11151B, .045);
        svg("M-.67-.28Q0-.43 .67-.28L.67 .14Q.4 .23 .19 .19L0 .07L-.19 .19Q-.4 .23-.67 .14Z"); fill(lg(-.4, .25, 0xFF252A3A, 0xFF0A0B12, 0xFF05060A));
        save(); clip();
        visor(-.6, .6, -.25, text != null ? .08 : .1, text, bars, c);
        s("M-.7-.42L-.1-.42L-.38 .3L-.7 .3Z", white(.1));
        restore();
        for (int i = 0; i < 3; i++) plate(-.27 + i * .035, .41 + i * .115, .54 - i * .07, .055, .027, 0xFF151A21);
        mirrored(() -> dot(.5, .5, .045, m[3]));
    }

    /** Round: a window like a shield, organ pipes at the sides. */
    private void altin(int[] m, String text, double[] bars, int c) {
        mirrored(() -> {
            for (double[] v : new double[][]{{.94, -.12, .34}, {.86, -.3, .46}, {.77, -.46, .54}}) {
                rr(v[0] - .055, v[1], .11, v[2] - v[1], .055); fill(lgx(v[0] - .06, 0, v[0] + .06, 0, m[1], m[0], m[2], m[3])); stroke(0xFF2A1602, .03);
            }
        });
        svg("M0-.92C.5-.92 .78-.6 .78-.1C.78 .42 .5 .9 0 .92C-.5 .9-.78 .42-.78-.1C-.78-.6-.5-.92 0-.92Z"); fill(lg(-.95, .95, m));
        fill(lgx(-.8, 0, .8, 0, black(.22), white(.34), white(0), black(.36)));
        stroke(0xFF2A1602, .05);
        s("M-.62-.5Q0-.8 .62-.5Q.68-.02 .16 .62Q0 .74-.16 .62Q-.68-.02-.62-.5Z", m[5], 0xFF2A1602, .045);
        svg("M-.55-.45Q0-.7 .55-.45Q.58-.03 .12 .54Q0 .64-.12 .54Q-.58-.03-.55-.45Z"); fill(lg(-.6, .6, 0xFF2E2418, 0xFF0D0A08, 0xFF050403));
        save(); clip();
        if (bars != null) visor(-.5, .5, -.4, .3, null, bars, c); else visor(-.47, .47, text != null ? -.36 : -.42, text != null ? .02 : 0, text, null, c);
        s("M-.6-.7L-.02-.7L-.4 .5L-.6 .5Z", white(.12));
        restore();
        mirrored(() -> { svg("M.3 .76Q.5 .6 .6 .36"); stroke(at(m[3], .55), .035); });
        dot(0, -.8, .05, m[3]);
    }

    /** One of them for every seat: 0 gold (the human), 1 chrome, 2 red, 3 violet. */
    private void bot(int i, double x, double y, double r, String text, double[] bars, int c, boolean coat) {
        save();
        move(x, y); zoom(r, r);
        if (coat) jacket(SEAT[i]);
        if (i % 2 == 0) altin(METAL[i], text, bars, c); else krom(METAL[i], SEAT[i], text, bars, c);
        restore();
    }

    // ------------------------------------------------------------------ pyramid, floors, beams

    interface Tint { int of(int row, int place); }

    private void up(double a, double t, double s, double d) { double e = s * .07; m(a + e, t + d - e * .6); l(a + s / 2, t + e); l(a + s - e, t + d - e * .6); p.close(); }
    private void down(double a, double t, double s, double d) { double e = s * .07; m(a + e, t + e * .6); l(a + s - e, t + e * .6); l(a + s / 2, t + d - e); p.close(); }

    /** n rows of triangles; the two sides are alike, so they are painted together. */
    private void pyramid(double x, double y, double w, double h, int n, Tint f) {
        double s = w / n, d = h / n;
        for (int j = 0; j < n; j++) for (int i = 0; i <= j; i++) {
            double left = x - (j + 1) * s / 2 + i * s / 2, right = x + (j + 1) * s / 2 - i * s / 2 - s, t = y + j * d;
            p.rewind();
            if (i % 2 == 0) { up(left, t, s, d); if (i < j) up(right, t, s, d); } else { down(left, t, s, d); if (i < j) down(right, t, s, d); }
            fill(f.of(j, i));
        }
    }
    /** Slow waves of light from its middle. */
    private Tint waves(int n) {
        double t = time();
        return (j, i) -> {
            double d = Math.hypot(j - n * .62, (i - j) * .55), v = .5 + .5 * Math.sin(t * 1.35 - d * 1.05);
            return blend(0xFF12131C, hue(.02 + d * .075 + t * .02), .2 + .8 * v * v);
        };
    }
    private void bigPyramid(double x, double y, double w, double h) {
        poly(x, y - 3, x + w / 2 + 4, y + h + 2, x - w / 2 - 4, y + h + 2); fill(0xFF07080D);
        pyramid(x, y, w, h, 9, waves(9));
        poly(x, y - 2, x + w / 2 + 2, y + h + 1, x - w / 2 - 2, y + h + 1); stroke(0xFFDCE4EB, 2.6);
    }

    private void beams(double x, double y, int n, double a) {
        for (int i = 0; i < n; i++) {
            double t = Math.PI + Math.PI * (i + .5) / n;
            poly(x, y, x + Math.cos(t - .035) * 1100, y + Math.sin(t - .035) * 1100, x + Math.cos(t + .035) * 1100, y + Math.sin(t + .035) * 1100);
            fill(rg(x, y, 20, 640, at(hue(i / (double) n), a), at(hue(i / (double) n), 0)));
        }
    }

    /** The floor from above, darker towards the middle. Slow: only for kept pictures. */
    private void floor() {
        all(INKY);
        int a = (int) Math.floor(x0 / 60), b = (int) Math.ceil(x1 / 60), c = (int) Math.floor(y0 / 60), d = (int) Math.ceil(y1 / 60);
        for (int j = c; j < d; j++) for (int i = a; i < b; i++) {
            double far = Math.hypot((i - 9.5) / 9.5, (j - 4) / 4.5), v = .5 + .5 * Math.sin(i * .55 + j * .9 + Math.sin(j * 1.7 + i * .3) * 2), k = (.035 + .2 * v * v) * cl(far * 1.1 - .12);
            int col = hue(i * .045 + j * .07);
            rr(i * 60 + 1.5, j * 60 + 1.5, 57, 57, 4); fill(at(col, k));
            if (k > .1) { rr(i * 60 + 12, j * 60 + 12, 36, 36, 4); fill(at(col, k * .5)); }
        }
    }

    private static final int ROWS = 8, COLS = 24;
    private Bitmap cells;
    private final int[] cell = new int[ROWS * COLS];
    private final Paint blocks = new Paint();
    private final Matrix lay = new Matrix();
    /** The floor running away to the horizon: a tiny picture, one point for each square, laid down row by row. */
    private void runway(double hy, double cx) {
        double t = time(), low = y1 + 2, far = hy + 3;
        if (cells == null) cells = Bitmap.createBitmap(COLS, ROWS, Bitmap.Config.ARGB_8888);
        for (int j = 0; j < ROWS; j++) for (int i = 0; i < COLS; i++) {
            int k = i - COLS / 2;
            double v = .5 + .5 * Math.sin(t * .6 + k * .8 + j * 1.1 + Math.sin(k + j * 2) * 1.5);
            cell[j * COLS + i] = at(hue(.55 + k * .05 + j * .03 + t * .012), .1 + .42 * v * v);
        }
        cells.setPixels(cell, 0, COLS, 0, 0, COLS, ROWS);
        blocks.setFilterBitmap(false); // squares, not a haze
        blocks.setAlpha(Math.round(255 * Math.max(0, Math.min(1, ga))));
        for (int j = 0; j < ROWS; j++) {
            float a = (float) (far + (low - far) * Math.pow(j / (double) ROWS, 1.7)), b = (float) (far + (low - far) * Math.pow((j + 1.) / ROWS, 1.7));
            float ka = (float) (COLS / 2 * 150 * (.12 + .88 * (a - hy) / (low - hy))), kb = (float) (COLS / 2 * 150 * (.12 + .88 * (b - hy) / (low - hy))), c = (float) cx;
            lay.setPolyToPoly(new float[]{0, j, COLS, j, COLS, j + 1, 0, j + 1}, 0, new float[]{c - ka, a, c + ka, a, c + kb, b, c - kb, b}, 0, 4);
            g.save();
            g.clipRect(x0 - 2, a, x1 + 2, b);
            g.concat(lay);
            g.drawBitmap(cells, 0, 0, blocks);
            g.restore();
        }
        p.rewind();
        for (int j = 0; j <= ROWS; j++) { double y = far + (low - far) * Math.pow(j / (double) ROWS, 1.7); m(x0 - 2, y); l(x1 + 2, y); }
        for (int i = -COLS / 2; i <= COLS / 2; i++) { double ka = .12 + .88 * (far - hy) / (low - hy); m(cx + i * 150 * ka, far); l(cx + i * 150, low); }
        stroke(INKY, 2.4);
    }

    /** Black glass in a chrome edge. */
    private void glass(double x, double y, double w, double h, double r) {
        rr(x, y + 4, w, h, r); fill(black(.45));
        rr(x, y, w, h, r); fill(lg(y, y + h, 0xF21D202C, 0xF20F1119, 0xF208090E));
        rr(x + 1, y + 1, w - 2, h - 2, r - 1); stroke(lgx(x, y, x + w, y + h, 0xFFE9EFF5, 0xFF59636F, 0xFF353C46, 0xFFB4BFCB), 2);
    }
    private Shader gold(double y, double h) { return lg(y, y + h, 0xFFFFF3C4, 0xFFF7CB5C, 0xFFD9972A, 0xFFF3C04F); }
    private void steel(double x, double y, double w, double h, double r, boolean hit) { rr(x, y, w, h, r); fill(lg(y, y + h, 0xFF363B4A, 0xFF1B1D26)); stroke(hit ? WHITE : EDGE, 2); }

    // ------------------------------------------------------------------ the table

    @Override void page() { all(lg(0, H, 0xFF0B0A16, 0xFF160E30, 0xFF0A0912)); beams(1040, 560, 9, .2); }

    @Override void bg() {
        floor();
        glass(196, 84, 858, 212, 14);
        save();
        rr(198, 86, 854, 208, 12); clip();
        for (int i = 1; i < 14; i++) line(196 + i * 61.3, 84, 196 + i * 61.3, 296, rgba(120, 140, 190, .075), 1);
        for (int i = 1; i < 4; i++) line(196, 84 + i * 53, 1054, 84 + i * 53, rgba(120, 140, 190, .075), 1);
        pyramid(958, 196, 150, 96, 5, (j, i) -> at(hue(.5 + j * .07 + (i - j) * .03), .1));
        restore();
        // the rack: a bar of chrome with two slots
        rr(142, 358, 916, 180, 16); fill(black(.5));
        rr(142, 352, 916, 182, 16); fill(lg(352, 534, 0xFFFFFFFF, 0xFFB4BFCB, 0xFF56606D, 0xFF20252D, 0xFF7A8693, 0xFFDDE4EB, 0xFF6E7986)); stroke(0xFF14171D, 2);
        for (int y = 362; y < 500; y += 85) { rr(154, y, 892, 76, 9); fill(lg(y, y + 76, 0xFF08090D, 0xFF171A23, 0xFF242833)); stroke(0xFF0A0B10, 2); }
        pocket(al.x, al.y, al.w, "Al");
        pocket(at.x, at.y, at.w, "At");
        txt("gösterge", 112, 175, 14.5, SOFT, MID, COND);
        txt("okey", 164, 175, 14.5, 0xFFFFD98A, MID, COND);
        steel(12, 8, 56, 56, 12, false);
        plate(30, 24, 7, 24, 2, SUN); plate(43, 24, 7, 24, 2, SUN);
        txt(kind, 78, 31, 19, BRIGHT, LEFT, COND, 112);
        txt(lap.isEmpty() ? pen : lap + " · " + pen, 78, 53, 15.5, SOFT, LEFT, COND, 112);
        steel(1070, 8, 120, 56, 12, false);
        double[] v = {.4, .75, 1, .6, .85, .5};
        for (int i = 0; i < 6; i++) plate(1083 + i * 7.4, 50 - 6 - v[i] * 22, 5.4, 6 + v[i] * 22, 1.5, hue(i * .12));
        txt("Skor", 1157, 42, 18, BRIGHT, MID, COND);
    }

    /** The lamps along the rack. */
    @Override void under() {
        for (int j = 0; j < 2; j++) for (int i = 0; i < 32; i++) dot(174 + i * 27.4, 433.5 + j * 85, 1.9, at(hue(i / 32. + j * .5 + time() * .02), .35 + .5 * wave(-i * .56, 1.4)));
    }

    @Override void pocket(double x, double y, double w, String s) {
        double h = w * 1.36;
        rr(x - w / 2 - 8, y - h / 2 - 8, w + 16, h + 16, 10); fill(0xFF0A0B11); stroke(at(s.equals("At") ? SUN : 0xFF2FD3F5, .6), 2.6);
        if (!s.isEmpty()) txt(s, x, y + h / 2 + 26, 16.5, SOFT, MID, COND);
    }

    @Override void seat(int i) {
        At s = seat[i];
        boolean on = turn == i;
        double x = s.x - 36;
        rr(x, 6, 278, 64, 12); fill(at(0xFF10131C, on ? 1 : .86)); stroke(on ? SEAT[i] : 0xFF434B59, on ? 3 : 1.6);
        if (on) { rr(x - 3, 3, 284, 70, 14); stroke(at(SEAT[i], .35), 4); }
        person(s.x, s.y, 25, i, SEAT[i], 0x66000000);
        if (on) ring(s.x, s.y, 29.5, left[i], SEAT[i], 3.6, 0xFF2C3140);
        txt(name[i] + (partners && i == 2 ? " (eşin)" : ""), x + 74, 32, 20, BRIGHT, LEFT, COND, 146);
        String n = Integer.toString(count[i]);
        led(n, x + 75, 43, 2.3, SEAT[i]);
        double w = x + 82 + ledW(n, 2.3) + txt("taş", x + 82 + ledW(n, 2.3), 58, 15, SOFT, LEFT, COND);
        if (opened[i]) txt("AÇTI", w + 9, 58, 15, MINT, LEFT, COND);
        rr(x + 226, 11, 40, 54, 6); stroke(0xFF39404D, 1.6);
    }

    @Override void me() {
        At s = seat[0];
        person(s.x, s.y, 33, 0, SEAT[0], 0x66000000);
        ring(s.x, s.y, 39, mine() ? left[0] : 0, left[0] < .2 ? LAMP[0] : SUN, 5, 0xFF2C3140);
        rr(12, 430, 124, 102, 10); fill(0xFF08090E); stroke(0xFF4A5362, 1.8);
        if (gauge >= 0) {
            boolean ok = gauge >= bar;
            bars(Integer.toString(gauge), 58, 460, 34, 70); fill(ok ? MINT : SUN);
            txt("/" + bar, 128, 472, 16, SOFT, RIGHT, COND);
            for (int i = 0, lit = (int) Math.round(12 * cl(gauge / (double) bar)); i < 12; i++) { double h = 8 + i * 2; plate(22 + i * 8.8, 523 - h, 6.6, h, 1.4, i < lit ? ok ? MINT : blend(0xFFFF8A1F, 0xFFFFE14A, i / 10.) : 0xFF2A2D38); }
        } else {
            bars(Integer.toString(count[0]), 74, 468, 40, 80); fill(SUN);
            txt(opened[0] ? "taş · açtın" : "taş", 74, 516, 17, opened[0] ? MINT : SOFT, MID, COND, 112);
        }
    }

    @Override void status(String s) {
        double w = Math.max(120, room);
        rr(152, 308, w, 36, 5); fill(0xFF050509); stroke(0xFF2C3140, 1.4);
        String u = up(s).replace("…", "");
        int c = turn > 0 ? SEAT[turn] : SUN;
        double z = Math.min(2.6, (w - 20) / ledW(u, 1));
        if (z >= 1.95 && lit(u)) led(u, 162, 326 - 3.5 * z, z, c); else two(s, 162, 332, 18, c, COND, w - 20);
    }

    @Override double btnW(String s, boolean main) { return wid(s, 18, COND) + (main ? 44 : 32); }
    @Override void btn(String s, double x, double y, double w, double h, boolean main, boolean hit) {
        double d = hit ? 2 : 0, z = h > 48 ? 24 : 18;
        rr(x, y + 4, w, h, 9); fill(main ? 0xFF6B3F07 : 0xFF030306);
        rr(x, y + d, w, h, 9);
        if (main) { fill(gold(y, h)); stroke(0xFFFFF8DC, 1.4); }
        else {
            int c = LAMP[Math.floorMod(s.hashCode(), 6) + 2];
            fill(lg(y, y + h, 0xFF363B4A, 0xFF22252F, 0xFF181A22)); stroke(0xFF5B6475, 1.4);
            plate(x + w * .2 - 3, y + h - 9 + d, w * .6 + 6, 8, 4, at(c, .22));
            plate(x + w * .2, y + h - 6.5 + d, w * .6, 3, 1.5, c);
        }
        txt(s, x + w / 2, y + h / 2 + z * .34 + d - (main ? 0 : 2), z, main ? BROWN : BRIGHT, MID, COND, w - 14);
    }

    @Override void mark(int o, double x, double y, double w, double h) {
        plate(x - 3, y + h - 2, w + 4, 9, 4, at(SEAT[o], .22));
        plate(x, y + h + 1, w - 2, 4, 2, SEAT[o]);
    }

    @Override void sign(double x, double y, double w, double h, int col, double a) {
        rr(x, y + 4, w, h, 9); fill(black(.4 * a));
        rr(x, y, w, h, 9); fill(at(0xFF0B0C13, .96 * a)); stroke(at(col, a), 3);
    }
    @Override Typeface signFace() { return COND; }

    /** The sound rises behind the word. */
    @Override void front() {
        double e = now - noteAt;
        boolean many = deed.equals("ek");
        if (e < 0 || e > 1.55 || !many && !deed.equals("ac")) return;
        double k = still ? 1 : out(e / .3) * cl((1.55 - e) / .35);
        String s = many ? "HEPSİ İŞLENDİ!" : "EL AÇILDI!";
        double z = 6, w = ledW(s, z) + 60;
        save();
        ga *= k;
        for (int i = 0; i < 28; i++) {
            double h = 30 + 150 * k * Math.abs(Math.sin(i * 1.9 + e * 2.2) * Math.cos(i * .8 + e));
            plate(204 + i * 30.2, 292 - h, 24, h, 3, at(hue(i / 28.), .55));
        }
        glass(625 - w / 2, 150, w, 84, 14);
        ledMid(s, 625, 174, z, SUN);
        restore();
    }

    /** Pads of a drum machine: three bars that climb, two records that are alike. */
    @Override void sortKey(int i, boolean hit) {
        At s = sort[i];
        int c = i == 0 ? 0xFF2FD3F5 : 0xFFFF4FBE;
        double d = hit ? 3 : 0, y = s.y + d;
        plate(s.x, s.y + 5, s.w, 84, 12, 0xFF020204);
        rr(s.x, y, s.w, 84, 12); fill(lg(y, y + 84, 0xFFF1F5F9, 0xFF6E7986, 0xFFB9C4D0));
        rr(s.x + 5, y + 5, s.w - 10, 74, 9); fill(rg(s.x + 57, y + 34, 4, 74, blend(c, INKY, hit ? .1 : .42), blend(c, INKY, .86))); stroke(0xFF0A0B10, 1.6);
        if (i == 0) for (int k = 0; k < 3; k++) { double h = 14 + k * 9; plate(s.x + 24 + k * 24, y + 47 - h, 18, h, 3, k == 2 ? WHITE : blend(c, WHITE, .35 + k * .2)); }
        else for (int k = 0; k < 2; k++) record(s.x + 40 + k * 34, y + 31, 15.5, WHITE);
        txt(i == 1 ? "Çift" : "Seri", s.x + 57, y + 70, 20, WHITE, MID, COND);
    }

    // ------------------------------------------------------------------ the screens

    /** Colour of the open page of the settings. */
    private int tint = SUN;
    @Override void lab(String s, double x, double y, double max) { txt(s, x, y, 19.5, BRIGHT, LEFT, COND, max); }
    @Override void sub(String s, double x, double y, double max) { txt(s, x, y, 16.5, SOFT, LEFT, COND, max); }
    @Override void track(double x, double y, double w, int n, double k) {
        rr(x, y - 19, w, 38, 8); fill(0xFF050507); stroke(0xFF343A47, 1.5);
        rr(x + k * w / n + 3, y - 16, w / n - 6, 32, 6); fill(lg(y - 16, y + 16, blend(tint, WHITE, .4), tint));
    }
    @Override void opt(String s, double x, double y, double w, boolean on, boolean hit, double k) { txt(s, x, y + 6.5, 18, on ? 0xFF120B02 : hit ? WHITE : SOFT, MID, COND, w - 8); }
    @Override void tog(double x, double y, double k, boolean on) {
        rr(x, y - 16, 62, 32, 7); fill(0xFF050507); stroke(EDGE, 2);
        rr(x + 3 + 28 * k, y - 13, 28, 26, 4); fill(blend(0xFF454C5A, tint, k));
        for (int d = -4; d < 5; d += 4) line(x + 17 + 28 * k + d, y - 6, x + 17 + 28 * k + d, y + 6, black(.4), 1.6);
    }
    @Override void startKey(String s, double x, double y, double w, double h, Runnable act) { btn(s, x, y, w, h, true, key(s, x, y, w, h, act)); }

    /** A record player. */
    private void deck(int i, double x, double y, Item o) {
        int c = new int[]{0xFFE0313C, 0xFF2C62E8, 0xFF8A4FE8}[i];
        boolean on = key(o.name, x, y, 276, 134, o.act);
        save();
        move(x, y + (on ? 3 : 0));
        plate(0, on ? 3 : 6, 276, 134, 14, black(.55));
        rr(0, 0, 276, 134, 14); fill(lg(0, 134, 0xFF3A4050, 0xFF1D202A, 0xFF11131A)); stroke(lgx(0, 0, 276, 134, 0xFFF1F5F9, 0xFF5A6470, 0xFFAAB5C1), 2);
        dot(70, 68, 58, 0xFF0A0B10);
        circ(70, 68, 57); stroke(0xFFAEB9C5, 1.6);
        dot(70, 68, 53, 0xFF050507);
        for (int r = 49; r > 32; r -= 4) { circ(70, 68, r); stroke(0xFF23262F, 1.2); }
        save();
        move(70, 68); turn(time() * .85 + i);
        for (double a = 0; a < 4; a += Math.PI) { poly(0, 0, Math.cos(a) * 52, Math.sin(a) * 52, Math.cos(a + .42) * 52, Math.sin(a + .42) * 52); fill(white(.13)); }
        dot(0, 0, 27, c);
        circ(0, 0, 24); stroke(white(.5), 1);
        if (i == 0) for (int k = 0; k < 3; k++) { plate(-19 + k * 13, -9, 11.5, 16, 2, WHITE); bars(Integer.toString(5 + k), -13.2 + k * 13, -1, 10.5, 7); fill(0xFFD4141F); }
        else if (i == 1) { bars("101", 0, 0, 17, 36); fill(WHITE); }
        else { bot(0, -11, 0, 10.5, null, null, MINT, false); bot(1, 11, 0, 10.5, null, null, 0xFFFF3B45, false); }
        restore();
        dot(70, 68, 2.6, 0xFFDCE4EB);
        line(134, 22, 128, 58, 0xFF6E7986, 6); line(134, 22, 128, 58, 0xFFE9EFF5, 3.4); line(128, 58, 107, 82, 0xFFE9EFF5, 3.4);
        save(); move(105, 84); turn(.72); rr(-5, -6, 10, 15, 2); fill(0xFF14161D); stroke(0xFFDCE4EB, 1.6); restore();
        dot(134, 22, 9, 0xFF7D8996); dot(134, 22, 5, 0xFFF1F5F9);
        txt(o.name, 152, 54, 25, BRIGHT, LEFT, COND, 114);
        txt(o.about, 152, 77, 15.5, SOFT, LEFT, COND, 114);
        double[] v = eq(9, on ? 1.1 : .75, i * 2);
        for (int k = 0; k < 9; k++) for (int n = 0; n < 5; n++) box(152 + k * 12.6, 113 - n * 5.4, 10, 3.8, n < Math.round(v[k] * 5) ? blend(c, WHITE, n * .09) : 0xFF2A2D38);
        restore();
    }

    private void side(double x, Item o, String big, int c, Runnable icon) {
        boolean on = key(o.name, x, 164, 294, 102, o.act);
        save();
        move(x, 164 + (on ? 3 : 0));
        glass(0, 0, 294, 102, 12);
        icon.run();
        txt(o.name, 92, 34, 22, BRIGHT, LEFT, COND, 190);
        led(big, 92, 46, Math.min(2.35, 188 / ledW(big, 1)), c);
        txt(o.about, 92, 86, 15.5, SOFT, LEFT, COND, 190);
        restore();
    }

    @Override void menu(double t) {
        cached("m", () -> { all(lg(0, 330, 0xFF07060F, 0xFF150D33, 0xFF2A1150)); beams(600, 44, 11, .34); });
        runway(322, 600);
        part(en(0, t), 0, -30, () -> bigPyramid(600, 18, 462, 306));
        part(en(3, t), -60, 20, () -> bot(0, 492, 226 + Math.sin(time() * .9) * 2.2, 82, null, eq(7, 1.05, 0), 0, true));
        part(en(3, t), 60, 20, () -> bot(1, 708, 226 + Math.sin(time() * .9 + 1.4) * 2.2, 82, "HADİ OYNAYALIM · İYİ OYUNLAR · TAŞLAR HAZIR · ", null, 0xFFFF4048, true));
        part(en(1, t), -50, 0, () -> {
            still("w", 24, 20, 302, 102, () -> { glass(28, 24, 294, 92, 12); for (int j = 0; j < 11; j++) for (int i = 0; i < 35; i++) dot(43 + i * 7.85, 34 + j * 7.2, 1.25, 0xFF23263A); });
            for (int i = 0; i < 4; i++) led("OKEY".substring(i, i + 1), 175 - ledW("OKEY", 9.2) / 2 + i * 55.2, 38, 9.2, hue(i * .14 - time() * .03));
            txt("Üç rakibe karşı, internetsiz ve reklamsız", 175, 142, 15.5, SOFT, MID, COND, 290);
        });
        part(en(2, t), -50, 0, () -> side(28, daily, DD + " " + up(MM), SUN, () -> {
            record(48, 50, 30, SUN);
            double a = time() * .5;
            line(48 + Math.cos(a) * 14, 50 + Math.sin(a) * 14, 48 + Math.cos(a) * 27, 50 + Math.sin(a) * 27, white(.25), 3);
            dot(48, 50, 13, SUN);
            bars(DD, 48, 50, 13, 17); fill(0xFF201403);
        }));
        part(en(2, t), 50, 0, () -> side(878, cup, "KUPA · SEFER", 0xFF2FD3F5, () -> trophy(48, 50, 58, 0xFFF7CB5C, 0xFFD99A2C, 0xFF98A4B1)));
        part(en(1, t), 50, 0, () -> {
            Item o = main();
            double d = key(o.name, 878, 24, 294, 92, o.act) ? 3 : 0;
            plate(878, 32, 294, 92, 16, 0xFF5B3406);
            rr(878, 24 + d, 294, 92, 16); fill(lg(24, 116, 0xFFFFF8DC, 0xFFF9D46E, 0xFFC98A22, 0xFF8E5A10, 0xFFE3A93A, 0xFFFFE08A)); stroke(0xFFFFF8DC, 2);
            poly(906, 50 + d, 906, 90 + d, 940, 70 + d); fill(BROWN);
            txt(o.name, 956, 67 + d, 30, BROWN, LEFT, COND, 200);
            txt(o.about, 956, 92 + d, 16.5, BROWN, LEFT, COND, 200);
        });
        footer(1172, 142, RIGHT, SOFT);
        // the desk
        poly(20, 338, 1180, 338, 1200, H, x1 + 4, H, x1 + 4, y1 + 4, x0 - 4, y1 + 4, x0 - 4, H, 0, H); fill(lg(338, H, 0xFF2B2F3B, 0xFF171922, 0xFF0C0D13));
        line(20, 338, 1180, 338, 0xFFF1F5F9, 3);
        line(18, 342, 1182, 342, 0xFF59636F, 2);
        for (int i = 0; i < 3; i++) { int j = i; part(en(4 + i, t), 0, 60, () -> deck(j, 166 + j * 296, 348, games[j])); }
        for (int e = 0; e < 2; e++) for (int i = 0; i < 3; i++) {
            double x = (e == 1 ? 1072 : 56) + i * 34, v = .5 + .32 * Math.sin(time() * .35 + i * 2.1 + e * 3), y = 362 + 84 * (1 - v), a = -2.2 + v * 2.6;
            int c = hue(i * .13 + e * .45);
            plate(x - 2.5, 362, 5, 84, 2.5, 0xFF050507);
            plate(x - 2.5, y, 5, 84 * v, 2.5, at(c, .9));
            plate(x - 11, y - 7, 22, 14, 3, 0xFFD5DDE5);
            line(x - 8, y, x + 8, y, 0xFF1D2129, 1.6);
            dot(x, 464, 9, 0xFF0A0B10);
            circ(x, 464, 9); stroke(0xFF98A4B1, 2);
            line(x, 464, x + Math.cos(a) * 8, 464 + Math.sin(a) * 8, c, 2.6);
        }
        for (int i = 0; i < small.length; i++) {
            Item o = small[i];
            double x = 166 + i * 222;
            part(en(7 + i, t), 0, 40, () -> btn(o.name, x, 492, 202, 39, false, key(o.name, x, 488, 202, 48, o.act)));
        }
    }

    /** Modules in a rack. */
    @Override void settings(double t) {
        cached("s", () -> {
            page();
            for (int x = 27; x < 1200; x += 1146) for (int i = 0; i < 9; i++) { dot(x, 98 + i * 52, 5.5, 0xFF3A414D); dot(x, 98 + i * 52, 2.4, 0xFF07080C); }
            glass(280, 84, 878, 440, 16);
        });
        steel(28, 22, 104, 44, 10, key("Geri", 28, 18, 104, 52, onBack));
        txt("‹  Geri", 80, 51, 19, BRIGHT, MID, COND);
        led("AYARLAR", 156, 29, 4.4, 0xFFFF8A5A);
        for (int i = 0; i < tabs.size(); i++) {
            Tab q = tabs.get(i);
            int j = i, c = TABS[i];
            part(en(1 + i, t), -40, 0, () -> {
                double y = 92 + j * 86;
                boolean on = tab == j, hit = key(q.name, 44, y, 214, 76, () -> pick(j));
                plate(44, y + 4, 214, 76, 12, black(.5));
                rr(44, y, 214, 76, 12);
                fill(on ? lg(y, y + 76, blend(c, WHITE, .45), c, blend(c, INKY, .3)) : lg(y, y + 76, 0xFF343947, 0xFF1E2029)); stroke(on ? WHITE : hit ? c : 0xFF59636F, 2);
                if (j == 0) bot(1, 84, y + 38, 19, null, null, on ? 0xFFFF3B45 : c, false);
                else if (j == 1) { tile(75, y + 38, 22, "1", 2, -11, 1); tile(93, y + 38, 22, "7", 0, 9, 1); }
                else if (j == 2) { save(); move(84, y + 21); pyramid(0, 0, 38, 32, 3, (r, k) -> on ? 0xFF120B02 : hue(r * .13 + k * .05)); restore(); }
                else for (int k = 0; k < 5; k++) { double v = new double[]{12, 24, 32, 19, 9}[k]; plate(67 + k * 7.4, y + 38 - v / 2, 5, v, 2, on ? 0xFF120B02 : c); }
                txt(q.name, 118, y + 46, 23, on ? 0xFF120B02 : BRIGHT, LEFT, COND);
            });
        }
        bot(0, 152, 500, 58, null, eq(7, 1, 0), 0, false);
        tint = TABS[tab];
        rows(tabs.get(tab).rows, 306, 94, 830, 420, 226, t - .1, 92);
    }

    /** The side of the pyramid comes down from the left; one of them has fallen asleep. */
    @Override void pause(double t) {
        blurred(0, false);
        all(rgba(6, 5, 14, .5));
        double low = y1 + 4, end = 452 + 312 * low / H, top = 452 + 312 * (y0 - 4) / H;
        part(come(t, .45), -760, 0, () -> {
            poly(x0 - 800, y0 - 4, top, y0 - 4, end, low, x0 - 800, low); fill(lg(0, H, 0xFF14151F, 0xFF0B0C12, 0xFF08080D));
            double[] fade = {1, .86, .6, .36, .2, .1, .05};
            for (int j = (int) Math.floor(y0 / 54); j * 54 < low; j++) for (int i = 0; i < 7; i++) {
                double xx = 452 + (j + 1) * 31.2 - i * 31 - 31, y = j * 54, v = wave(j * .55 + i * .75, 1.1);
                if (i % 2 == 1) poly(xx - 29, y + 52.5, xx + 29, y + 52.5, xx, y + 2.5); else poly(xx - 29, y + 1.5, xx + 29, y + 1.5, xx, y + 51.5);
                fill(blend(0xFF101119, hue(.62 + j * .05 - i * .035 + time() * .015), (.16 + .84 * v * v) * fade[i]));
            }
            line(top, y0 - 4, end, low, 0xFF3E4753, 9);
            line(top, y0 - 4, end, low, 0xFFF4F8FB, 4);
            plate(44, 34, 11, 36, 3, SUN); plate(62, 34, 11, 36, 3, SUN);
            led("DURDU", 90, 35, 4.8, SUN);
            txt(line(), 44, 98, 17, SOFT, LEFT, COND, 440);
        });
        int n = items.size();
        double h = n > 4 ? 48 : 54, step = Math.min(66, (394 - 114) / (double) n);
        for (int i = 0; i < n; i++) {
            Item o = items.get(i);
            int j = i, c = new int[]{SUN, 0xFF2FD3F5, 0xFF3FE07C, 0xFFA45CFF, 0xFFFF4FBE}[i % 5];
            part(en(1 + i, t), -80, 0, () -> {
                double y = 114 + j * step, w = 390 + j * 16;
                boolean hit = key(o.name, 40, y, w, h, o.act);
                rr(40, y, w, h, 10);
                if (j == 0) { fill(gold(y, h)); stroke(0xFFFFF8DC, 1.6); }
                else { fill(hit ? 0xFF2C303E : 0xFF1C1F29); stroke(hit ? c : 0xFF454D5B, 1.8); plate(40, y + 9, 5, h - 18, 2.5, c); }
                txt(o.name, 64, y + h / 2 + 8, 24, j == 0 ? BROWN : BRIGHT, LEFT, COND, w - 80);
                ico(o.icon, 40 + w - 28, y + h / 2, 22, j == 0 ? BROWN : c, 2.4);
            });
        }
        tint = SUN;
        part(en(5, t), -60, 0, () -> rows(audio, 44, 404, 560, 130, 104, t - .3, 44));
        part(en(3, t), 80, 0, () -> {
            glass(812, 120, 350, 330, 16);
            save();
            rr(814, 122, 346, 326, 14); clip();
            pyramid(987, 146, 420, 310, 8, (j, i) -> blend(0xFF0D0E15, hue(.6 + j * .05), .16 + .12 * wave(j * .8 + i * .3, .7)));
            bot(1, 987, 312, 96, "Z Z Z   BEKLİYORUM   ", null, 0xFFFF4048, true);
            restore();
            led("Z", 1096, 196 - 6 * wave(0, .9), 4, white(.8));
            led("Z", 1126, 168 - 6 * wave(1, .9), 2.8, white(.6));
        });
    }

    /** A number up to its right end. */
    private void number(String v, double x, double y, double h, int c) {
        if (!v.matches("-?\\d+")) { txt(v, x, y + h * .36, h, c, RIGHT, COND); return; }
        String s = v.startsWith("-") ? v.substring(1) : v;
        double w = -15;
        for (char q : s.toCharArray()) w += q == '1' ? 39 : 75;
        w *= h / 100;
        bars(s, x - w / 2, y, h, 999); fill(c);
        if (s != v) plate(x - w - h * .5, y - h * .09, h * .34, h * .18, 1, c);
    }

    @Override void end(double t) {
        cached("e", () -> { all(lg(0, H, 0xFF07060F, 0xFF1D1040, 0xFF2A1150)); beams(262, 96, 11, .32); });
        runway(408, 262);
        int who = best();
        part(en(0, t), 0, 30, () -> bigPyramid(262, 42, 494, 366));
        if (who >= 0) part(en(2, t), 0, 60, () -> bot(who, 262, 330 + Math.sin(time() * 1.1) * 3, 118, null, eq(7, 1.15, 0), 0, true));
        if (!still && res.mine) {
            Rnd r = new Rnd(5);
            for (int i = 0; i < 34; i++) {
                double x = r.n() * 540, v = 26 + r.n() * 34, y = (r.n() * 600 + now * v) % 600 - 30, s = 5 + r.n() * 7;
                save(); move(x + Math.sin(now * .8 + i) * 9, y); turn(now * .7 + i);
                plate(-s / 2, -s / 2, s, s, 1.5, at(hue(i / 34.), .85));
                restore();
            }
        }
        part(en(1, t), 0, -30, () -> {
            rr(42, 464, 440, 62, 12); fill(0xFF07080D); stroke(0xFFF7CB5C, 2.6);
            String s = up(res.head);
            double z = Math.min(4.6, 408 / ledW(s, 1));
            if (lit(s)) ledMid(s, 262, 496 - 3.5 * z, z, SUN); else txt(res.head, 262, 505, 30, SUN, MID, COND, 410);
        });
        part(en(2, t), 60, 0, () -> {
            glass(548, 26, 624, 390, 16);
            txt(where(), 572, res.detail.isEmpty() ? 60 : 51, 18, SOFT, LEFT, COND, res.table ? 440 : 330);
            if (!res.table) txt("bu el", 960, 51, 16, SOFT, RIGHT, COND);
            txt("toplam " + res.unit, 1148, 51, 16, SOFT, RIGHT, COND);
            if (!res.detail.isEmpty()) txt(res.detail, 572, 71, 15, BRIGHT, LEFT, COND, 576);
        });
        int most = 1;
        for (String s : res.total) most = Math.max(most, Math.abs(Integer.parseInt(s)));
        for (int i = 0; i < 4; i++) {
            int s = res.order[i], j = i, sum = Integer.parseInt(res.total[s]), all = most;
            boolean win = s == who, good = res.unit.equals("puan");
            part(en(4 + i, t), 60, 0, () -> {
                double y = 80 + j * 82, k = still ? 1 : io((t - .5 - j * .1) / .9);
                rr(562, y, 596, 75, 11); fill(win ? rgba(255, 200, 61, .14) : 0xFF171A24); stroke(win ? SUN : 0xFF333A47, win ? 2.4 : 1.4);
                person(604, y + 37, 27, s, SEAT[s], 0x66000000);
                txt(name[s], 648, y + 32, 22, BRIGHT, LEFT, COND, 200);
                long lamps = Math.max(1, Math.round(22 * Math.max(0, sum) / (double) all * k));
                for (int q = 0; q < 22; q++) plate(648 + q * 9.9, y + 44, 7.6, 15, 2, q < lamps ? good ? SEAT[s] : hue(.42 - q * .0185) : 0xFF2A2D38);
                if (!res.table) number(res.delta[s], 960, y + 37, 25, res.delta[s].startsWith("-") != good ? MINT : 0xFFFF6A70);
                number(res.total[s], 1140, y + 37, 40, win ? SUN : BRIGHT);
            });
        }
        shareKey(518, 42);
        Item[] keys = {res.next, res.home, res.more};
        int n = res.home == null ? 1 : res.more == null ? 2 : 3;
        part(en(8, t), 0, 40, () -> {
            if (strip()) {
                glass(548, 426, 368, 102, 12);
                txt("Bitiren el", 566, 447, 14.5, SOFT, LEFT, COND);
                strip(562, 902, 487, 36);
            }
            if (bare) return;
            double x = strip() ? 930 : 548, w = strip() ? 242 : n == 1 ? 624 : 300;
            put(keys[0], x, strip() ? 430 : 438, w, n == 1 && strip() ? 90 : strip() ? 52 : 74, true);
            if (n == 1) return;
            double rx = strip() ? 930 : 862, ry = strip() ? 490 : 438, rw = strip() ? 242 : 310, each = (rw - (n - 2) * 8) / (n - 1), rh = strip() ? 38 : 74;
            for (int i = 1; i < n; i++) put(keys[i], rx + (i - 1) * (each + 8), ry, each, rh, false);
        });
        medals(t, 262, 6, 440);
    }
    private void put(Item o, double x, double y, double w, double h, boolean main) { btn(o.name, x, y, w, h, main, key(o.name, x, y, w, h + 4, o.act)); }
}