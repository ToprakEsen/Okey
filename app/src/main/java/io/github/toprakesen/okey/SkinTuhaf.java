package io.github.toprakesen.okey;

import android.graphics.Typeface;

import java.util.List;

/**
 * Tuhaf: an adventure on manga pages. Behind every player stands a phantom with a star tile for a head;
 * close-ups of eyes, hatching, rumble in the air, a rain of fists, and time that stops with the tiles hanging in it.
 */
final class SkinTuhaf extends Skin {
    private static final int INKY = 0xFF140820, PINK = 0xFFFF2E8A, SUN = 0xFFFFD320, TEAL = 0xFF12CDB4, CREAM = 0xFFFFF4D9, PLUM = 0xFF5B3A86, BLOOD = 0xFFE3203A, GLOVE = 0xFFFFF1DC;
    /** Per player: sky above and below, beams; the phantom's body, its light side, its metal. */
    private static final int[][] PAL = {
            {0xFFFF5CA8, 0xFF5B1FB0, 0xFFFFD320, 0xFF6A35D9, 0xFFA77BFF, 0xFFFFC928},
            {0xFF2BE0C0, 0xFF0B3F86, 0xFFE8FF6B, 0xFF0C8F86, 0xFF49E0C6, 0xFFFF6FA8},
            {0xFFFFB02E, 0xFFB01A5C, 0xFFFFF08A, 0xFFD6452B, 0xFFFF9455, 0xFF35D0E8},
            {0xFF5E8BFF, 0xFF3E1580, 0xFFFF8AD0, 0xFFB9287F, 0xFFFF73BE, 0xFFBDF04A}};
    private static final int[] SLABS = {PINK, 0xFF0E9C8C, 0xFFE8691C, 0xFF6532CF};
    private int cur, prev;
    private double turned = -9;

    SkinTuhaf() {
        glow = SUN;
        okRim = 0xFFFFB800;
        fits = 0xFF19D96B;
        bubble = WHITE;
        bubbleInk = INKY;
        fr = new int[]{PINK, INKY, 0xFFFFD9A8};
    }

    @Override void place() {
        stock = at(48, 128, 46); ind = at(108, 128, 46); okey = at(163, 136, 32);
        al = at(78, 244, 52); at = at(1122, 244, 52);
        seat[0] = at(60, 402, 32); seat[1] = at(736, 34, 30); seat[2] = at(484, 34, 30); seat[3] = at(232, 34, 30);
        pile[1] = at(922, 34, 26); pile[2] = at(670, 34, 26); pile[3] = at(418, 34, 26);
        meld = at(200, 88, 830, 204);
        menu = at(6, 4, 74, 60); score = at(985, 0, 215, 66);
        sort[0] = at(1068, 354, 126, 86); sort[1] = at(1068, 446, 126, 86);
        btnX = 1052; btnY = 302; btnH = 42; btnGap = 8;
    }

    /** The clock of the ornaments. */
    private double time() { return still ? 0 : now; }

    // ------------------------------------------------------------------ pen and ink

    /** Poster letters, leaning, with a dark edge and perhaps another one around it (o2, 0 = none). */
    private void jt(String s, double x, double y, double z, int col, int al, double rot, int o2, double lw, Typeface f, double max) {
        if (max > 0) z = Math.min(z, z * max / Math.max(1, wid(s, z, f)));
        save();
        move(x, y);
        if (rot != 0) turn(rot);
        lean(.16);
        if (o2 != 0) { outline(s, z * .05, z * .07, z, INKY, al, f, z * .46); outline(s, 0, 0, z, o2, al, f, z * .36); }
        outline(s, 0, 0, z, INKY, al, f, z * lw);
        txt(s, 0, 0, z, col, al, f);
        restore();
    }
    /** A cry in the middle of the action. */
    void shout(String s, double x, double y, double z, double rot) { jt(s, x, y, z, SUN, MID, rot, BLOOD, .22, FAT, 0); }
    private void jt(String s, double x, double y, double z, int col) { jt(s, x, y, z, col, MID, 0, 0, .2, FAT, 0); }
    private void jt(String s, double x, double y, double z, int col, int al, double max) { jt(s, x, y, z, col, al, 0, 0, .18, FAT, max); }

    /** Strokes of a pen that get thinner: n of them, each (sx, sy) further on. */
    private void hatch(double x, double y, double dx, double dy, int n, double sx, double sy, double w, int c) {
        p.rewind();
        double len = Math.hypot(dx, dy), ox = -dy / len * w, oy = dx / len * w;
        for (int i = 0; i < n; i++) {
            double a = x + i * sx, b = y + i * sy, k = .72 + .28 * Math.sin(i * 2.4);
            m(a - ox, b - oy); l(a + dx * k, b + dy * k); l(a + ox, b + oy); p.close();
        }
        fill(c);
    }

    /** Lines that rush towards a point. */
    void rush(double cx, double cy, double r0, double r1, int n, int c, int seed) {
        Rnd r = new Rnd(seed);
        p.rewind();
        for (int i = 0; i < n; i++) {
            double a = (i + r.n() * .8) * 2 * Math.PI / n, d = .006 + r.n() * .022, in = r0 * (1 + r.n() * .5);
            m(cx + Math.cos(a) * in, cy + Math.sin(a) * in); l(cx + Math.cos(a - d) * r1, cy + Math.sin(a - d) * r1); l(cx + Math.cos(a + d) * r1, cy + Math.sin(a + d) * r1); p.close();
        }
        fill(c);
    }

    /** Trembling rumble in the air; four numbers each: x, y, size, turn. */
    private void rumble(int col, double... v) {
        double n = time();
        for (int i = 0; i * 4 < v.length; i++)
            jt("ゴ", v[i * 4] + Math.sin(n * 17 + i * 2) * 1.5, v[i * 4 + 1] + Math.cos(n * 13 + i) * 1.7 - 5 * Math.sin(n * 1.3 + i), v[i * 4 + 2], col, MID, v[i * 4 + 3], 0, .26, BOLD, 0);
    }

    /** Swelling clouds with an inked edge, along the bottom of a sky. */
    private void clouds(double a, double b, double y, double s, int c, int seed) {
        for (int pass = 0; pass < 2; pass++) {
            Rnd r = new Rnd(seed);
            for (double x = a; x < b; ) {
                double q = s * (.6 + r.n() * .8), yy = y - r.n() * s * .5;
                dot(x, yy, q + (pass == 0 ? 3.2 : 0), pass == 0 ? INKY : c);
                if (pass == 1) { arc(x + q * .1, yy + q * .1, q * .62, 2.6, 4.9); stroke(at(INKY, .55), 2); }
                x += q * 1.15;
            }
        }
    }

    // ------------------------------------------------------------------ the phantom

