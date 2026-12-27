package io.github.toprakesen.okey;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;

/** Otağ: old Turkic weaving. Every edge climbs in steps as on a kilim; riders on the steppe, horsetail standards, runes, a bow that is drawn as the hand nears 101. */
final class SkinOtag extends Skin {
    private static final int RED = 0xFFA62B1F, BLUE = 0xFF1C3050, OCHRE = 0xFFE0A02F, WOOL = 0xFFF2E6C9, DARK = 0xFF2A160C, TURQ = 0xFF1F8F8A, WINE = 0xFF6D1812, BROWN = 0xFF6A4A2C, HONEY = 0xFFFFE3AE, IN = 0xFF3B5273;
    private static final int[] A = {WOOL, RED, BLUE}, B = {OCHRE, BLUE, WOOL}, C = {WOOL, BLUE, WOOL}, D = {OCHRE, WINE, OCHRE};
    private static final String TURK = "\uD803\uDC45\uD803\uDC07\uD803\uDC3C\uD803\uDC1C", TENGRI = "\uD803\uDC45\uD803\uDC2D\uD803\uDC3C\uD803\uDC03", RUNE = "\uD803\uDC06";

    // motifs: the left half with the middle column last, mirrored when woven
    private static final String[] HORNS = {".XXXX..", "XX..XX.", "X....XX", "X.XX..X", "XX.X..X", ".XXX.XX", "....XXX", "...XXXX", "....XXX", ".....XX", "......X"},
            HIPS = {"......X", ".....XX", ".....XX", "......X", ".XXXXXX", ".X....X", ".X....X", ".XXXXXX", ".....XX", "....XXX", "...XXXX", "..XXXXX", ".XXXXXX"},
            TREE = {"......X", "....X.X", ".....XX", "..X...X", "...XX.X", ".....XX", "X.....X", ".XX...X", "...XX.X", ".....XX", "......X", "....XXX"};
    // pictures: as they are; R = rider, H = horse
    private static final String[][] RIDER = {{".........RR...........", ".........RR.....H.....", "........RRRR...HHH....", "........RRRRRRHHHHH...", "..H.....RRR...HHHH.HH.", ".HH.....RRR..HHHH.....", "HH.HHHHHRRHHHHHH......", "H..HHHHHRRHHHHHH......", "...HHHHHHRHHHHHH......", "...HHHH.....HHHH......", "..HH.HH......HHHH.....", ".HH...HH.......HHH....", "HH.....H.........HH..."},
            {".........RR...........", ".........RR.....H.....", "........RRRR...HHH....", "........RRRRRRHHHHH...", "HH......RRR...HHHH.HH.", ".HHH....RRR..HHHH.....", "...HHHHHRRHHHHHH......", "...HHHHHRRHHHHHH......", "...HHHHHHRHHHHHH......", "...HHHH.....HHHH......", "....HHHH...HHHH.......", "......HHH.HHH.........", ".....HH....HH........."}},
            EAGLE = {{"X.........X", "XXX.....XXX", ".XXXXXXXXX.", "....XXX....", ".....X....."}, {".....X.....", "....XXX....", ".XXXXXXXXX.", "XXX.....XXX", "X.........X"}};
    private static final String[] WOLF = {"..............XX", ".............XXX", "........X...XXX.", "........XX.XXX..", ".........XXXXX..", ".........XXXX...", "........XXXXX...", ".......XXXXXX...", "......XXXXXXX...", ".....XXXXXXXX...", "....XXXXXXXX....", "...XXXXXXX.XX...", "...XXXXXXX.XX...", "X..XXXXXX..XX...", "XX.XXXXXX..XX...", ".XXXXXXXXX.XXX.."};
    private static final String[][] LETTER = {{".XXX.", "XX.XX", "X...X", "X...X", "X...X", "XX.XX", ".XXX."}, {"X...X", "X..XX", "X.XX.", "XXX..", "X.XX.", "X..XX", "X...X"}, {"XXXXX", "X....", "X....", "XXXX.", "X....", "X....", "XXXXX"}, {"X...X", "XX.XX", ".XXX.", "..X..", "..X..", "..X..", "..X.."}};

    SkinOtag() {
        glow = BLUE;
        okRim = RED;
        fits = 0xFF1E8A48;
        bubble = WOOL;
        bubbleInk = DARK;
        ink = DARK;
        mw = 41;
        fr = new int[]{RED, 0xFFB59765, 0xFFE2CF9F};
    }

    @Override void place() {
        stock = at(44, 122, 46); ind = at(105, 122, 46); okey = at(161, 130, 32);
        al = at(75, 240, 50); at = at(1127, 240, 50);
        seat[0] = at(75, 380, 31); seat[1] = at(826, 31, 24); seat[2] = at(576, 31, 24); seat[3] = at(326, 31, 24);
        pile[1] = at(952, 31, 26); pile[2] = at(702, 31, 26); pile[3] = at(452, 31, 26);
        meld = at(200, 90, 850, 206);
        menu = at(10, 3, 58, 56); score = at(1010, 0, 190, 64);
        sort[0] = at(1072, 352, 112, 86); sort[1] = at(1072, 444, 112, 86);
        btnX = 1050; btnY = 302; btnH = 42; btnGap = 9;
    }

    private double time() { return still ? 0 : now; }

    // ------------------------------------------------------------------ weaving

