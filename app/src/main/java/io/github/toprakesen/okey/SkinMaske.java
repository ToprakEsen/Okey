package io.github.toprakesen.okey;

import android.graphics.Typeface;

/** Maske: red, black and white; letters cut out of newspapers, masked players, growing stars, a blue velvet room. */
final class SkinMaske extends Skin {
    private static final int RED = 0xFFE4001B, INKY = 0xFF0B0B0D, PAPER = 0xFFFDFCF8, ROSE = 0xFFFF8B95, GILT = 0xFFFFE9A8, MIST = 0xFFD3D6EE, GREY = 0xFFC9C9CF;
    /** Number and name of the big cards that stand for the pages of the settings. */
    private static final String[][] CARDS = {{"0", "Soytarı"}, {"I", "Büyücü"}, {"XVII", "Yıldız"}, {"XVIII", "Ay"}};
    private static final double NOW = 99;

    SkinMaske() {
        glow = PAPER;
        okRim = 0xFFFFB800;
        fits = 0xFF3FE07C;
        bubble = PAPER;
        bubbleInk = INKY;
        mw = 40;
        fr = new int[]{RED, 0xFF6A6A74, 0x66000000};
    }

    @Override void place() {
        stock = at(46, 128, 46); ind = at(104, 128, 46); okey = at(158, 136, 32);
        al = at(76, 246, 52); at = at(1130, 262, 52);
        seat[0] = at(74, 392, 34); seat[1] = at(1000, 170, 24); seat[2] = at(985, 104, 24); seat[3] = at(970, 38, 24);
        pile[1] = at(1168, 168, 26); pile[2] = at(1168, 102, 26); pile[3] = at(1168, 36, 26);
        meld = at(240, 104, 662, 190);
        menu = at(6, 6, 74, 58); score = at(82, 6, 118, 58);
        sort[0] = at(1070, 352, 122, 88); sort[1] = at(1070, 446, 122, 88);
        btnX = 1054; btnY = 300; btnH = 42; btnGap = 9;
    }

    private double time() { return still ? 0 : now; }

    // ------------------------------------------------------------------ ornaments

    private void blade(double x, double y, double w, double h, double k, double j) { poly(x + k, y + j, x + w, y, x + w - k, y + h - j, x, y + h); }

    /** A blade with another under it (u, 0 = none). */
    private void card(double x, double y, double w, double h, int c, int u, boolean hit, double k, double j) {
        double d = hit ? 4 : 0;
        if (u != 0 && !hit) { blade(x + 6, y + 7, w, h, k, j); fill(u); }
        blade(x + d, y + d, w, h, k, j); fill(c);
    }

    private static final Typeface[] FACE = {null, SERIF, BOLD, COND};
    private static final double[] SCALE = {1, .98, .84, 1.04};

    /** Letters cut out of newspapers; y: baseline, t: seconds since they began to pop up, max: width, 0 = any. */
    private void cut(String s, double x, double y, double z, int al, int seed, double rot, double t, double max, int third) {
        s = up(s);
        int n = s.length(), last = -1;
        Rnd r = new Rnd(seed * 131L + n * 17);
        int[] face = new int[n], kind = new int[n];
        double[] w = new double[n], a = new double[n], d = new double[n], q = new double[n * 4];
        double all = 0;
        for (int i = 0; i < n; i++) {
            boolean gap = s.charAt(i) == ' ';
            face[i] = (int) (r.n() * 4);
            kind[i] = (int) (r.n() * 4);
            if (kind[i] == last) kind[i] = (kind[i] + 1) % 4;
            if (!gap) last = kind[i];
            w[i] = gap ? z * .3 : wid(s.substring(i, i + 1), z * SCALE[face[i]], face[i] == 0 ? FAT : FACE[face[i]]) + z * .17;
            a[i] = (r.n() - .5) * .2;
            d[i] = (r.n() - .5) * z * .13;
            for (int k = 0; k < 4; k++) q[i * 4 + k] = r.n();
            all += w[i];
        }
        double m = max > 0 ? Math.min(1, max / all) : 1, xx = al == MID ? -all / 2 : al == RIGHT ? -all : 0;
        save();
        move(x, y);
        if (rot != 0) turn(rot);
        zoom(m, m);
        for (int i = 0; i < n; i++) {
            String c = s.substring(i, i + 1);
            double pop = still ? 1 : out((t - i * .035) / .22);
            if (!c.equals(" ") && pop > 0) {
                save();
                move(xx + w[i] / 2, d[i] - z * .38);
                turn(a[i] + (1 - pop) * .8 + Math.sin(time() * 1.6 + i * 1.9) * .018);
                zoom(2 - pop, 2 - pop);
                ga *= pop;
                double hw = w[i] * .5 + z * .01, top = "İĞÖÜ".contains(c) ? z * .72 : z * .55, b = z * .5, e = z * .09;
                double q0 = e * q[i * 4], q1 = e * q[i * 4 + 1], q2 = e * q[i * 4 + 2], q3 = e * q[i * 4 + 3];
                double[] shape = {-hw - q0, -top + q1, hw + q2, -top - q3, hw - q1, b + q0, -hw + q3, b - q2};
                Typeface f = face[i] == 0 ? FAT : FACE[face[i]];
                double size = z * SCALE[face[i]];
                if (kind[i] < 3) {
                    save(); move(z * .06, z * .07); poly(shape); fill(black(.6)); restore();
                    poly(shape); fill(kind[i] == 0 ? PAPER : kind[i] == 1 ? INKY : third);
                    if (kind[i] > 0) stroke(PAPER, z * .035);
                } else outline(c, 0, z * .38, size, INKY, MID, f, z * .2);
                txt(c, 0, z * .38, size, kind[i] > 0 ? PAPER : INKY, MID, f);
                restore();
            }
            xx += w[i];
        }
        restore();
    }
    private void cut(String s, double x, double y, double z, int al, int seed, double rot, double t, double max) { cut(s, x, y, z, al, seed, rot, t, max, RED); }

