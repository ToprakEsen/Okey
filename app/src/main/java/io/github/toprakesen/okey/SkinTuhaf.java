package io.github.toprakesen.okey;

import android.graphics.PorterDuff;
import android.graphics.Shader;
import android.graphics.Typeface;

/** Tuhaf: a manga page. Thick panels, trembling letters, a table that changes colour with the player to move. */
final class SkinTuhaf extends Skin {
    private static final int INKY = 0xFF12061F, PINK = 0xFFFF2F86, SUN = 0xFFFFD21F, TEAL = 0xFF10CDB2, CREAM = 0xFFFFF5DC, PLUM = 0xFF5B3A86;
    /** Per player: middle and edge of the table, rays. */
    private static final int[][] SHIFT = {{0xFF7A2BD6, 0xFF2A0F66, 0xFFA34BFF}, {0xFF0FAE9D, 0xFF07485E, 0xFF3FE0C4}, {0xFFF0642B, 0xFF7C1244, 0xFFFF9A3D}, {0xFFE23390, 0xFF46118A, 0xFFFF6FB8}};
    private static final int[] SLABS = {PINK, 0xFF0F9F8C, 0xFFE2701C, 0xFF6D35D0};
    private int cur, prev;
    private double turned = -9;

    SkinTuhaf() {
        glow = SUN;
        okRim = 0xFFFFB800;
        fits = 0xFF19D96B;
        bubble = WHITE;
        bubbleInk = INKY;
        fr = new int[]{PINK, INKY, 0xFFCDB6FF};
    }

    @Override void place() {
        stock = at(48, 128, 46); ind = at(108, 128, 46); okey = at(163, 136, 32);
        al = at(78, 244, 52); at = at(1122, 244, 52);
        seat[0] = at(74, 398, 34); seat[1] = at(738, 34, 24); seat[2] = at(488, 34, 24); seat[3] = at(238, 34, 24);
        pile[1] = at(906, 32, 26); pile[2] = at(656, 32, 26); pile[3] = at(406, 32, 26);
        meld = at(200, 86, 830, 206);
        menu = at(6, 4, 70, 58); score = at(985, 0, 215, 66);
        sort[0] = at(1070, 352, 122, 88); sort[1] = at(1070, 444, 122, 88);
        btnX = 1052; btnY = 302; btnH = 42; btnGap = 6;
    }

    /** The clock of the ornaments. */
    private double time() { return still ? 0 : now; }

    // ------------------------------------------------------------------ ornaments

    /** Slanted poster letters with a dark edge, and another edge around it (o2, 0 = none). */
    private void jt(String s, double x, double y, double z, int col, int al, double rot, int o2, double lw, Typeface f, double max) {
        if (max > 0) z = Math.min(z, z * max / Math.max(1, wid(s, z, f)));
        save();
        move(x, y);
        if (rot != 0) turn(rot);
        lean(.14);
        if (o2 != 0) outline(s, 0, 0, z, o2, al, f, z * .36);
        outline(s, 0, 0, z, INKY, al, f, z * lw);
        txt(s, 0, 0, z, col, al, f);
        restore();
    }
    private void jt(String s, double x, double y, double z, int col) { jt(s, x, y, z, col, MID, 0, 0, .2, FAT, 0); }
    private void jt(String s, double x, double y, double z, int col, int al, double max) { jt(s, x, y, z, col, al, 0, 0, .16, FAT, max); }

    private void spike(double x, double y, double rx, double ry, int n, double rot) {
        p.rewind();
        for (int i = 0; i < n * 2; i++) {
            double a = rot + i * Math.PI / n, d = i % 2 == 1 ? .78 : 1 + .1 * Math.sin(i * 3.1);
            if (i == 0) m(x + Math.cos(a) * rx * d, y + Math.sin(a) * ry * d); else l(x + Math.cos(a) * rx * d, y + Math.sin(a) * ry * d);
        }
        p.close();
    }

