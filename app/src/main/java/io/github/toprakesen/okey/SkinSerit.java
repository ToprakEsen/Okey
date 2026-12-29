package io.github.toprakesen.okey;

/** Şerit: no ornaments; every player has a column with their melds under their name, the one to move glows. */
final class SkinSerit extends Skin {
    private static final int TEXT = 0xFFEEF1EF, DIM = 0xFFA7B0B0, SOFT = 0xFFC4CCCB, SUN = 0xFFF0C56F, DARK = 0xFF201602, BROWN = 0xFF5A430F, KEY = 0xFF262C2F, HELD = 0xFF465054, SHEET = 0xF0181D1F;
    private static final int[] LC = {0xFFE2A93F, 0xFF4FB3B1, 0xFF8F80DD, 0xFFD9694F};

    SkinSerit() {
        glow = SUN;
        bubble = TEXT;
        bubbleInk = 0xFF1A1E20;
        lanes = true;
        mw = 36;
        fr = new int[]{SUN, 0xFF4B5558, 0x59000000};
    }

    @Override void place() {
        stock = at(38, 52, 46); ind = at(109, 38, 36); okey = at(109, 112, 36);
        al = at(70, 228, 54); at = at(1130, 228, 54);
        for (int i = 0; i < 4; i++) { seat[3 - i] = at(172 + i * 231, 36, 22); pile[3 - i] = at(336 + i * 231, 35, 27); }
        meld = at(146, 84, 914, 212);
        menu = at(1104, 6, 88, 54); score = at(1072, 64, 124, 90);
        sort[0] = at(1072, 356, 112, 82); sort[1] = at(1072, 448, 112, 82);
        btnX = 1058; btnY = 305; btnH = 42; btnGap = 8;
    }

    @Override At lane(int i) { return at(146 + (3 - i) * 231, 8, 221, classic ? 66 : 288); }

    // ------------------------------------------------------------------ the table

    @Override void page() { all(lg(0, H, 0xFF23282B, 0xFF1A1E20, 0xFF131617)); }

    @Override void bg() {
        page();
        for (int i = 0; i < 4; i++) { At a = lane(i); rr(a.x, a.y, a.w, a.h, 16); fill(white(.035)); }
        rr(142, 356, 916, 176, 16); fill(0xFF0F1213);
        rr(150, 362, 900, 80, 10); fill(white(.05));
        rr(150, 446, 900, 80, 10); fill(white(.05));
        pocket(al.x, al.y, al.w, "Al");
        pocket(at.x, at.y, at.w, "At");
        txt("gösterge", 109, 79, 15, DIM);
        txt("okey", 109, 153, 15, DIM);
        for (int d = -8; d < 9; d += 8) line(1137, 32 + d, 1161, 32 + d, TEXT, 2.8);
        txt(kind, 1130, 96, 17, TEXT, MID, MED, 118);
        if (!lap.isEmpty()) txt(lap, 1130, 118, 16, DIM);
        txt(pen, 1130, lap.isEmpty() ? 118 : 140, 16, SUN, MID, SANS, 124);
    }

    @Override void pocket(double x, double y, double w, String s) {
        double h = w * 1.34;
        rr(x - w / 2 - 6, y - h / 2 - 6, w + 12, h + 12, 13); fill(white(.07));
        if (!s.isEmpty()) txt(s, x, y + h / 2 + 27, 18, TEXT, MID, MED);
    }

    @Override void seat(int i) {
        At s = seat[i], a = lane(i);
        boolean on = turn == i;
        int c = TileArt.seatColor(i);
        if (on) { rr(a.x, a.y, a.w, a.h, 16); fill(rg(a.x + a.w / 2, a.y, 10, 270, at(c, .3), at(c, 0))); }
        box(a.x + 12, a.y + 56, a.w - 24, 2, white(.12));
        if (on) { rr(a.x + 12, a.y + 55, (a.w - 24) * left[i], 4, 2); fill(c); }
        person(s.x, s.y - 1, 20, i);
        txt(name[i] + (partners && i == 2 ? " (eşin)" : ""), s.x + 29, s.y - 4, 18, WHITE, LEFT, MED, 116);
        txt(tas(count[i]), s.x + 29, s.y + 15, 15, 0xFFB3BCBB, LEFT, SANS);
        if (!opened[i] && !classic && (i > 0 || gauge < 0)) txt("henüz açmadı", a.x + a.w / 2, a.y + 96, 16, 0xFF8B9594);
    }