    private void mask(double x, double y, double r, int c) {
        save();
        move(x, y); zoom(r, r);
        p.rewind();
        m(-.57, -.25); qd(-.3, -.13, 0, -.08); qd(.3, -.13, .57, -.25); qd(.52, .1, .25, .18); qd(.08, .18, 0, .08); qd(-.08, .18, -.25, .18); qd(-.52, .1, -.57, -.25);
        p.close();
        fill(c); stroke(INKY, .045);
        double blink = !still && now % 4.1 < .13 ? .15 : 1;
        for (int e = -1; e < 2; e += 2) {
            p.rewind();
            m(e * .07, .05); qd(e * .17, -.09, e * .36, -.09); qd(e * .3, .11, e * .07, .05);
            fill(INKY);
            oval(e * .2, -.005, .034, .04 * blink); fill(c == PAPER ? RED : PAPER);
        }
        restore();
    }

    private void thief(double x, double y, double r, int i) {
        person(x, y, r, i, INKY, i == 0 ? RED : 0xFF3A3A42);
        if (!icons()) mask(x, y + r * .02, r * .92, i == 0 ? PAPER : TileArt.seatColor(i));
    }

    private void coat(double r) {
        poly(-1.3 * r, 2.3 * r, -.8 * r, .56 * r, -.4 * r, .38 * r, -.6 * r, .02 * r, -.27 * r, .42 * r, 0, .82 * r, .27 * r, .42 * r, .6 * r, .02 * r, .4 * r, .38 * r, .8 * r, .56 * r, 1.3 * r, 2.3 * r);
    }

    /** Head and shoulders of the player with a high collar, pasted on like a sticker. */
    private void hero(double x, double y, double r) {
        boolean hair = AvatarArt.longHair(avatar);
        save();
        move(x, y);
        coat(r); stroke(PAPER, r * .13);
        circ(0, -.03 * r, .5 * r); stroke(PAPER, r * .13);
        if (hair) { rr(-.54 * r, -.56 * r, 1.08 * r, 1.15 * r, .34 * r); stroke(PAPER, r * .13); }
        poly(-.4 * r, .38 * r, 0, .86 * r, .4 * r, .38 * r, .2 * r, .2 * r, -.2 * r, .2 * r); fill(RED);
        person(0, 0, r, 0, 0, 0);
        coat(r); fill(INKY);
        for (int d = -1; d < 2; d += 2) {
            poly(d * .57 * r, .09 * r, d * .41 * r, .38 * r, d * .1 * r, .66 * r, d * .29 * r, .4 * r); fill(RED);
            poly(d * .62 * r, .72 * r, d * .72 * r, .68 * r, d * .86 * r, 1.2 * r, d * .8 * r, 1.2 * r); fill(RED);
        }
        restore();
        mask(x, y + r * .02, r * .92, PAPER);
    }

    /** Rings of stars that keep growing. */
    private void starry(double x, double y, int c1, int c2, double step, int n, double speed) {
        double k = time() * speed % 2;
        for (int i = n; i >= -1; i--) {
            double r = (i + k) * step;
            if (r > 0) { star(x, y, r, .56, .12, 5); fill((i & 1) == 1 ? c1 : c2); }
        }
    }

    private void moon(double x, double y, double r, int c) {
        p.rewind();
        p.addArc((float) (x - r), (float) (y - r), (float) (x + r), (float) (y + r), (float) Math.toDegrees(.6), (float) Math.toDegrees(4.6));
        qd(x - r * .35, y + r * .05, x + r * .825, y + r * .565);
        p.close();
        fill(c);
    }