    private void flame(double x, double y, double w, double h, int c) {
        for (int k = 0; k < 2; k++) {
            double grow = k == 0 ? .34 : .16;
            p.rewind();
            for (int i = 0; i < 28; i++) {
                double b = i * Math.PI / 14, u = Math.max(0, -Math.sin(b)), d = 1 + (i % 2 == 1 ? 0 : grow * (1 + .6 * Math.sin(time() * 7 + i * 1.9))) + u * .1;
                if (i == 0) m(x + Math.cos(b) * d * w, y + Math.sin(b) * d * h); else l(x + Math.cos(b) * d * w, y + Math.sin(b) * d * h);
            }
            p.close();
            fill(at(c, k == 0 ? .35 : .6));
        }
    }

    /** A piece of an arm: from (a, b) to (c, d), as wide as v at first and w at the end. */
    private void limb(double a, double b, double c, double d, double v, double w, int col, int edge, double e) {
        double len = Math.max(.001, Math.hypot(c - a, d - b)), nx = -(d - b) / len, ny = (c - a) / len;
        for (int k = 0; k < 2; k++) {
            double o = k == 0 ? e : 0, p1 = v / 2 + o, p2 = w / 2 + o;
            int q = k == 0 ? edge : col;
            dot(a, b, p1, q); dot(c, d, p2, q);
            poly(a + nx * p1, b + ny * p1, c + nx * p2, d + ny * p2, c - nx * p2, d - ny * p2, a - nx * p1, b - ny * p1); fill(q);
        }
    }

    /** A clenched hand, seen from the front. */
    void fist(double x, double y, double s, double rot, int c, int metal) {
        save();
        move(x, y); turn(rot); zoom(s, s);
        rr(-.56, -.48, 1.12, .98, .24); fill(INKY);
        for (int i = 0; i < 4; i++) { rr(-.5 + i * .25, -.42 + Math.abs(i - 1.5) * .03, .25, .56, .11); fill(c); stroke(INKY, .045); }
        rr(-.42, .1, .84, .34, .15); fill(c); stroke(INKY, .045);
        rr(-.46, .02, .56, .24, .11); fill(c); stroke(INKY, .045);
        for (int i = 0; i < 4; i++) { dot(-.375 + i * .25, -.3 + Math.abs(i - 1.5) * .03, .085, INKY); dot(-.375 + i * .25, -.3 + Math.abs(i - 1.5) * .03, .058, metal); }
        restore();
    }

    /** The phantom, about 2.4 s high around (x, y). mode: 0 on guard, 1 arms crossed, 2 striking to the left. */
    private void phantom(double x, double y, double s, int who, int mode) {
        int body = PAL[who][3], light = PAL[who][4], metal = PAL[who][5];
        double e = .035;
        save();
        move(x, y + Math.sin(time() * 1.7 + who) * s * .025); zoom(s, s);
        // ribbons that end in the air
        for (int d = -1; d < 2; d += 2) {
            double w = Math.sin(time() * 2.1 + d) * .06;
            p.rewind();
            m(d * .3, .7); b(d * .7, 1, d * .4 + w, 1.35, d * .85 + w, 1.75); b(d * .5 + w, 1.6, d * .1, 1.35, d * .06, .8); p.close();
            fill(metal); stroke(INKY, e);
        }
        // trunk
        p.rewind();
        m(-.7, -.42); qd(-.3, -.56, 0, -.52); qd(.3, -.56, .7, -.42); b(.72, -.05, .5, .3, .4, .86); l(-.4, .86); b(-.5, .3, -.72, -.05, -.7, -.42); p.close();
        fill(body); stroke(INKY, .05);
        for (int d = -1; d < 2; d += 2) {
            p.rewind(); m(d * .04, -.36); qd(d * .4, -.44, d * .58, -.3); qd(d * .56, .02, d * .24, .04); qd(d * .06, .02, d * .04, -.36); p.close();
            fill(light); stroke(INKY, .03);
            for (int j = 0; j < 3; j++) { rr(d > 0 ? .03 : -.24, .14 + j * .2, .21, .17, .06); fill(light); stroke(INKY, .026); }
            hatch(d * .56, -.02, -d * .2, .07, 6, -d * .022, .1, .012, INKY);
            hatch(d * .5, -.27, -d * .17, .13, 4, -d * .06, .02, .009, INKY);
        }
        rr(-.44, .76, .88, .16, .05); fill(metal); stroke(INKY, .035);
        star(0, .845, .13); fill(BLOOD); stroke(INKY, .025);
        // head: a tile with a star
        rr(-.13, -.66, .26, .2, .04); fill(body); stroke(INKY, .035);
        for (int d = -1; d < 2; d += 2) {
            poly(d * .2, -1.08, d * .62, -1.42, d * .47, -1.04, d * .6, -.98, d * .42, -.86, d * .46, -.74, d * .22, -.72); fill(metal); stroke(INKY, .035);
            line(d * .27, -1.04, d * .5, -1.27, INKY, .02);
        }
        rr(-.3, -1.2, .6, .64, .13); fill(0xFFD9C08A); stroke(INKY, .05);
        rr(-.3, -1.2, .6, .58, .13); fill(CREAM);
        star(0, -1.02, .13); fill(0xFF178A4A); stroke(INKY, .02);
        poly(-.27, -.92, -.03, -.84, .03, -.84, .27, -.92, .25, -.72, .06, -.71, 0, -.78, -.06, -.71, -.25, -.72); fill(INKY);
        double blink = !still && (now + who) % 4.3 < .12 ? .2 : 1;
        for (int d = -1; d < 2; d += 2) { poly(d * .21, -.85, d * .06, -.79, d * .1, -.79 + .045 * blink, d * .2, -.85 + .06 * blink); fill(mode == 2 ? BLOOD : SUN); }
        line(-.08, -.65, .08, -.65, INKY, .022);
        // arms and shoulders
        for (int d = -1; d < 2; d += 2) {
            if (mode == 1) {
                limb(d * .84, -.2, d * .92, .3, .3, .27, body, INKY, e);
                limb(d * .92, .3, -d * .34, .16 + d * .07, .27, .22, light, INKY, e);
                fist(-d * .42, .14 + d * .07, .33, d * .3, light, metal);
            } else if (mode == 2 && d < 0) {
                limb(-.84, -.24, -1.24, -.1, .32, .28, body, INKY, e);
                limb(-1.24, -.1, -1.66, -.22, .3, .34, light, INKY, e);
                fist(-1.86, -.26, .72, -.15, light, metal);
            } else {
                limb(d * .86, -.2, d * 1.12, .28, .32, .28, body, INKY, e);
                limb(d * 1.12, .28, d * .78, .02, .28, .24, light, INKY, e);
                rr(d * .93 - .13, .06, .26, .1, .03); fill(metal); stroke(INKY, .022);
                fist(d * .7, -.1, .42, -d * .2, light, metal);
            }
            circ(d * .83, -.34, .27); fill(metal); stroke(INKY, .045);
            circ(d * .83, -.34, .18); stroke(INKY, .02);
            star(d * .83, -.34, .13); fill(WHITE); stroke(INKY, .02);
        }
        restore();
    }

    // ------------------------------------------------------------------ people

