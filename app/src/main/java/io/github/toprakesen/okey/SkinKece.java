package io.github.toprakesen.okey;

import android.graphics.PorterDuff;

/** Keçe: dark felt in lamplight with thin gold lines. Its menu and settings in the app are KeceMenu and KeceSettings. */
final class SkinKece extends Skin {
    private static final int PALE = 0xFFBCD0CA, SUN = 0xFFF8D68F, GREEN = 0xFF7FD89F;
    private static final int[] WOOD = {0xFFA06A37, 0xFF7D4D26, 0xFF5B3718}, LIP = {0xFFC98A4C, 0xFF8B5426, 0xFF6D3F1A};

    @Override void place() {
        stock = at(44, 122, 46); ind = at(105, 122, 46); okey = at(161, 130, 32);
        al = at(75, 238, 52); at = at(1127, 238, 52);
        seat[0] = at(75, 398, 34); seat[1] = at(738, 32, 24); seat[2] = at(473, 32, 24); seat[3] = at(208, 32, 24);
        pile[1] = at(905, 32, 26); pile[2] = at(640, 32, 26); pile[3] = at(375, 32, 26);
        meld = at(196, 78, 850, 216);
        menu = at(10, 4, 56, 54); score = at(935, 0, 265, 62);
        sort[0] = at(1072, 356, 112, 82); sort[1] = at(1072, 448, 112, 82);
        btnX = 1050; btnY = 306; btnH = 40; btnGap = 10;
    }

    private int[] felt() { return cloth(KECE, felt); }

    // ------------------------------------------------------------------ the table

    @Override void bg() {
        all(rg(600, 200, 60, 800, felt == 0 ? new int[]{0xFF1C5F53, 0xFF104139, 0xFF07241F} : Themes.felt(felt)));
        allPath(); weave();
        tile(1122, 124, 80, "13", 1, 15, .1);
        double w = x1 - x0 + 4;
        box(x0 - 2, 64, w, 6, black(.25));
        box(x0 - 2, 70, w, 5, black(.12));
        int[] f = felt();
        rr(x0 - 2, y0 - 2, w, 66 - y0, 0); fill(lg(y0, 64, f[1], f[2])); weave();
        box(x0 - 2, 63, w, 2, GOLD);
        box(x0 - 2, 58.5, w, 1, at(GOLD, .4));
        shade(142, 352, 916, 180, 16, .16, 4);
        wood(142, 352, 916, 180, 16, 4, 1, board == 0 ? WOOD : Themes.rack(board));
        for (int y : new int[]{436, 520}) { box(146, y, 908, 5, black(.35)); box(146, y + 5, 908, 1.4, rgba(255, 226, 176, .35)); }
        rr(143, 353, 914, 178, 15); stroke(rgba(255, 226, 176, .35), 1.2);
        pocket(al.x, al.y, al.w, "Al");
        pocket(at.x, at.y, at.w, "At");
        txt("Gösterge", 105, 170, 14, PALE);
        txt("Okey", 161, 170, 14, PALE);
        dot(38, 31, 21, white(.14));
        for (int d = -7; d < 8; d += 7) line(29, 31 + d, 47, 31 + d, WHITE, 2.6);
        txt(lap.isEmpty() ? kind : kind + " · " + lap, 1180, 28, 17, WHITE, RIGHT, MED, 240);
        txt(pen, 1180, 49, 16, 0xFFF4C872, RIGHT, SANS, 240);
    }

    @Override void pocket(double x, double y, double w, String s) {
        double h = w * 1.34;
        rr(x - w / 2 - 7, y - h / 2 - 7, w + 14, h + 14, 14); fill(black(.2)); stroke(at(GOLD, .45), 1.3);
        if (!s.isEmpty()) txt(s, x, y + h / 2 + 27, 17, 0xFFDFE9E5, MID, MED);
    }

