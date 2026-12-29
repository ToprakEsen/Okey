package io.github.toprakesen.okey;

/** Çini: cobalt and turquoise İznik tiles, milk-white arches, tulips; a tulip fills as the hand nears 101. */
final class SkinCini extends Skin {
    private static final int COB = 0xFF123F8C, TUR = 0xFF1B9AA0, COR = 0xFFD23B2A, MILK = 0xFFF7F5EC, SOFT = 0xFF4B678F, LEAF = 0xFF0F7A55, SKY = 0xFFA9DFE2, IN = 0xFFCFE0EE, DEEP = 0x59030C24;

    SkinCini() {
        glow = 0xFFFFD36B;
        okRim = 0xFFE8A020;
        fits = 0xFF6BE29A;
        bubble = MILK;
        bubbleInk = COB;
        mw = 41;
        fr = new int[]{COR, 0xFF9FC0D6, IN};
    }

    @Override void place() {
        stock = at(44, 122, 46); ind = at(105, 122, 46); okey = at(161, 130, 32);
        al = at(75, 240, 50); at = at(1127, 240, 50);
        seat[0] = at(75, 396, 31); seat[1] = at(826, 32, 24); seat[2] = at(576, 32, 24); seat[3] = at(326, 32, 24);
        pile[1] = at(952, 34, 26); pile[2] = at(702, 34, 26); pile[3] = at(452, 34, 26);
        meld = at(200, 96, 850, 200);
        menu = at(10, 4, 58, 56); score = at(1010, 0, 190, 66);
        sort[0] = at(1072, 356, 112, 82); sort[1] = at(1072, 448, 112, 82);
        btnX = 1050; btnY = 304; btnH = 40; btnGap = 10;
    }

    // ------------------------------------------------------------------ ornaments

    private void tulip(double x, double y, double s, double rot, int c1, int c2) {
        save();
        move(x, y); turn(rot); zoom(s, s);
        p.rewind();
        m(0, 6); b(-9, 2, -8, -8, -10, -15); b(-5, -12, -3, -9, 0, -17); b(3, -9, 5, -12, 10, -15); b(8, -8, 9, 2, 0, 6);
        fill(c1);
        line(0, 6, 0, 18, c2, 1.8);
        p.rewind();
        for (int d = -1; d < 2; d += 2) { m(0, 17); qd(d * 11, 12, d * 12, 2); qd(d * 3, 6, 0, 17); }
        fill(c2);
        restore();
    }

    private void rosette(double x, double y, double r, int a, int b, int c) {
        for (int i = 0; i < 8; i++) { double k = i * Math.PI / 4; dot(x + Math.cos(k) * r * .62, y + Math.sin(k) * r * .62, r * .36, a); }
        dot(x, y, r * .5, b);
        dot(x, y, r * .22, c);
    }

    private void star8(double x, double y, double r) { star(x, y, r, .77, 0, 8); }

    private void arch(double x, double w, double h) {
        double top = y0 < -6 ? 0 : y0 - 4, a = x - w / 2, z = x + w / 2;
        p.rewind();
        m(a, top); l(a, h * .42);
        b(a, h * .8, x - w * .36, h * .86, x - w * .24, h * .86); b(x - w * .1, h * .87, x - w * .04, h * .93, x, h * 1.06);
        b(x + w * .04, h * .93, x + w * .1, h * .87, x + w * .24, h * .86); b(x + w * .36, h * .86, z, h * .8, z, h * .42);
        l(z, top);
        p.close();
    }

    private void door(double x, double y, double w, double h) {
        double s = Math.min(h * .34, w * .42), z = x + w;
        p.rewind();
        m(x, y + h); l(x, y + s);
        b(x, y + s * .38, x + w * .2, y + s * .42, x + w * .32, y + s * .26); b(x + w * .42, y + s * .16, x + w * .47, y + s * .1, x + w / 2, y);
        b(x + w * .53, y + s * .1, x + w * .58, y + s * .16, x + w * .68, y + s * .26); b(x + w * .8, y + s * .42, z, y + s * .38, z, y + s);
        l(z, y + h);
        p.close();
    }

    private void glaze(double x, double y, double w, double h, double r, int c, int edge, double hit) {
        rr(x, y + 4, w, h, r); fill(DEEP);
        rr(x, y + hit, w, h, r); fill(c);
        rr(x + 3.5, y + 3.5 + hit, w - 7, h - 7, Math.max(3, r - 3.5)); stroke(edge, 2);
        rr(x + r * .5, y + 2 + hit, w - r, h * .16, h * .08); fill(white(.35));
    }