    /** Trembling rumble; four numbers each: x, y, size, turn. */
    private void rumble(int col, double... v) {
        double n = time();
        for (int i = 0; i * 4 < v.length; i++)
            jt("ゴ", v[i * 4] + Math.sin(n * 17 + i * 2) * 1.3, v[i * 4 + 1] + Math.cos(n * 13 + i) * 1.6 - 4 * Math.sin(n * 1.3 + i), v[i * 4 + 2], col, MID, v[i * 4 + 3], 0, .24, BOLD, 0);
    }
    private static final int VIOLET = 0xFFC79BFF;

    private void aura(double x, double y, double r, int c) {
        for (int k = 0; k < 2; k++) {
            double grow = k == 0 ? .5 : .28;
            p.rewind();
            for (int i = 0; i < 26; i++) {
                double b = i * Math.PI / 13, u = Math.max(0, -Math.sin(b)), d = r * (1.05 + (i % 2 == 1 ? 0 : grow * (1 + .5 * Math.sin(time() * 7 + i * 1.9))) + u * .12);
                if (i == 0) m(x + Math.cos(b) * d, y + Math.sin(b) * d); else l(x + Math.cos(b) * d, y + Math.sin(b) * d);
            }
            p.close();
            fill(at(c, k == 0 ? .35 : .7));
        }
    }

    private void panShape(double x, double y, double w, double h, double k) {
        double a = Math.max(0, k), b = Math.min(0, k);
        poly(x + a, y, x + w + a, y, x + w - b, y + h, x - b, y + h);
    }

    /** A panel of the page. */
    private void pan(double x, double y, double w, double h, double k, int c1, int c2, boolean hit, int ray, Runnable in) {
        save();
        if (hit) move(4, 4);
        else { panShape(x + 7, y + 7, w, h, k); fill(at(INKY, .55)); }
        panShape(x, y, w, h, k); fill(lg(y, y + h, c1, c2));
        save();
        panShape(x, y, w, h, k); clip();
        rays(x + w / 2 + k / 2, y + h * .45, 18, time() * .06, ray, 620);
        panShape(x, y, w, h, k); tone(.6);
        if (in != null) in.run();
        restore();
        panShape(x, y, w, h, k); stroke(INKY, 6);
        restore();
    }

    private void lady(double x, double y, double r) {
        save();
        move(x, y); turn(.3);
        dot(0, -r * .75, r * .5, INKY);
        dot(0, 0, r * 1.08, INKY);
        dot(0, 0, r * .9, 0xFFE8262D);
        box(-r * .06, -r * .9, r * .12, r * 1.8, INKY);
        for (int i = 0; i < 4; i++) dot((i % 2 - .5) * .9 * r, (i / 2 - .5) * .7 * r, r * .18, INKY);
        restore();
    }

    private static final String[] SKILL = {"Güç", "Hız", "Menzil", "Sabır", "Şans", "Gelişim"}, GRADE = {"E", "D", "C", "B", "A"};

    private void hex(double x, double y, double r, int[] v) {
        p.rewind();
        for (int i = 0; i < 6; i++) {
            double d = v == null ? r : r * (v[i] + 1) / 5, a = i * Math.PI / 3;
            if (i == 0) m(x + Math.sin(a) * d, y - Math.cos(a) * d); else l(x + Math.sin(a) * d, y - Math.cos(a) * d);
        }
        p.close();
    }

    private void radar(double x, double y, double r, int... v) {
        circ(x, y, r * 1.5); fill(CREAM); stroke(INKY, 3);
        for (int k = 1; k < 6; k++) { hex(x, y, r * k / 5, null); stroke(INKY, 1.3); }
        for (int i = 0; i < 6; i++) line(x, y, x + Math.sin(i * Math.PI / 3) * r, y - Math.cos(i * Math.PI / 3) * r, INKY, 1.3);
        hex(x, y, r, v); fill(at(PINK, .75)); stroke(INKY, 2.6);
        for (int i = 0; i < 6; i++) {
            double a = x + Math.sin(i * Math.PI / 3) * r * 1.24, b = y - Math.cos(i * Math.PI / 3) * r * 1.24;
            txt(GRADE[v[i]], a, b + 3, r * .24, PINK, MID, BOLD);
            txt(SKILL[i], a, b + r * .18, r * .155, INKY, MID, COND);
        }
    }