    @Override void seat(int i) {
        At s = seat[i];
        boolean on = turn == i;
        if (on) { rr(s.x - 52, 6, 236, 50, 25); fill(at(GOLD, .16)); }
        person(s.x - 20, s.y, 22, i);
        if (on) ring(s.x - 20, s.y, 24.5, left[i], 0xFFFFE3A6, 3, 0x59000000);
        txt(name[i] + (partners && i == 2 ? " (eşin)" : ""), s.x + 12, s.y - 3, 18, on ? SUN : WHITE, LEFT, MED, 134);
        double w = txt(tas(count[i]), s.x + 12, s.y + 17, 15, PALE, LEFT, SANS);
        if (opened[i]) txt("açtı", s.x + 20 + w, s.y + 17, 15, GREEN, LEFT, MED);
    }

    @Override void me() {
        At s = seat[0];
        person(s.x, s.y, 34, 0);
        boolean low = mine() && left[0] < 1;
        if (gauge >= 0) {
            ring(s.x, s.y, 41, Math.min(1, gauge / (double) bar), gauge >= bar ? 0xFF4FD37A : glow, 5, 0x66000000);
            txt(gauge + " / " + bar, s.x, s.y + 68, 20, SUN, MID, MED);
            txt(gauge >= bar ? "açabilirsin" : "elin açılıyor", s.x, s.y + 88, 15, PALE);
        } else {
            txt(tas(count[0]), s.x, s.y + 64, 18, WHITE, MID, MED);
            if (opened[0]) txt("açtın", s.x, s.y + 84, 15, GREEN);
        }
        if (low) ring(s.x, s.y, gauge >= 0 ? 47.5 : 39, left[0], left[0] < .2 ? 0xFFFF6B55 : 0xFFFFE3A6, 3, 0x40000000);
        else if (mine() && gauge < 0) ring(s.x, s.y, 39, 1, glow, 3, 0);
    }

    @Override void status(String s) {
        dot(156, 326, 5, mine() ? glow : 0xFF8FA8A1);
        two(s, 170, 332, 19, 0xFFF3F6F4, SANS, room - 20);
    }

    @Override double btnW(String s, boolean main) { return wid(s, 18, MED) + 40; }

    private void pill(double x, double y, double w, double h, boolean hit) {
        rr(x, y, w, h, h / 2); fill(white(hit ? .3 : .16)); stroke(white(.27), 1);
    }

    @Override void btn(String s, double x, double y, double w, double h, boolean main, boolean hit) {
        if (hit) y += 2;
        if (main) {
            rr(x + 1, y + 4, w - 2, h, 20); fill(black(.3));
            rr(x, y, w, h, 20); fill(lg(y, y + h, 0xFFF9DA92, 0xFFE9B550, 0xFFD39630));
        } else pill(x, y, w, h, hit);
        txt(s, x + w / 2, y + h / 2 + 6.5, 18, main ? 0xFF241804 : WHITE, MID, MED, w - 20);
    }

    @Override void mark(int o, double x, double y, double w, double h) { rr(x, y + h + 2, w - 2, 2.6, 1.3); fill(TileArt.seatColor(o)); }

    @Override void sortKey(int i, boolean hit) {
        double x = 1078, w = 100, cx = x + w / 2, cy = i == 1 ? 478 : 392;
        if (i == 0) {
            rr(x, 356, w, 174, 34); fill(rgba(4, 24, 20, .6)); stroke(GOLD, 1.4);
            rr(x + 4.5, 360.5, w - 9, 165, 30); stroke(at(GOLD, .35), 1);
            box(x + 18, 442.5, w - 36, 1.2, at(GOLD, .5));
        }
        if (hit) { rr(x + 7, i == 1 ? 446 : 363, w - 14, 78, 26); fill(at(GOLD, .2)); }
        if (i == 0) for (int k = 0; k < 3; k++) { rr(cx - 27 + k * 19, cy - 1 - k * 7, 15, 14 + k * 7, 4); fill(rgba(244, 200, 114, .25 + .3 * k)); stroke(0xFFF4C872, 2.6); }
        else for (int d = -1; d < 2; d += 2) {
            save(); move(cx + d * 11, cy); turn(d * .16);
            rr(-8, -12, 16, 23, 4); fill(rgba(244, 200, 114, .55)); stroke(0xFFF4C872, 2.6);
            restore();
        }
        txt(i == 1 ? "Çift" : "Seri", cx, cy + 34, 18, WHITE, MID, MED);
    }