    private void cobalt() {
        all(rg(600, 230, 40, 820, 0xFF1D58AD, 0xFF113D85, 0xFF0A2657));
        int c = rgba(191, 230, 239, .1);
        for (int j = (int) Math.floor((y0 - 20) / 74) - 1; j * 74 < y1; j++)
            for (double x = Math.floor(x0 / 74) * 74 + (j & 1) * 37 - 74; x < x1 + 40; x += 74) { star8(x, j * 74 + 60, 30); stroke(c, 1.4); circ(x, j * 74 + 60, 9); stroke(c, 1.4); }
    }

    private void panel(double x, double y, double w, double h) {
        rr(x + 3, y + 8, w, h, 26); fill(DEEP);
        rr(x, y, w, h, 26); fill(MILK);
        rr(x + 7, y + 7, w - 14, h - 14, 20); stroke(TUR, 5);
        rr(x + 14, y + 14, w - 28, h - 28, 16); stroke(COB, 1.5);
    }

    private void pill(double x, double y, double w, double h, String s, Runnable act, boolean main, double z) {
        double d = key(s, x, y, w, h, act) ? 2 : 0;
        glaze(x, y, w, h, h / 2, main ? COR : MILK, main ? white(.8) : COB, d);
        txt(s, x + w / 2, y + h / 2 + z * .36 + d, z, main ? WHITE : COB, MID, BOLD, w - 24);
    }

    // ------------------------------------------------------------------ the table

    @Override void bg() {
        cobalt();
        for (int side = 0; side < 2; side++) {
            double x = side == 0 ? x0 - 2 : 1058, w = side == 0 ? 142 - x : x1 + 2 - x;
            box(x, 322, w, y1 - 320, MILK);
            box(x, 322, w, 5, TUR);
            box(x, 330, w, 1.6, COB);
            save();
            g.clipRect((float) x, 334f, (float) (x + w), y1 + 2);
            ga *= .32;
            for (int i = 0; 10 + i * 42 < w + 20; i++) for (int j = 0; 340 + j * 52 < y1; j++) {
                double xx = side == 0 ? 132 - i * 42 : 1068 + i * 42, yy = 356 + j * 52 + i % 2 * 26;
                if ((i + j) % 2 == 1) rosette(xx, yy, 11, COB, COR, MILK); else tulip(xx, yy, .85, 0, COR, TUR);
            }
            restore();
        }
        rr(10, 346, 124, 184, 16); fill(MILK); stroke(TUR, 2);
        for (int i = 1; i < 4; i++) {
            double x = seat[i].x + 46, w = 238;
            arch(x, w + 6, 82); fill(DEEP);
            arch(x, w, 78); fill(TUR);
            arch(x, w - 9, 73); fill(MILK);
            arch(x, w - 17, 68); stroke(COB, 1.3);
        }
        if (y0 < -6) { box(x0 - 2, -6, x1 - x0 + 4, 7, MILK); box(x0 - 2, -3, x1 - x0 + 4, 4, TUR); }
        for (int x : new int[]{222, 497, 747, 1000}) tulip(x, 24, 1, Math.PI, 0xFFE8604E, 0xFF7FD0CF);
        shade(142, 352, 916, 180, 20, .2, 4);
        rr(142, 352, 916, 180, 20); fill(MILK);
        rr(147, 357, 906, 170, 16); fill(lg(358, 526, 0xFF22A9AD, 0xFF12787F));
        save();
        rr(147, 357, 906, 170, 16); clip();
        ga *= .16;
        for (int i = 0; i < 24; i++) rosette(166 + i * 39, i % 2 == 1 ? 486 : 398, 17, MILK, TUR, MILK);
        restore();
        box(147, 437, 906, 5, rgba(3, 40, 50, .4));
        box(147, 442, 906, 1.4, white(.5));
        rr(153, 360, 894, 9, 5); fill(white(.2));
        pocket(al.x, al.y, al.w, "Al");
        pocket(at.x, at.y, at.w, "At");
        txt("Gösterge", 105, 170, 14, 0xFFD6E6F4);
        txt("Okey", 161, 170, 14, 0xFFD6E6F4);
        glaze(16, 10, 46, 46, 23, MILK, TUR, 0);
        for (int d = -7; d < 8; d += 7) line(30, 33 + d, 48, 33 + d, COB, 2.8);
        txt(kind, 1182, 30, 18, WHITE, RIGHT, BOLD, 168);
        txt(lap.isEmpty() ? pen : lap + " · " + pen, 1182, 53, 16, SKY, RIGHT, MED, 168);
    }

