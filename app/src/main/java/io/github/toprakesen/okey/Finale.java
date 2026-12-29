package io.github.toprakesen.okey;

import android.graphics.RectF;

import io.github.toprakesen.okey.game.Jokers;
import io.github.toprakesen.okey.game.Tile;

/** The last tile of a hand comes down, in every theme in its own way. */
final class Finale {
    /** Seconds until the tile hits the table (and is heard), and until all is over. */
    static final double HIT = .34, LONG = 1.25;
    private static final double TAU = Math.PI * 2;

    private final Skin s;
    final Tile tile;
    private final Jokers jokers;
    /** Where it comes from and where it goes: middle and width. */
    private final double x0, y0, w0, x1, y1, w1;
    private final RectF r = new RectF();

    Finale(Skin s, Tile tile, Jokers jokers, double x0, double y0, double w0, double x1, double y1, double w1) {
        this.s = s; this.tile = tile; this.jokers = jokers;
        this.x0 = x0; this.y0 = y0; this.w0 = w0; this.x1 = x1; this.y1 = y1; this.w1 = w1;
    }

    /** How far the table shakes. */
    double shake(double t) {
        double u = t - HIT, z = s.id == Skin.TUHAF ? 9 : s.id == Skin.KAHVE || s.id == Skin.MASKE ? 5 : 0;
        return s.still || u < 0 || u > .3 ? 0 : z * (1 - u / .3) * Math.sin(u * 95);
    }

    private void stone(double x, double y, double w, double rot, double flip) {
        s.save();
        s.move(x, y);
        s.turn(rot);
        s.zoom(flip, 1);
        r.set((float) (-w / 2), (float) (-w * .68), (float) (w / 2), (float) (w * .68));
        s.art.face(s.g, r, tile, jokers, jokers.isWild(tile), false, 1f);
        s.restore();
    }

    /** A word beside the tile, on the side where there is room. */
    private double beside(double d) { return x1 < Ink.W / 2. ? x1 + d : x1 - d; }

    void draw(double t) {
        double k = Ink.cl(t / HIT), u = Math.max(0, t - HIT), left = Ink.cl((LONG - t) / .3);
        boolean down = t >= HIT;
        if (s.still) { double e = Ink.out(k); stone(Ink.mix(x0, x1, e), Ink.mix(y0, y1, e), Ink.mix(w0, w1, e), 0, 1); return; }
        switch (s.id) {
            case Skin.KECE: lamp(k, u, left, down); break;
            case Skin.OTAG: arrow(k, u, left, down); break;
            case Skin.CINI: tulips(k, u, left, down); break;
            case Skin.SERIT: frame(k, u, left, down); break;
            case Skin.TUHAF: fists(t, u, left, down); break;
            case Skin.MASKE: cuts(k, u, left, down); break;
            case Skin.ROBOT: beam(k, u, left, down); break;
            default: slap(k, u, left, down);
        }
    }

    /** Kahvehane: lifted high and slapped on the wood, dust and all. */
    private void slap(double k, double u, double left, boolean down) {
        if (!down) {
            double e = k * k, up = Math.sin(Math.PI * Math.min(1, k * 1.05));
            s.oval(Ink.mix(x0, x1, e), Ink.mix(y0, y1, e) + 14 + 40 * up, w1 * .6, w1 * .3); s.fill(Ink.black(.3));
            stone(Ink.mix(x0, x1, e), Ink.mix(y0, y1, e) - 90 * up, Ink.mix(w0, w1, e) * (1 + 1.3 * up), -.5 * up, 1);
            return;
        }
        double e = Ink.out(u / .55), a = Ink.cl(1 - u / .6);
        for (int i = 0; i < 2; i++) { s.circ(x1, y1, w1 * (.6 + (1.3 + i * .5) * e)); s.stroke(Ink.rgba(255, 236, 200, .55 * a), 5 * a + .5); }
        Ink.Rnd n = new Ink.Rnd(31);
        for (int i = 0; i < 22; i++) {
            double g = i * TAU / 22 + n.n() * .3, d = w1 * (.7 + (1 + n.n() * 1.2) * e), z = 2 + n.n() * 5;
            s.dot(x1 + Math.cos(g) * d, y1 + Math.sin(g) * d * .8 + 26 * u, z * a, i % 3 == 0 ? 0xFFF1DFB4 : 0xFFB98A55);
        }
        for (int i = 0; i < 12; i++) {
            double g = i * TAU / 12 + .13, d = w1 * (.95 + .9 * e);
            s.line(x1 + Math.cos(g) * d, y1 + Math.sin(g) * d, x1 + Math.cos(g) * (d + 24 * a), y1 + Math.sin(g) * (d + 24 * a), Ink.rgba(255, 246, 220, .9 * a), 3.4);
        }
        stone(x1, y1 - 9 * Math.abs(Math.sin(u * 15)) * Math.exp(-7 * u), w1, .07 * Math.exp(-6 * u) * Math.cos(u * 30), 1);
        s.save();
        s.ga *= left;
        double z = 40 * (1 + .5 * Math.exp(-14 * u));
        s.outline("Şak!", beside(88), y1 - 40, z, 0xFF2D1A05, Ink.MID, Ink.HAND, 7);
        s.txt("Şak!", beside(88), y1 - 40, z, 0xFFFFE9B8, Ink.MID, Ink.HAND);
        s.restore();
    }