    /** Fierce brows and a hatched shadow over a face of radius r. */
    private void glare(double x, double y, double r) {
        for (int d = -1; d < 2; d += 2) { poly(x + d * .32 * r, y - .16 * r, x + d * .05 * r, y - .05 * r, x + d * .06 * r, y - .01 * r, x + d * .31 * r, y - .09 * r); fill(INKY); }
        hatch(x + .4 * r, y + .02 * r, -.16 * r, .08 * r, 6, -.028 * r, .055 * r, .009 * r, at(INKY, .75));
        hatch(x - .05 * r, y + .08 * r, .1 * r, .02 * r, 2, .01 * r, .03 * r, .008 * r, at(INKY, .6));
    }

    /** Only the eyes, as in a panel between two others. */
    private void eyes(double x, double y, double r, int i) {
        person(x, y, r, i, 0, 0);
        glare(x, y, r);
    }

    private void coat(double r) {
        poly(-1.9 * r, 7 * r, -1.28 * r, .72 * r, -.52 * r, .4 * r, -.72 * r, .0, -.3 * r, .38 * r, 0, .98 * r, .3 * r, .38 * r, .72 * r, .0, .52 * r, .4 * r, 1.28 * r, .72 * r, 1.9 * r, 7 * r);
    }

    /** A player in a long coat, one hand pointing at what comes. */
    private void hero(double x, double y, double r, int who) {
        int c = PAL[who][3], l = PAL[who][4], gold = PAL[who][5];
        save();
        move(x, y); turn(-.05);
        poly(-.42 * r, .36 * r, 0, 1.4 * r, .42 * r, .36 * r, .2 * r, .16 * r, -.2 * r, .16 * r); fill(INKY);
        save(); turn(-.09); person(0, 0, r, who, 0, 0); glare(0, 0, r); restore();
        coat(r); fill(c); stroke(INKY, r * .055);
        for (int d = -1; d < 2; d += 2) {
            poly(d * .7 * r, .06 * r, d * .5 * r, .42 * r, d * .24 * r, 1.0 * r, d * .02 * r, 1.0 * r, d * .3 * r, .42 * r); fill(l); stroke(INKY, r * .035);
            hatch(d * 1.24 * r, .82 * r, -d * .3 * r, .1 * r, 9, .012 * d * r, .12 * r, .016 * r, INKY);
            hatch(d * .32 * r, 1.1 * r, d * .22 * r, .05 * r, 7, .02 * d * r, .13 * r, .012 * r, INKY);
            star(d * .82 * r, .82 * r, .13 * r); fill(gold); stroke(INKY, r * .025);
        }
        // a chain on the collar
        for (int i = 0; i < 7; i++) { circ((-.3 + i * .1) * r, (1.06 + .1 * Math.sin(Math.PI * i / 6)) * r, .055 * r); stroke(INKY, r * .06); stroke(gold, r * .03); }
        // the pointing arm
        double q = Math.sin(time() * 1.4) * .03 * r;
        limb(1.05 * r, .95 * r, 1.42 * r, 1.42 * r, .52 * r, .44 * r, c, INKY, r * .03);
        limb(1.42 * r, 1.42 * r, 1.98 * r, .98 * r + q, .42 * r, .3 * r, c, INKY, r * .03);
        limb(1.94 * r, 1.01 * r + q, 2.03 * r, .94 * r + q, .36 * r, .36 * r, gold, INKY, r * .03);
        limb(2.2 * r, .84 * r + q, 2.62 * r, .56 * r + q, .13 * r, .1 * r, GLOVE, INKY, r * .028);
        limb(2.14 * r, .76 * r + q, 2.24 * r, .56 * r + q, .11 * r, .09 * r, GLOVE, INKY, r * .028);
        circ(2.16 * r, .86 * r + q, .19 * r); fill(GLOVE); stroke(INKY, r * .035);
        for (int i = 0; i < 3; i++) limb((2.2 + i * .035) * r, (.9 + i * .085) * r + q, (2.33 + i * .02) * r, (.88 + i * .085) * r + q, .1 * r, .1 * r, GLOVE, INKY, r * .022);
        restore();
    }

    // ------------------------------------------------------------------ panels and keys

    private void panShape(double x, double y, double w, double h, double k) {
        double a = Math.max(0, k), b = Math.min(0, k);
        poly(x + a, y, x + w + a, y, x + w - b, y + h, x - b, y + h);
    }

    /** A panel of the page: white gutter, thick ink. */
    private void pan(double x, double y, double w, double h, double k, int c1, int c2, boolean hit, int line, Runnable in) {
        save();
        if (hit) move(4, 4); else { panShape(x + 7, y + 8, w, h, k); fill(at(INKY, .6)); }
        panShape(x, y, w, h, k); stroke(WHITE, 13);
        fill(lgx(x, y, x + w * .5, y + h, c1, c2));
        save();
        panShape(x, y, w, h, k); clip();
        panShape(x, y, w, h, k); tone(.5);
        if (line != 0) rush(x + w * .5 + k / 2, y + h * .5, h * .62, w, 46, line, 31 + (int) x % 90);
        if (in != null) in.run();
        restore();
        panShape(x, y, w, h, k); stroke(INKY, 5.5);
        restore();
    }

    private void slab(double x, double y, double w, double h, double k, int c, double edge) { para(x, y, w, h, k); fill(c); stroke(INKY, edge); }

    /** "To be continued": the big key is an arrow to the left. */
    private void arrow(double x, double y, double w, double h, String s, String sub, Runnable act) {
        boolean hit = key(s, x, y, w, h, act);
        double n = h * .8, z = h * (sub != null && !sub.isEmpty() ? .36 : .46);
        double[] a = {x, y + h * .5, x + n, y, x + n * .93, y + h * .2, x + w, y + h * .13, x + w - 9, y + h * .5, x + w, y + h * .87, x + n * .93, y + h * .8, x + n, y + h};
        save();
        move(Math.sin(time() * 2.4) * 4 - (hit ? 7 : 0), 0);
        save(); move(6, 8); poly(a); fill(at(INKY, .65)); restore();
        poly(a); stroke(WHITE, 11); fill(lg(y, y + h, 0xFFFFF6DC, 0xFFEBC887, 0xFFB9803A)); tone(.22); stroke(INKY, 5);
        hatch(x + w - 14, y + h * .24, -46, 2, 6, -1, h * .1, 1.6, at(0xFF5A2A10, .55));
        boolean two = sub != null && !sub.isEmpty();
        txt(up(s), x + n + 8, y + h * (two ? .555 : .67), z, INKY, LEFT, FAT, w - n - 66);
        if (two) txt(sub, x + n + 9, y + h * .74, h * .17, 0xFF5A2A10, LEFT, COND, w - n - 66);
        restore();
    }

    private void slabKey(double x, double y, double w, double h, Item o, int c, double z) {
        boolean hit = key(o.name, x, y, w, h, o.act);
        save();
        if (hit) move(4, 4); else { para(x + 6, y + 6, w, h, 12); fill(INKY); }
        para(x, y, w, h, 12); stroke(WHITE, 9); fill(c); tone(.3);
        hatch(x + w - 6, y + h - 4, -34, -3, 6, -1.5, -h * .09, 1.5, at(INKY, .5));
        para(x, y, w, h, 12); stroke(INKY, 3.6);
        double i = Math.min(28, h * .55);
        ico(o.icon, x + 34, y + h / 2, i, WHITE, 3);
        jt(up(o.name), x + 56, y + h / 2 + z * .36, z, WHITE, LEFT, w - 76);
        restore();
    }