    @Override void pocket(double x, double y, double w, String s) {
        star8(x, y, 52); fill(rgba(5, 20, 56, .4)); stroke(0xFF7FD0CF, 2);
        if (!s.isEmpty()) txt(s, x, y + 68, 18, WHITE, MID, BOLD);
    }

    @Override void seat(int i) {
        At s = seat[i];
        boolean on = turn == i;
        if (on) { arch(s.x + 46, 229, 73); stroke(at(COR, still ? 1 : .55 + .45 * Math.sin(now * 5)), 4); }
        person(s.x - 34, s.y - 1, 22, i, TileArt.seatColor(i), IN);
        if (on) ring(s.x - 34, s.y - 1, 25, left[i], COR, 3.6, at(COB, .2));
        txt(name[i] + (partners && i == 2 ? " (eşin)" : ""), s.x, s.y - 3, 18, on ? COR : COB, LEFT, BOLD, 106);
        double w = txt(tas(count[i]), s.x, s.y + 16, 15, 0xFF3B5A86, LEFT, MED);
        if (opened[i]) txt("açtı", s.x + w + 7, s.y + 16, 15, LEAF, LEFT, BOLD);
    }

    @Override void me() {
        At s = seat[0];
        boolean g1 = gauge >= 0, ready = gauge >= bar;
        double x = s.x - (g1 ? 30 : 0);
        person(x, s.y, 31, 0, mine() ? COR : 0xFF8FB0CC, IN);
        if (mine() && left[0] < 1) ring(x, s.y, 35, left[0], left[0] < .2 ? COR : TUR, 4, at(COB, .2));
        if (g1) {
            double tx = s.x + 36, ty = s.y + 2, k = cl(gauge / (double) bar);
            save(); ga *= .25; tulip(tx, ty, 1.7, 0, COB, TUR); restore();
            save();
            g.clipRect((float) (tx - 30), (float) (ty + 32 - 62 * k), (float) (tx + 30), (float) (ty + 80));
            tulip(tx, ty + (still ? 0 : Math.sin(now * 1.5) * .6), 1.7, 0, COR, TUR);
            restore();
            txt(gauge + " / " + bar, s.x, s.y + 68, 22, ready ? LEAF : COB, MID, BOLD);
            txt(ready ? "açabilirsin" : "elin açılıyor", s.x, s.y + 89, 15, 0xFF3B5A86, MID, MED);
        } else {
            txt(tas(count[0]), s.x, s.y + 60, 20, COB, MID, BOLD);
            if (opened[0]) txt("açtın", s.x, s.y + 81, 16, LEAF, MID, BOLD);
        }
    }

    @Override void status(String s) { two(s, 152, 333, 19, WHITE, MED, room); }
    @Override double btnW(String s, boolean main) { return wid(s, 18, BOLD) + 40; }
    @Override void btn(String s, double x, double y, double w, double h, boolean main, boolean hit) {
        double d = hit ? 2 : 0;
        glaze(x, y, w, h, 20, main ? COR : MILK, main ? white(.75) : COB, d);
        txt(s, x + w / 2, y + h / 2 + 6.5 + d, 18, main ? WHITE : COB, MID, BOLD, w - 20);
    }

    @Override void mark(int o, double x, double y, double w, double h) {
        rr(x - 4, y + h + 1, w + 6, 4.5, 2); fill(at(MILK, .92));
        rr(x - 3, y + h + 2, w + 4, 2.6, 1.3); fill(TileArt.seatColor(o));
    }

