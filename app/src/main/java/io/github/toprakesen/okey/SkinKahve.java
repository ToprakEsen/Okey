package io.github.toprakesen.okey;

import android.graphics.DashPathEffect;

import java.util.ArrayList;
import java.util.List;

/** Kahvehane, the main theme: a coffeehouse table from above, scores in handwriting, brass keys, steaming tea. */
final class SkinKahve extends Skin {
    private static final int PEN = 0xFF1F3F7A, RED = 0xFFB3261E, BROWN = 0xFF2C2418, FADED = 0xFF6B5C42, WINE = 0xFF7A1A10, DARK = 0xFF2D1A05, PAPER = 0xFFFDFAF0;
    private static final double[][] TEA = {{884, 30}, {28, 336}, {1172, 330}};

    SkinKahve() {
        glow = 0xFFFFE08A;
        fits = 0xFF57DF84;
        bubble = 0xFFF6F0DC;
        bubbleInk = 0xFF27343F;
        fr = new int[]{RED, 0xFFB9AB8A, 0x595A3C1E};
    }

    @Override void place() {
        stock = at(112, 118, 46); ind = at(168, 118, 46); okey = at(217, 126, 32);
        al = at(122, 238, 52); at = at(1070, 246, 52);
        seat[0] = at(70, 400, 32); seat[1] = at(1168, 66, 24); seat[2] = at(404, 28, 24); seat[3] = at(32, 78, 24);
        pile[1] = at(975, 246, 34); pile[2] = at(842, 32, 28);
        meld = at(250, 72, 690, 222); mw = 41;
        menu = at(2, 2, 58, 50); score = at(980, 60, 142, 126);
        sort[0] = at(1074, 358, 112, 80); sort[1] = at(1074, 448, 112, 80);
        btnX = 1056; btnY = 308; btnH = 38; btnGap = 8;
    }

    // ------------------------------------------------------------------ the table

    private void planks(int seed, double k, int a, int b, int c) {
        wood(x0 - 2, y0 - 2, x1 - x0 + 4, y1 - y0 + 4, 0, seed, k, a, b, c);
        for (double y = 132 - 136 * 4; y < y1; y += 136) if (y > y0) box(x0 - 2, y, x1 - x0 + 4, 1.6, black(.35));
    }

    @Override void bg() {
        planks(9, 1.3, 0xFF5A351A, 0xFF6D4120, 0xFF4A2A13);
        shade(62, 52, 1076, 252, 22, .2, 2);
        rr(62, 52, 1076, 252, 22); fill(0xFFB98A3E);
        int[] f = felt == 0 ? new int[]{0xFF2C6E4A, 0xFF1C4F35, 0xFF123725} : Themes.felt(felt);
        rr(66, 56, 1068, 244, 19); fill(rg(600, 180, 40, 640, f)); weave();
        // racks of the others
        wood(438, 12, 372, 34, 8, 5, 1, 0xFFB17A43, 0xFF7F4F27);
        wood(14, 108, 34, 196, 8, 6, 1, 0xFF8D5A2D, 0xFF7F4F27);
        wood(1152, 98, 34, 206, 8, 7, 1, 0xFF8D5A2D, 0xFF7F4F27);
        // the score sheet
        save();
        move(1052, 122); turn(.055);
        box(-68, -56, 140, 122, black(.3));
        box(-72, -60, 140, 122, 0xFFF6F0DC);
        for (int y = -34; y < 60; y += 22) line(-72, y, 68, y, rgba(70, 120, 170, .3), 1);
        line(26, -60, 26, 62, rgba(200, 60, 50, .45), 1);
        txt(classic ? kind : kind.replace(" okey", "") + " · " + lap, -64, -40, 17, 0xFF27343F, LEFT, HAND, 128);
        for (int i = 0; i < 4; i++) {
            txt(name[i], -64, -17 + i * 22, 17, PEN, LEFT, HAND, 86);
            txt(Integer.toString(total[i]), 47, -17 + i * 22, 17, RED, MID, HAND, 38);
        }
        restore();
        int[] w = board == 0 ? new int[]{0xFFC08A4E, 0xFF9A6632, 0xFF70431D} : Themes.rack(board);
        shade(142, 352, 916, 180, 14, .22, 6);
        wood(142, 352, 916, 180, 14, 12, 1, w);
        for (int y : new int[]{436, 520}) { box(146, y, 908, 6, black(.4)); box(146, y + 6, 908, 1.5, rgba(255, 232, 190, .45)); }
        for (int x : new int[]{153, 1047}) for (int y : new int[]{362, 522}) { dot(x, y, 4, 0xFFD9A948); line(x - 2.5, y - 2, x + 2.5, y + 2, 0xFF6D4715, 1); }
        pocket(al.x, al.y, al.w, "Al");
        pocket(at.x, at.y, at.w, "At");
        txt("Gösterge", 168, 166, 14, 0xFFDCEAD9);
        txt("Okey", 217, 166, 14, 0xFFDCEAD9);
        brass(8, 8, 44, 34, 8, 0);
        for (int d = -7; d < 8; d += 7) line(20, 25 + d, 40, 25 + d, DARK, 2.6);
        for (double[] t : TEA) saucer(t[0], t[1]);
    }