    private void hand(double a, double len, double w, int c) { line(-Math.sin(a) * len * .18, Math.cos(a) * len * .18, Math.sin(a) * len, -Math.cos(a) * len, c, w); }

    /** The clock that has stopped, around (0, 0). */
    private void dial(double r) {
        still("dial", -r - 14, -r - 14, 2 * r + 30, 2 * r + 32, () -> {
            dot(8, 9, r + 6, INKY);
            dot(0, 0, r + 6, INKY);
            circ(0, 0, r); fill(lg(-r, r, 0xFFFFE884, 0xFFE0A21A, 0xFF9A5C08));
            circ(0, 0, r * .86); fill(CREAM); tone(.35); stroke(INKY, 3);
            for (int i = 0; i < 60; i++) {
                double a = i * Math.PI / 30, k = i % 5 != 0 ? .8 : .76;
                line(Math.cos(a) * r * .84, Math.sin(a) * r * .84, Math.cos(a) * r * k, Math.sin(a) * r * k, INKY, i % 5 != 0 ? 1.6 : 5);
            }
            String[] n = {"XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"};
            for (int i = 0; i < 12; i++) { double a = i * Math.PI / 6; txt(n[i], Math.sin(a) * r * .64, -Math.cos(a) * r * .64 + r * .055, r * .15, INKY, MID, SERIF); }
        });
        hand(-.95, r * .4, 11, INKY);
        hand(.62, r * .58, 8, INKY);
        hand(2.35 + Math.sin(time() * 31) * .012, r * .7, 3.4, PINK);
        dot(0, 0, 9, PINK);
    }

    private void slab(double x, double y, double w, double h, double k, int c, double edge) { para(x, y, w, h, k); fill(c); stroke(INKY, edge); }

    /** The big key is an arrowhead. */
    private void arrow(double x, double y, double w, double h, String s, String sub, Runnable act) {
        boolean hit = key(s, x, y, w, h, act);
        double n = h * .72, z = h * (sub != null ? .36 : .42);
        double[] a = {x, y + h / 2, x + n, y, x + n, y + h * .15, x + w, y + h * .15, x + w, y + h * .85, x + n, y + h * .85, x + n, y + h};
        save();
        move(Math.sin(time() * 2.4) * 3 - (hit ? 6 : 0), 0);
        save(); move(6, 7); poly(a); fill(at(INKY, .6)); restore();
        poly(a); fill(lg(y, y + h, 0xFFFFF8E2, 0xFFF3D79A, 0xFFCF9A4A)); tone(.25); stroke(INKY, 5);
        txt(up(s), x + n + 4, y + h * (sub != null ? .52 : .65), z, INKY, LEFT, FAT, w - n - 24);
        if (sub != null) txt(sub, x + n + 5, y + h * .75, h * .2, 0xFF5A2A10, LEFT, COND, w - n - 24);
        restore();
    }

    private void slabKey(double x, double y, double w, double h, Item o, int c, double z) {
        boolean hit = key(o.name, x, y, w, h, o.act);
        save();
        if (hit) move(4, 4); else { para(x + 5, y + 5, w, h, 10); fill(INKY); }
        para(x, y, w, h, 10); fill(c); tone(.35); stroke(INKY, 3.4);
        double i = Math.min(28, h * .55);
        ico(o.icon, x + 36, y + h / 2, i, WHITE, 3);
        jt(up(o.name), x + 62, y + h / 2 + z * .36, z, WHITE, LEFT, w - 84);
        restore();
    }

    private void room(int a, int b) {
        cached("r" + a, () -> { all(rg(600, 240, 30, 800, a, b)); allPath(); tone(.7); });
        rays(600, 250, 40, time() * .025, white(.16), 1300);
    }

    // ------------------------------------------------------------------ the table