    // ------------------------------------------------------------------ the table

    @Override void bg() {
        page();
        double low = y1 + 4, top = y0 - 4, l = x0 - 4;
        poly(l, top, 214, top, 214, 0, 196, 70, 224, 128, 204, 214, 238, 300, 226, 392, 262, H, 262, low, l, low); fill(PAPER);
        poly(l, top, 202, top, 202, 0, 184, 70, 212, 130, 192, 216, 226, 302, 212, 392, 246, H, 246, low, l, low); fill(INKY);
        blade(226, 92, 694, 214, 16, 8); fill(rgba(8, 4, 6, .5));
        blade(142, 354, 930, 180, 16, 7); fill(RED);
        blade(130, 344, 932, 188, 16, 7); fill(PAPER);
        blade(137, 350, 918, 176, 14, 6); fill(lg(350, 526, 0xFF2A2A30, 0xFF101014));
        poly(152, 436, 1046, 433, 1044, 440, 152, 441); fill(RED);
        pocket(al.x, al.y, al.w, "AL");
        pocket(at.x, at.y, at.w, "AT");
        txt("GÖSTERGE", 104, 178, 13.5, PAPER, MID, COND);
        txt("OKEY", 158, 178, 13.5, PAPER, MID, COND);
        card(10, 10, 64, 50, PAPER, RED, false, 9, 4);
        for (int d = 0; d < 23; d += 11) { poly(26 + d * .1, 21 + d, 56 - d * .25, 20 + d, 56 - d * .25, 26 + d, 26 + d * .1, 27 + d); fill(INKY); }
        txt(up(kind), 88, 31, 19, PAPER, LEFT, FAT, 100);
        txt(up(lap.isEmpty() ? pen : lap + " · " + pen), 88, 53, 16, ROSE, LEFT, COND, 96);
    }

    @Override void pocket(double x, double y, double w, String s) {
        double h = w * 1.34;
        blade(x - w / 2 - 14, y - h / 2 - 9, w + 28, h + 18, 9, 4); fill(at(INKY, .72)); stroke(PAPER, 2.6);
        if (!s.isEmpty()) cut(s, x, y + h / 2 + 33, 21, MID, s.equals("AL") ? 2 : 5, 0, NOW, 0);
    }

    @Override void seat(int i) {
        At s = seat[i];
        boolean on = turn == i;
        double x = s.x - 56 - (on ? 26 : 0), y = s.y - 28, right = Math.max(1222, x1 + 22);
        if (on) {
            blade(x - 12, y + 7, right + 14 - x, 56, 16, 6); fill(RED);
            blade(x + 6, y - 5, right - 2 - x, 56, 16, 6); fill(INKY);
        } else { blade(x - 4, y - 3, right + 8 - x, 61, 16, 6); fill(PAPER); }
        blade(x, y, right - x, 55, 16, 6); fill(on ? PAPER : INKY);
        if (on) { star(s.x - 12, s.y, 31, .7, time() * .9, 8); fill(RED); box(x + 12, y + 47, (1186 - x) * left[i], 5, INKY); }
        thief(s.x - 12, s.y, 23, i);
        txt(up(name[i] + (partners && i == 2 ? " (eşin)" : "")), s.x + 19, s.y + 1, 22, on ? INKY : PAPER, LEFT, FAT, 1146 - s.x - 19);
        double w = txt(count[i] + " TAŞ", s.x + 19, s.y + 18.5, 15.5, on ? 0xFF4A4A50 : GREY, LEFT, COND);
        if (opened[i]) txt("AÇTI!", s.x + 27 + w, s.y + 18.5, 15.5, on ? RED : 0xFFFF5A68, LEFT, COND);
    }

    @Override void me() {
        At s = seat[0];
        double a = mine() ? time() * .5 : 0;
        star(s.x, s.y, 60, .6, a, 8); fill(mine() ? PAPER : 0xFF55555C);
        star(s.x, s.y, 51, .6, a, 8); fill(mine() ? RED : 0xFF2C2C32);
        thief(s.x, s.y, 33, 0);
        if (mine() && left[0] < 1) ring(s.x, s.y, 37, left[0], left[0] < .2 ? 0xFFFFB800 : PAPER, 5, INKY);
        if (gauge >= 0) {
            cut(Integer.toString(gauge), s.x - 6, s.y + 90, 46, MID, 4, 0, NOW, 0);
            txt("/ " + bar + " PUAN", s.x + 2, s.y + 116, 17, gauge >= bar ? fits : ROSE, MID, COND);
        } else {
            cut(count[0] + " TAŞ", s.x, s.y + 84, 29, MID, 6, 0, NOW, 124);
            if (opened[0]) txt("AÇTIN!", s.x, s.y + 110, 18, ROSE, MID, FAT);
        }
    }