    private void brass(double x, double y, double w, double h, double r, double down) {
        rr(x, y + 3, w, h, r); fill(black(.4));
        rr(x, y + down, w, h, r); fill(lgx(x, y, x + w, y + h, 0xFFF3D58A, 0xFFD1A043, 0xFFE9C56D, 0xFFA87726));
        rr(x + 3, y + 3 + down, w - 6, h - 6, Math.max(2, r - 3)); stroke(rgba(80, 48, 8, .65), 1.2);
    }

    private void saucer(double x, double y) {
        dot(x + 3, y + 5, 24, black(.3));
        dot(x, y, 24, 0xFFEFE8D8);
        circ(x, y, 20); stroke(0xFFB8473A, 2.5);
        dot(x, y, 13.5, white(.7));
        circ(x, y, 11.5); fill(rg(x - 3, y - 3, 1, 13, 0xFFD0531D, 0xFF8E2408));
        save(); move(x - 4, y - 4); turn(-.7); oval(0, 0, 3.6, 2); fill(rgba(255, 220, 180, .6)); restore();
    }

    @Override void pocket(double x, double y, double w, String s) {
        double h = w * 1.36;
        rr(x - w / 2 - 5, y - h / 2 - 5, w + 10, h + 10, 11);
        dashed(rgba(240, 232, 205, .5), 2, 7, 6);
        if (!s.isEmpty()) txt(s, x + (s.equals("Al") ? 48 : -46), y + 6, 17, 0xFFF1ECD8, MID, BOLD);
    }

    private void dashed(int c, double w, float a, float b) {
        sp.setPathEffect(new DashPathEffect(new float[]{a, b}, 0));
        stroke(c, w);
        sp.setPathEffect(null);
    }

    private void plaque(double x, double y, String s, String sub, boolean on) {
        double w = Math.min(150, Math.max(wid(s, 16, BOLD), wid(sub, 14, BOLD)) + 22);
        brass(x - w / 2, y, w, 38, 6, 0);
        txt(s, x, y + 16.5, 16, on ? 0xFF8C130C : DARK, MID, BOLD, w - 14);
        txt(sub, x, y + 31.5, 14, 0xFF4A2F0C, MID, BOLD, w - 14);
    }

    @Override void seat(int i) {
        At s = seat[i];
        boolean on = turn == i;
        for (int k = 0; k < Math.min(22, count[i]); k++) {
            if (i == 2) { rr(452 + k * (344 / 22.), 17, 13.4, 24, 2.5); fill(lg(17, 41, 0xFFFFFAF0, 0xFFD9CAA2)); }
            else { double y = (i == 3 ? 116 : 106) + k * (182 / 22.); rr(i == 3 ? 19 : 1157, y, 24, 6.4, 2); fill(lg(y, y + 7, 0xFFFFFAF0, 0xFFD9CAA2)); }
        }
        if (on) dot(s.x, s.y, 33, rgba(255, 214, 130, .28 + .12 * Math.sin(now * 5)));
        person(s.x, s.y, 24, i, 0xFFD1A043, 0x59000000);
        if (on) ring(s.x, s.y, 26, left[i], 0xFFFFF1C9, 3.4, 0x66000000);
        String sub = count[i] + (opened[i] ? " taş, açtı" : " taş"), n = name[i] + (partners && i == 2 ? " (eşin)" : "");
        if (i == 2) plaque(s.x - 72 - (partners ? 14 : 0), s.y - 19, n, sub, on);
        else plaque(i == 3 ? 118 : 1096, 8, n, sub, on);
    }