    @Override void me() {
        seat(0);
        if (gauge >= 0) {
            At a = lane(0);
            double x = a.x + a.w / 2;
            int c = gauge >= bar ? 0xFF7FD89F : SUN;
            txt(Integer.toString(gauge), x, a.y + 164, 54, c, MID, MED);
            txt(gauge >= bar ? "elini açabilirsin" : "elindeki perler, " + bar + " yeter", x, a.y + 190, 15, 0xFFB3BCBB, MID, SANS, a.w - 20);
            rr(a.x + 30, a.y + 206, a.w - 60, 6, 3); fill(white(.14));
            rr(a.x + 30, a.y + 206, (a.w - 60) * cl(gauge / (double) bar), 6, 3); fill(c);
        }
        person(72, 408, 34, 0);
        txt(tas(count[0]), 72, 470, 19, WHITE, MID, MED);
        if (opened[0]) txt("açtın", 72, 492, 16, 0xFF7FD89F);
    }

    @Override void status(String s) { two(s, 150, 333, 19, mine() ? WHITE : DIM, SANS, room); }
    @Override double btnW(String s, boolean main) { return wid(s, 18, MED) + (main ? 56 : 34); }
    @Override void btn(String s, double x, double y, double w, double h, boolean main, boolean hit) {
        rr(x, y, w, h, 12); fill(main ? hit ? 0xFFD9A745 : SUN : hit ? HELD : 0xFF2F373A);
        txt(s, x + w / 2, y + h / 2 + 6.5, 18, main ? DARK : TEXT, MID, MED, w - 16);
    }
    @Override void mark(int o, double x, double y, double w, double h) { }

    @Override void sortKey(int i, boolean hit) {
        At s = sort[i];
        rr(s.x, s.y, s.w, s.h, 14); fill(hit ? 0xFF3A4448 : 0xFF1F2527);
        double x = s.x + 24, y = s.y + s.h / 2;
        if (i == 0) for (int k = 0; k < 3; k++) { rr(x - 10 + k * 11, y + 3 - k * 10, 7, 14 + k * 10, 3); fill(SUN); }
        else for (int k = 0; k < 2; k++) { rr(x - 7 + k * 13, y - 17, 8, 34, 3); fill(SUN); }
        txt(i == 1 ? "Çift" : "Seri", s.x + 52, y + 7, 21, WHITE, LEFT, MED);
    }

    // ------------------------------------------------------------------ the screens

    @Override void lab(String s, double x, double y, double max) { txt(s, x, y, 18, WHITE, LEFT, MED, max); }
    @Override void sub(String s, double x, double y, double max) { txt(s, x, y, 15, DIM, LEFT, SANS, max); }
    @Override void track(double x, double y, double w, int n, double k) {
        rr(x, y - 16, w, 33, 9); fill(white(.07));
        rr(x + k * w / n, y - 16, w / n, 33, 9); fill(SUN);
    }
    @Override void opt(String s, double x, double y, double w, boolean on, boolean hit, double k) { txt(s, x, y + 6, 16.5, on ? DARK : hit ? WHITE : SOFT, MID, on ? MED : SANS, w - 8); }
    @Override void tog(double x, double y, double k, boolean on) { tog(x, y, k, 0xFF3A4346, SUN, WHITE); }

    @Override void startKey(String s, double x, double y, double w, double h, Runnable act) {
        rr(x, y, w, h, 16); fill(key(s, x, y, w, h, act) ? 0xFFD9A745 : SUN);
        txt(s, x + w / 2, y + h / 2 + 8, 22, DARK, MID, MED, w - 24);
    }

    private void column(double x, double y, double w, double h, int c, double lit, boolean hit) {
        rr(x, y, w, h, 18); fill(white(hit ? .1 : .045));
        if (lit > 0) { float a = ga; ga *= Math.min(1, lit); fill(rg(x + w / 2, y, 10, h * .95, c, at(c, 0))); ga = a; }
        rr(x + 16, y + 14, w - 32, 4, 2); fill(c);
    }