    /** A motif whose top middle is (x, y); s: size of a stitch; c: colour, r: of the stitches marked R. */
    private void knit(String[] m, double x, double y, double s, int c, int r, boolean half) {
        int n = m[0].length(), w = half ? 2 * n - 1 : n;
        double left = x - w * s / 2;
        for (int j = 0; j < m.length; j++) for (int i = 0; i < w; ) {
            char q = m[j].charAt(i < n ? i : 2 * n - 2 - i);
            int k = i + 1;
            while (k < w && m[j].charAt(k < n ? k : 2 * n - 2 - k) == q) k++;
            if (q != '.') box(left + i * s, y + j * s, (k - i) * s + .3, s + .3, q == 'R' ? r : c);
            i = k;
        }
    }
    private void knit(String[] m, double x, double y, double s, int c) { knit(m, x, y, s, c, c, true); }

    /** The eye: diamonds inside one another. */
    private void eye(double x, double y, int n, double s, int... c) {
        for (int k = 0; k < n; k++) {
            int e = n - k - 1;
            for (int j = -e; j <= e; j++) { double w = ((e - Math.abs(j)) * 2 + 1) * s; box(x - w / 2, y + (j - .5) * s, w + .3, s + .3, c[k % c.length]); }
        }
    }

    /** A rectangle whose corners are n steps of size s. */
    private void steps(double x, double y, double w, double h, double s, int n) {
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
    private void woof() {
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

    /** A row of steps along an edge; d: 1 hangs down, -1 stands up. */
    private void teeth(double a, double b, double y, double s, int c, int d) {
        for (double x = a; x < b; x += s * 6) for (int i = 0; i < 3; i++) {
            double l = Math.max(a, x + i * s), r = Math.min(b, x + (5 - i) * s);
            if (r > l) box(l, d > 0 ? y + i * s : y - (i + 1) * s, r - l, s + .3, c);
        }
    }

    /** A border: motifs in a row between two rows of steps. */
    private void band(double x, double y, double w, double h, int ground, int edge, String[] m, double s, double gap, int... c) {
        save();
        g.clipRect((float) x, (float) y, (float) (x + w), (float) (y + h));
        box(x, y, w, h, ground);
        teeth(x, x + w, y, 2.5, edge, 1);
        teeth(x, x + w, y + h, 2.5, edge, -1);
        int n = Math.max(1, (int) (w / gap));
        for (int i = 0; i < n; i++) knit(m, x + (i + .5) * w / n, y + h / 2 - m.length * s / 2, s, c[i % c.length]);
        rr(x, y, w, h, 0); woof();
        restore();
    }

    private void plaque(double x, double y, double w, double h, int c, int edge, double d, double s, int n) {
        steps(x + 1, y + 5, w, h, s, n); fill(rgba(30, 12, 4, .35));
        steps(x, y + d, w, h, s, n); fill(c); woof();
        if (edge != 0) { steps(x + 4.5, y + 4.5 + d, w - 9, h - 9, s, n); stroke(edge, 2); }
    }

    private void fringe(double x, double y, double w, double len) {
        int n = (int) (w / 7);
        p.rewind();
        for (int i = 0; i <= n; i++) {
            double a = x + 3 + i * (w - 6) / n, q = Math.sin(time() * 1.4 + i * .35);
            m(a, y); qd(a + q * 1.6, y + len * .6, a + q * 2.8, y + len);
        }
        stroke(WOOL, 2.2);
    }

    private void rug(double x, double y, double w, double h, int c, int edge) {
        box(x, y, w, h, edge);
        int n = (int) Math.round(w / 20), k = (int) Math.round(h / 20);
        for (int i = 0; i < n; i++) for (int j = 0; j < 2; j++) eye(x + (i + .5) * w / n, j == 0 ? y + 10 : y + h - 10, 3, 3, i % 2 == 1 ? A : B);
        for (int i = 1; i < k - 1; i++) for (int j = 0; j < 2; j++) eye(j == 0 ? x + 10 : x + w - 10, y + (i + .5) * h / k, 3, 3, i % 2 == 1 ? A : B);
        box(x + 20, y + 20, w - 40, h - 40, WOOL);
        box(x + 23, y + 23, w - 46, h - 46, c);
        rr(x, y, w, h, 0); woof();
    }

    // ------------------------------------------------------------------ things of the steppe

    /** A horsetail standard. */
    private void standard(double x, double a, double b) {
        box(x - 4, a, 8, b - a, 0xFF3A1D0E);
        box(x - 6, a + 26, 12, 7, OCHRE);
        knit(HORNS, x, a - 26, 2.6, OCHRE);
        for (int i = 0; i < 13; i++) {
            double e = (i - 6) / 6., s = Math.sin(time() * 1.7 + i * .5) * 5;
            p.rewind();
            m(x + e * 5, a + 31); b(x + e * 18, a + 44, x + e * 17 + s * .5, a + 78, x + e * 11 + s, a + 104);
            stroke(i % 3 != 0 ? RED : 0xFF1B0F0A, 3);
        }
    }

    private void yurt(double x, double y, double s) {
        save();
        move(x, y); zoom(s, s);
        if (!still) for (int j = 0; j < 4; j++) { double k = (now * .16 + j * .25) % 1; dot(Math.sin(now * .8 + j * 2) * 6 * k + k * 16, -134 - k * 60, 5 + 13 * k, rgba(255, 240, 215, .22 * Math.sin(Math.PI * k))); }
        box(-98, -3, 196, 9, rgba(20, 8, 4, .4));
        int[] w = {190, 184, 172, 158, 140, 118, 92, 64, 34};
        for (int i = 0; i < 9; i++) box(-w[i] / 2., -66 - i * 7, w[i], 7.4, i % 3 == 1 ? 0xFFE6D3A8 : WOOL);
        box(-20, -134, 40, 6, RED);
        box(-14, -139, 28, 5, RED);
        box(-92, -60, 184, 60, WOOL);
        band(-92, -62, 184, 22, RED, OCHRE, HIPS, 1.2, 26, WOOL, OCHRE);
        for (int d : new int[]{-66, -40, 40, 66}) box(d - 1.5, -40, 3, 40, BLUE);
        box(-19, -48, 38, 48, BLUE);
        box(-15, -44, 30, 44, OCHRE);
        knit(HORNS, 0, -38, 1.8, RED);
        restore();
    }

    private void sun(double x, double y, double r, double a, int c1, int c2) {
        save();
        move(x, y); turn(a);
        for (int i = 0; i < 16; i++) {
            save();
            turn(i * Math.PI / 8);
            for (int j = 0; j < 4; j++) box(-(4 - j) * r * .045, -r * (.74 + j * .075), (4 - j) * r * .09, r * .08, i % 2 == 1 ? c1 : c2);
            restore();
        }
        restore();
        dot(x, y, r * .72, c1);
        dot(x, y, r * .64, c2);
    }

    private void shaft(double x, double y, double len, double rot, int c, int f) {
        save();
        move(x, y); turn(rot);
        line(0, len / 2, 0, -len / 2 + 5, c, 2.6);
        poly(0, -len / 2 - 5, 5, -len / 2 + 6, -5, -len / 2 + 6); fill(c);
        for (int i = 0; i < 3; i++) for (int d = -1; d < 2; d += 2) line(0, len / 2 - 10 + i * 4, d * 5, len / 2 - 5 + i * 4, f, 2.4);
        restore();
    }

    /** The nearer the hand to what it needs, the further the bow is drawn. */
    private void bow(double x, double y, double k, double w) {
        double pull = 6 + 26 * k + (k >= 1 && !still ? Math.sin(now * 22) * .5 : 0), tip = y + 16 + 7 * k, a = x - w + 5 * k, z = x + w - 5 * k;
        line(a, tip, x, tip + pull, WOOL, 1.4);
        line(x, tip + pull, z, tip, WOOL, 1.4);
        p.rewind();
        m(a, tip); b(x - w * .72, y - 12, x - w * .3, y - 10, x, y); b(x + w * .3, y - 10, x + w * .72, y - 12, z, tip);
        stroke(0xFF3A1D0E, 7.5);
        stroke(OCHRE, 4.5);
        box(x - 8, y - 4, 16, 8, RED);
        shaft(x, tip + pull - 28, 56, 0, k >= 1 ? 0xFFFFE9B0 : WOOL, RED);
    }

    /** The lute; v: how loud its strings are. */
    private void lute(double x, double y, double rot, double v) {
        save();
        move(x, y); turn(rot);
        oval(6, 64, 58, 74); fill(rgba(20, 8, 4, .35));
        box(-9, -190, 18, 200, 0xFF4A2412);
        p.rewind(); m(-10, -8); b(-34, 6, -62, 40, -56, 84); b(-50, 136, 50, 136, 56, 84); b(62, 40, 34, 6, 10, -8); p.close(); fill(0xFF6B3819);
        p.rewind(); m(-6, 6); b(-28, 18, -50, 48, -46, 82); b(-41, 124, 41, 124, 46, 82); b(50, 48, 28, 18, 6, 6); p.close(); fill(0xFFD9A45C);
        knit(HORNS, 0, 30, 3.4, RED);
        eye(0, 104, 4, 3, BLUE, WOOL, RED);
        box(-14, 84, 28, 5, 0xFF3A1D0E);
        box(-15, -206, 30, 30, 0xFF3A1D0E);
        box(-24, -200, 9, 5, OCHRE); box(-24, -184, 9, 5, OCHRE); box(15, -192, 9, 5, OCHRE);
        for (int i = -1; i < 2; i++) {
            p.rewind();
            m(i * 5, -178); qd(i * 5 + (still ? 0 : Math.sin(now * 34 + i * 2) * 2.6 * v * Math.max(0, Math.sin(now * 2.2 + i))), -40, i * 6, 85);
            stroke(0xFFFFF3D2, 1.3);
        }
        restore();
    }

    private void stone(double x, double y, double w, double h) {
        steps(x + 3, y + 7, w, h, 8, 3); fill(rgba(20, 8, 4, .4));
        steps(x, y, w, h, 8, 3); fill(lg(y, y + h, 0xFFA9A08F, 0xFF8B8272, 0xFF6F6758)); weave();
        steps(x + 3, y + 3, w - 6, h - 6, 8, 3); stroke(rgba(255, 248, 230, .3), 2);
    }
    private void carved(String s, double x, double y, double z, android.graphics.Typeface f, double max) {
        txt(s, x, y + 1.5, z, rgba(255, 248, 228, .55), MID, f, max);
        txt(s, x, y, z, 0xFF33291D, MID, f, max);
    }

    /** Words in the script of the Orkhon stones; horns where the phone does not know it. */
    private void runes(String s, double x, double y, double z, int c, int al) {
        tp.setTypeface(SANS);
        if (tp.hasGlyph(s.substring(0, 2))) txt(s, x, y, z, c, al, SANS);
        else knit(HORNS, al == RIGHT ? x - z * .5 : x, y - z * .72, z * .068, c);
    }

    private void pill(double x, double y, double w, double h, String s, Runnable act, boolean main, double z) {
        double d = key(s, x, y, w, h, act) ? 2 : 0;
        plaque(x, y, w, h, main ? RED : WOOL, main ? OCHRE : BLUE, d, 4, 2);
        txt(s, x + w / 2, y + h / 2 + z * .36 + d, z, main ? WHITE : BLUE, MID, BOLD, w - 26);
    }

    // ------------------------------------------------------------------ the table

    @Override void bg() {
        all(lg(60, 350, 0xFFD3A966, 0xFFC4934F, 0xFFAB783B)); allPath(); weave();
        save();
        ga *= .13;
        for (int x : new int[]{290, 620, 950}) for (int k = 0; k < 3; k++) {
            int n = 8 - k * 3;
            for (int j = -n; j <= n; j++) { double w = (n - Math.abs(j)) * 2 + 1; box(x - w * 7, 196 + (j - .5) * 13, w * 14, 13.3, k == 0 ? RED : k == 1 ? 0xFFD3A966 : BLUE); }
        }
        restore();
        if (y0 < 0) box(x0 - 2, y0 - 2, x1 - x0 + 4, 3 - y0, WINE);
        band(x0 - 2, 0, x1 - x0 + 4, 62, RED, WINE, HORNS, 3.2, 62, WINE);
        box(x0 - 2, 62, x1 - x0 + 4, 3, WOOL);
        teeth(x0 - 2, x1 + 2, 65, 3.4, BLUE, 1);
        for (int side = 0; side < 2; side++) {
            double x = side == 0 ? x0 - 2 : 1058, w = side == 0 ? 142 - x : x1 + 2 - x;
            band(x, 322, w, y1 - 320, RED, WINE, TREE, 5, 120, WINE);
            for (int i = 0; 10 + i * 20.3 < w + 8; i++) eye(side == 0 ? 132 - i * 20.3 : 1068 + i * 20.3, 331, 3, 3, i % 2 == 1 ? A : B);
            box(x, 342, w, 2.5, WOOL);
            box(x, 319, w, 3, WOOL);
        }
        plaque(8, 348, 126, 184, BLUE, OCHRE, 0, 5, 2);
        shade(142, 352, 916, 180, 10, .2, 4);
        wood(142, 352, 916, 180, 10, 6, 1, 0xFF7A4522, 0xFF5A2F15, 0xFF3E1D0B);
        box(146, 436, 908, 5, black(.4));
        box(146, 521, 908, 5, black(.4));
        teeth(150, 1050, 441, 1.6, at(OCHRE, .55), 1);
        teeth(150, 1050, 526, 1.4, at(OCHRE, .55), 1);
        rr(143, 353, 914, 178, 9); stroke(OCHRE, 2);
        pocket(al.x, al.y, al.w, "Al");
        pocket(at.x, at.y, at.w, "At");
        txt("Gösterge", 105, 170, 14, DARK, MID, MED);
        txt("Okey", 161, 170, 14, DARK, MID, MED);
        plaque(16, 9, 46, 44, WOOL, RED, 0, 4, 2);
        for (int d = -8; d < 7; d += 7) box(29, 31 + d, 20, 3.4, BLUE);
        txt(kind, 1182, 28, 18, WHITE, RIGHT, BOLD, 168);
        txt(lap.isEmpty() ? pen : lap + " · " + pen, 1182, 50, 16, 0xFFFFD98F, RIGHT, MED, 168);
    }

    /** Now and then the shadow of an eagle crosses the felt. */
    @Override void under() {
        double k = now * .055 % 1.4;
        if (still || k >= 1) return;
        save();
        ga *= .09;
        knit(EAGLE[(int) (now * 2.4) % 2], -80 + k * 1360, 250 - Math.sin(k * 3) * 130, 9, 0xFF1B0C05, 0, false);
        restore();
    }

    @Override void pocket(double x, double y, double w, String s) {
        double h = w * 1.34;
        steps(x - w / 2 - 10, y - h / 2 - 10, w + 20, h + 20, 5, 3); fill(rgba(60, 25, 8, .32)); stroke(RED, 2.4);
        if (!s.isEmpty()) txt(s, x, y + h / 2 + 31, 18, DARK, MID, BOLD);
    }

    @Override void seat(int i) {
        At s = seat[i];
        boolean on = turn == i;
        plaque(s.x - 66, 4, 226, 54, on ? OCHRE : BLUE, on ? RED : OCHRE, 0, 4, 3);
        person(s.x - 32, s.y, 21, i, TileArt.seatColor(i), on ? 0xFF8C5A1A : IN);
        if (on) ring(s.x - 32, s.y, 24, left[i], RED, 3.6, at(DARK, .3));
        txt(name[i] + (partners && i == 2 ? " (eşin)" : ""), s.x + 1, s.y - 3, 18, on ? DARK : WHITE, LEFT, BOLD, 106);
        double w = txt(tas(count[i]), s.x + 1, s.y + 16, 15, on ? 0xFF4A2A12 : 0xFFC9D2DE, LEFT, MED);
        if (opened[i]) txt("açtı", s.x + w + 8, s.y + 16, 15, on ? 0xFF0D4F2C : 0xFF8FE0A8, LEFT, BOLD);
    }

    @Override void me() {
        At s = seat[0];
        boolean g1 = gauge >= 0, ready = gauge >= bar;
        double y = s.y + (g1 ? 0 : 12), r = g1 ? 25 : 32;
        person(s.x, y, r, 0, mine() ? OCHRE : 0xFF8A93A3, IN);
        if (mine() && left[0] < 1) ring(s.x, y, r + 4, left[0], left[0] < .2 ? 0xFFFF6B4F : OCHRE, 3.4, black(.3));
        if (g1) {
            bow(s.x, s.y + 44, cl(gauge / (double) bar), 52);
            txt(gauge + " / " + bar, s.x, s.y + 122, 21, ready ? 0xFF8FE0A8 : OCHRE, MID, BOLD);
            txt(ready ? "açabilirsin" : "elin açılıyor", s.x, s.y + 140, 14, 0xFFD5DBE4, MID, MED);
        } else {
            txt(tas(count[0]), s.x, s.y + 78, 20, WHITE, MID, BOLD);
            if (opened[0]) txt("açtın", s.x, s.y + 100, 16, 0xFF8FE0A8, MID, BOLD);
            knit(HORNS, s.x, s.y + 112, 2, OCHRE);
        }
    }

    @Override void status(String s) {
        eye(160, 327, 3, 3, mine() ? new int[]{RED, WOOL, BLUE} : new int[]{0xFF8A6A42, 0xFFB98D52});
        two(s, 176, 333, 19, DARK, BOLD, room - 26);
    }
    @Override double btnW(String s, boolean main) { return wid(s, 18, BOLD) + 42; }
    @Override void btn(String s, double x, double y, double w, double h, boolean main, boolean hit) {
        double d = hit ? 2 : 0;
        plaque(x, y, w, h, main ? RED : WOOL, main ? OCHRE : BLUE, d, 4, 2);
        txt(s, x + w / 2, y + h / 2 + 6.5 + d, 18, main ? WHITE : BLUE, MID, BOLD, w - 24);
    }

    @Override void mark(int o, double x, double y, double w, double h) {
        box(x - 3, y + h + 1, w + 5, 5, DARK);
        for (int i = 0; i < w / 8; i++) box(x - 1 + i * 8, y + h + 2, Math.min(6, w - i * 8), 3, TileArt.seatColor(o));
    }

    @Override void sortKey(int i, boolean hit) {
        At s = sort[i];
        double d = hit ? 2 : 0, x = s.x + s.w / 2, y = s.y + d;
        plaque(s.x, s.y, s.w, s.h, i == 1 ? BLUE : WOOL, i == 1 ? OCHRE : RED, d, 6, 3);
        if (i == 1) knit(HORNS, x, y + 13, 3.3, OCHRE);
        else for (int k = -1; k < 2; k++) shaft(x + k * 20, y + 31 + Math.abs(k) * 2, 32, k * .24, BLUE, k < 0 ? RED : k == 0 ? TURQ : OCHRE);
        txt(i == 1 ? "Çift" : "Seri", x, y + 72, 19, i == 1 ? WHITE : DARK, MID, BOLD);
    }

    @Override void sign(double x, double y, double w, double h, int col, double a) {
        steps(x - 4, y + 4, w + 8, h, 4, 2); fill(rgba(30, 12, 4, .4 * a));
        steps(x - 4, y, w + 8, h, 4, 2); fill(at(col, a)); stroke(at(OCHRE, a), 2);
    }

    // ------------------------------------------------------------------ the screens

    @Override void page() {
        all(lg(0, H, 0xFF22375A, 0xFF16253F));
        save();
        ga *= .13;
        for (int j = (int) Math.floor((y0 - 18) / 112); 18 + j * 112 < y1; j++) for (int i = (int) Math.floor((x0 - 40) / 88); 34 + i * 88 < x1 + 40; i++) knit((i + j) % 2 == 0 ? HIPS : HORNS, 34 + i * 88, 18 + j * 112, 4, OCHRE);
        restore();
        allPath(); woof();
    }

    @Override void lab(String s, double x, double y, double max) { txt(s, x, y, 19, DARK, LEFT, BOLD, max); }
    @Override void sub(String s, double x, double y, double max) { txt(s, x, y, 15.5, BROWN, LEFT, MED, max); }
    @Override void track(double x, double y, double w, int n, double k) {
        steps(x, y - 19, w, 38, 4, 2); fill(0xFFE0CC9B); stroke(0xFFA9854C, 1.5);
        steps(x + k * w / n + 2, y - 17, w / n - 4, 34, 4, 2); fill(BLUE);
    }
    @Override void opt(String s, double x, double y, double w, boolean on, boolean hit, double k) { txt(s, x, y + 6, 17.5, on ? WHITE : hit ? RED : DARK, MID, on ? BOLD : MED, w - 10); }
    @Override void tog(double x, double y, double k, boolean on) {
        steps(x, y - 15, 60, 30, 4, 2); fill(0xFFC3A873); fill(at(TURQ, k));
        eye(x + 16 + 28 * k, y, 4, 3.4, WOOL, RED, WOOL);
    }
    @Override void startKey(String s, double x, double y, double w, double h, Runnable act) { pill(x, y, w, h, s, act, true, 22); }

    /** The steppe at dusk, woven in steps. */
    private void land() {
        int[] c = {0xFF16274A, 0xFF253860, 0xFF5A3D63, 0xFFA24C4D, 0xFFD9773F, 0xFFEFAB55};
        double a = x0 - 2, w = x1 - x0 + 4;
        if (y0 < 0) box(a, y0 - 2, w, 3 - y0, c[0]);
        for (int i = 0; i < 48; i++) {
            double q = i / 47. * 5;
            int k = Math.min(5, (int) q);
            box(a, i * 9, w, 9.4, c[k]);
            if (q - k > .5 && k < 5) for (double x = Math.floor(x0 / 24) * 24 + i % 2 * 12; x < x1; x += 24) box(x, i * 9, 12, 9.4, c[k + 1]);
        }
        Rnd r = new Rnd(23);
        for (int i = 0; i < 46; i++) { int col = rgba(255, 240, 205, .3 + r.n() * .6); double s = r.n() < .2 ? 4 : 2.4; box(x0 + r.n() * w, r.n() * 150, s, s, col); }
        sun(600, 236, 190, .1, 0xFFF3B354, 0xFFFBD98D);
        double[][] h = {{318, 58, 12, 1.3}, {352, 34, 12, 2.1}, {398, 14, 9, .9}, {440, 8, 9, 1.7}};
        int[] hc = {0xFF6B3B58, 0xFF4B2B4C, 0xFF7A4A24, 0xFF4E2C15};
        for (int k = 0; k < 4; k++) for (double x = Math.floor(x0 / h[k][2]) * h[k][2]; x < x1; x += h[k][2]) {
            double up = Math.round((Math.sin(x * .0061 * h[k][3] + h[k][3]) * h[k][1] + Math.sin(x * .017 * h[k][3]) * h[k][1] * .45) / h[k][2]) * h[k][2];
            box(x, h[k][0] - up, h[k][2] + .4, y1 - h[k][0] + up + 2, hc[k]);
        }
        box(a, 462, w, y1 - 460, 0xFF331A0C);
        teeth(a, x1 + 2, 462, 4, 0xFF331A0C, -1);
        // the rock of the wolf
        for (int i = 0; i < 8; i++) box(1062 - i * 9, 464 + i * 10, 96 + i * 20, 11, 0xFF1D0F0A);
        allPath(); woof();
    }

    @Override void menu(double t) {
        cached("m", this::land);
        double n = time();
        knit(EAGLE[(int) (n * 2) % 2], 190 + Math.sin(n * .23) * 130, 58 + Math.cos(n * .31) * 18, 3, 0xFF140A14, 0, false);
        knit(EAGLE[(int) (n * 2.3 + 1) % 2], 1010 + Math.sin(n * .19 + 2) * 110, 82 + Math.cos(n * .27) * 20, 2.2, 0xFF140A14, 0, false);
        int[] horse = {0xFFF0DFB8, 0xFF9A5A32, 0xFFD98A4A, 0xFFFFF3D6}, rider = {RED, TURQ, OCHRE, BLUE}, gap = {0, 40, -10, 60};
        double wide = x1 - x0 + 260;
        for (int i = 0; i < 4; i++) {
            double x = x0 + (n * (62 + i * 4) + i * 118 + gap[i] + 120) % wide - 120, y = 386 + i % 2 * 13;
            int f = (int) (n * 6 + i) % 2;
            for (int j = 0; j < 3 && !still; j++) { double k = (n * 1.6 + j * .33 + i * .2) % 1; box(x - 34 - k * 30, y + 36 - k * 10, 5 + k * 5, 4 + k * 3, rgba(240, 205, 150, .4 * (1 - k))); }
            knit(RIDER[f], x, y - f * 3, 3, horse[i], rider[i], false);
        }
        yurt(100, 520, .98);
        knit(WOLF, 1112, 464 - 16 * 4.8, 4.8, 0xFF120810, 0, false);
        for (int x : new int[]{232, 968}) part(en(0, t), 0, -80, () -> standard(x, 52, 470));
        part(en(1, t), 0, -30, () -> { p.rewind(); m(232, 100); qd(600, 130, 968, 100); stroke(0xFFE8CF9C, 3.4); });
        for (int i = 0; i < 4; i++) {
            int k = i;
            part(en(i, t, .08), 0, -50, () -> {
                double x = 478 + k * 81, y = 22 + Math.sin(n * .9 + k * .8) * 1.6;
                still("L" + k, x - 32, 12, 70, 84, () -> {
                    int[][] o = {{5, 6, rgba(20, 8, 10, .5)}, {-3, 0, WINE}, {3, 0, WINE}, {0, -3, WINE}, {0, 3, WINE}, {0, 0, WOOL}};
                    for (int[] q : o) knit(LETTER[k], x + q[0], 22 + q[1], 8.6, q[2], 0, false);
                });
            });
        }
        part(en(2, t), 0, -20, () -> { runes(TURK, 340, 72, 34, 0xFFFFD98F, MID); runes(TENGRI, 860, 72, 34, 0xFFFFD98F, MID); });
        for (int i = 0; i < games.length; i++) {
            Item o = games[i];
            int k = i;
            part(en(i + 2, t, .1), 0, -90, () -> {
                double w = 204, h = 232, x = 266 + k * 232, y = 122, m = x + w / 2;
                boolean hit = key(o.name, x, y, w, h, o.act);
                save();
                move(m, y - 8); turn(Math.sin(n * .9 + k * 1.3) * .008); move(-m, -y + 8 + (hit ? 3 : 0));
                fringe(x, y + h, w, 14);
                still("k" + k, x - 1, y - 14, w + 8, h + 24, () -> {
                    box(x + 4, y + 8, w, h, rgba(25, 8, 6, .35));
                    for (double d : new double[]{24, w / 2 - 4, w - 32}) box(x + d, y - 13, 8, 17, 0xFF3A1D0E);
                    rug(x, y, w, h, k == 0 ? RED : k == 1 ? BLUE : 0xFF17655F, k == 0 ? BLUE : k == 1 ? RED : WINE);
                    knit(k == 0 ? HORNS : k == 1 ? HIPS : TREE, m, y + 31, 2.6, OCHRE);
                });
                if (k < 2) fan(k == 0 ? KLASIK : SERI, m, y + 105, 42, 1, hit ? 1 : 0); else pair(m, y + 105, 30);
                txt(o.name, m, y + 173, 22, WHITE, MID, BOLD, w - 54);
                txt(o.about, m, y + 196, 15.5, HONEY, MID, MED, w - 54);
                restore();
            });
        }
        // today's hand is cut into a standing stone
        part(en(5, t), -60, 0, () -> {
            boolean hit = key(daily.name, 30, 128, 172, 232, daily.act);
            save();
            move(0, hit ? 3 : 0);
            stone(34, 130, 164, 226);
            runes(TENGRI, 116, 166, 22, 0xFF33291D, MID);
            carved(DD, 116, 234, 66, SERIF, 0);
            carved(up(MM), 116, 258, 17, BOLD, 130);
            box(62, 270, 108, 2.4, rgba(50, 38, 24, .55));
            carved(daily.name, 116, 298, 22, BOLD, 140);
            middle(daily.about, 116, 319, 15, 0xFF33291D, BOLD, 136);
            restore();
        });
        // and the tournament is a shield
        part(en(6, t), 60, 0, () -> {
            double d = key(cup.name, 1000, 142, 172, 206, cup.act) ? 3 : 0, x = 1086, y = 242 + d;
            dot(x + 3, 250, 99, rgba(20, 8, 4, .4));
            int[] rs = {99, 95, 88, 70, 66}, cs = {DARK, OCHRE, RED, WOOL, BLUE};
            for (int i = 0; i < 5; i++) dot(x, y, rs[i], cs[i]);
            for (int i = 0; i < 16; i++) { double a = i * Math.PI / 8 + n * .06; eye(x + Math.cos(a) * 79, y + Math.sin(a) * 79, 3, 3, i % 2 == 1 ? C : D); }
            trophy(x, y - 24 - d, 44);
            txt(cup.name, x, y + 23, 21, WHITE, MID, BOLD, 112);
            middle(cup.about, x, y + 39, 13, HONEY, MED, 84);
        });
        part(en(6, t), 0, 20, () -> pill(420, 396, 360, 52, main().about.isEmpty() ? main().name : main().name + " · " + main().about, main().act, true, 21));
        for (int i = 0; i < small.length; i++) {
            Item o = small[i];
            double x = 204 + i * 202;
            part(en(7 + i, t), 0, 20, () -> pill(x, 476, 186, 50, o.name, o.act, false, 20));
        }
        footer(1190, y1 > 560 ? y1 - 10 : 18, RIGHT, 0xFFE8D9BC);
    }

    /** The shaman's drum: four directions, four pages. */
    @Override void settings(double t) {
        cached("s", () -> {
            page();
            plaque(398, 20, 780, 500, WOOL, RED, 0, 8, 3);
            band(424, 96, 728, 24, RED, OCHRE, HORNS, 1.4, 34, WOOL, OCHRE);
        });
        boolean b = key("Geri", 20, 18, 52, 50, onBack);
        plaque(22, 20, 48, 46, WOOL, RED, b ? 2 : 0, 4, 2);
        ico("back", 45, 43, 24, BLUE, 3.4);
        txt("Ayarlar", 88, 54, 32, WHITE, LEFT, SERIF);
        double beat = still ? 1 : 1 + .018 * Math.max(0, Math.sin(Math.min(1, t / .35) * Math.PI));
        save();
        move(198, 306); zoom(beat, beat);
        still("drum", -186, -186, 376, 384, () -> {
            dot(4, 10, 184, rgba(8, 4, 10, .45));
            dot(0, 0, 184, 0xFF3A1D0E);
            dot(0, 0, 178, RED);
            dot(0, 0, 162, OCHRE);
            circ(0, 0, 158); fill(0xFFE3C68E); weave();
            for (int i = 0; i < 24; i++) { double a = i * Math.PI / 12; eye(Math.cos(a) * 170, Math.sin(a) * 170, 3, 2.6, i % 2 == 1 ? C : D); }
            for (int d = -1; d < 2; d += 2) line(-110, -110 * d, 110, 110 * d, rgba(120, 50, 20, .6), 3);
        });
        sun(0, 0, 46, time() * .15, RED, OCHRE);
        runes(RUNE, 0, 11, 30, WINE, MID);
        int[] dx = {0, 106, 0, -106}, dy = {-103, 0, 99, 0}, dc = {BLUE, RED, DARK, TURQ};
        for (int i = 0; i < tabs.size(); i++) {
            Tab q = tabs.get(i);
            int k = i;
            boolean on = tab == i, hit = key(q.name, dx[i] - 50 + 198, dy[i] - 46 + 306, 100, 92, () -> pick(k));
            double a = an("dr" + i, on ? 1 : 0);
            if (a > .02) { save(); ga *= a; plaque(dx[i] - 50, dy[i] - 45, 100, 90, dc[i], OCHRE, 0, 5, 3); restore(); }
            ico(q.icon, dx[i], dy[i] - 11 - (hit ? 2 : 0), 36, on ? WHITE : dc[i], 2.8);
            txt(q.name, dx[i], dy[i] + 28, 18, on ? WHITE : DARK, MID, BOLD, 90);
        }
        restore();
        txt(tabs.get(tab).name, 430, 78, 34, RED, LEFT, SERIF);
        runes(TURK, 1146, 76, 30, BLUE, RIGHT);
        rows(tabs.get(tab).rows, 432, 126, 712, 380, 226, t, 72, true, false, 0, null);
    }

    /** A kilim rolls down over the table. */
    @Override void pause(double t) {
        blurred(.34, false);
        double k = come(t, .6), low = (y1 - 12) * k;
        save();
        g.clipRect(60, y0 - 2, 580, (float) low);
        still("p", 76, y0 - 30, 480, y1 - y0 + 46, () -> {
            rug(76, y0 - 30, 480, y1 - y0 + 46, BLUE, RED);
            for (int d = -1; d < 2; d += 2) knit(HORNS, 316 + d * 172, 22, 2.6, OCHRE);
        });
        txt(title.equals("Oyun durdu") ? "Atlar dinlensin" : title, 316, 46, 33, WHITE, MID, SERIF, 300);
        pill(120, 66, 392, 68, items.get(0).name, items.get(0).act, true, 27);
        int[] c = {RED, TURQ, 0xFFB9761A, BLUE};
        for (int i = 1; i < items.size(); i++) {
            Item o = items.get(i);
            double y = 66 + i * 84, d = key(o.name, 120, y, 392, 68, o.act) ? 2 : 0;
            plaque(120, y, 392, 68, WOOL, c[(i - 1) % 4], d, 5, 3);
            steps(134, y + 11 + d, 46, 46, 4, 3); fill(c[(i - 1) % 4]);
            ico(o.icon, 157, y + 34 + d, 27, WHITE, 2.4);
            txt(o.name, 200, y + 42 + d, 22, DARK, LEFT, BOLD, 290);
        }
        restore();
        if (k < .995) {
            rr(66, low - 14, 500, 34, 15); fill(lg(low - 16, low + 22, 0xFF7C1F16, 0xFFC8483A, 0xFF5A120C));
            for (int i = 0; i < 16; i++) eye(92 + i * 30, low + 3, 3, 3, C);
        }
        double loud = audio.size() > 2 ? audio.get(0).get.getAsInt() * audio.get(audio.size() - 1).get.getAsInt() / 3. : .6;
        part(en(3, t), 90, 0, () -> {
            lute(900, 128, .98, loud);
            txt(line(), 1168, 262, 19, WHITE, RIGHT, BOLD, 300);
            plaque(628, 280, 540, 240, WOOL, RED, 0, 8, 3);
            txt("Kopuz çalsın", 660, 322, 25, RED, LEFT, SERIF);
            rows(audio, 660, 328, 476, 172, 186, t, 62, false, false, 0, null);
        });
    }

    @Override void end(double t) {
        blurred(.5, false);
        int who = best();
        double k = come(t, .6);
        save();
        move(262, 226); zoom(.5 + .5 * k, .5 + .5 * k);
        ga *= k;
        sun(0, 0, 232, time() * .09, RED, OCHRE);
        for (int i = 0; i < 20; i++) { double a = i * Math.PI / 10 - time() * .05; eye(Math.cos(a) * 127, Math.sin(a) * 127, 4, 3.6, i % 2 == 1 ? new int[]{WOOL, BLUE, WOOL} : new int[]{RED, WOOL, RED}); }
        if (who >= 0) person(0, -6, 92, who, WOOL, IN);
        else { dot(0, -6, 92, WOOL); knit(HORNS, 0, -62, 10, RED); }
        restore();
        part(en(2, t), 0, 40, () -> {
            for (int d = -1; d < 2; d += 2) {
                save();
                move(262 + d * 176, 470); zoom(-d, 1);
                int[][] o = {{-3, 0, WOOL}, {3, 0, WOOL}, {0, -3, WOOL}, {0, 0, 0xFF1B1216}};
                for (int[] q : o) knit(WOLF, q[0], -66 + q[1], 6.2, q[2], 0, false);
                restore();
            }
            plaque(158, 404, 208, 104, BLUE, OCHRE, 0, 6, 3);
            if (who >= 0) { txt(name[who], 262, 438, 26, WHITE, MID, BOLD, 180); txt(prize(), 262, 490, 48, OCHRE, MID, BOLD, 180); }
            else txt("Kazanan yok", 262, 465, 25, WHITE, MID, BOLD, 180);
        });
        part(en(2, t), 0, -30, () -> {
            txt(res.mine && !res.table ? "Toy kuruldu!" : res.head, 540, 60, 44, WHITE, LEFT, SERIF, 500);
            String s = res.mine && !res.table ? res.head + " · " + where() : where();
            two(res.detail.isEmpty() ? s : s + " · " + res.detail, 542, 92, 17, 0xFFFFD98F, MED, 600);
            runes(TURK, 1140, 60, 38, OCHRE, RIGHT);
        });
        double step = strip() ? 65 : 78, h = strip() ? 57 : 68;
        int[] edge = {OCHRE, TURQ, BLUE, 0xFFB9761A};
        for (int i = 0; i < 4; i++) {
            int s = res.order[i], e = edge[i];
            boolean win = s == who;
            double y = 120 + i * step, c = y + h / 2;
            part(en(3 + i, t, .08), 90, 0, () -> {
                plaque(540, y, 600, h, win ? RED : WOOL, win ? OCHRE : e, 0, 5, 3);
                int ink = win ? WHITE : DARK;
                person(584, c, h * .36, s, TileArt.seatColor(s), IN);
                txt(name[s], 622, c + 8, 23, ink, LEFT, BOLD, 190);
                if (!res.table) txt("bu el " + res.delta[s], 960, c + 7, 18, win ? HONEY : BROWN, RIGHT, MED);
                txt(res.total[s], 1108, c + 9, 28, ink, RIGHT, BOLD);
            });
        }
        if (strip()) part(en(7, t), 0, 20, () -> strip(540, 1140, 408, 34));
        part(en(8, t), 0, 30, () -> {
            boolean three = res.more != null, one = res.home == null;
            pill(540, 444, one ? 600 : three ? 240 : 330, 64, res.next.name, res.next.act, true, 25);
            if (res.home != null) pill(three ? 792 : 888, 444, three ? 170 : 252, 64, res.home.name, res.home.act, false, 21);
            if (three) pill(974, 444, 166, 64, res.more.name, res.more.act, false, 21);
        });
        if (res.mine) confetti(262, 206, t - .4, RED, WOOL, TURQ, OCHRE);
        medals(t, 262, 4, 440);
    }
}