    @Override void bg() {
        all(INKY);
        box(x0 - 2, 350, x1 - x0 + 4, y1 - 348, lg(346, H, 0xFF3A1378, 0xFF1C0A40));
        rr(x0 - 2, 350, x1 - x0 + 4, y1 - 348, 0); tone(.9);
        para(152, 359, 916, 180, 10); fill(PINK);
        para(140, 350, 920, 182, 10); fill(SUN); stroke(INKY, 4);
        para(147, 356, 906, 170, 9); fill(lg(356, 526, 0xFF4B2392, 0xFF260F58)); stroke(INKY, 4);
        // the rail between the rows is a zip
        box(152, 434, 896, 9, INKY);
        for (int i = 0; i < 127; i++) box(156 + i * 7, i % 2 == 1 ? 435 : 439, 4.6, 3.4, 0xFFE8C14A);
    }

    private void field(int[] c) {
        box(x0 - 2, 70, x1 - x0 + 4, 278, rg(600, 200, 40, 760, c[0], c[1]));
        rays(600, 200, 34, time() * .03, at(c[2], .3), 1300);
    }

    @Override void under() {
        if (turn >= 0 && turn != cur) { prev = cur; cur = turn; turned = now; }
        double k = come(now - turned, .55);
        save();
        g.clipRect(x0 - 2, 70, x1 + 2, 348);
        if (k < 1) field(SHIFT[prev]);
        save();
        if (k < 1) { circ(seat[cur].x, seat[cur].y, k * 1350); clip(); }
        field(SHIFT[cur]);
        restore();
        rr(x0 - 2, 70, x1 - x0 + 4, 278, 0); tone(.5);
        rumble(WHITE, 1082, 118, 34, -.15, 1124, 150, 46, .1, 1168, 112, 38, .2);
        restore();
        box(x0 - 2, 68, x1 - x0 + 4, 5, INKY);
        box(x0 - 2, 346, x1 - x0 + 4, 5, INKY);
        pocket(al.x, al.y, al.w, "AL");
        pocket(at.x, at.y, at.w, "AT");
        txt("GÖSTERGE", 108, 177, 13, WHITE, MID, COND);
        txt("OKEY", 164, 177, 13, WHITE, MID, COND);
        para(10, 8, 62, 50, 8); fill(SUN); stroke(WHITE, 2);
        for (int d = 0; d < 21; d += 10) box(27 + d * .12, 22 + d, 28, 5, INKY);
        jt(up(kind), 1184, 32, 20, SUN, RIGHT, 190);
        jt(up(lap.isEmpty() ? pen : lap + " · " + pen), 1184, 56, 17, WHITE, RIGHT, 190);
    }

    @Override void pocket(double x, double y, double w, String s) {
        double h = w * 1.34;
        para(x - w / 2 - 16, y - h / 2 - 8, w + 32, h + 16, 9); fill(at(INKY, .62)); stroke(WHITE, 2.4);
        if (!s.isEmpty()) jt(s, x, y + h / 2 + 31, 21, SUN);
    }

    @Override void seat(int i) {
        At s = seat[i];
        boolean on = turn == i;
        double x = s.x - 42;
        int[] c = SHIFT[i];
        para(x, 5, 244, 58, 16); fill(on ? lg(5, 63, 0xFFFFE25A, 0xFFFFB400) : lg(5, 63, c[0], c[1]));
        save(); clip(); rays(s.x, s.y, 16, time() * .1, white(on ? .5 : .12), 300); restore();
        para(x, 5, 244, 58, 16); tone(.5); stroke(WHITE, on ? 4 : 2);
        if (on) { aura(s.x - 6, s.y, 23, PINK); box(x + 20, 56, 208 * left[i], 4, INKY); }
        person(s.x - 6, s.y, 22, i, INKY, c[2]);
        txt(up(name[i] + (partners && i == 2 ? " (eşin)" : "")), s.x + 26, s.y, 21, on ? INKY : WHITE, LEFT, FAT, 124);
        double w = txt(tas(count[i]), s.x + 26, s.y + 19, 15.5, on ? INKY : WHITE, LEFT, COND);
        if (opened[i]) txt("AÇTI!", s.x + 34 + w, s.y + 19, 15.5, on ? 0xFFA10F4E : SUN, LEFT, COND);
    }