    /** The sky of a player: clouds and beams, once per picture. */
    private void sky(int i, double top, double low, String key) {
        int[] c = PAL[i];
        still(key + i, x0 - 1, top, x1 - x0 + 2, low - top, () -> {
            box(x0 - 2, top, x1 - x0 + 4, low - top, lg(top, low, c[0], c[1]));
            rays(600, low + 60, 30, .1, at(c[2], .32), 1500);
            rr(x0 - 2, top, x1 - x0 + 4, low - top, 0); tone(.55);
            double s = (low - top) * .12;
            clouds(x0 - 20, x0 + (x1 - x0) * .3, low + s * .3, s, Look.mix(c[1], c[0], .55f), 7 + i);
            clouds(x1 - (x1 - x0) * .27, x1 + 30, low + s * .3, s * 1.1, Look.mix(c[1], c[0], .55f), 19 + i);
        });
    }

    // ------------------------------------------------------------------ the table

    @Override void bg() {
        all(INKY);
        // the corner of the player
        save();
        g.clipRect(x0 - 2, 350, 136, y1 + 2);
        box(x0 - 2, 350, 140 - x0, y1 - 348, lg(350, 540, SUN, 0xFFFF7A2A));
        rays(66, 400, 26, .2, white(.5), 400);
        rr(x0 - 2, 350, 140 - x0, y1 - 348, 0); tone(.4);
        restore();
        save();
        g.clipRect(1064, 350, x1 + 2, y1 + 2);
        box(1060, 350, x1 - 1058, y1 - 348, lg(350, 540, 0xFF5B1FB0, 0xFF2A0D62));
        rr(1060, 350, x1 - 1058, y1 - 348, 0); tone(.8);
        restore();
        // the rack: black lacquer, gold edge, a row of stars
        rr(142, 354, 916, 180, 5); fill(SUN);
        rr(146, 358, 908, 172, 3); fill(lg(356, 530, 0xFF3B1670, 0xFF1B0838)); stroke(INKY, 3);
        rr(146, 358, 908, 172, 3); tone(.8);
        for (int k = 0; k < 2; k++) for (int i = 0; i < 34; i++) { star(162 + i * 26.6 + k * 13, 392 + k * 88, 9, .42, .2 * (i % 3), 5); fill(rgba(255, 90, 170, .2)); }
        box(146, 434, 908, 9, INKY);
        for (int i = 0; i < 46; i++) { star(156 + i * 19.8, 438.5, 5.2); fill(SUN); }
    }

    @Override void under() {
        if (turn >= 0 && turn != cur) { prev = cur; cur = turn; turned = now; }
        double k = come(now - turned, .5);
        save();
        g.clipRect(x0 - 2, 70, x1 + 2, 348);
        if (k < 1) sky(prev, 70, 348, "f");
        save();
        double edge = x0 - 160 + k * (x1 - x0 + 330);
        if (k < 1) { poly(x0 - 200, 60, edge + 70, 60, edge - 70, 360, x0 - 200, 360); clip(); }
        sky(cur, 70, 348, "f");
        // whose turn it is: the phantom looms behind the melds
        save();
        ga *= .3 * k;
        phantom(606, 236 + (1 - k) * 60, 128, cur, 0);
        restore();
        restore();
        if (k < 1) { poly(edge + 70, 60, edge + 84, 60, edge - 56, 360, edge - 70, 360); fill(WHITE); }
        rumble(WHITE, 1080, 120, 36, -.15, 1124, 154, 50, .1, 1170, 112, 40, .2);
        restore();
        box(x0 - 2, 67, x1 - x0 + 4, 5, INKY);
        box(x0 - 2, 72, x1 - x0 + 4, 2.5, WHITE);
        box(x0 - 2, 345, x1 - x0 + 4, 6, INKY);
        pocket(al.x, al.y, al.w, "AL");
        pocket(at.x, at.y, at.w, "AT");
        jt("GÖSTERGE", 108, 178, 13, WHITE, MID, 0);
        jt("OKEY", 164, 178, 13, WHITE, MID, 0);
        para(10, 9, 64, 50, 10); fill(PINK); stroke(WHITE, 3);
        for (int d = 0; d < 21; d += 10) box(28 + d * .16, 23 + d, 28, 5, WHITE);
        jt(up(kind), 1186, 32, 21, SUN, RIGHT, 190);
        jt(up(lap.isEmpty() ? pen : lap + " · " + pen), 1186, 57, 17, WHITE, RIGHT, 190);
    }

    @Override void pocket(double x, double y, double w, String s) {
        double h = w * 1.34;
        para(x - w / 2 - 17, y - h / 2 - 9, w + 34, h + 18, 10); stroke(WHITE, 7); fill(at(INKY, .72)); stroke(INKY, 3);
        if (!s.isEmpty()) jt(s, x, y + h / 2 + 32, 22, SUN);
    }

    @Override void seat(int i) {
        At s = seat[i];
        boolean on = turn == i;
        double x = s.x - 48;
        int[] c = PAL[i];
        para(x, 5, 248, 58, 14); fill(on ? lg(5, 63, 0xFFFFF07A, 0xFFFFB400) : lg(5, 63, c[3], Look.mix(c[3], INKY, .55f)));
        save();
        clip();
        // the close-up
        poly(x - 4, 0, x + 92, 0, x + 106, 70, x - 4, 70); fill(on ? PINK : c[0]);
        save();
        clip();
        rush(s.x - 2, 34, 30, 130, 26, at(WHITE, .5), 5 + i);
        eyes(s.x - 2 + (on ? Math.sin(time() * 9) * .8 : 0), 34, 76, i);
        restore();
        line(x + 92, 0, x + 106, 70, INKY, 4);
        if (on) box(x + 104, 56, 128 * left[i], 5, BLOOD);
        restore();
        para(x, 5, 248, 58, 14); stroke(WHITE, on ? 5 : 2.6);
        txt(up(name[i] + (partners && i == 2 ? " (eşin)" : "")), s.x + 60, s.y, 20, on ? INKY : WHITE, LEFT, FAT, 104);
        double w = txt(tas(count[i]), s.x + 63, s.y + 19, 15.5, on ? INKY : WHITE, LEFT, COND);
        if (opened[i]) txt("AÇTI!", s.x + 70 + w, s.y + 19, 15.5, on ? 0xFFA10F4E : SUN, LEFT, COND);
    }