    @Override void me() {
        At s = seat[0];
        if (mine()) dot(s.x, s.y, 43, rgba(255, 214, 130, .22 + .1 * Math.sin(now * 4)));
        person(s.x, s.y, 32, 0, 0xFFD1A043, 0x59000000);
        if (mine() && left[0] < 1) ring(s.x, s.y, 35, left[0], left[0] < .2 ? 0xFFFF6B55 : 0xFFFFF1C9, 4, 0x66000000);
        brass(s.x - 52, s.y + 42, 104, 58, 8, 0);
        if (gauge >= 0) {
            boolean ready = gauge >= bar;
            rr(s.x - 44, s.y + 49, 56, 34, 4); fill(ready ? 0xFF14532F : 0xFF20140A);
            String v = Integer.toString(gauge);
            for (int k = 0; k < v.length(); k++) txt(v.substring(k, k + 1), s.x - 16 + (k - (v.length() - 1) / 2.) * 18, s.y + 74, 24, 0xFFFFE9B8, MID, SERIF);
            txt("/" + bar, s.x + 31, s.y + 73, 16, DARK, MID, BOLD);
            txt("elin", s.x, s.y + 96, 13, DARK, MID, BOLD);
        } else {
            txt(tas(count[0]), s.x, s.y + 68, 20, DARK, MID, BOLD);
            txt(opened[0] ? "açtın" : name[0], s.x, s.y + 88, 15, 0xFF4A2F0C, MID, BOLD, 92);
        }
    }

    @Override void status(String s) {
        double w = twoWidth(s, 18, MED, room - 34) + 34;
        rr(142, 308, w, 38, 8); fill(rgba(20, 9, 2, .6));
        two(s, 159, 333, 18, 0xFFFBECCB, MED, w - 32);
    }

    @Override double btnW(String s, boolean main) { return wid(s, 17, BOLD) + 34; }

    @Override void btn(String s, double x, double y, double w, double h, boolean main, boolean hit) {
        double d = hit ? 2 : 0;
        brass(x, y, w, h, 8, d);
        if (main) { rr(x + 4, y + 4 + d, w - 8, h - 8, 5); fill(rgba(176, 30, 20, .92)); }
        txt(s, x + w / 2, y + h / 2 + 6 + d, 17, main ? 0xFFFFF3DC : DARK, MID, BOLD, w - 18);
    }

    @Override void mark(int o, double x, double y, double w, double h) { dot(x - 5, y + h / 2, 3.6, TileArt.seatColor(o)); }

    /** A bottle cap. */
    private void cap(double x, double y, double r, int c1, int c2, boolean hit) {
        int n = 21;
        dot(x + 2, y + 5, r + 1, black(.4));
        save();
        move(x, y + (hit ? 2 : 0));
        p.rewind();
        for (int i = 0; i < n * 2; i++) {
            double a = i * Math.PI / n, d = i % 2 == 1 ? r : r * .9;
            if (i == 0) m(Math.cos(a) * d, Math.sin(a) * d); else l(Math.cos(a) * d, Math.sin(a) * d);
        }
        p.close();
        fill(lg(-r, r, WHITE, c1, c2));
        dot(0, 0, r * .8, c1);
        circ(0, 0, r * .72); stroke(white(.75), 1.8);
        save(); move(-r * .25, -r * .4); turn(-.5); oval(0, 0, r * .42, r * .2); fill(white(.22)); restore();
        restore();
    }