    @Override void me() {
        At s = seat[0];
        if (mine()) aura(s.x, s.y, 34, PINK);
        person(s.x, s.y, 33, 0, INKY, SUN);
        if (mine() && left[0] < 1) ring(s.x, s.y, 37, left[0], left[0] < .2 ? 0xFFFF3B2F : TEAL, 5, INKY);
        lady(s.x + 30, s.y + 26, 9);
        if (gauge >= 0) {
            jt(Integer.toString(gauge), s.x - 4, s.y + 82, 40, gauge >= bar ? TEAL : SUN);
            jt("/ " + bar, s.x + 2, s.y + 108, 18, WHITE);
        } else {
            jt(count[0] + " TAŞ", s.x, s.y + 78, 26, WHITE);
            if (opened[0]) jt("AÇTIN!", s.x, s.y + 104, 18, SUN);
        }
    }

    @Override void status(String s) {
        double max = room - 34, w = twoWidth(s, 18, COND, max);
        slab(150, 308, w + 40, 34, 7, CREAM, 3);
        two(s, 170, 331, 18, INKY, COND, max);
    }

    @Override double btnW(String s, boolean main) { return wid(up(s), 20, COND) + 42; }
    @Override void btn(String s, double x, double y, double w, double h, boolean main, boolean hit) {
        save();
        if (hit) move(4, 4); else { para(x + 5, y + 5, w, h, 10); fill(INKY); }
        para(x, y, w, h, 10);
        if (main) fill(lg(y, y + h, 0xFFFFE95E, 0xFFFFB800)); else fill(PINK);
        stroke(INKY, 3);
        txt(up(s), x + w / 2, y + h / 2 + 7, 20, main ? INKY : WHITE, MID, COND, w - 26);
        restore();
    }

    @Override void mark(int o, double x, double y, double w, double h) { slab(x - 8, y - 4, w + 15, h + 9, 4, SHIFT[o][0], 2.4); }

    @Override void sortKey(int i, boolean hit) {
        At s = sort[i];
        double x = s.x + s.w / 2, y = s.y + s.h / 2 + (hit ? 3 : 0);
        if (!hit) { spike(x + 4, y + 5, 59, 43, 13, .1); fill(INKY); }
        spike(x, y, 59, 43, 13, .1); fill(i == 1 ? TEAL : SUN); tone(.3); stroke(INKY, 3);
        jt(i == 1 ? "ÇİFT" : "SERİ", x, y + 7, 28, WHITE, MID, -.07, 0, .2, FAT, 0);
        txt(i == 1 ? "MUDA MUDA" : "ORA ORA", x + 2, y + 24, 12.5, INKY, MID, COND);
    }

    @Override void sign(double x, double y, double w, double h, int col, double a) {
        para(x - 8 + 5, y + 5, w + 16, h, 10); fill(at(INKY, a));
        para(x - 8, y, w + 16, h, 10); fill(at(col, a)); stroke(at(WHITE, a), 2.4);
    }
    @Override Typeface signFace() { return COND; }

    private void cry(String s, double n, int[] c, double... v) {
        for (int i = 0; i * 4 < v.length; i++) {
            double k = cl((n - i * .07) / .12), a = cl((1.5 - n) * 3);
            if (k <= 0 || a <= 0) continue;
            save();
            ga *= a;
            jt(s, v[i * 4], v[i * 4 + 1], v[i * 4 + 2] * (1.5 - .5 * k), c[i % c.length], MID, v[i * 4 + 3], WHITE, .2, FAT, 0);
            restore();
        }
    }

    @Override void front() {
        double n = now - noteAt;
        if (n < 0 || n > 1.5) return;
        if (deed.equals("ek")) cry("ORA!", n, new int[]{SUN, WHITE, PINK}, 330, 150, 54, -.2, 560, 120, 74, .1, 800, 170, 60, -.08, 430, 240, 66, .12, 690, 260, 84, -.12, 930, 230, 52, .2);
        else if (deed.equals("ac")) cry("AÇTIM!", n, new int[]{SUN}, 610, 210, 110, -.08);
        else if (deed.equals("at") && n < 1) cry("ORA!", n + .5, new int[]{SUN}, 1050, 190, 44, -.2);
    }

    // ------------------------------------------------------------------ the screens