    @Override void front() {
        double s = still ? 0 : Math.sin(now * .9) * 40;
        blend(PorterDuff.Mode.SCREEN);
        box(x0, 65, x1 - x0, 285, rg(Math.round(620 + s * 1.5), 125, 10, 520, rgba(255, 200, 120, .2), rgba(255, 180, 90, .06), 0));
        blend(null);
    }

    // ------------------------------------------------------------------ the screens

    @Override void page() { all(rg(560, 220, 60, 800, felt())); allPath(); weave(); }

    /** A panel with a gold slanting edge comes in from the left. */
    private void slant(double t, double w) {
        double k = come(t, .5);
        move(-(1 - k) * (w + 260), 0);
        double a = w + 200 * (y0 - 4) / H, z = w + 200 * (y1 + 4) / H, top = y0 - 4, low = y1 + 4;
        poly(a - 2, top, a + 70, top, z + 70, low, z - 2, low); fill(lgx(w + 100, 270, w + 160, 250, black(.5), 0));
        poly(x0 - 4, top, a, top, z, low, x0 - 4, low);
        int[] f = felt();
        fill(lg(0, H, f[0], f[1], f[2])); weave();
        p.rewind(); m(a, top); l(z, low); stroke(lg(0, H, 0xFFFBE3A8, GOLD, 0xFFB97F2A), 3);
        line(a - 9, top, z - 9, low, at(GOLD, .5), 1.2);
    }

    private void gold(double x, double y, double w, double h, String s, String icon, Runnable act, String sub) {
        boolean hit = key(s, x, y, w, h, act);
        double r = h / 2, d = hit ? 2 : 0;
        rr(x + 2, y + 5, w - 4, h, r); fill(black(.3));
        rr(x, y + d, w, h, r); fill(lg(y, y + h, 0xFFF9DA92, 0xFFE9B550, 0xFFD39630));
        dot(x + r, y + r + d, r - 7, 0xFF184F45);
        ico(icon, x + r, y + r + d, h * .42, 0xFFF6CF7C, 2.4);
        txt(s, x + h + 10, y + r + (sub != null ? 0 : 8) + d, 23, 0xFF241804, LEFT, MED, w - h - 26);
        if (sub != null) txt(sub, x + h + 10, y + r + 19 + d, 15.5, rgba(36, 24, 4, .75), LEFT, SANS, w - h - 26);
    }

    @Override void startKey(String s, double x, double y, double w, double h, Runnable act) { btn(s, x, y, w, h, true, key(s, x, y, w, h, act)); }