    @Override void me() {
        At s = seat[0];
        boolean ready = gauge >= bar;
        // waves of breath, stronger with every point
        double power = gauge < 0 ? mine() ? .5 : 0 : cl(gauge / (double) bar);
        if (power > 0) for (int k = 0; k < 4; k++) {
            double q = still ? (k + 1) / 5. : (now * (.35 + .5 * power) + k * .25) % 1;
            circ(s.x + 4, s.y, 28 + 44 * q); stroke(at(ready ? 0xFF0B8F5A : BLOOD, (1 - q) * .75 * power), 3.4 * (1 - q) + 1);
        }
        phantom(s.x + 40, s.y - 4, 31, 0, 0);
        person(s.x - 6, s.y + 6, 32, 0, INKY, 0xFFFFE9A8);
        if (mine() && left[0] < 1) ring(s.x - 6, s.y + 6, 36, left[0], left[0] < .2 ? BLOOD : TEAL, 5, INKY);
        if (gauge >= 0) {
            jt(Integer.toString(gauge), 70, s.y + 88, 44, ready ? 0xFF3DF09A : WHITE);
            jt("/ " + bar, 74, s.y + 113, 18, WHITE);
        } else {
            jt(count[0] + " TAŞ", 70, s.y + 84, 28, WHITE);
            if (opened[0]) jt("AÇTIN!", 72, s.y + 110, 19, SUN);
        }
    }

    @Override void status(String s) {
        double max = room - 40, w = twoWidth(s, 18, COND, max);
        box(154, 311, w + 40, 34, INKY);
        box(149, 306, w + 40, 34, INKY);
        box(152, 309, w + 34, 28, CREAM);
        box(152, 309, 6, 28, PINK);
        two(s, 168, 329.5, 18, INKY, COND, max);
    }

    @Override double btnW(String s, boolean main) { return wid(up(s), 20, COND) + 42; }
    @Override void btn(String s, double x, double y, double w, double h, boolean main, boolean hit) {
        save();
        if (hit) move(4, 4); else { para(x + 5, y + 6, w, h, 10); fill(INKY); }
        para(x, y, w, h, 10);
        if (main) fill(lg(y, y + h, 0xFFFFF07A, 0xFFFFB400)); else fill(WHITE);
        hatch(x + w - 7, y + h - 4, -12, -2, 5, -1.3, -h * .1, 1.2, at(main ? BLOOD : PINK, .8));
        para(x, y, w, h, 10); stroke(INKY, 3.4);
        txt(up(s), x + w / 2, y + h / 2 + 7, 20, INKY, MID, COND, w - 26);
        restore();
    }

    @Override void mark(int o, double x, double y, double w, double h) {
        slab(x - 7, y - 4, w + 13, h + 9, 4, PAL[o][3], 2.6);
        star(x - 5, y - 2, 8); fill(PAL[o][5]); stroke(INKY, 2);
    }

    @Override void sortKey(int i, boolean hit) {
        At s = sort[i];
        double x = s.x + s.w / 2, y = s.y + s.h / 2, d = hit ? 4 : 0;
        save();
        if (hit) move(4, 4); else { panShape(s.x + 6, s.y + 6, s.w - 12, s.h - 4, i == 1 ? -10 : 10); fill(INKY); }
        panShape(s.x, s.y, s.w - 12, s.h - 4, i == 1 ? -10 : 10); fill(i == 1 ? TEAL : SUN);
        save();
        clip();
        rush(x, y - 10, 34, 110, 30, at(WHITE, .85), 3 + i);
        if (i == 0) for (int k = 2; k >= 0; k--) { save(); ga *= 1 - k * .3; fist(x + 4 - k * 23 + 20, y - 14 + k * 2, 39 - k * 5, -.12, PAL[0][4], SUN); restore(); }
        else for (int e = -1; e < 2; e += 2) fist(x + e * 23, y - 14, 40, e * .16, PAL[1][4], PAL[1][5]);
        restore();
        panShape(s.x, s.y, s.w - 12, s.h - 4, i == 1 ? -10 : 10); stroke(WHITE, 3);
        jt(i == 1 ? "ÇİFT" : "SERİ", x - 2, y + 34, 29, WHITE, MID, -.06, 0, .26, FAT, 0);
        restore();
    }

    @Override void sign(double x, double y, double w, double h, int col, double a) {
        box(x - 4 + 5, y + 6, w + 8, h, at(INKY, a));
        rr(x - 4, y, w + 8, h, 0); fill(at(col, a)); stroke(at(WHITE, a), 3);
    }
    @Override Typeface signFace() { return COND; }

    private void cry(String s, double n, int[] c, double... v) {
        for (int i = 0; i * 4 < v.length; i++) {
            double k = cl((n - i * .08) / .12), a = cl((1.5 - n) * 4);
            if (k <= 0 || a <= 0) continue;
            save();
            ga *= a;
            jt(s, v[i * 4] + Math.sin(time() * 40 + i) * 2, v[i * 4 + 1], v[i * 4 + 2] * (1.6 - .6 * k), c[i % c.length], MID, v[i * 4 + 3], WHITE, .22, FAT, 0);
            restore();
        }
    }

    @Override void front() {
        double n = now - noteAt;
        if (n < 0 || n > 1.55) return;
        if (deed.equals("ek")) barrage(n);
        else if (deed.equals("ac")) showdown(n);
        else if (deed.equals("at") && n < .7) {
            double k = cl(n / .1), a = cl((.7 - n) * 5);
            save();
            ga *= a;
            rush(at.x, at.y, 46, 46 + 80 * k, 26, WHITE, 9);
            jt("DORA!", at.x - 74, at.y - 62, 40 * (1.5 - .5 * k), SUN, MID, -.2, BLOOD, .22, FAT, 0);
            restore();
        }
    }

    /** Tiles were added: a rain of fists. */
    private void barrage(double n) {
        double a = cl((1.5 - n) * 5) * (still ? 1 : cl(n / .08));
        save();
        ga *= a;
        g.clipRect(x0 - 2, 74, x1 + 2, 346);
        all(rgba(20, 8, 32, .4));
        rush(980, 150, 60, 1500, 60, at(SUN, .75), still ? 4 : 4 + (int) (now * 14) % 5);
        phantom(1010, 214, 112, 0, 2);
        Rnd r = new Rnd(77);
        for (int i = 0; i < 26; i++) {
            double tx = 180 + r.n() * 640, ty = 110 + r.n() * 200, rot = (r.n() - .5) * .5, z = 58 + r.n() * 46, at = i * .046, k = still ? 1 : cl((n - at) / .13), f = still ? i % 4 == 0 ? 1 : 0 : cl(1 - (n - at - .13) / .16);
            if (k <= 0 || f <= 0) continue;
            save();
            ga *= f;
            double x = mix(860, tx, k), y = mix(190, ty, k);
            hatch(x + z * .5, y - z * .3, 150 * k, -(ty - 190) * .3, 5, 0, z * .16, 3, WHITE);
            if (k >= 1) rush(x, y, z * .5, z * (1.1 + .5 * (1 - f)), 16, SUN, 11 + i);
            fist(x, y, z * (.6 + .4 * k), rot, PAL[0][4], SUN);
            restore();
        }
        restore();
        cry("ORA", n, new int[]{SUN, WHITE, PINK}, 300, 160, 64, -.2, 540, 128, 86, .1, 420, 270, 76, .12, 700, 292, 100, -.12, 190, 300, 54, .16);
    }