    @Override void sortKey(int i, boolean hit) {
        At s = sort[i];
        double x = s.x + s.w / 2, y = s.y + s.h / 2 + (i == 1 ? 2 : 0), d = hit ? 2 : 0;
        cap(x, y, 45, i == 1 ? 0xFF1D6FA8 : 0xFFC23A2A, i == 1 ? 0xFF0F3F66 : 0xFF7A1A10, hit);
        txt(i == 1 ? "7·7" : "1·2·3", x, y + 3 + d, i == 1 ? 27 : 24, WHITE, MID, SERIF);
        txt(i == 1 ? "ÇİFT" : "SERİ", x, y + 21 + d, 14, 0xFFFFE9B8, MID, BOLD);
    }

    @Override void front() {
        if (!still) for (double[] c : TEA) for (int j = 0; j < 3; j++) {
            double k = (now * .22 + j / 3. + c[0] * .01) % 1;
            dot(c[0] + Math.sin(now + j * 2) * 6 + k * 12, c[1] - 6 - k * 34, 5 + 9 * k, rgba(255, 250, 240, .12 * Math.sin(Math.PI * k)));
        }
        all(rg(600, 200, 120, 760, rgba(255, 205, 130, .1), 0, rgba(14, 5, 0, .2)));
    }

    // ------------------------------------------------------------------ the screens

    @Override void page() { planks(19, 1.4, 0xFF4E2D14, 0xFF5C3819, 0xFF3F2410); all(rg(600, 240, 150, 800, rgba(255, 205, 130, .1), 0x05000000, rgba(14, 5, 0, .45))); }

    private void table() {
        planks(19, 1.4, 0xFF7A4A24, 0xFF8B5730, 0xFF663C1B);
        all(rg(600, 240, 150, 800, rgba(255, 205, 130, .16), 0x05000000, rgba(14, 5, 0, .5)));
    }

    /** A circle drawn by hand with a red pen. */
    private void penRing(double x, double y, double w, double h, double k) {
        if (k <= .02) return;
        p.rewind();
        for (int i = 0; i <= 40 * k; i++) {
            double a = -2.4 + i / 40. * 6.9, r = 1 + i * .0035, xx = x + Math.cos(a) * w * r, yy = y + Math.sin(a) * h * r;
            if (i == 0) m(xx, yy); else l(xx, yy);
        }
        stroke(RED, 2.2);
    }

    private void paper(double x, double y, double w, double h, int c) {
        box(x + 5.4, y + 9, w, h, black(.2));
        box(x + 2.4, y + 4, w, h, black(.2));
        box(x, y, w, h, c);
        box(x, y, w, h, rg(x + w * .3, y + h * .2, 20, Math.max(w, h), white(.25), rgba(160, 120, 60, .12)));
    }

    @Override void lab(String s, double x, double y, double max) { txt(s, x, y, 20, BROWN, LEFT, HAND, max); }
    @Override void sub(String s, double x, double y, double max) { txt(s, x, y, 16.5, FADED, LEFT, HAND, max); }
    @Override void track(double x, double y, double w, int n, double p) { }
    @Override void opt(String s, double x, double y, double w, boolean on, boolean hit, double k) {
        txt(s, x, y + 6, 19, on ? PEN : hit ? RED : FADED, MID, HAND, w - 14);
        penRing(x, y, Math.min(Math.min(wid(s, 19, HAND), w - 14) / 2 + 9, w / 2 + 2), 17, k);
    }
    @Override void tog(double x, double y, double k, boolean on) {
        rr(x + 10, y - 13, 27, 26, 1); stroke(BROWN, 2);
        if (k <= .03) return;
        save();
        g.clipRect((float) (x + 4), (float) (y - 26), (float) (x + 4 + 46 * k), (float) (y + 20));
        p.rewind(); m(x + 14, y); l(x + 22, y + 9); l(x + 42, y - 18);
        stroke(RED, 4);
        restore();
    }

    private void tea(double x, double y, double s) {
        save();
        move(x, y); zoom(s, s);
        saucer(0, 0);
        line(14, 8, 27, 19, 0xFFD8DDE0, 2.6);
        restore();
        if (!still) for (int j = 0; j < 4; j++) {
            double k = (now * .2 + j / 4.) % 1;
            dot(x + Math.sin(now + j * 2) * 9 + k * 16, y - 10 * s - k * 60, 8 + 14 * k, rgba(255, 250, 240, .13 * Math.sin(Math.PI * k)));
        }
    }