    @Override void menu(double t) {
        cached("m", this::page);
        word(68, 82, 66, 86, t, true, 0, 0, 0, 0);
        int lit = still ? -1 : (int) Math.floor(now / 2.4) % 3;
        for (int i = 0; i < games.length; i++) {
            Item o = games[i];
            int k = i;
            part(en(i, t, .09), 0, 120, () -> {
                double x = 136 + k * 246, w = 234;
                boolean hit = key(o.name, x, 24, w, 392, o.act);
                double a = an("ml" + k, hit ? 1 : lit == k ? .5 : .2);
                column(x, 24, w, 392, LC[k], a * .55, hit);
                txt(k == 2 ? "2+2" : o.icon, x + 22, 120, k > 0 ? 70 : 82, WHITE, LEFT, MED);
                if (k < 2) fan(k == 0 ? KLASIK : SERI, x + w / 2, 236, 52, 1, a); else pair(x + w / 2, 236, 40);
                txt(o.name, x + 22, 356, 27, WHITE, LEFT, MED, w - 40);
                txt(o.about, x + 22, 384, 17, SOFT, LEFT, SANS, w - 40);
            });
        }
        for (int i = 0; i < 2; i++) {
            Item o = i == 0 ? daily : cup;
            int k = i;
            part(en(3 + i, t, .09), 0, 120, () -> {
                double x = 874, y = 24 + k * 200;
                boolean hit = key(o.name, x, y, 302, 192, o.act);
                column(x, y, 302, 192, k == 1 ? LC[3] : 0xFFD7DEDC, hit ? .5 : .16, hit);
                if (k == 1) trophy(x + 236, y + 80, 72);
                else { txt(DD, x + 236, y + 96, 72, WHITE, MID, MED); txt(MM, x + 236, y + 120, 16, SOFT); }
                txt(o.name, x + 22, y + 142, 25, WHITE, LEFT, MED);
                txt(o.about, x + 22, y + 168, 16.5, SOFT, LEFT, SANS, 260);
            });
        }
        part(en(5, t), 0, 40, () -> {
            boolean hit = key(main().name, 24, 434, 440, 82, main().act);
            rr(24, 434, 440, 82, 18); fill(hit ? 0xFFD9A745 : SUN);
            ico("play", 68, 475, 38, DARK, 2.4);
            txt(main().name, 106, 471, 25, DARK, LEFT, MED);
            txt(main().about, 106, 496, 17, BROWN, LEFT, SANS, 340);
        });
        for (int i = 0; i < small.length; i++) {
            Item o = small[i];
            double x = 480 + i * 175.5;
            part(en(6 + i, t), 0, 40, () -> {
                rr(x, 434, 168, 82, 18); fill(key(o.name, x, 434, 168, 82, o.act) ? HELD : KEY);
                ico(o.icon, x + 84, 462, 26, SUN, 2);
                txt(o.name, x + 84, 499, 18, WHITE);
            });
        }
        footer(1176, 534, RIGHT, DIM);
    }

    /** All four groups at once, side by side. */
    @Override void settings(double t) {
        cached("s", this::page);
        rr(20, 12, 48, 44, 12); fill(key("Geri", 20, 8, 52, 52, onBack) ? HELD : KEY);
        ico("back", 43, 34, 22, WHITE, 2.8);
        txt("Ayarlar", 84, 45, 30, WHITE, LEFT, MED);
        for (int i = 0; i < tabs.size(); i++) {
            Tab q = tabs.get(i);
            int k = i;
            part(en(i, t, .08), 0, 80, () -> {
                double x = 20 + k * 292, w = 284;
                column(x, 68, w, 458, LC[k], .22, false);
                ico(q.icon, x + 31, 106, 25, LC[k], 2.2);
                txt(q.name, x + 54, 114, 22, WHITE, LEFT, MED);
                rows(q.rows, x + 18, 130, w - 36, 390, 0, t, 84, true, 0, null);
            });
        }
    }