    /** Keçe: glides in with a trail of light and lies down softly. */
    private void lamp(double k, double u, double left, boolean down) {
        for (int i = 9; i >= 0; i--) {
            double q = Ink.cl(k - i * .045), e = Ink.io(q), a = (1 - i / 10.) * (down ? Ink.cl(1 - u / .25) : 1);
            if (a > 0) s.dot(Ink.mix(x0, x1, e), Ink.mix(y0, y1, e) - 60 * Math.sin(Math.PI * e), w1 * .3 * (1 - i * .07), Ink.rgba(255, 206, 110, .22 * a));
        }
        if (down) {
            double a = left * Ink.cl(u / .08);
            s.circ(x1, y1, w1 * 3); s.fill(s.rg(x1, y1, 4, w1 * 3, Ink.rgba(255, 214, 128, .5 * a), Ink.rgba(255, 190, 90, 0)));
            for (int i = 0; i < 3; i++) {
                double e = Ink.out((u - i * .1) / .8);
                if (u > i * .1) { s.circ(x1, y1, w1 * (.7 + 1.5 * e)); s.stroke(Ink.rgba(244, 200, 114, .9 * (1 - e)), 2.6); }
            }
            Ink.Rnd n = new Ink.Rnd(12);
            for (int i = 0; i < 14; i++) {
                double g = i * TAU / 14 + n.n() * .4, d = w1 * (.8 + (.5 + n.n()) * Ink.out(u / .9)), z = (4 + n.n() * 6) * Math.sin(Math.PI * Ink.cl(u / .9 + .1));
                s.star(x1 + Math.cos(g) * d, y1 + Math.sin(g) * d, Math.max(0, z), .22, 0, 4); s.fill(0xFFFFE3A0);
            }
        }
        double e = Ink.io(k);
        stone(Ink.mix(x0, x1, e), Ink.mix(y0, y1, e) - 60 * Math.sin(Math.PI * e), Ink.mix(w0, w1, e) * (1 + .5 * Math.sin(Math.PI * e)), 0, 1);
    }