    @Override void page() { all(rg(600, 240, 30, 800, 0xFF4F1D96, 0xFF1A0843)); allPath(); tone(.7); }

    @Override void startKey(String s, double x, double y, double w, double h, Runnable act) { arrow(x, y - 8, w, h + 16, s, null, act); }

    @Override void menu(double t) {
        room(0xFF7A2BD6, 0xFF1F0A4D);
        rumble(VIOLET, 404, 70, 50, .15, 446, 122, 36, -.1, 28, 250, 34, -.2);
        word(76, 84, 78, 92, t, false, -7, 4, -3, 8);
        part(en(0, t), -80, 0, () -> {
            jt("OKEY’İN", 40, 186, 38, WHITE, LEFT, -.03, 0, .2, FAT, 0);
            jt("TUHAF MACERASI", 34, 250, 58, SUN, LEFT, -.03, PINK, .2, FAT, 400);
        });
        part(en(1, t), -120, 0, () -> arrow(24, 278, 420, 98, main().name, main().about, main().act));
        for (int i = 0; i < small.length; i++) {
            int k = i;
            part(en(2 + i, t), -60, 0, () -> slabKey(26 + k % 2 * 212, 396 + k / 2 * 66, 204, 56, small[k], SLABS[k % 4], 21));
        }
        int[][] c = {{0xFFFFB000, 0xFFD6440F}, {0xFF19D3C0, 0xFF0B5E8C}, {0xFFFF4B9A, 0xFF7A1791}};
        for (int i = 0; i < games.length; i++) {
            Item o = games[i];
            int k = i;
            part(en(i + 1, t, .1), 60, -60, () -> {
                double x = 468 + k * 234;
                boolean hit = key(o.name, x + 18, 14, 222, 290, o.act);
                pan(x, 14, 224, 290, 30, c[k][0], c[k][1], hit, white(.13), () -> {
                    jt(k == 2 ? "2+2" : o.icon, x + 128, 108, k > 0 ? 84 : 100, WHITE, MID, -.06, 0, .2, FAT, 0);
                    if (k < 2) fan(k == 0 ? KLASIK : SERI, x + 126, 172, 50, 1, hit ? 1 : 0);
                    else { person(x + 92, 172, 36, 3, INKY, CREAM); person(x + 160, 172, 36, 2, INKY, CREAM); }
                    box(x - 10, 232, 300, 72, INKY);
                    txt(up(o.name), x + 118, 262, 25, SUN, MID, FAT);
                    txt(o.about, x + 114, 287, 16.5, WHITE, MID, COND);
                });
            });
        }
        for (int i = 0; i < 2; i++) {
            Item o = i == 0 ? daily : cup;
            int k = i;
            part(en(4 + i, t, .1), 60, 60, () -> {
                double x = 440 + k * 366;
                boolean hit = key(o.name, x + 14, 322, 346, 196, o.act);
                pan(x, 322, 352, 196, 28, k == 1 ? 0xFFE2262F : 0xFF3F6DF2, k == 1 ? 0xFF5C0B2C : 0xFF1C1A7A, hit, white(.13), () -> {
                    if (k == 1) trophy(x + 276, 398, 112); else jt(DD, x + 276, 432, 100, WHITE, MID, -.06, 0, .2, FAT, 0);
                    jt(up(o.name), x + 34, 440, 38, SUN, LEFT, 200);
                    txt(o.about, x + 34, 470, 18, WHITE, LEFT, COND, 270);
                });
            });
        }
        footer(1184, 535, RIGHT, 0xFFE3CCFF);
    }