    private void plate(double x, double y, double w, double h, String s, Runnable act, boolean main, double z) {
        boolean hit = key(s.equals("‹") ? "Geri" : s, x, y, w, h, act);
        double d = hit ? 2 : 0;
        brass(x, y, w, h, 9, d);
        if (main) { rr(x + 5, y + 5 + d, w - 10, h - 10, 6); fill(rgba(176, 30, 20, .93)); }
        txt(s, x + w / 2, y + h / 2 + z * .36 + d, z, main ? 0xFFFFF3DC : DARK, MID, BOLD, w - 18);
    }

    @Override void startKey(String s, double x, double y, double w, double h, Runnable act) { plate(x, y, w, h, s, act, true, 22); }

    @Override void menu(double t) {
        cached("m", () -> {
            table();
            save();
            move(228, 132); turn(-.05);
            shade(-186, -66, 372, 138, 14, .2, 6);
            wood(-186, -66, 372, 138, 14, 8, 1, 0xFFC08A4E, 0xFF9A6632, 0xFF70431D);
            box(-182, 54, 364, 6, black(.4));
            restore();
            save();
            move(690, 250); turn(.012);
            paper(-190, -232, 380, 452, 0xFFF4EAD0);
            rr(-178, -220, 356, 428, 0); stroke(RED, 2);
            rr(-172, -214, 344, 416, 0); stroke(RED, 1);
            txt("Bugün ne oynuyoruz?", 0, -172, 28, WINE, MID, SERIF, 320);
            star(0, -150, 7); fill(RED);
            box(-120, -151, 104, 1.4, RED);
            box(16, -151, 104, 1.4, RED);
            restore();
        });
        save(); move(228, 132); turn(-.05); word(-132, 2, 72, 88, t, false, 0, 0, 0, 0); restore();
        txt("Üç rakibe karşı, internetsiz ve reklamsız", 230, 238, 19, 0xFFF3DFB8, MID, HAND);
        tea(120, 356, 2.3);
        tea(1130, 470, 1.5);
        for (double[] c : new double[][]{{232, 330, .3}, {262, 352, -.2}}) {
            save(); move(c[0], c[1]); turn(c[2]);
            box(-10, -8, 25, 23, black(.3)); box(-13, -12, 25, 23, 0xFFFFFDF4);
            restore();
        }
        List<Item> list = new ArrayList<>();
        if (resume != null) list.add(resume);
        for (int i : new int[]{1, 0, 2}) list.add(games[i]);
        int n = list.size();
        save();
        move(690, 250); turn(.012); move(-690, -250);
        for (int i = 0; i < n; i++) {
            Item o = list.get(i);
            double y = n == 4 ? 118 + i * 84 : 132 + i * 104;
            boolean first = i == 0;
            part(en(i, t, .09), 0, 20, () -> {
                boolean hit = key(o.name, 520, y, 340, 76, o.act);
                if (first || hit) { poly(524, y + 10, 856, y + 5, 860, y + 66, 520, y + 71); fill(hit ? rgba(255, 205, 60, .55) : rgba(255, 215, 80, .32)); }
                itile(553, y + 37, 41, o.icon, INK[o.color], -3);
                double w = txt(o.name, 586, y + 38, 25, BROWN, LEFT, SERIF);
                dots(592 + w, 846, y + 32, 0xFF9B8A68);
                txt(o.about, 586, y + 61, 18, FADED, LEFT, HAND, 262);
            });
        }
        restore();
        part(en(4, t), 60, 0, () -> {
            boolean hit = key(daily.name, 934, 44, 170, 200, daily.act);
            save();
            move(1019, 142); turn(.045 + (hit ? .03 : 0));
            paper(-82, -94, 164, 200, PAPER);
            box(-82, -94, 164, 38, RED);
            txt(up(MM), 0, -67, 20, WHITE, MID, SERIF);
            txt(DD, 0, 26, 80, BROWN, MID, SERIF);
            txt(WD, 0, 48, 16, RED, MID, SERIF);
            txt(daily.name, 0, 76, 23, PEN, MID, HAND);
            txt(daily.about, 0, 95, 15.5, FADED, MID, HAND, 150);
            for (int x = -30; x < 31; x += 60) dot(x, -87, 4, 0xFF8A8F94);
            restore();
        });
        part(en(5, t), 60, 0, () -> {
            double x = 990, y = 358;
            boolean hit = key(cup.name, x - 88, y - 88, 176, 176, cup.act);
            dot(x + 4, y + 7, 88, black(.35));
            dot(x, y, 88, 0xFF7A1F18);
            circ(x, y, 88); weave();
            circ(x, y, 78); dashed(0xFFD9A948, 3, 9, 6);
            trophy(x, y - 14 - (hit ? 5 : 0), 70);
            txt(cup.name, x, y + 42, 23, 0xFFFFE9B8, MID, SERIF);
            txt(cup.about, x, y + 62, 16.5, 0xFFF0C9A0, MID, HAND, 90);
        });
        for (int i = 0; i < small.length; i++) {
            Item o = small[i];
            double x = 28 + i * 117;
            part(en(6 + i, t), 0, 30, () -> plate(x, 470, 110, 44, o.name, o.act, false, 17));
        }
        footer(790, 516, MID, 0xFFEBCF9F);
    }