    /** Otağ: an arrow brings it and stands trembling in the table. */
    private void arrow(double k, double u, double left, boolean down) {
        double e = k * k * .4 + k * .6, dx = x1 - x0, dy = y1 - y0 - 1, n = Math.max(1, Math.hypot(dx, dy)), ax = dx / n, ay = dy / n;
        double x = Ink.mix(x0, x1, e), y = Ink.mix(y0, y1, e) - 46 * Math.sin(Math.PI * e), g = Math.atan2(ay, ax) + (down ? 0 : -.35 * Math.cos(Math.PI * e));
        if (down) {
            double o = Ink.out(u / .6), a = Ink.cl(1 - u / .75);
            Ink.Rnd q = new Ink.Rnd(5);
            int[] c = {0xFFA62B1F, 0xFFE0A02F, 0xFF1F8F8A, 0xFFF2E6C9};
            for (int i = 0; i < 26; i++) { // threads of the kilim fly up as little squares
                double h = q.n() * TAU, d = w1 * (.6 + (.7 + 1.5 * q.n()) * o), z = 5 + q.n() * 6;
                s.save();
                s.ga *= a;
                s.box(Math.round((x1 + Math.cos(h) * d) / 4) * 4, Math.round((y1 + Math.sin(h) * d + 60 * u * u) / 4) * 4, z, z, c[i % 4]);
                s.restore();
            }
            for (int i = 0; i < 2; i++) { double d = w1 * (.9 + (1 + i * .5) * o); s.poly(x1, y1 - d, x1 + d, y1, x1, y1 + d, x1 - d, y1); s.stroke(Ink.at(i == 0 ? 0xFFE0A02F : 0xFFA62B1F, a), 5 * a + 1); }
        }
        stone(x, y, Ink.mix(w0, w1, e), down ? .05 * Math.sin(u * 60) * Math.exp(-7 * u) : 0, 1);
        double tremble = down ? .2 * Math.sin(u * 68) * Math.exp(-5 * u) : 0;
        s.save();
        s.ga *= down ? left : 1;
        s.move(x, y - (down ? w1 * .1 : 0));
        s.turn(g + tremble);
        double tail = -w1 * 2.3, tip = down ? 2 : w1 * .95;
        if (!down) for (int i = -1; i < 2; i++) s.line(tail - 24, i * 9, tail - 90, i * 9, Ink.white(.4), 2);
        s.line(tail, 0, tip, 0, 0xFF2A160C, 7);
        s.line(tail, 0, tip, 0, 0xFFC08A4E, 4);
        if (!down) { s.poly(tip + 18, 0, tip - 4, -9, tip + 1, 0, tip - 4, 9); s.fill(0xFFD9DDE0); s.stroke(0xFF2A160C, 1.5); }
        else s.dot(2, 0, 5, 0xFF2A160C);
        for (int i = 0; i < 3; i++) for (int v = -1; v < 2; v += 2) {
            double f = tail + 2 + i * 11;
            s.poly(f, 0, f - 11, v * 12, f - 1, v * 12, f + 10, 0); s.fill(i == 1 ? 0xFFF2E6C9 : 0xFFA62B1F);
        }
        s.restore();
    }

    /** Çini: tulips open around it. */
    private void tulips(double k, double u, double left, boolean down) {
        if (down) {
            int[] c = {0xFFD23B2A, 0xFF123F8C, 0xFF1B9AA0};
            s.save();
            s.ga *= left;
            s.move(x1, y1);
            double o = Ink.out(u / .5);
            s.circ(0, 0, w1 * 1.75 * o); s.fill(Ink.at(0xFFF7F5EC, .92)); s.stroke(0xFF1B9AA0, 4);
            s.circ(0, 0, w1 * 1.62 * o); s.stroke(0xFF123F8C, 1.6);
            for (int i = 0; i < 12; i++) {
                double q = Ink.out((u - i * .018) / .5);
                if (q <= 0) continue;
                s.save();
                s.turn(i * TAU / 12 + (1 - q) * .9);
                s.move(0, -w1 * .82 * q);
                s.zoom(q, q);
                double z = w1 * (i % 2 == 0 ? .72 : .5);
                s.line(0, 0, 0, -z * .25, 0xFF0F7A55, 3);
                s.p.rewind();
                s.m(0, -z * .15); s.b(-z * .42, -z * .3, -z * .3, -z * .8, -z * .3, -z); s.l(-z * .1, -z * .72); s.l(0, -z * 1.08); s.l(z * .1, -z * .72); s.l(z * .3, -z); s.b(z * .3, -z * .8, z * .42, -z * .3, 0, -z * .15);
                s.p.close();
                s.fill(c[i % 3]);
                s.restore();
            }
            s.restore();
        }
        double e = Ink.out(k), up = Math.sin(Math.PI * k);
        stone(Ink.mix(x0, x1, e), Ink.mix(y0, y1, e) - 50 * up, Ink.mix(w0, w1, e) * (1 + .5 * up), down ? 0 : (1 - k) * -.8, 1);
    }