    @Override void sortKey(int i, boolean hit) {
        At s = sort[i];
        double x = s.x + s.w / 2, y = s.y + s.h / 2 + (i == 1 ? 2 : 0) + (hit ? 2 : 0);
        star8(x, y + 4, 50); fill(rgba(3, 12, 36, .3));
        star8(x, y, 50); fill(MILK);
        star8(x, y, 45); stroke(i == 1 ? COR : TUR, 3);
        star8(x, y, 40); stroke(COB, 1.2);
        if (i == 1) { tulip(x - 11, y - 11, .72, -.22, COR, TUR); tulip(x + 11, y - 11, .72, .22, COR, TUR); }
        else for (int k = 0; k < 3; k++) rosette(x - 22 + k * 21, y - 10 - k * 2, 8 + k * 2, k == 2 ? COR : k == 1 ? TUR : COB, MILK, COB);
        txt(i == 1 ? "Çift" : "Seri", x, y + 22, 19, COB, MID, BOLD);
    }

    // ------------------------------------------------------------------ the screens

    @Override void page() { cobalt(); all(rgba(3, 12, 36, .25)); }

    @Override void lab(String s, double x, double y, double max) { txt(s, x, y, 19, COB, LEFT, BOLD, max); }
    @Override void sub(String s, double x, double y, double max) { txt(s, x, y, 15.5, SOFT, LEFT, MED, max); }
    @Override void track(double x, double y, double w, int n, double k) {
        rr(x, y - 19, w, 38, 19); fill(0xFFDBE9EE); stroke(TUR, 1.5);
        rr(x + k * w / n + 2.5, y - 16.5, w / n - 5, 33, 16.5); fill(COB);
    }
    @Override void opt(String s, double x, double y, double w, boolean on, boolean hit, double k) { txt(s, x, y + 6, 17.5, on ? WHITE : hit ? COR : COB, MID, on ? BOLD : MED, w - 14); }
    @Override void tog(double x, double y, double k, boolean on) { tog(x, y, k, 0xFFB9CBD6, TUR, WHITE); }
    @Override void startKey(String s, double x, double y, double w, double h, Runnable act) { pill(x, y, w, h, s, act, true, 22); }

    @Override void menu(double t) {
        cached("m", () -> {
            cobalt();
            box(x0 - 2, 456, x1 - x0 + 4, y1 - 454, MILK);
            box(x0 - 2, 456, x1 - x0 + 4, 5, TUR);
            box(x0 - 2, 464, x1 - x0 + 4, 1.6, COB);
            for (int i = (int) (x0 / 60) - 1; 30 + i * 60 < x1 + 20; i++) {
                double x = 30 + i * 60;
                if (x > 190 && x < 1010) continue;
                if ((i & 1) == 1) rosette(x, 506, 17, COB, COR, MILK); else tulip(x, 500, 1.25, 0, COR, TUR);
            }
        });
        String[] w = {"O", "K", "E", "Y"};
        for (int i = 0; i < 4; i++) {
            int k = i;
            part(en(i, t, .08), 0, -60, () -> {
                double x = 416 + k * 94, y = 20 + (still ? 0 : Math.sin(now * .9 + k * .8) * 2);
                rr(x + 2, y + 6, 86, 86, 8); fill(DEEP);
                rr(x, y, 86, 86, 8); fill(MILK);
                rr(x + 5, y + 5, 76, 76, 5); stroke(TUR, 4);
                for (int c = 0; c < 4; c++) rosette(x + 14 + c % 2 * 58, y + 14 + c / 2 * 58, 8, COB, COR, MILK);
                txt(w[k], x + 43, y + 62, 54, new int[]{COR, COB, TUR, COB}[k], MID, SERIF);
            });
        }
        for (int i = 0; i < games.length; i++) {
            Item o = games[i];
            int k = i;
            part(en(i + 2, t, .1), 0, 70, () -> {
                double x = 262 + k * 232, y = 124, ww = 212, h = 250;
                boolean hit = key(o.name, x, y, ww, h, o.act);
                save();
                move(0, hit ? 3 : 0);
                door(x + 2, y + 8, ww, h); fill(DEEP);
                door(x, y, ww, h); fill(k == 0 ? COR : k == 1 ? TUR : 0xFF2F62B5);
                door(x + 8, y + 12, ww - 16, h - 20); fill(MILK);
                door(x + 15, y + 22, ww - 30, h - 37); stroke(COB, 1.5);
                tulip(x + ww / 2, y + 48, .95, 0, COR, TUR);
                if (k < 2) fan(k == 0 ? KLASIK : SERI, x + ww / 2, y + 128, 45, 1, hit ? 1 : 0); else pair(x + ww / 2, y + 126, 33);
                txt(o.name, x + ww / 2, y + 199, 23, COB, MID, BOLD);
                txt(o.about, x + ww / 2, y + 222, 16, SOFT, MID, MED);
                restore();
            });
        }
        for (int i = 0; i < 2; i++) {
            Item o = i == 0 ? daily : cup;
            int k = i;
            part(en(5 + i, t), 0, 40, () -> {
                double x = k == 0 ? 130 : 1070, y = 250;
                boolean hit = key(o.name, x - 92, y - 92, 184, 184, o.act);
                star8(x + 2, y + 7, 100); fill(DEEP);
                star8(x, y, 100); fill(MILK);
                star8(x, y, 91); stroke(k == 1 ? COR : TUR, 4);
                star8(x, y, 83); stroke(COB, 1.4);
                if (k == 1) trophy(x, y - 36 - (hit ? 4 : 0), 50);
                else { txt(DD, x, y - 20, 48, COR, MID, SERIF); txt(MM, x, y - 3, 15, SOFT, MID, BOLD); }
                txt(o.name, x, y + 19, 21, COB, MID, BOLD);
                middle(o.about, x, y + 34, 13, SOFT, MED, 90);
            });
        }
        part(en(6, t), 0, 20, () -> pill(420, 392, 360, 50, main().about.isEmpty() ? main().name : main().name + " · " + main().about, main().act, true, 20));
        for (int i = 0; i < small.length; i++) {
            Item o = small[i];
            double x = 204 + i * 202;
            part(en(7 + i, t), 0, 20, () -> pill(x, 474, 186, 50, o.name, o.act, false, 20));
        }
        footer(1190, y1 > 560 ? y1 - 10 : 20, RIGHT, y1 > 560 ? SOFT : SKY);
    }