    /** The hand is opened: two panels crash into the page. */
    private void showdown(double n) {
        double k = still ? 1 : out(n / .22), z = still ? 1 : cl((1.55 - n) / .18), far = (1 - k) * 1500 + (1 - z) * 1500;
        save();
        all(rgba(20, 8, 32, .5 * k * z));
        save();
        move(-far, 0);
        poly(x0 - 40, 78, x1 + 60, 40, x1 + 20, 176, x0 - 60, 230); stroke(WHITE, 18); fill(lgx(0, 60, W, 200, SUN, 0xFFFF7A2A));
        save();
        clip();
        rush(360, 140, 130, 1300, 60, at(BLOOD, .55), 21);
        eyes(360 + n * 16, 140, 300, 0);
        restore();
        poly(x0 - 40, 78, x1 + 60, 40, x1 + 20, 176, x0 - 60, 230); stroke(INKY, 8);
        restore();
        save();
        move(far, 0);
        poly(x0 - 60, 248, x1 + 20, 194, x1 + 60, 342, x0 - 40, 372); stroke(WHITE, 18); fill(lgx(0, 200, W, 360, PAL[0][3], 0xFF2A0D62));
        save();
        clip();
        rush(860, 290, 120, 1300, 60, at(PINK, .7), 22);
        phantom(900 - n * 16, 372, 122, 0, 2);
        restore();
        poly(x0 - 60, 248, x1 + 20, 194, x1 + 60, 342, x0 - 40, 372); stroke(INKY, 8);
        jt("ELİMİ AÇIYORUM!", 60, 330, 72, WHITE, LEFT, -.045, PINK, .2, FAT, 560);
        restore();
        restore();
    }

    // ------------------------------------------------------------------ the screens

    @Override void page() { all(lg(0, H, 0xFF6A25B8, 0xFF240A56)); allPath(); tone(.8); }

    @Override void startKey(String s, double x, double y, double w, double h, Runnable act) { arrow(x - 14, y - 12, w + 28, h + 22, s, null, act); }

    @Override void menu(double t) {
        sky(0, y0 - 2, y1 + 2, "m");
        part(en(0, t), 0, 160, () -> { flame(330, 330, 150, 215, PAL[0][5]); phantom(352, 322, 124, 0, 0); });
        part(en(1, t), -160, 0, () -> hero(168, 300, 98, 0));
        rumble(0xFFE3C6FF, 512, 176, 54, .15, 540, 246, 40, -.1, 34, 196, 42, -.2, 508, 402, 34, .1);
        part(en(0, t), 0, -90, () -> {
            jt("OKEY’NİN", 40, 42, 28, WHITE, LEFT, -.03, 0, .26, FAT, 0);
            jt("TUHAF MACERASI", 32, 122, 74, SUN, LEFT, -.03, PINK, .2, FAT, 500);
        });
        for (int i = 0; i < games.length; i++) {
            Item o = games[i];
            int k = i;
            part(en(i + 1, t, .1), 200, 0, () -> {
                double x = 576 - k * 10, y = 16 + k * 108, w = 590 + k * 10;
                boolean hit = key(o.name, x + 10, y, w, 98, o.act);
                int[] c = PAL[new int[]{2, 1, 3}[k]];
                pan(x, y, w, 96, k % 2 == 0 ? 22 : -22, c[0], c[1], hit, at(WHITE, .5), () -> {
                    String[] big = {"14", "101", "2+2"};
                    jt(big[k], x + 100, y + 78, 78, WHITE, MID, -.05, c[3], .16, FAT, 140);
                    jt(up(o.name), x + 206, y + 50, 34, SUN, LEFT, 230);
                    box(x + 202, y + 61, wid(o.about, 17, COND) + 18, 24, INKY);
                    txt(o.about, x + 211, y + 79, 17, WHITE, LEFT, COND);
                    if (k < 2) fan(k == 0 ? KLASIK : SERI, x + w - 96, y + 50, 46, 1, hit ? 1 : 0);
                    else for (int q = 0; q < 2; q++) { save(); panShape(x + w - 176 + q * 82, y + 10, 74, 76, 8); stroke(WHITE, 5); fill(PAL[q * 2][0]); clip(); eyes(x + w - 134 + q * 82, y + 48, 82, q * 2); restore(); }
                });
            });
        }
        for (int i = 0; i < 2; i++) {
            Item o = i == 0 ? daily : cup;
            int k = i;
            part(en(4 + i, t, .1), 60, 80, () -> {
                double x = 556 + k * 314, w = 298;
                boolean hit = key(o.name, x, 342, w + 14, 94, o.act);
                pan(x, 342, w, 92, 16, k == 0 ? 0xFF35C7F0 : BLOOD, k == 0 ? 0xFF24308F : 0xFF5C0B3A, hit, at(k == 0 ? WHITE : SUN, .4), () -> {
                    if (k == 1) trophy(x + 66, 384, 78); else jt(DD, x + 66, 412, 74, WHITE, MID, -.06, INKY, .16, FAT, 90);
                    jt(up(o.name), x + 126, 388, 31, SUN, LEFT, 164);
                    txt(o.about, x + 126, 412, 16.5, WHITE, LEFT, COND, 164);
                });
            });
        }
        part(en(3, t), -200, 0, () -> arrow(16, 436, 500, 92, main().name, main().about, main().act));
        for (int i = 0; i < small.length; i++) {
            int k = i;
            part(en(6 + i, t), 0, 60, () -> slabKey(538 + k * 162, 456, 154, 52, small[k], SLABS[k % 4], 20));
        }
        footer(1190, y1 > 560 ? y1 - 10 : 531, RIGHT, WHITE);
    }

    // the page of data

    private static final String[] SKILL = {"Güç", "Hız", "Menzil", "Sabır", "İsabet", "Gelişim"}, GRADE = {"E", "D", "C", "B", "A"};

    private void hex(double x, double y, double r, double[] v) {
        p.rewind();
        for (int i = 0; i < 6; i++) {
            double d = v == null ? r : r * (v[i] + 1) / 5, a = i * Math.PI / 3;
            if (i == 0) m(x + Math.sin(a) * d, y - Math.cos(a) * d); else l(x + Math.sin(a) * d, y - Math.cos(a) * d);
        }
        p.close();
    }

    private void radar(double x, double y, double r, double[] v) {
        circ(x, y, r * 1.6); fill(CREAM); stroke(INKY, 4);
        circ(x, y, r * 1.53); stroke(INKY, 1.2);
        for (int k = 1; k < 6; k++) { hex(x, y, r * k / 5, null); stroke(at(INKY, .6), 1.1); }
        for (int i = 0; i < 6; i++) line(x, y, x + Math.sin(i * Math.PI / 3) * r, y - Math.cos(i * Math.PI / 3) * r, INKY, 1.3);
        hex(x, y, r, v); fill(at(PINK, .75)); stroke(INKY, 2.8);
        for (int i = 0; i < 6; i++) {
            double a = x + Math.sin(i * Math.PI / 3) * r * (i % 3 == 0 ? 1.21 : 1.13), b = y - Math.cos(i * Math.PI / 3) * r * (i % 3 == 0 ? 1.21 : 1.13);
            txt(GRADE[(int) Math.round(cl(v[i] / 4) * 4)], a, b + 2, r * .27, BLOOD, MID, FAT);
            txt(SKILL[i], a, b + r * .19, r * .2, INKY, MID, COND);
        }
    }