    @Override void settings(double t) {
        cached("s", () -> {
            table();
            shade(56, 34, 1088, 480, 10, .25, 8);
            rr(50, 28, 1100, 486, 12); fill(0xFF5B1D17);
            for (int x : new int[]{64, 601}) {
                paper(x, 38, 535, 464, 0xFFF7F1DE);
                for (int y = 112; y < 500; y += 31) line(x, y, x + 535, y, rgba(70, 120, 170, .22), 1);
                line(x + 28, 38, x + 28, 502, rgba(200, 60, 50, .4), 1);
            }
            box(550, 38, 100, 464, lgx(550, 0, 650, 0, rgba(80, 50, 20, 0), rgba(80, 50, 20, .4), rgba(80, 50, 20, 0)));
        });
        int side = tab / 2;
        for (int i = 0; i < 2; i++) {
            int k = i;
            double y = 150 + i * 150;
            key(i == 0 ? "Oyuncu ve oyun" : "Görünüm ve ses", 1136, y, 58, 130, () -> pick(k * 2));
            save();
            if (side == i) move(8, 0);
            rr(1122, y + 4, 56, 130, 10); fill(black(.3));
            rr(1122, y, 56, 130, 10); fill(i == 0 ? 0xFFC8452F : 0xFF2F6F8F);
            box(1122, y, 10, 130, i == 0 ? 0xFFC8452F : 0xFF2F6F8F);
            move(1149, y + 65); turn(Math.PI / 2);
            txt(i == 0 ? "Oyun" : "Görünüm", 0, 6, 18, WHITE, MID, BOLD);
            restore();
        }
        for (int i = 0; i < 2; i++) {
            Tab b = tabs.get(side * 2 + i);
            double x = i == 0 ? 103 : 640;
            txt(b.name, x + (i == 0 ? 62 : 0), 88, 29, WINE, LEFT, SERIF);
            rows(b.rows, x, 106, 484, 390, 176, t - i * .12, 78, false, 0, null);
        }
        plate(96, 52, 48, 42, "‹", onBack, false, 30);
    }