    @Override void settings(double t) {
        cached("s", () -> {
            cobalt();
            panel(24, 18, 1152, 504);
            rr(44, 38, 232, 464, 16); fill(lg(40, 500, 0xFF1D58AD, 0xFF0D316D));
            save();
            ga *= .28;
            for (int i = 0; i < 9; i++) if (i % 2 == 1) rosette(66, 64 + i * 52, 12, TUR, MILK, COR); else tulip(66, 58 + i * 52, .85, 0, 0xFFE8604E, 0xFF7FD0CF);
            restore();
        });
        boolean b = key("Geri", 56, 46, 48, 48, onBack);
        glaze(58, 48, 44, 44, 22, MILK, TUR, b ? 2 : 0);
        ico("back", 79, 70, 22, COB, 3);
        txt("Ayarlar", 118, 82, 31, WHITE, LEFT, SERIF);
        for (int i = 0; i < tabs.size(); i++) {
            Tab q = tabs.get(i);
            int k = i;
            double y = 112 + i * 96, a = an("tc" + i, tab == i ? 1 : 0);
            key(q.name, 56, y, 208, 84, () -> pick(k));
            if (a > .02) { rr(58, y, 236 - 14 * (1 - a), 84, 16); fill(at(MILK, a)); }
            star8(100, y + 42, 31); fill(tab == i ? COR : white(.16));
            ico(q.icon, 100, y + 42, 27, WHITE, 2.4);
            txt(q.name, 142, y + 50, 22, tab == i ? COB : WHITE, LEFT, BOLD);
        }
        txt(tabs.get(tab).name, 330, 82, 32, COR, LEFT, SERIF);
        box(330, 96, 790, 2, TUR);
        rows(tabs.get(tab).rows, 330, 106, 790, 384, 232, t, 74, false, 0, null);
    }