    @Override void pause(double t) {
        blurred(.62, false);
        part(en(0, t, .07, .45, 0), 0, 300, () -> {
            Item o = items.get(0);
            rr(24, 24, 316, 492, 20); fill(key(o.name, 24, 24, 316, 492, o.act) ? 0xFFD9A745 : SUN);
            ico("play", 182, 216, 120, DARK, 1.6);
            txt(o.name, 52, 440, 40, DARK, LEFT, MED, 264);
            txt(line(), 54, 474, 19, BROWN, LEFT, SANS, 262);
        });
        for (int i = 1; i < items.size(); i++) {
            Item o = items.get(i);
            int k = i - 1;
            part(en(i, t, .07, .45, 0), 0, 300, () -> {
                double x = 352 + k % 2 * 206, y = 24 + k / 2 * 249;
                boolean hit = key(o.name, x, y, 198, 243, o.act);
                rr(x, y, 198, 243, 18); fill(SHEET);
                column(x, y, 198, 243, LC[k % 4], hit ? .5 : .18, hit);
                ico(o.icon, x + 99, y + 106, 68, WHITE, 1.8);
                txt(o.name, x + 18, y + 212, 21, WHITE, LEFT, MED, 164);
            });
        }
        part(en(5, t, .07, .45, 0), 0, 300, () -> {
            rr(764, 24, 412, 492, 18); fill(SHEET);
            column(764, 24, 412, 492, LC[0], .14, false);
            txt("Ses", 786, 80, 30, WHITE, LEFT, MED);
            rows(audio, 786, 100, 368, 400, 0, t, 84, true, 0, null);
        });
    }

    @Override void end(double t) {
        blurred(.72, false);
        int who = best();
        txt(res.head, 28, 64, 42, WHITE, LEFT, MED, 820);
        txt(where(), 30, 94, 18, DIM, LEFT, SANS, 470);
        middle(res.detail, 1036, 36, 16, SOFT, SANS, 290);
        double h = strip() ? 332 : 400, low = 116 + h;
        int most = 1;
        for (String s : res.total) most = Math.max(most, Math.abs(Integer.parseInt(s)));
        for (int i = 0; i < 4; i++) {
            int s = res.order[i], k = i, sum = Integer.parseInt(res.total[s]);
            double x = 24 + i * 216, w = 206, a = still ? 1 : out((t - .5 - i * .12) / .8), bar = (40 + (h - 200) * Math.abs(sum) / most) * a;
            boolean win = s == who;
            part(en(k, t, .1), 0, 200, () -> {
                rr(x, 116, w, h, 18); fill(SHEET);
                if (win) fill(rg(x + w / 2, 300, 10, 300, rgba(240, 197, 111, .75), rgba(240, 197, 111, .12)));
                else {
                    save(); rr(x, 116, w, h, 18); clip();
                    box(x, low - bar, w, bar, at(TileArt.seatColor(s), .55));
                    restore();
                }
                person(x + w / 2, 176, 38, s);
                txt(name[s], x + w / 2, 244, 23, WHITE, MID, MED, w - 24);
                txt(Long.toString(Math.round(sum * a)), x + w / 2, win ? low - 86 : low - 36, win ? 64 : 50, WHITE, MID, MED);
                String say = res.table ? "" : win ? "kazandı" + (s == 0 ? "n" : "") + ", bu el " + res.delta[s] : "bu el " + res.delta[s];
                txt(say, x + w / 2, win ? low - 56 : low - 12, 17, white(.85), MID, SANS, w - 16);
            });
        }
        if (strip()) part(en(5, t), 0, 40, () -> strip(24, 878, 486, 42));
        shareKey(864, 36);
        if (!bare) part(en(5, t), 0, 60, () -> {
            boolean one = res.home == null;
            double nh = one ? 400 : 260;
            rr(896, 116, 280, nh, 20); fill(key(res.next.name, 896, 116, 280, nh, res.next.act) ? 0xFFD9A745 : SUN);
            ico(res.next.icon, 1036, 216, 86, DARK, 1.6);
            txt(res.next.name, 1036, 336, 30, DARK, MID, MED, 250);
            double x = 896, w = res.more != null ? 136 : 280;
            for (Item o : new Item[]{res.home, res.more}) if (o != null) {
                rr(x, 388, w, 128, 20); fill(key(o.name, x, 388, w, 128, o.act) ? HELD : 0xFF2F373A);
                ico(o.icon, x + w / 2, 436, 38, SUN, 2);
                txt(o.name, x + w / 2, 490, 21, WHITE, MID, MED, w - 16);
                x += 144;
            }
        });
        if (res.mine) confetti(450, 180, t - .4, LC);
        medals(t, 760, 74, 480);
    }
}