    @Override void status(String s) {
        String big = turn > 0 ? name[turn] + " oynuyor" : turn < 0 ? s.replace("…", "") : drawing ? "Taş çek!" : "Sıra sende!";
        cut(big, 228, 54, 40, LEFT, 7 + Math.max(0, turn) + (drawing ? 1 : 0), -.03, turn < 0 ? NOW : now - turnAt, 560);
        if (turn != 0) return;
        double w = Math.min(640, wid(s, 18, COND));
        blade(226, 66, w + 36, 28, 8, 3); fill(INKY);
        txt(s, 244, 86, 18, PAPER, LEFT, COND, 640);
    }

    @Override double btnW(String s, boolean main) { return wid(up(s), 20, FAT) + 42; }
    @Override void btn(String s, double x, double y, double w, double h, boolean main, boolean hit) {
        double d = hit ? 4 : 0;
        boolean big = h > 48;
        card(x, y, w, h, main ? RED : hit ? PAPER : INKY, main ? INKY : PAPER, hit, 11, 4);
        if (main || big) stroke(PAPER, 2.6);
        txt(up(s), x + w / 2 + d, y + h / 2 + (big ? 9 : 7) + d, big ? 26 : 20, !main && hit ? INKY : PAPER, MID, FAT, w - 28);
    }

    @Override void mark(int o, double x, double y, double w, double h) {
        blade(x - 10, y - 4, w + 18, h + 8, 6, 2); fill(rgba(8, 4, 6, .62));
        blade(x - 10, y - 4, 9, h + 8, 4, 1); fill(o == 0 ? PAPER : TileArt.seatColor(o));
    }

    @Override void talk(String s, int i, double a) {
        At s0 = seat[i];
        double w = wid(s, 18, COND) + 42, x = s0.x - 92 - w, y = s0.y - 19, b = Math.min(1, Math.max(0, a) * 1.2);
        save();
        ga *= cl(a);
        move(x + w, y + 20); zoom(b, b); move(-x - w, -y - 20);
        blade(x - 5, y - 5, w + 10, 48, 12, 4); fill(PAPER);
        poly(x + w - 12, y + 10, x + w + 26, y + 17, x + w - 10, y + 32); fill(PAPER);
        blade(x, y, w, 38, 11, 4); fill(INKY);
        poly(x + w - 14, y + 14, x + w + 14, y + 18, x + w - 12, y + 27); fill(INKY);
        txt(s, x + w / 2, y + 26, 18, PAPER, MID, COND);
        restore();
    }

    @Override void sign(double x, double y, double w, double h, int col, double a) {
        blade(x - 13, y - 4, w + 26, h + 8, 14, 5); fill(at(PAPER, a));
        blade(x - 8, y, w + 16, h, 12, 4); fill(at(INKY, a));
        blade(x - 8, y, 14, h, 6, 2); fill(at(col, a));
    }
    @Override Typeface signFace() { return COND; }

    /** The cut-in: eyes behind a mask, then the shout. */
    @Override void front() {
        double e = now - noteAt;
        boolean many = deed.equals("ek");
        if (e < 0 || e > 1.55 || !many && !deed.equals("ac")) return;
        double k = still ? 1 : out(e / .2), z = still ? 1 : cl((1.55 - e) / .2);
        save();
        all(black(.45 * k * z));
        move(600, 190); turn(-.07); zoom(1, Math.max(.01, z));
        int[] c = {RED, PAPER, INKY};
        for (int i = 0; i < 3; i++) {
            double h = new double[]{118, 100, 90}[i], x = (1 - k) * 1500 * (i == 1 ? 1 : -1);
            poly(-920 + x, -h + 14, 920 + x, -h - 10, 920 + x, h - 16, -920 + x, h + 10); fill(c[i]);
        }
        poly(-920, -76, 920, -100, 920, 74, -920, 100); clip();
        starry(-250, 0, RED, 0xFFA30013, 60, 12, 2);
        double x = -250 + (1 - k) * 500 - e * 14;
        person(x, 18, 330, 0, 0, 0);
        mask(x, 24, 305, PAPER);
        cut(many ? "Hepsi birden!" : "Maskeler düştü!", (1 - k) * 400, 28, 72, LEFT, many ? 9 : 12, 0, e - .1, 545);
        restore();
    }

    @Override void sortKey(int i, boolean hit) {
        At s = sort[i];
        double d = hit ? 4 : 0;
        String[] n = i == 1 ? new String[]{"7", "7"} : new String[]{"1", "2", "3"};
        save();
        move(s.x + s.w / 2, s.y + s.h / 2); turn(i == 1 ? .05 : -.06);
        card(-59, -41, 118, 80, i == 1 ? RED : PAPER, INKY, hit, 7, 5); stroke(i == 1 ? PAPER : INKY, 2.6);
        for (int k = 0; k < n.length; k++) txt(n[k], (k - (n.length - 1) / 2.) * 22 + d, -15 + d + (i == 1 ? 0 : (1 - k) * 4), 21, i == 1 ? PAPER : RED, MID, FAT);
        cut(i == 1 ? "Çift" : "Seri", d, 27 + d, 33, MID, i == 1 ? 8 : 3, 0, NOW, 0, i == 1 ? INKY : RED);
        restore();
    }