    @Override void pause(double t) {
        blurred(.3, false);
        save();
        move(0, (1 - come(t, .45)) * 560);
        door(98, 24, 500, y1); fill(rgba(3, 12, 36, .45));
        door(92, 14, 500, y1); fill(TUR);
        door(104, 30, 476, y1); fill(MILK);
        door(114, 46, 456, y1); stroke(COB, 1.6);
        tulip(342, 84, 1.3, 0, COR, TUR);
        for (int d = -1; d < 2; d += 2) { rosette(342 + d * 56, 110, 12, COB, COR, MILK); rosette(342 + d * 128, 140, 9, TUR, MILK, COB); }
        txt(title.equals("Oyun durdu") ? "Mola verdin" : title, 342, 150, 33, COB, MID, SERIF);
        pill(152, 170, 380, 58, items.get(0).name, items.get(0).act, true, 24);
        for (int i = 1; i < items.size(); i++) {
            Item o = items.get(i);
            double y = 172 + i * 70;
            boolean hit = key(o.name, 152, y, 380, 60, o.act);
            rr(152, y, 380, 60, 18); fill(hit ? 0xFFC9E3E6 : 0xFFE6EEF0); stroke(TUR, 1.5);
            star8(188, y + 30, 23); fill(new int[]{COB, TUR, 0xFF2F62B5, COR}[(i - 1) % 4]);
            ico(o.icon, 188, y + 30, 21, WHITE, 2.4);
            txt(o.name, 226, y + 38, 21, COB, LEFT, BOLD);
        }
        restore();
        part(en(3, t), 100, 0, () -> {
            txt(line(), 900, 246, 20, WHITE, MID, BOLD, 500);
            panel(640, 270, 520, 242);
            txt("Sesler", 668, 318, 25, COR, LEFT, SERIF);
            rows(audio, 668, 324, 464, 168, 180, t, 62, false, 0, null);
        });
    }

    @Override void end(double t) {
        blurred(.4, false);
        int who = best();
        double k = come(t, .6);
        save();
        move(270, 240); turn((1 - k) * -2); zoom(.5 + .5 * k, .5 + .5 * k);
        ga *= k;
        dot(5, 12, 222, rgba(3, 12, 36, .45));
        dot(0, 0, 222, MILK);
        double[] rs = {214, 5, 205, 1.6, 134, 4, 126, 1.6};
        for (int i = 0; i < 4; i++) { circ(0, 0, rs[i * 2]); stroke(i == 0 || i == 3 ? TUR : COB, rs[i * 2 + 1]); }
        save();
        if (!still) turn(now * .05);
        for (int i = 0; i < 16; i++) {
            save(); turn(i * Math.PI / 8);
            if (i % 2 == 1) rosette(0, -170, 19, COB, COR, MILK); else tulip(0, -168, 1.35, 0, COR, TUR);
            restore();
        }
        restore();
        if (who >= 0) {
            person(0, -24, 66, who, COR, IN);
            txt(name[who], 0, 72, 28, COB, MID, BOLD, 170);
            txt(prize(), 0, 102, 26, COR, MID, BOLD);
        } else { rosette(0, -20, 60, COB, COR, MILK); txt("Kazanan yok", 0, 78, 24, COB, MID, BOLD); }
        restore();
        part(en(3, t), 0, 20, () -> middle(res.detail, 270, 494, 16.5, 0xFFE4F0F6, MED, 500));
        part(en(2, t), 0, -30, () -> {
            txt(res.head, 540, 74, 44, WHITE, LEFT, SERIF, 610);
            txt(where(), 542, 106, 19, SKY, LEFT, MED, 600);
        });
        double step = strip() ? 65 : 76, h = strip() ? 57 : 66;
        for (int i = 0; i < 4; i++) {
            int s = res.order[i];
            boolean win = s == who;
            double y = 122 + i * step, c = y + h / 2;
            part(en(3 + i, t, .08), 90, 0, () -> {
                glaze(540, y, 600, h, h / 2, win ? COR : MILK, win ? white(.8) : TUR, 0);
                int ink = win ? WHITE : COB;
                person(578, c, h * .37, s, TileArt.seatColor(s), IN);
                txt(name[s], 616, c + 8, 23, ink, LEFT, BOLD, 190);
                if (!res.table) txt("bu el " + res.delta[s], 960, c + 7, 18, win ? 0xFFFFE1DA : SOFT, RIGHT, MED);
                txt(res.total[s], 1096, c + 9, 27, ink, RIGHT, BOLD);
            });
        }
        if (strip()) part(en(7, t), 0, 20, () -> strip(540, 1140, 412, 34));
        shareKey(1118, 52);
        if (!bare) part(en(8, t), 0, 30, () -> {
            boolean three = res.more != null, one = res.home == null;
            pill(540, 446, one ? 600 : three ? 240 : 330, 60, res.next.name, res.next.act, true, 24);
            if (res.home != null) pill(three ? 792 : 888, 446, three ? 170 : 252, 60, res.home.name, res.home.act, false, 21);
            if (three) pill(974, 446, 166, 60, res.more.name, res.more.act, false, 21);
        });
        if (res.mine) confetti(270, 200, t - .4, COR, TUR, MILK, 0xFF7FB0E8);
        medals(t, 270, 436, 440);
    }
}