    /** Only for the introduction; the app itself shows KeceMenu. */
    @Override void menu(double t) {
        cached("m", () -> {
            page();
            Object[][] far = {{45, 60, 95, "7", 3, -14}, {352, 8, 72, "3", 2, 10}, {746, 12, 66, "8", 3, -6}, {1150, 85, 96, "13", 1, 17}, {284, 532, 82, "5", 1, -13}, {942, 536, 78, "9", 0, 8}, {1175, 440, 92, "2", 2, -15}};
            for (Object[] f : far) tile((Integer) f[0], (Integer) f[1], (Integer) f[2], (String) f[3], (Integer) f[4], (Integer) f[5], .13);
            wood(47, 225, 395, 58, 8, 2, 1, 0xFF7D4A22, 0xFF5A3214);
        });
        word(104, 214, 82, 95, t, false, -3, 1.5, -1.2, 3);
        still("lip", 40, 264, 410, 40, () -> wood(47, 270, 395, 27, 7, 3, 1, LIP));
        txt("Üç rakibe karşı, internetsiz ve reklamsız", 257, 331, 17, 0xFFCFDEDA);
        part(en(3, t), 0, 30, () -> gold(112, 350, 318, 60, main().name, "play", main().act, main().about));
        teaGlass(60, 424, 1);
        int[][] c = {{0xFFBD7C2D, 0xFF7A4112}, {0xFF2E839D, 0xFF17455D}, {0xFF8D5BAB, 0xFF4E2B67}};
        for (int i = 0; i < games.length; i++) {
            Item o = games[i];
            int k = i;
            double x = new int[]{485, 714, 942}[i];
            part(en(i, t, .1), 0, 60, () -> {
                boolean hit = key(o.name, x, 72, 211, 219, o.act);
                double y = hit ? 69 : 72;
                shade(x, y, 211, 219, 26, .16, 8);
                rr(x, y, 211, 219, 26); fill(lg(y, y + 219, c[k])); stroke(rgba(255, 235, 190, .35), 1.3);
                if (k < 2) fan(k == 0 ? KLASIK : SERI, x + 105, y + 76, 56, 1, hit ? 1 : 0); else pair(x + 105, y + 74, 42);
                txt(o.name, x + 105, y + 170, 24, WHITE, MID, MED);
                txt(o.about, x + 105, y + 195, 16, white(.8));
            });
        }
        for (int i = 0; i < 2; i++) {
            Item o = i == 0 ? daily : cup;
            double x = 485 + 343 * i;
            int k = i;
            part(en(3 + i, t), 0, 40, () -> {
                key(o.name, x, 306, 326, 73, o.act);
                rr(x, 306, 326, 73, 24); fill(rgba(5, 28, 24, .8)); stroke(at(GOLD, .7), 1.4);
                if (k == 1) trophy(x + 43, 342, 42);
                else { rr(x + 23, 320, 40, 44, 7); fill(0xFFF6EFDE); rr(x + 23, 320, 40, 14, 6); fill(0xFFC9453B); txt(DD, x + 43, 357, 20, 0xFF24282B, MID, MED); }
                txt(o.name, x + 84, 339, 21, WHITE, LEFT, MED);
                txt(o.about, x + 84, 363, 16, 0xFFF0C56F, LEFT, SANS, 230);
            });
        }
        for (int i = 0; i < small.length; i++) {
            Item o = small[i];
            double x = 229 + 189.5 * i;
            part(en(5 + i, t), 0, 30, () -> {
                boolean hit = key(o.name, x, 437, 173, 54, o.act);
                pill(x, 437, 173, 54, hit);
                itile(x + 44, 464 - (hit ? 4 : 0), 29, o.icon, INK[o.color], 0);
                txt(o.name, x + 71, 471, 19, WHITE, LEFT, MED);
            });
        }
        lamp(455, 92, -60);
    }

    /** The app shows KeceSettings. */
    @Override void settings(double t) { }

    @Override void pause(double t) {
        blurred(.3, false);
        double k = come(t, .55);
        all(rgba(6, 30, 25, .45));
        save(); move(0, (1 - k) * -150); ga *= k; lamp(600, 92, -60); restore();
        part(en(1, t), 0, -16, () -> {
            txt(title, 600, 122, 46, WHITE, MID, MED);
            txt(line(), 600, 152, 19, 0xFFF4C872);
        });
        save();
        move(0, (1 - k) * 400);
        still("raf", 80, 184, 1040, 240, () -> {
            shade(92, 196, 1016, 206, 20, .24, 9);
            wood(92, 196, 1016, 206, 20, 6, 1, WOOD);
            rr(99, 203, 1002, 192, 14); stroke(rgba(244, 200, 114, .55), 1.4);
            box(104, 208, 992, 136, lg(204, 344, rgba(20, 8, 0, .42), rgba(20, 8, 0, .12)));
        });
        restore();
        // the first one stands large in the middle
        int n = items.size(), mid = n / 2;
        double[] xs = n == 5 ? new double[]{196, 382, 600, 818, 1004} : n == 4 ? new double[]{212, 400, 622, 874} : new double[]{300, 600, 900};
        int[] of = new int[n];
        for (int i = 0; i < n; i++) of[i] = i == mid ? 0 : i < mid ? i + 1 : i;
        for (int i = 0; i < n; i++) {
            Item o = items.get(of[i]);
            boolean big = i == mid;
            double a = still ? 1 : out((t - .3 - Math.abs(i - mid) * .09) / .45), x = xs[i];
            boolean hit = key(o.name, x - 92, 184, 184, 218, o.act);
            double lift = an("kp" + i, hit ? 1 : 0), y = (big ? 252 : 272) - lift * 12 - (big && !still ? 2.5 + 2.5 * Math.sin(now * 2) : 0);
            save();
            move(0, (1 - a) * -330);
            ga *= cl(a * 2);
            if (big) { save(); move(x, y); box(-130, -130, 260, 260, rg(0, 0, 20, 130, rgba(255, 214, 130, .55), rgba(255, 200, 110, 0))); restore(); }
            itile(x, y, big ? 124 : 94, o.icon, INK[o.color], big ? 0 : (i - mid) * 1.3, 1, big ? GOLD : 0);
            restore();
        }
        save();
        move(0, (1 - k) * 400);
        still("dudak", 86, 336, 1028, 72, () -> {
            wood(92, 342, 1016, 60, 16, 3, 1, LIP);
            box(104, 343, 992, 1.4, rgba(255, 226, 170, .5));
        });
        for (int i = 0; i < n; i++) {
            Item o = items.get(of[i]);
            double z = i == mid ? 25 : 21;
            txt(o.name, xs[i], 381, z, rgba(30, 12, 2, .75), MID, MED, 180);
            txt(o.name, xs[i], 379.5, z, i == mid ? 0xFFFFE09A : 0xFFFFF3DC, MID, MED, 180);
        }
        restore();
        part(en(6, t), 0, 60, () -> {
            rr(92, 430, 1016, 76, 38); fill(rgba(5, 28, 24, .86)); stroke(at(GOLD, .7), 1.4);
            box(336, 446, 1.2, 44, at(GOLD, .3));
            box(724, 446, 1.2, 44, at(GOLD, .3));
            line(audio.get(0), 128, 436, 200, 64, 54);
            line(audio.get(1), 362, 436, 340, 64, 72);
            line(audio.get(2), 750, 436, 324, 64, 64);
        });
    }