    // ------------------------------------------------------------------ the screens

    @Override void page() {
        all(rg(600, 220, 40, 820, 0xFFC10017, 0xFF8D0010, 0xFF4A0009));
        for (int i = 11; i > 0; i--) { star(575, 205, i * 88, .56, .12, 5); fill((i & 1) == 1 ? black(.13) : rgba(255, 40, 50, .1)); }
        allPath(); tone(.75);
    }

    @Override void lab(String s, double x, double y, double max) { txt(up(s), x, y, 20, PAPER, LEFT, COND, max); }
    @Override void sub(String s, double x, double y, double max) { txt(s, x, y, 16, MIST, LEFT, COND, max); }
    @Override void track(double x, double y, double w, int n, double k) {
        double s = w / n;
        blade(x + k * s + 4, y - 14, s, 36, 8, 3); fill(RED);
        blade(x + k * s, y - 19, s, 36, 8, 3); fill(PAPER);
    }
    @Override void opt(String s, double x, double y, double w, boolean on, boolean hit, double k) { txt(up(s), x, y + 6, 18.5, on ? INKY : hit ? ROSE : MIST, MID, COND, w - 18); }
    @Override void tog(double x, double y, double k, boolean on) {
        blade(x - 3, y - 18, 70, 36, 9, 3); fill(PAPER);
        blade(x, y - 15, 64, 30, 8, 2); fill(INKY); fill(at(RED, k));
        star(x + 17 + 30 * k, y + 1, 15, .5, k * 2.5, 5); fill(on ? PAPER : 0xFF8B8B95);
    }
    @Override void startKey(String s, double x, double y, double w, double h, Runnable act) { btn(s, x, y, w, h, true, key(s, x, y, w, h, act)); }

    /** A line of a list: a word on a blade, each at its own angle. */
    private void item(double x, double y, double w, double h, String s, String sub, double rot, double z, Runnable act, boolean main) {
        boolean hit = key(s, x, y, w, h, act), on = main != hit;
        save();
        move(x + (hit ? 12 : 0), y + h / 2); turn(rot);
        if (main || hit) { blade(-26, -h / 2 + 8, w + 34, h - 6, 18, 7); fill(main ? INKY : RED); }
        blade(-14, -h / 2 + 3, w + 8, h - 8, 16, 6); fill(on ? PAPER : INKY);
        lean(.12);
        double q = txt(up(s), 22, z * .37, z, on ? INKY : PAPER, LEFT, FAT, w * (sub != null ? .66 : .88));
        if (sub != null) txt(sub, 34 + q, z * .32, 17.5, on ? RED : ROSE, LEFT, COND, w - q - 52);
        restore();
    }

    private void heat(double x, double y, int c2, double step, int n, double speed) {
        all(0xFFC10017);
        starry(x, y, RED, c2, step, n, speed);
        allPath(); tone(.55);
    }