    private void zip(double x, double y, double w, double k, boolean on) {
        double at = x + 16 + (w - 32) * k;
        rr(x, y - 13, w, 26, 6); fill(INKY);
        p.rewind(); m(x + 4, y - 10); l(at, y); l(x + 4, y + 10); p.close(); fill(PINK);
        for (int i = 0; i < w / 6 - 1; i++) {
            double xx = x + 4 + i * 6, o = xx < at ? 9 * (1 - (xx - x) / Math.max(1, at - x)) : 0;
            box(xx, y - o - (i % 2 == 0 ? 3.6 : 0), 4, 3.6, 0xFFE8C14A);
            if (o > 1) box(xx, y + o - (i % 2 == 0 ? 3.6 : 0), 4, 3.6, 0xFFE8C14A);
        }
        rr(at - 10, y - 16, 20, 32, 5); fill(lg(y - 16, y + 16, 0xFFFFF07A, 0xFFD99A12)); stroke(INKY, 3);
        circ(at, y + 6, 3.6); fill(INKY);
    }

    @Override void lab(String s, double x, double y, double max) { txt(up(s), x, y, 19.5, INKY, LEFT, COND, max); }
    @Override void sub(String s, double x, double y, double max) { txt(s, x, y, 16, PLUM, LEFT, COND, max); }
    @Override void track(double x, double y, double w, int n, double k) {
        box(x, y + 17, w, 3, at(INKY, .25));
        para(x + k * w / n + 4, y - 14, w / n, 36, 8); fill(INKY);
        para(x + k * w / n, y - 19, w / n, 36, 8); fill(PINK); stroke(INKY, 3);
    }
    @Override void opt(String s, double x, double y, double w, boolean on, boolean hit, double k) { txt(up(s), x, y + 6, 18.5, on ? WHITE : hit ? PINK : INKY, MID, COND, w - 18); }
    @Override void tog(double x, double y, double k, boolean on) { zip(x, y, 66, k, on); }

    @Override void settings(double t) {
        sky(1, y0 - 2, y1 + 2, "m");
        // what can be set on the open page is what the phantom can do
        double[] v = new double[6];
        List<Row> list = tabs.get(tab).rows;
        for (int i = 0; i < 6; i++) {
            Row r = i < list.size() ? list.get(i) : null;
            double q = r == null || r.kind == Row.NAME ? 3 : r.kind == Row.FACE ? 4 : r.kind == Row.TOGGLE ? 1 + 3 * r.get.getAsInt() : 4. * r.get.getAsInt() / Math.max(1, r.opts.length - 1);
            v[i] = an("rd" + i, q);
        }
        part(en(0, t), -160, 0, () -> pan(18, 18, 316, 504, 0, SUN, 0xFFFF5A3C, false, at(WHITE, .55), () -> {
            flame(176, 210, 120, 170, PINK);
            phantom(176, 186, 116, 0, 1);
            box(18, 300, 330, 44, INKY);
            jt("『SAHTE OKEY』", 176, 333, 30, SUN, MID, 0, 0, .1, FAT, 290);
            radar(176, 432, 53, v);
        }));
        rumble(WHITE, 44, 88, 42, -.2, 308, 104, 50, .2, 306, 250, 34, .1);
        part(en(1, t), 140, 0, () -> pan(356, 88, 824, 434, 0, 0xFFFFFCF2, 0xFFFFEFC8, false, 0, null));
        boolean b = key("Geri", 354, 18, 62, 56, onBack);
        para(356, 22, 58, 50, 9); fill(b ? WHITE : SUN); stroke(INKY, 4);
        ico("back", 384, 47, 28, INKY, 4.4);
        jt("AYARLAR", 432, 66, 46, WHITE, LEFT, -.02, PINK, .2, FAT, 0);
        for (int i = 0; i < tabs.size(); i++) {
            Tab q = tabs.get(i);
            int k = i;
            boolean on = tab == i;
            double x = 634 + i * 137, y = on ? 24 : 34;
            boolean hit = key(q.name, x, 20, 132, 62, () -> pick(k));
            para(x, y, 134, on ? 66 : 54, 9); fill(on ? PINK : hit ? 0xFF7B46D8 : INKY); stroke(on ? INKY : WHITE, 3);
            ico(q.icon, x + 28, y + 28, 22, on ? WHITE : SUN, 2.8);
            txt(up(q.name), x + 45, y + 35, 19, WHITE, LEFT, COND, 78);
        }
        rows(list, 386, 100, 762, 408, 236, t - .1, 78);
    }

    // time stands still

    private void dial(double x, double y, double r) {
        double n = time();
        for (int i = 0; i < 3; i++) { circ(x, y, r * (1 - i * .035)); stroke(at(SUN, i == 1 ? .4 : .95), i == 1 ? 2 : 5); }
        for (int i = 0; i < 60; i++) {
            double a = i * Math.PI / 30, k = i % 5 != 0 ? .89 : .84;
            line(x + Math.cos(a) * r * .925, y + Math.sin(a) * r * .925, x + Math.cos(a) * r * k, y + Math.sin(a) * r * k, SUN, i % 5 != 0 ? 1.6 : 6);
        }
        String[] h = {"XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"};
        for (int i = 0; i < 12; i++) { double a = i * Math.PI / 6; txt(h[i], x + Math.sin(a) * r * .73, y - Math.cos(a) * r * .73 + r * .05, r * .15, SUN, MID, SERIF); }
        // the hands strain and cannot move
        double[] a = {-.95, .62, 2.35 + Math.sin(n * 31) * .014}, len = {.42, .62, .8}, w = {13, 9, 4};
        for (int i = 0; i < 3; i++) line(x, y, x + Math.sin(a[i]) * r * len[i], y - Math.cos(a[i]) * r * len[i], i == 2 ? PINK : WHITE, w[i]);
    }