    @Override void lab(String s, double x, double y, double max) { txt(up(s), x, y, 19.5, INKY, LEFT, COND, max); }
    @Override void sub(String s, double x, double y, double max) { txt(s, x, y, 16, PLUM, LEFT, COND, max); }
    @Override void track(double x, double y, double w, int n, double k) {
        double s = w / n;
        para(x + k * s + 4, y - 15, s, 36, 8); fill(INKY);
        slab(x + k * s, y - 19, s, 36, 8, PINK, 2.6);
    }
    @Override void opt(String s, double x, double y, double w, boolean on, boolean hit, double k) { txt(up(s), x, y + 6, 18.5, on ? WHITE : hit ? PINK : INKY, MID, COND, w - 22); }
    /** A zip fastener. */
    @Override void tog(double x, double y, double k, boolean on) {
        double w = 64, xx = x + 14 + (w - 28) * k;
        line(x + 6, y, x + w - 6, y, INKY, 11);
        for (int i = 0; i < 8; i++) box(x + 5 + i * 7, y - (i % 2 == 1 ? 4 : 0), 4.6, 4, x + 5 + i * 7 < xx && on ? PINK : 0xFFC9B98F);
        rr(xx - 11, y - 15, 22, 30, 6); fill(INKY);
        rr(xx - 8, y - 12, 16, 24, 4); fill(SUN);
        dot(xx, y + 4, 3, INKY);
    }

    @Override void settings(double t) {
        room(0xFF12B8A6, 0xFF0A2F66);
        int talk = tabs.get(0).rows.get(3).get.getAsInt(), level = tabs.get(0).rows.get(2).get.getAsInt();
        part(en(0, t), -120, 0, () -> pan(20, 20, 304, 498, 0, 0xFFFFCF1F, 0xFFF0642B, false, white(.35), () -> {
            aura(172, 150, 70, PINK);
            person(172, 150, 68, 0, INKY, CREAM);
            jt("『" + up(name[0]) + "』", 172, 262, 32, WHITE, MID, 0, 0, .2, FAT, 270);
            radar(172, 384, 68, 4, 2 + talk, 3, 1 + level, 4, 2);
        }));
        rumble(VIOLET, 48, 84, 38, -.2, 296, 100, 46, .2, 292, 216, 32, .1);
        part(en(1, t), 120, 0, () -> pan(348, 84, 828, 434, 0, 0xFFFFFAF0, 0xFFFFEEC6, false, at(PINK, .05), null));
        boolean b = key("Geri", 346, 14, 64, 60, onBack);
        slab(350, 20, 56, 48, 8, b ? WHITE : SUN, 3);
        ico("back", 377, 44, 26, INKY, 4);
        jt("AYARLAR", 420, 62, 42, WHITE, LEFT, 165);
        for (int i = 0; i < tabs.size(); i++) {
            Tab q = tabs.get(i);
            int k = i;
            double x = 594 + i * 146;
            boolean on = tab == i, hit = key(q.name, x, 24, 140, 56, () -> pick(k));
            slab(x, on ? 22 : 32, 142, on ? 64 : 52, 9, on ? PINK : hit ? 0xFF7B46D8 : 0xFF3A1378, 3.4);
            ico(q.icon, x + 30, on ? 53 : 58, 23, on ? WHITE : SUN, 2.8);
            txt(up(q.name), x + 48, on ? 61 : 65, 20, WHITE, LEFT, COND, 82);
        }
        rows(tabs.get(tab).rows, 384, 98, 756, 408, 236, t - .1, 78);
    }

    @Override void pause(double t) {
        blurred(0, false);
        // time stops: the colours run out in a circle
        double k = come(t, .7);
        save();
        circ(250, 270, k * 1300); clip();
        blurred(0, true);
        blend(PorterDuff.Mode.MULTIPLY);
        all(0xFF8D62D8);
        blend(null);
        all(at(INKY, .38));
        restore();
        if (!still && t < .8) { circ(250, 270, k * 1000); stroke(white(.85), 70 * (1 - t / .8)); }
        rays(250, 270, 44, 0, white(.14), 1300);
        double z = still ? 1 : .3 + .7 * out(t / .45);
        save(); move(238, 276); zoom(z, z); dial(196); restore();
        rumble(VIOLET, 44, 86, 54, -.2, 410, 92, 46, .2, 428, 482, 56, .12, 46, 494, 42, -.15);
        part(en(1, t), 90, 0, () -> {
            jt("ZAMAN DURDU!", 476, 84, 68, SUN, LEFT, -.025, PINK, .2, FAT, 420);
            txt(line(), 1168, 76, 18, WHITE, RIGHT, COND, 250);
        });
        part(en(2, t), 140, 0, () -> arrow(470, 104, 700, 96, items.get(0).name, "ve zaman yeniden akar", items.get(0).act));
        for (int i = 1; i < items.size(); i++) {
            int j = i - 1;
            part(en(3 + j, t), 100, 0, () -> slabKey(474 + j % 2 * 352, 214 + j / 2 * 66, 342, 56, items.get(j + 1), SLABS[j % 4], 22));
        }
        part(en(6, t), 0, 80, () -> {
            pan(476, 352, 688, 170, 0, 0xFFFFFAF0, 0xFFFFEEC6, false, at(PINK, .05), null);
            rows(audio, 502, 358, 636, 158, 196, t - .4, 62);
        });
    }