    @Override void menu(double t) {
        heat(790, 230, 0xFFB00015, 74, 15, .22);
        double k = come(t, .4), l = x0 - 10, top = y0 - 4, low = y1 + 4;
        save();
        move((1 - k) * -700, 0);
        poly(l, top, 418, top, 418, 0, 372, 96, 452, 190, 388, 300, 470, 404, 420, H, 420, low, l, low); fill(PAPER);
        poly(l, top, 398, top, 398, 0, 354, 96, 432, 190, 368, 300, 450, 404, 398, H, 398, low, l, low); fill(INKY);
        restore();
        part(en(1, t), 160, 60, () -> hero(772, 226 + Math.sin(time() * 1.1) * 4, 196));
        cut("Bu gece hedef ne?", 34, 70, 46, LEFT, 5, -.035, t - .1, 520);
        Item[] list = {main(), games[1], games[0], games[2]};
        for (int i = 0; i < 4; i++) {
            Item o = list[i];
            int j = i;
            part(en(1 + i, t, .08), -260, 0, () -> item(new int[]{40, 66, 48, 80}[j], 104 + j * 85, new int[]{500, 478, 494, 462}[j], 76, o.name, o.about,
                    new double[]{-.03, .018, -.022, .026}[j], new int[]{52, 46, 42, 44}[j], o.act, j == 0));
        }
        for (int i = 0; i < small.length; i++) {
            Item o = small[i];
            int j = i;
            part(en(5 + i, t), 0, 40, () -> {
                double x = 26 + j * 150;
                boolean hit = key(o.name, x, 470, 142, 52, o.act);
                card(x, 470, 140, 48, hit ? RED : PAPER, j < 2 ? RED : INKY, hit, 9, 4);
                ico(o.icon, x + 27, 494, 22, hit ? PAPER : INKY, 3);
                txt(up(o.name), x + 45, 502, 20, hit ? PAPER : INKY, LEFT, FAT, 84);
            });
        }
        part(en(4, t), 0, 120, () -> word(692, 474, 62, 74, t, false, -9, 5, -4, 9));
        // the calendar: today's hand
        part(en(3, t), 120, -40, () -> {
            boolean hit = key(daily.name, 944, 20, 238, 226, daily.act);
            save();
            move(1063, 133); turn(.045 - (hit ? .03 : 0));
            if (!hit) { blade(-108, -98, 238, 222, 12, 8); fill(INKY); }
            blade(-118, -110, 236, 220, 12, 8); fill(PAPER);
            save();
            clip();
            star(74, -70, 52, .6, time() * .2, 5); fill(RED);
            moon(76, -71, 18, PAPER);
            poly(-130, 54, 130, 42, 130, 120, -130, 120); fill(INKY);
            restore();
            cut(DD, -106, 26, 108, LEFT, 11, 0, NOW, 142);
            txt(up(MM), 42, 4, 23, INKY, LEFT, FAT, 58);
            txt(up(WD), 42, 26, 18, RED, LEFT, COND, 58);
            txt(up(daily.name), -98, 84, 30, PAPER, LEFT, FAT);
            txt(daily.about, -97, 103, 16.5, ROSE, LEFT, COND, 200);
            restore();
        });
        // the calling card: the tournament
        part(en(4, t), 160, 40, () -> {
            boolean hit = key(cup.name, 944, 268, 238, 206, cup.act);
            save();
            move(1063, 371); turn(-.05 + (hit ? .03 : 0));
            if (!hit) { blade(-108, -88, 238, 200, 12, 8); fill(black(.5)); }
            blade(-118, -100, 236, 198, 12, 8); fill(PAPER);
            blade(-110, -92, 220, 182, 11, 7); fill(INKY);
            save(); clip(); star(54, -22, 104, .55, -time() * .2, 7); fill(RED); restore();
            trophy(54, -20, 92, PAPER, 0xFFD8D6CF, INKY);
            txt("DAVET", -92, -52, 19, ROSE, LEFT, COND);
            cut(cup.name, -96, 54, 38, LEFT, 14, 0, NOW, 200);
            txt(cup.about, -90, 80, 16.5, PAPER, LEFT, COND, 180);
            restore();
        });
        footer(1188, 532, RIGHT, 0xFFFFD0D4);
    }

    /** A card of the big deck; its picture belongs to the open page. */
    private void tarot(double x, double y, double w, double h, int n) {
        double f = still ? 1 : cl((now - since - .4) / .4);
        int gold = 0xFFF4CF6A, light = 0xFFFFF6D6, night = 0xFF0A0F45;
        save();
        move(x, y);
        if (f < 1) zoom(Math.max(.04, Math.abs(1 - 2 * io(f))), 1);
        rr(-w / 2 + 8, -h / 2 + 10, w, h, 16); fill(black(.45));
        rr(-w / 2, -h / 2, w, h, 16); fill(lg(-h / 2, h / 2, 0xFFFFF0C0, 0xFFD8A63C, 0xFFFBE3A0));
        rr(-w / 2 + 8, -h / 2 + 8, w - 16, h - 16, 10); fill(night);
        save();
        rr(-w / 2 + 14, -h / 2 + 14, w - 28, h - 28, 8); clip();
        box(-w / 2, -h / 2, w, h, rg(0, -30, 10, h * .7, 0xFF4A62FF, 0xFF1A2AA8, 0xFF0A1050));
        rays(0, -30, 20, time() * .05, white(.3), 500);
        if (f >= .5) switch (n) {
            case 0: hero(0, -26, 118); break;
            case 1:
                fan(new Object[]{"1", 0, "13", 1, "7", 2}, 0, -42, 72, 1.05, 0);
                star(0, 82, 34, .42, time() * .4, 5); fill(gold);
                break;
            case 2:
                for (double[] s : new double[][]{{0, -40, 92}, {-70, 58, 24}, {72, 66, 30}, {-66, -124, 20}, {70, -128, 16}}) {
                    star(s[0], s[1], s[2] * (1 + .05 * Math.sin(time() * 2 + s[0])), .42, Math.sin(time() * .5 + s[1]) * .2, 5); fill(light);
                }
                break;
            default:
                moon(0, -40, 78, light);
                ico("note", 34, -34, 64, gold, 2.6);
                poly(-w / 2, 110, -60, 60, -20, 96, 40, 50, w / 2, 112, w / 2, h / 2, -w / 2, h / 2); fill(0xFF0A1050);
        }
        restore();
        poly(-w / 2 + 4, h / 2 - 72, w / 2 - 4, h / 2 - 80, w / 2 - 4, h / 2 - 22, -w / 2 + 4, h / 2 - 16); fill(night); stroke(gold, 2.4);
        txt(CARDS[n][0], 0, -h / 2 + 40, 24, GILT, MID, SERIF);
        txt(up(CARDS[n][1]), 0, h / 2 - 37, 27, GILT, MID, SERIF, w - 40);
        restore();
    }