    @Override void pause(double t) {
        blurred(.25, false);
        double k = come(t, .5);
        save();
        move(0, (1 - k) * -640);
        move(290, 256); turn(-.025); move(-290, -256);
        double x = 84, w = 412;
        box(x + 7, y0 - 40, w, 552 - y0, black(.3));
        p.rewind();
        m(x, y0 - 50); l(x + w, y0 - 50); l(x + w, 506);
        for (int i = 0; i <= 20; i++) l(x + w - i * w / 20, i % 2 == 1 ? 494 : 506);
        p.close(); fill(0xFFF8F3E2);
        txt("ADİSYON", x + w / 2, 48, 30, WINE, MID, SERIF);
        double tw2 = txt(title, x + 24, 80, 21, PEN, LEFT, HAND);
        txt(about, x + w - 24, 80, 19, FADED, RIGHT, HAND, w - 64 - tw2);
        p.rewind(); m(x + 20, 94); l(x + w - 20, 94); dashed(0xFF9B8A68, 1.4, 6, 5);
        for (int i = 0; i < items.size(); i++) {
            Item o = items.get(i);
            double y = 102 + i * 72;
            boolean hit = key(o.name, x + 14, y, w - 28, 66, o.act);
            if (i == 0 || hit) { poly(x + 18, y + 8, x + w - 18, y + 4, x + w - 14, y + 58, x + 14, y + 62); fill(hit ? rgba(255, 205, 60, .6) : rgba(255, 215, 80, .4)); }
            itile(x + 46, y + 33, 36, o.icon, INK[o.color], -3);
            double q = txt(o.name, x + 78, y + 42, 24, BROWN, LEFT, SERIF);
            dots(x + 86 + q, x + w - 26, y + 37, 0xFFB5A684);
        }
        restore();
        part(en(3, t, .1, .5, .1), 200, 0, () -> radio(612, 212, 540, 286));
    }

    private void radio(double x, double y, double w, double h) {
        still("radio", x - 20, y - 12, w + 40, h + 40, () -> {
            shade(x, y, w, h, 22, .25, 9);
            wood(x, y, w, h, 22, 31, 1.3, 0xFF8F5527, 0xFF6C3C18, 0xFF4A2710);
            rr(x + 9, y + 9, w - 18, h - 18, 15); stroke(0xFFD9A948, 2);
            rr(x + 24, y + 24, 176, h - 48, 10); fill(0xFFC9B48A);
            save();
            rr(x + 24, y + 24, 176, h - 48, 10); clip();
            for (int i = -20; i < 60; i++) {
                line(x + 24 + i * 9, y + 20, x + 144 + i * 9, y + h, rgba(90, 60, 25, .4), 1.4);
                line(x + 224 - i * 9, y + 20, x + 104 - i * 9, y + h, rgba(90, 60, 25, .4), 1.4);
            }
            restore();
        });
        Row sound = audio.get(0);
        boolean on = sound.get.getAsInt() == 1;
        double lit = an("radio", on ? 1 : 0);
        rr(x + 220, y + 24, 296, 74, 8); fill(0xFF2A1A0C);
        float keep = ga;
        ga *= .25 + .75 * lit;
        rr(x + 226, y + 30, 284, 62, 5); fill(lg(y + 24, y + 98, 0xFFFFDF9A, 0xFFE0A043));
        ga = keep;
        txt("KAHVEHANE FM", x + 368, y + 55, 18, 0xFF4A2710, MID, SERIF);
        for (int i = 0; i < 29; i++) box(x + 242 + i * 9, y + 66, 1.4, i % 4 == 0 ? 13 : 7, 0xFF4A2710);
        box(x + 242 + 252 * (.5 + .5 * Math.sin(now * .25)), y + 60, 2.6, 28, RED);
        for (int i = 0; i < 2; i++) {
            Row o = audio.get(i + 1);
            int v = o.get.getAsInt();
            double cx = x + 292 + i * 150, cy = y + 172, a = an("knob" + i, v), r = (-215 + a * 83.3) * Math.PI / 180;
            boolean hit = key(o.label + ": " + o.opts[v], cx - 52, cy - 52, 104, 104, () -> o.set.accept((o.get.getAsInt() + 1) % 4));
            String[] say = {"0", "kısık", "orta", "çok"};
            for (int k = 0; k < 4; k++) {
                double b = (-215 + k * 83.3) * Math.PI / 180;
                txt(say[k], cx + Math.cos(b) * 57, cy + Math.sin(b) * 52 + 4, 13.5, v == k ? 0xFFFFE08A : 0xFFD8B98A, MID, BOLD);
            }
            dot(cx + 2, cy + 4, 34, black(.4));
            circ(cx, cy, hit ? 32 : 34); fill(rg(cx - 10, cy - 12, 3, 38, 0xFFF7E0A4, 0xFFC08F38, 0xFF7C5516));
            line(cx + Math.cos(r) * 14, cy + Math.sin(r) * 14, cx + Math.cos(r) * 28, cy + Math.sin(r) * 28, DARK, 4);
            txt(i == 0 ? "Uğultu" : "Müzik", cx, y + 250, 19, 0xFFFFE9B8, MID, SERIF);
        }
        key(on ? "Sesi kapat" : "Sesi aç", x + 24, y + 24, 176, h - 48, () -> sound.set.accept(1 - sound.get.getAsInt()));
        brass(x + 62, y + h - 86, 100, 44, 8, 0);
        txt(on ? "Ses açık" : "Ses kapalı", x + 112, y + h - 58, 17, on ? DARK : 0xFF8C130C, MID, BOLD);
    }