    @Override void end(double t) {
        blurred(.35, false);
        int who = best();
        if (who >= 0) {
            person(980, 210, 88, who);
            ring(980, 210, 100, 1, glow, 4, 0);
            trophy(1050, 284, 66);
            txt(prize(), 980, 376, 50, SUN, MID, MED);
        } else trophy(980, 220, 150, 0xFF8FA8A1, 0xFF6D857E, 0xFF4B5E59);
        middle(res.detail, 985, 418, 17, 0xFFDFE9E5, SANS, 390);
        strip(806, 1184, 484, 34);
        if (res.mine) confetti(980, 170, t - .4, 0xFFF4C24F, 0xFFD9694F, 0xFF4FB3B1, 0xFFF7F1E3);
        save();
        slant(t, 600);
        txt(res.head, 44, 68, 46, WHITE, LEFT, MED, 536);
        txt(where(), 46, 100, 20, 0xFFF4C872, LEFT, SANS, 540);
        if (!res.table) txt("Bu el", 430, 136, 16, PALE, RIGHT, SANS);
        txt("Toplam", 540, 136, 16, PALE, RIGHT, SANS);
        for (int i = 0; i < 4; i++) {
            int s = res.order[i];
            boolean best = s == who;
            double y = 148 + i * 70;
            part(en(i, t, .09, .45, .25), -40, 0, () -> {
                if (best) { rr(34, y, 600 + 200 * y / H - 66, 62, 31); fill(at(GOLD, .17)); stroke(at(GOLD, .7), 1.3); }
                person(68, y + 31, 24, s);
                txt(name[s], 106, y + 38, 22, best ? SUN : WHITE, LEFT, MED, 230);
                if (!res.table) txt(res.delta[s], 430, y + 38, 22, best ? SUN : 0xFFDBE6E2, RIGHT, SANS);
                txt(res.total[s], 540, y + 38, 24, best ? SUN : WHITE, RIGHT, MED);
            });
        }
        shareKey(552, 46);
        if (!bare) part(en(5, t, .09, .45, .25), -30, 0, () -> {
            gold(44, 454, 250, 60, res.next.name, res.next.icon, res.next.act, null);
            double x = 308;
            for (Item o : new Item[]{res.home, res.more}) if (o != null) {
                pill(x, 454, 190, 60, key(o.name, x, 454, 190, 60, o.act));
                txt(o.name, x + 95, 491, 21, WHITE, MID, MED, 170);
                x += 202;
            }
        });
        restore();
        medals(t, 985, 20, 400);
    }
}