    /** Şerit: two lines meet and a frame closes. */
    private void frame(double k, double u, double left, boolean down) {
        int c = 0xFFF1C04E;
        double e = Ink.io(k), h = w1 * 1.36, d = (1 - e) * 1300, a = down ? Ink.cl(1 - u / .4) : Ink.cl(k * 3);
        if (a > 0) {
            s.box(s.x0 - 2, y1 - 1.5, x1 - w1 / 2 - 14 - s.x0 - d, 3, Ink.at(c, a));
            s.box(x1 + w1 / 2 + 14 + d, y1 - 1.5, Math.max(0, s.x1 - x1), 3, Ink.at(c, a));
            s.box(x1 - 1.5, s.y0 - 2, 3, y1 - h / 2 - 14 - s.y0 - d * .5, Ink.at(c, a));
        }
        stone(Ink.mix(x0, x1, e), Ink.mix(y0, y1, e), Ink.mix(w0, w1, e), 0, 1);
        double q = down ? 8 + 5 * Math.exp(-9 * u) * Math.cos(u * 30) : 8 + 60 * (1 - e), b = down ? left : k, z = 16;
        for (int i = -1; i < 2; i += 2) for (int v = -1; v < 2; v += 2) {
            double x = x1 + i * (w1 / 2 + q), y = y1 + v * (h / 2 + q);
            s.line(x, y, x - i * z, y, Ink.at(c, b), 4);
            s.line(x, y, x, y - v * z, Ink.at(c, b), 4);
        }
        if (down) { double o = Ink.out(u / .7); s.rr(x1 - w1 / 2 - 8 - 34 * o, y1 - h / 2 - 8 - 34 * o, w1 + 16 + 68 * o, h + 16 + 68 * o, 14); s.stroke(Ink.at(c, .6 * (1 - o)), 2.5); }
    }

    /** Tuhaf: two blows in the air, the third nails it to the table. */
    private void fists(double t, double u, double left, boolean down) {
        SkinTuhaf z = (SkinTuhaf) s;
        double k = Ink.cl(t / .16), e = Ink.out(k), way = x1 < Ink.W / 2. ? 1 : -1;
        if (down) {
            s.save();
            s.ga *= left;
            double q = 1 + .5 * Math.exp(-13 * u);
            z.star(x1, y1, w1 * 2.5 * q, .56, .2, 11); z.fill(0xFFE3203A); z.stroke(0xFF140820, 5);
            z.star(x1, y1, w1 * 1.95 * q, .56, .45, 11); z.fill(0xFFFFD320);
            z.star(x1, y1, w1 * 1.35 * q, .6, .1, 11); z.fill(0xFFFFFFFF);
            z.rush(x1, y1, w1 * 2.2, w1 * (2.8 + 2 * Ink.out(u / .4)), 30, 0xFFFFFFFF, 4 + (int) (t * 16) % 4);
            s.restore();
        }
        double up = down ? 0 : 74 * (1 - Ink.cl((t - .3) / .04)), sx = t < HIT && t > .16 ? Math.sin(t * 160) * 5 : 0;
        stone(Ink.mix(x0, x1, e) + sx, Ink.mix(y0, y1, e) - up * e, w1 * (down ? 1 : Ink.mix(w0 / w1, 1.55, e)), down ? .09 * Math.exp(-6 * u) * Math.sin(u * 50) : -.2 * e, 1);
        for (int i = 0; i < 3; i++) {
            double at = .15 + i * .075, q = Ink.cl((t - at) / .06), f = i == 2 ? Ink.cl(1 - (t - HIT - .1) / .16) : Ink.cl(1 - (t - at - .06) / .08);
            if (q <= 0 || f <= 0) continue;
            double big = w1 * (i == 2 ? 2.3 : 1.5), tx = x1 + way * (i == 0 ? 26 : i == 1 ? 40 : 30), ty = y1 - (i == 2 ? 44 : 96) + (i == 1 ? 34 : 0);
            s.save();
            s.ga *= f;
            z.fist(Ink.mix(tx + way * 260, tx, q), Ink.mix(ty - 170, ty, q), big, way * .5, 0xFF7A3BE0, 0xFFFFD320);
            s.restore();
        }
        if (down) {
            s.save();
            s.ga *= left;
            z.shout("GÜM!", beside(118), y1 - 58, 58 * (1 + .6 * Math.exp(-14 * u)), way * .14);
            s.restore();
        }
    }