    @Override void pause(double t) {
        double k = come(t, .7);
        blurred(0, true);
        all(rgba(70, 30, 150, .55));
        if (k < 1) { circ(250, 270, k * 1300); stroke(white(1 - k), 90 * (1 - k)); circ(250, 270, k * 900); stroke(at(PINK, 1 - k), 40 * (1 - k)); }
        rush(250, 280, 300, 1500, 70, at(INKY, .35), 14);
        double z = still ? 1 : .4 + .6 * out(t / .4);
        save();
        move(250, 276); zoom(z, z); turn((1 - z) * -2);
        dial(0, 0, 244);
        restore();
        part(en(1, t), 0, 200, () -> phantom(250, 366, 138, 0, 1));
        // tiles that hang in the air
        Object[] f = {"7", 0, 70, 96, -24, "11", 2, 432, 74, 16, "3", 3, 36, 300, 34, "13", 1, 478, 250, -14, "8", 0, 66, 474, 12, "5", 2, 440, 452, -30};
        for (int i = 0; i * 5 < f.length; i++) {
            int o = i * 5, e = i;
            part(en(i, t, .05), ((Integer) f[o + 2] - 250) * -.6, ((Integer) f[o + 3] - 270) * -.6, () -> {
                double x = (Integer) f[o + 2], y = (Integer) f[o + 3];
                hatch(x + (x - 250) * .12, y + (y - 270) * .12, (x - 250) * .3, (y - 270) * .3, 3, 9, 5, 2.4, at(WHITE, .7));
                tile(x, y, 46, (String) f[o], (Integer) f[o + 1], (Integer) f[o + 4] + Math.sin(time() * 24 + e) * .5, 1);
            });
        }
        rumble(WHITE, 150, 60, 50, -.2, 350, 56, 40, .2, 130, 520, 40, .12);
        boolean own = title.equals("Oyun durdu");
        part(en(1, t), 120, 0, () -> {
            jt(own ? "ZAMAN DURDU!" : up(title), 522, 86, 72, SUN, LEFT, -.02, PINK, .2, FAT, 600);
            int sec = still ? 1 : Math.max(1, (int) t);
            String s = own ? sec + (sec < 10 ? " saniye geçti… " : " saniye geçti! ") : "";
            box(524, 104, wid(s + line(), 18, COND) + 24, 28, INKY);
            txt(s + line(), 536, 124, 18, WHITE, LEFT, COND, 620);
        });
        part(en(2, t), 160, 0, () -> {
            Item o = items.get(0);
            boolean hit = key(o.name, 520, 146, 650, 78, o.act);
            save();
            if (hit) move(4, 4); else { para(527, 154, 650, 78, 16); fill(INKY); }
            para(520, 146, 650, 78, 16); stroke(WHITE, 10); fill(lg(146, 224, 0xFFFFF07A, 0xFFFFA800));
            save(); clip(); rush(1080, 185, 40, 600, 40, at(BLOOD, .45), 6); fist(1092, 186, 74, -.1, PAL[0][4], SUN); restore();
            para(520, 146, 650, 78, 16); stroke(INKY, 5);
            txt(up(o.name), 566, 194, 40, INKY, LEFT, FAT);
            if (own) txt("ve zaman yeniden akar", 568, 214, 16, 0xFF7A1030, LEFT, COND);
            restore();
        });
        for (int i = 1; i < items.size(); i++) {
            int j = i - 1;
            part(en(3 + j, t), 120, 0, () -> slabKey(522 + j % 2 * 332, 242 + j / 2 * 62, 318, 52, items.get(j + 1), SLABS[j % 4], 21));
        }
        part(en(6, t), 0, 90, () -> {
            pan(522, 370, 650, 152, 0, 0xFFFFFCF2, 0xFFFFEFC8, false, 0, null);
            rows(audio, 546, 374, 604, 144, 180, t - .4, 48);
        });
    }

    /** One player's line on the last page. */
    private void result(int i, int s, boolean win, double x, double y, double w, double h) {
        int[] c = PAL[s];
        para(x + 6, y + 7, w, h, 12); fill(INKY);
        para(x, y, w, h, 12); stroke(WHITE, 9); fill(win ? lg(y, y + h, 0xFFFFF07A, 0xFFFFB400) : lg(y, y + h, c[3], Look.mix(c[3], INKY, .5f)));
        save();
        para(x, y, w, h, 12); clip();
        poly(x + 62, y, x + 176, y, x + 190, y + h, x + 74, y + h); fill(win ? PINK : c[0]);
        save();
        clip();
        rush(x + 126, y + h / 2, 30, 130, 24, at(WHITE, .5), 5 + s);
        eyes(x + 126, y + h / 2, h * 1.35, s);
        restore();
        poly(x + 62, y, x + 176, y, x + 190, y + h, x + 74, y + h); stroke(INKY, 4);
        restore();
        para(x, y, w, h, 12); stroke(INKY, 4.4);
        int ink = win ? INKY : WHITE;
        jt(Integer.toString(i + 1), x + 38, y + h * .5 + 16, 42, win ? PINK : WHITE);
        txt(up(name[s]), x + 206, y + h * .5 + 11, 30, ink, LEFT, FAT, 190);
        if (!res.table) txt("bu el " + res.delta[s], x + w - 168, y + h * .5 + 7, 19, ink, RIGHT, COND);
        txt(res.total[s], x + w - 32, y + h * .5 + 13, 36, ink, RIGHT, FAT);
    }

    @Override void end(double t) {
        int who = best();
        blurred(0, true);
        // the picture freezes and turns brown
        all(rgba(140, 78, 18, .5));
        allPath(); tone(.6);
        rays(230, 250, 34, time() * .03, at(SUN, .22), 1500);
        if (who >= 0) {
            flame(300, 300, 150, 230, PAL[who][5]);
            part(en(0, t), 0, 200, () -> phantom(318, 268, 146, who, res.mine ? 0 : 1));
            part(en(1, t), -200, 0, () -> hero(140, 268, 98, who));
            part(en(3, t), 0, -60, () -> jt(prize(), 128, 122, 84, WHITE, MID, -.08, PINK, .2, FAT, 190));
        } else part(en(1, t), 0, 120, () -> { dial(230, 250, 190); jt("?", 230, 310, 170, WHITE, MID, .1, PINK, .16, FAT, 0); });
        rumble(CREAM, 430, 80, 58, .2, 448, 180, 40, .15);
        part(en(1, t), 0, -70, () -> {
            jt(up(res.head), 480, 72, 60, SUN, LEFT, -.018, PINK, .2, FAT, 650);
            two(res.detail.isEmpty() ? where() : where() + " · " + res.detail, 484, 101, 17, WHITE, COND, 680);
        });
        double step = strip() ? 66 : 80, h = strip() ? 56 : 68;
        for (int i = 0; i < 4; i++) {
            int k = i, s = res.order[i];
            part(en(2 + i, t, .09), 200, 0, () -> result(k, s, s == who, 476 + k * 5, 120 + k * step, 700 - k * 5, h));
        }
        if (strip()) part(en(6, t), 0, 20, () -> strip(490, 1170, 414, 35));
        boolean one = res.home == null, three = res.more != null;
        shareKey(1160, 38);
        if (!bare) part(en(6, t), -220, 0, () -> arrow(16, 432, one ? 620 : 470, 94, res.next.name, res.mine ? "devam edecek…" : null, res.next.act));
        if (!one && !bare) part(en(7, t), 140, 0, () -> {
            slabKey(516, 454, three ? 318 : 650, 58, res.home, SLABS[3], 23);
            if (three) slabKey(850, 454, 318, 58, res.more, SLABS[1], 23);
        });
        if (res.mine) confetti(250, 150, t - .3, SUN, PINK, TEAL, WHITE);
        medals(t, 236, 384, 440);
    }
}