    /** The blue room behind velvet curtains. */
    @Override void settings(double t) {
        cached("s", () -> {
            for (double x = Math.floor(x0 / 50) * 50; x < x1; x += 50) box(x, y0 - 2, 51, y1 - y0 + 4, lgx(x, 0, x + 50, 0, 0xFF0B1668, 0xFF2F49E8, 0xFF1A2BB0, 0xFF070D44));
            all(lg(0, H, rgba(4, 6, 40, .1), rgba(4, 6, 40, .15), rgba(2, 3, 24, .85)));
            for (int i = 0; i < 12; i++) for (int j = 0; j < 3; j++) {
                double a = H - 60 + j * 20, b = a + 20, s = 120 * (1 + j * .35), u = 120 * (1 + (j + 1) * .35);
                poly(600 + (i - 6) * s, a, 600 + (i - 5) * s, a, 600 + (i - 5) * u, b, 600 + (i - 6) * u, b); fill(((i + j) & 1) == 1 ? white(.2) : black(.35));
            }
        });
        part(en(0, t), -200, 0, () -> tarot(170, 302, 240, 424, tab));
        boolean b = key("Geri", 18, 18, 60, 52, onBack);
        card(20, 18, 54, 48, b ? PAPER : RED, INKY, b, 8, 4); stroke(PAPER, 2.4);
        ico("back", 46, 42, 26, b ? INKY : PAPER, 4);
        cut("Kadife oda", 92, 62, 37, LEFT, 10, -.02, t - .1, 225, 0xFF2038D8);
        part(en(1, t), 200, 0, () -> {
            blade(330, 108, 858, 424, 18, 10); fill(rgba(2, 3, 24, .6));
            blade(318, 94, 862, 426, 18, 10); fill(PAPER);
            blade(325, 101, 848, 412, 16, 9); fill(lg(100, 520, 0xFF131A5E, 0xFF0A0D33));
        });
        for (int i = 0; i < tabs.size(); i++) {
            Tab q = tabs.get(i);
            int j = i;
            part(en(1 + i, t), 0, -50, () -> {
                double x = 338 + j * 209;
                boolean on = tab == j, hit = key(q.name, x, 20, 202, 62, () -> pick(j));
                card(x, on ? 18 : 26, 202, on ? 62 : 52, on ? PAPER : hit ? 0xFF2C40D8 : INKY, on ? RED : 0, false, 12, 5);
                txt(CARDS[j][0], x + 36, on ? 60 : 62, on ? 24 : 20, on ? RED : GILT, MID, SERIF, 40);
                txt(up(q.name), x + 68, on ? 60 : 62, on ? 27 : 23, on ? INKY : PAPER, LEFT, FAT, 116);
            });
        }
        rows(tabs.get(tab).rows, 362, 116, 774, 382, 246, t - .1, 80);
    }

    private void wound(double d) {
        double l = x0 - 10, top = y0 - 5, low = y1 + 5;
        poly(l, top, 560 - d, top, 560 - d, -5, 500 - d, 120, 610 - d, 236, 548 - d, 350, 668 - d, 470, 650 - d, H + 5, 650 - d, low, l, low);
    }

    @Override void pause(double t) {
        blurred(0, false);
        all(rgba(20, 0, 4, .42));
        double k = come(t, .42);
        save();
        move((1 - k) * -900, 0);
        wound(0); fill(PAPER);
        wound(18); fill(RED);
        save(); clip(); starry(150, 270, RED, 0xFFAB0014, 70, 12, .22); wound(18); tone(.6); restore();
        star(146, 270, 196, .62, time() * .25, 9); fill(INKY);
        restore();
        part(en(1, t), -160, 0, () -> hero(142, 268, 136));
        int n = items.size();
        int[] at = n == 5 ? new int[]{0, 1, 2, 3, 4} : n == 4 ? new int[]{0, 1, 2, 3} : new int[]{0, 2, 4};
        for (int i = 0; i < n; i++) {
            Item o = items.get(i);
            int j = at[i];
            part(en(1 + i, t, .07), -300, 0, () -> item(new int[]{262, 300, 318, 304, 268}[j], new int[]{36, 130, 224, 318, 412}[j], new int[]{330, 300, 310, 300, 330}[j],
                    j > 0 ? 74 : 84, o.name, null, new double[]{-.1, -.05, 0, .05, .09}[j], j > 0 ? 34 : 46, o.act, j == 0));
        }
        cut("Acele", 690, 112, 84, LEFT, 6, -.05, t - .2, 0);
        cut("etme", 800, 214, 84, LEFT, 9, -.05, t - .35, 0);
        part(en(4, t), 60, 0, () -> {
            blade(700, 246, 330, 36, 9, 3); fill(INKY);
            txt(line(), 865, 271, 19, PAPER, MID, COND, 300);
        });
        part(en(5, t), 0, 140, () -> {
            blade(690, 318, 492, 200, 16, 8); fill(PAPER);
            blade(696, 324, 480, 188, 15, 7); fill(INKY);
            rows(audio, 724, 334, 424, 168, 150, t - .4, 62);
        });
    }