    /** Maske: a card spins in, two cuts cross. */
    private void cuts(double k, double u, double left, boolean down) {
        int red = 0xFFE4001B, ink = 0xFF0B0B0D, paper = 0xFFFDFCF8;
        if (down) {
            s.save();
            s.ga *= left;
            double q = 1 + .35 * Math.exp(-12 * u);
            s.star(x1, y1, w1 * 2.5 * q, .5, .15, 9); s.fill(paper);
            s.star(x1, y1, w1 * 2.2 * q, .5, .15, 9); s.fill(ink);
            s.star(x1, y1, w1 * 1.55 * q, .55, .5, 9); s.fill(red);
            s.restore();
        }
        double e = Ink.out(k), flip = Math.cos(k * Math.PI * 4);
        stone(Ink.mix(x0, x1, e), Ink.mix(y0, y1, e) - 40 * Math.sin(Math.PI * k), Ink.mix(w0, w1, e) * (1 + .5 * Math.sin(Math.PI * k)), down ? 0 : (1 - k) * 2.6, down ? 1 : Math.max(.06, Math.abs(flip)));
        if (!down) return;
        for (int i = 0; i < 2; i++) {
            double v = u - i * .09, a = Ink.cl(1 - (v - .12) / .3), q = Ink.out(v / .1);
            if (v <= 0 || a <= 0) continue;
            s.save();
            s.move(x1, y1);
            s.turn(i == 0 ? -.75 : .6);
            double l = 330, h = 13 * a;
            s.poly(-l, 0, -l + 2 * l * q, -h - 4, l * (2 * q - 1), 0, -l + 2 * l * q * .5, h + 4); s.fill(ink);
            s.poly(-l + 12, 0, -l + 2 * l * q - 12, -h, l * (2 * q - 1) - 14, 0, -l + 2 * l * q * .5, h); s.fill(i == 0 ? paper : red);
            s.restore();
        }
    }

    /** Robot: lowered in a beam of light onto a sounding floor. */
    private void beam(double k, double u, double left, boolean down) {
        int[] c = {0xFF2FD3F5, 0xFF3DF09A, 0xFFFFC83D, 0xFFFF5A6A, 0xFFA98BFF};
        double go = Ink.out(Ink.cl(k / .45)), fall = Ink.io(Ink.cl((k - .45) / .55)), top = y1 - 150, h = w1 * 1.36, a = down ? Ink.cl(1 - u / .5) : Ink.cl(k * 3);
        if (a > 0) {
            s.poly(x1 - 10, top - 60, x1 + 10, top - 60, x1 + w1 * .95, y1 + h * .55, x1 - w1 * .95, y1 + h * .55); s.fill(s.lg(top - 60, y1 + h * .55, Ink.at(c[0], .75 * a), Ink.at(c[0], .08 * a)));
            s.poly(x1 - 4, top - 60, x1 + 4, top - 60, x1 + w1 * .5, y1 + h * .55, x1 - w1 * .5, y1 + h * .55); s.fill(s.lg(top - 60, y1 + h * .55, Ink.white(.6 * a), Ink.white(0)));
        }
        if (down) {
            for (int i = 0; i < 5; i++) {
                double v = u - i * .07, o = Ink.out(v / .7);
                if (v <= 0) continue;
                double d = 8 + 78 * o;
                s.rr(x1 - w1 / 2 - d, y1 - h / 2 - d, w1 + 2 * d, h + 2 * d, 10 + d * .4); s.stroke(Ink.at(c[i], (1 - o) * .95), 4.5);
            }
            for (int i = 0; i < 11; i++) { // the level of the sound
                double q = Math.abs(Math.sin(u * 17 + i * 1.9)) * Math.exp(-1.6 * u);
                int n = 1 + (int) (q * 6);
                for (int v = 0; v < n; v++) s.box(x1 + (i - 5) * 14 - 5, y1 + h / 2 + 30 - v * 8, 10, 5, Ink.at(v > 4 ? c[3] : v > 2 ? c[2] : c[1], .9 * left));
            }
        }
        double x = Ink.mix(x0, x1, go), y = Ink.mix(Ink.mix(y0, top, go), y1, fall);
        stone(x, y + (down ? 3 * Math.sin(u * 40) * Math.exp(-6 * u) : 0), Ink.mix(w0, w1 * 1.2, go) * (1 - fall * (1 - 1 / 1.2)), 0, 1);
    }
}