    @Override void end(double t) {
        blurred(.3, false);
        double k = come(t, .5);
        save();
        move(430, 268); turn(-.02 - (1 - k) * .3);
        ga *= k;
        zoom(1.2 - .2 * k, 1.2 - .2 * k);
        paper(-340, -240, 680, 474, 0xFFF6F0DC);
        for (int y = -120; y < 180; y += 68) line(-340, y, 340, y, rgba(70, 120, 170, .3), 1);
        for (int x : new int[]{20, 180}) if (x == 180 || !res.table) line(x, -168, x, 152, rgba(200, 60, 50, .45), 1);
        txt(res.table ? "Puan tablosu" : "Hesap kâğıdı", -310, -190, 34, WINE, LEFT, SERIF);
        txt(res.sub, 310, -192, 21, FADED, RIGHT, HAND, 330);
        if (!res.detail.isEmpty()) two(res.detail, -310, -150, 18, PEN, HAND, 330);
        if (!res.table) txt("bu el", 100, -134, 20, FADED, MID, HAND);
        txt("toplam", 258, -134, 20, FADED, MID, HAND);
        for (int i = 0; i < 4; i++) {
            int s = res.order[i];
            double y = -76 + i * 68;
            person(-290, y - 9, 24, s, 0xFFD1A043, 0x59000000);
            txt(name[s], -250, y, 30, PEN, LEFT, HAND, 240);
            save();
            g.clipRect(24f, (float) (y - 36), (float) (24 + 310 * en(i, t, .16, .3, .45)), (float) (y + 16));
            if (!res.table) txt(res.delta[s], 100, y, 30, i == 0 ? RED : BROWN, MID, HAND);
            txt(res.total[s], 258, y, 32, i == 0 ? RED : BROWN, MID, HAND);
            restore();
        }
        if (!res.table && res.winner >= 0) for (int i = 0; i < 4; i++) if (res.order[i] == res.winner) penRing(-20, -86 + i * 68, 310, 31, still ? 1 : out((t - 1.1) / .6));
        boolean strip = res.hand != null && !res.hand.isEmpty();
        if (res.teams != null) txt(res.teams, 0, strip ? 172 : 196, strip ? 20 : 25, WINE, MID, HAND, 640);
        strip(-320, 320, res.teams != null ? 205 : 192, res.teams != null ? 28 : 38);
        restore();
        if (!res.table) {
            part(en(7, t, .12), 120, 0, () -> {
                save();
                move(972, 150); turn(.13);
                paper(-156, -68, 312, 136, PAPER);
                ga *= .92f;
                rr(-140, -52, 280, 104, 12); stroke(RED, 5);
                rr(-130, -42, 260, 84, 7); stroke(RED, 2);
                txt(res.winner < 0 ? "KİMSE BİTİREMEDİ" : res.mine ? "HELAL OLSUN!" : "GEÇMİŞ OLSUN", 0, 2, 32, RED, MID, SERIF, 244);
                txt(res.head, 0, 28, 21, RED, MID, HAND, 244);
                restore();
            });
            tea(1080, 310, 1.9);
        }
        shareKey(1168, 424);
        if (bare) return;
        plate(836, 396, 300, 56, res.next.name, res.next.act, true, 23);
        double w = res.more != null ? 146 : 300;
        if (res.more != null) plate(990, 462, 146, 48, res.more.name, res.more.act, false, 19);
        if (res.home != null) plate(836, 462, w, 48, res.home.name, res.home.act, false, 19);
        medals(t, 492);
    }
}