    @Override void end(double t) {
        blurred(0, false);
        all(rgba(42, 15, 102, .72));
        rays(230, 190, 40, time() * .04, white(.16), 1300);
        int who = best();
        part(en(0, t), -160, 0, () -> pan(20, 18, 404, 502, 0, 0xFFFFCF1F, 0xFFF0282F, false, white(.4), () -> {
            aura(222, 136, 92, PINK);
            if (who >= 0) person(222, 136, 86, who, INKY, CREAM); else jt("?", 222, 196, 160, WHITE);
            if (who >= 0) jt(res.table ? res.total[who] : res.delta[who], 222, 284, 64, WHITE, MID, -.05, PINK, .2, FAT, 0);
            radar(222, 404, 70, 4, 3, 2, 4, 4, 3);
        }));
        rumble(VIOLET, 56, 86, 52, -.2, 388, 100, 58, .2, 70, 330, 38, -.1, 384, 330, 38, .15);
        part(en(1, t), 0, -60, () -> {
            jt(up(res.head), 452, 76, 58, SUN, LEFT, -.015, PINK, .2, FAT, 690);
            txt(res.detail.isEmpty() ? where() : where() + " · " + res.detail, 456, 103, 16, WHITE, LEFT, COND, 716);
        });
        double step = strip() ? 63 : 78, h = strip() ? 54 : 66;
        for (int i = 0; i < 4; i++) {
            int s = res.order[i], k = i;
            boolean win = s == who;
            part(en(2 + i, t, .09), 180, 0, () -> {
                double x = 452 + k * 8, y = 112 + k * step, w = 716 - k * 8, c = y + h / 2;
                para(x + 6, y + 6, w, h, 12); fill(INKY);
                para(x, y, w, h, 12);
                Shader f = win ? lg(y, y + h, 0xFFFFE95E, 0xFFFFB800) : lg(y, y + h, SHIFT[s][0], SHIFT[s][1]);
                fill(f); tone(.4); stroke(INKY, 4);
                int ink = win ? INKY : WHITE;
                jt(Integer.toString(k + 1), x + 44, c + 13, 36, win ? PINK : WHITE);
                person(x + 100, c, 24, s, INKY, CREAM);
                txt(up(name[s]), x + 142, c + 11, 29, ink, LEFT, FAT, 260);
                if (!res.table) txt("bu el " + res.delta[s], x + w - 170, c + 8, 19, ink, RIGHT, COND);
                txt(res.total[s], x + w - 40, c + 13, 34, ink, RIGHT, FAT);
            });
        }
        if (strip()) part(en(6, t), 0, 40, () -> strip(456, 1168, 396, 36));
        part(en(6, t), 120, 0, () -> {
            String sub = res.table ? "masaya dön" : res.next.name.equals("Sonraki el") ? "devam edecek…" : "yeni bir bölüm";
            arrow(450, 432, res.home == null ? 718 : 470, 90, res.next.name, sub, res.next.act);
            if (res.home != null) slabKey(938, 432, 232, res.more != null ? 42 : 66, res.home, 0xFF6D35D0, 21);
            if (res.more != null) slabKey(938, 481, 232, 40, res.more, 0xFF0F9F8C, 20);
        });
        if (res.mine) confetti(222, 130, t - .3, SUN, PINK, TEAL, WHITE);
        medals(t, 222, 476, 380);
    }
}