    @Override void end(double t) {
        heat(214, 250, 0xFFA30013, 80, 16, .4);
        double k = come(t, .35), r = x1 + 5, top = y0 - 5, low = y1 + 5;
        save();
        move((1 - k) * 900, 0);
        poly(470, top, r, top, r, low, 380, low, 380, H, 446, 392, 396, 276, 462, 150, 470, 0); fill(PAPER);
        poly(488, top, r, top, r, low, 398, low, 398, H, 464, 392, 414, 276, 480, 150, 488, 0); fill(INKY);
        restore();
        int who = best();
        // everybody in black, one of them in front
        part(en(1, t, .1), 0, 200, () -> {
            star(214, 226, 226, .6, time() * .2, 9); fill(PAPER);
            int side = 0;
            for (int i = 0; i < 4 && side < 2; i++) if (i != who) {
                double x = side++ == 0 ? 44 : 384, y = 262;
                dot(x, y, 36, INKY);
                poly(x - 74, y + 130, x - 58, y + 48, x, y + 30, x + 58, y + 48, x + 74, y + 130); fill(INKY);
                mask(x, y + 2, 70, i == 0 ? PAPER : TileArt.seatColor(i));
            }
            if (who == 0) hero(214, 232, 168);
            else if (who > 0) thief(214, 226, 128, who);
            else mask(214, 226, 220, PAPER);
        });
        if (who >= 0) part(en(3, t), -200, 0, () -> {
            poly(x0 - 10, 424, 420, 396, 408, 496, x0 - 10, 512); fill(INKY);
            cut(prize(), 212, 490, 90, MID, 13, -.05, NOW, 330);
        });
        cut(res.head, 506, 84, 62, LEFT, 8, -.02, t - .2, 640);
        part(en(3, t), 60, 0, () -> two(res.detail.isEmpty() ? where() : where() + " · " + res.detail, 516, 128, 18, ROSE, COND, 652));
        double step = strip() ? 59 : 72, h = strip() ? 51 : 62;
        for (int i = 0; i < 4; i++) {
            int s = res.order[i], j = i;
            boolean win = s == who;
            part(en(2 + i, t, .09, .4, .2), 260, 0, () -> {
                double x = 506 - j * 6, y = 148 + j * step, w = 660 + j * 4, c = y + h / 2;
                int ink = win ? INKY : PAPER;
                card(x, y, w, h, win ? PAPER : 0xFF26262C, win ? RED : 0, false, 15, 6);
                txt(Integer.toString(j + 1), x + 42, c + 15, 38, win ? RED : 0xFFFF5A68, MID, FAT);
                thief(x + 94, c, 24, s);
                txt(up(name[s]), x + 132, c + 11, 29, ink, LEFT, FAT, 250);
                if (!res.table) txt("bu el " + res.delta[s], x + w - 160, c + 8, 19, win ? 0xFF4A4A50 : GREY, RIGHT, COND);
                txt(res.total[s], x + w - 34, c + 13, 34, ink, RIGHT, FAT);
            });
        }
        if (strip()) part(en(6, t), 0, 40, () -> strip(500, 1168, 414, 34));
        Item[] keys = {res.next, res.home, res.more};
        double[] ws = res.home == null ? new double[]{660} : res.more == null ? new double[]{380, 268} : new double[]{270, 184, 184};
        double x = 500;
        shareKey(1172, 26);
        for (int i = 0; i < ws.length && !bare; i++) {
            Item o = keys[i];
            double xx = x, w = ws[i];
            boolean first = i == 0;
            part(en(6 + i, t, .08), 0, 80, () -> btn(o.name, xx, 452, w, 62, first, key(o.name, xx, 452, w, 64, o.act)));
            x += w + 12;
        }
        if (res.mine) confetti(214, 190, t - .3, INKY, PAPER, 0xFFFF5A68);
        medals(t, 214, 4, 400);
    }
}
