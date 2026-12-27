package io.github.toprakesen.okey;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.view.MotionEvent;

import java.util.Arrays;
import java.util.function.IntConsumer;

/** Introduces the themes: pictures of each one's table, menu and pause screen in a row to swipe through. */
@SuppressLint("ViewConstructor")
final class MeetView extends SkinView {
    /** Draws a picture of a theme: 0 table, 1 menu, 2 pause (soft: a blurred picture of its table). */
    interface Painter { void draw(int theme, int what, Canvas c, int w, int h, Bitmap soft); }

    private static final int N = Skin.NAMES.length, SUN = 0xFFF4C872, INK = 0xFF241804;
    private static final double CW = 620, CH = 279, CY = 227;
    private static final String[] SHOW = {"Masa", "Ana menü", "Durdurma"};

    private final Painter painter;
    private final IntConsumer done;
    private final boolean known;
    /** Opened from the settings: leads back there. */
    private final Runnable back;
    private final int own;
    private final Bitmap[][] shots = new Bitmap[N][3];
    private final Bitmap[] soft = new Bitmap[N];
    private final Skin[] skins = new Skin[N];
    private int chosen;
    private double pos, at, gone = -1, start;
    private double downX, from;
    private boolean swiping;

    /** known: the player had the app before; its theme is chosen, and leaving it so changes nothing. */
    MeetView(Context c, Prefs prefs, Sounds sounds, int theme, boolean known, Painter painter, IntConsumer done, Runnable back) {
        super(c, Skin.of(Skin.KECE, c, prefs), Show.MENU, sounds, null);
        this.painter = painter;
        this.done = done;
        this.known = known;
        this.back = back;
        own = chosen = theme;
        pos = theme;
        wait = .35;
        for (int i = 0; i < N; i++) skins[i] = Skin.of(i, c, prefs);
    }

    private static Typeface face(int v) { return v == Skin.TUHAF || v == Skin.MASKE ? Ink.FAT : v == Skin.KAHVE || v == Skin.CINI || v == Skin.OTAG ? Ink.SERIF : v == Skin.ROBOT ? Ink.COND : Ink.MED; }

    private void pick(int i) {
        i = Math.max(0, Math.min(N - 1, i));
        if (i == chosen) return;
        chosen = i;
        at = skin.now;
        sounds.select();
    }

    private void shoot(int v, int n) {
        int w = Math.max(16, (int) Math.round(CW * skin.S)), h = Math.max(8, (int) Math.round(CH * skin.S));
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        painter.draw(v, n, new Canvas(b), w, h, soft[v]);
        shots[v][n] = b;
        if (n == 0) soft[v] = scale(scale(scale(b, w / 2, h / 2), w / 4, h / 4), w / 8, h / 8);
    }

    /** One picture per frame, the nearest first; true while some are missing. */
    private boolean develop() {
        int v = -1, n = 0;
        for (int k = 0; k < 3 && v < 0; k++) for (int d = 0; d < N && v < 0; d++) for (int s = -1; s < 2; s += 2) {
            int i = chosen + s * d;
            if (i >= 0 && i < N && shots[i][k] == null) { v = i; n = k; break; }
        }
        if (v < 0) return false;
        shoot(v, n);
        return true;
    }

    private void pic(Bitmap b, double x, double y, double w, double h) {
        if (b == null) return;
        skin.q.set((float) x, (float) y, (float) (x + w), (float) (y + h));
        skin.bp.setAlpha(Math.round(255 * Math.max(0, Math.min(1, skin.ga))));
        skin.g.drawBitmap(b, null, skin.q, skin.bp);
    }

    private double part(double t, int i) { return skin.en(i, t); }

    @Override void frame(double t0) {
        final Skin s = skin;
        boolean tables = true;
        for (Bitmap[] b : shots) tables &= b[0] != null;
        if (!swiping && gone < 0 && develop()) postInvalidateOnAnimation();
        if (!tables) { // the first pictures: a moment of darkness
            s.all(0xFF070C0E);
            return;
        }
        if (start == 0) { start = Math.max(s.now, s.since); at = start; }
        final double t = s.now - start;
        if (!swiping) pos = s.still ? chosen : pos + (chosen - pos) * s.glide * .8;

        for (int v = 0; v < N; v++) {
            double a = Ink.cl(1 - Math.abs(pos - v));
            if (v != chosen && a <= 0) continue;
            float keep = s.ga;
            if (v != chosen) s.ga *= a;
            pic(soft[v], s.x0, s.y0, s.x1 - s.x0, s.y1 - s.y0);
            s.ga = keep;
        }
        s.all(s.lg(0, Ink.H, Ink.rgba(4, 8, 10, .72), Ink.rgba(4, 8, 10, .5), Ink.rgba(4, 8, 10, .82)));
        s.part(part(t, 0), 0, -20, () -> {
            s.txt(back != null ? "Temanı seç" : known ? "Yeni masalar geldi" : "Hoş geldin! Masanı seç", 600, 42, 34, Ink.WHITE, Ink.MID, Ink.MED);
            s.txt(back != null ? "Kaydır, resimlere bak, beğendiğine geç" : known ? "Beğendiğine geç ya da kendi masanda kal; ayarlardan istediğin an değiştirirsin" : "Beğendiğinle başla, sonra ayarlardan istediğin an değiştirirsin", 600, 70, 18, 0xFFD5DCDA);
        });

        double e = Math.max(0, s.now - at);
        final int n = (int) Math.floor(e / 3) % 3;
        final double into = s.still ? 1 : Ink.cl(e % 3 / .5), grow = gone < 0 ? 0 : s.still ? 1 : Ink.io(Ink.cl((s.now - gone) / .5));
        Integer[] order = new Integer[N];
        for (int i = 0; i < N; i++) order[i] = i;
        Arrays.sort(order, (a, b) -> Double.compare(Math.abs(b - pos), Math.abs(a - pos)));
        for (int v : order) {
            double q = v - pos, r = Math.abs(q);
            if (r > 2.2) continue;
            boolean main = v == chosen;
            double z = 1 - .27 * Math.min(1, r) - .1 * Math.max(0, r - 1), cx = 600 + (r < 1 ? q * 490 : Math.signum(q) * (490 + (r - 1) * 330)), k = s.en((int) (1 + r), t, .1, .55, .12);
            double x = -CW / 2, y = -CH / 2, g = main ? grow : 0, big = Ink.mix(z, (s.x1 - s.x0) / CW, g);
            s.save();
            s.ga *= k * (main ? 1 : 1 - grow);
            s.move(Ink.mix(cx, 600, g), Ink.mix(CY, 270, g) + (1 - k) * 120);
            s.zoom(big, big);
            s.shade(x, y, CW, CH, 16, .22, 9);
            s.save();
            s.rr(x, y, CW, CH, 16 * (1 - grow));
            s.clip();
            int now = main && shots[v][n] != null ? n : 0;
            boolean turning = main && into < 1 && e > 3;
            if (turning) pic(shots[v][(n + 2) % 3], x, y, CW, CH);
            s.save();
            if (turning) s.ga *= into;
            pic(shots[v][now], x, y, CW, CH);
            s.restore();
            if (g > 0) { s.save(); s.ga *= Ink.cl(g * 1.6); pic(shots[v][1], x, y, CW, CH); s.restore(); }
            s.box(x, y, CW, CH, Ink.rgba(4, 8, 10, .6 * Math.min(1, r)));
            s.restore();
            if (grow < .05) { s.rr(x, y, CW, CH, 16); s.stroke(r < .5 ? SUN : Ink.white(.3), r < .5 ? 3 : 1.5); }
            s.restore();
        }
        if (gone >= 0) {
            if (s.now - gone > .55 || s.still) { double was = gone; gone = 1e12; if (was < 1e11) post(() -> done.accept(chosen)); }
            return;
        }

        if (back != null) {
            s.dot(48, 46, 24, s.key("Geri", 18, 16, 60, 60, back) ? SUN : Ink.white(.16));
            s.ico("back", 47, 46, 24, Ink.WHITE, 3);
        }

        // the pictures of the chosen one
        double[] w = {70, 102, 104};
        double xx = 600 - (w[0] + w[1] + w[2] + 16) / 2;
        for (int i = 0; i < 3; i++) {
            int k = i;
            s.key(SHOW[i] + (i == n ? ", gösteriliyor" : ""), xx - 3, 346, w[i] + 6, 42, () -> at = s.now - k * 3 - (k == 0 ? 9 : .001));
            s.rr(xx, 352, w[i], 30, 15); s.fill(i == n ? SUN : Ink.rgba(6, 12, 14, .82));
            s.txt(SHOW[i], xx + w[i] / 2, 372.5, 15.5, i == n ? INK : Ink.WHITE, Ink.MID, Ink.MED);
            xx += w[i] + 8;
        }
        s.part(part(t, 3) * Ink.cl(1 - Math.abs(pos - chosen) * 2.2), 0, 10, () -> {
            String a = Skin.ABOUT[chosen][0];
            if (Look.slanted(chosen)) a = Ink.up(a);
            double ww = s.txt(a, 600, 417, 32, Ink.WHITE, Ink.MID, face(chosen));
            s.txt(Skin.ABOUT[chosen][1], 600, 444, 18.5, 0xFFE6EBE9);
            String tag = known && chosen == own ? back != null ? "Şimdiki" : "Senin masan" : chosen == Skin.KAHVE ? "Önerilen" : null;
            if (tag != null) {
                double tw = s.wid(tag, 15, Ink.MED) + 24, tx = 600 + ww / 2 + 16;
                s.rr(tx, 395, tw, 25, 12.5); s.fill(SUN);
                s.txt(tag, tx + tw / 2, 413, 15, INK, Ink.MID, Ink.MED);
            }
        });
        s.part(part(t, 4), 0, 30, () -> {
            // the key looks as it does in the chosen theme
            Skin k = skins[chosen];
            k.join(s);
            k.startKey(Skin.ABOUT[chosen][0] + (back != null ? " temasını seç" : (known && chosen == own ? " ile devam et" : " ile başla")), 435, 457, 330, 54, () -> { if (shots[chosen][1] == null) shoot(chosen, 1); gone = s.now; });
            s.spots.addAll(k.spots);
            for (int d = -1; d < 2; d += 2) {
                boolean off = chosen + d < 0 || chosen + d >= N;
                double x = 600 + d * 216;
                int to = chosen + d;
                boolean hit = !off && s.key(d < 0 ? "Önceki masa" : "Sonraki masa", x - 30, 454, 60, 60, () -> pick(to));
                s.save();
                if (off) s.ga *= .25;
                s.dot(x, 484, 24, hit ? SUN : Ink.white(.16));
                s.move(x, 484); s.zoom(-d, 1);
                s.ico("back", -1, 0, 24, hit ? INK : Ink.WHITE, 3);
                s.restore();
            }
            for (int v = 0; v < N; v++) {
                double a = Ink.cl(1 - Math.abs(pos - v));
                s.rr(600 + (v - (N - 1) / 2.) * 20 - 4 - 7 * a, 522, 8 + 14 * a, 8, 4); s.fill(a > .5 ? SUN : Ink.white(.4));
            }
        });
        for (int i = order.length - 1; i >= 0; i--) {
            int v = order[i];
            double q = v - pos, r = Math.abs(q), z = 1 - .27 * Math.min(1, r) - .1 * Math.max(0, r - 1);
            if (r > 1.6) continue;
            double cx = 600 + (r < 1 ? q * 490 : Math.signum(q) * (490 + (r - 1) * 330));
            if (v == chosen) s.key(Skin.ABOUT[v][0] + ": sonraki resim", 600 - CW / 2, CY - CH / 2, CW, CH, () -> at = s.now - (n + 1) % 3 * 3 - (n == 2 ? 9 : .001));
            else s.key(Skin.ABOUT[v][0], cx - CW * z / 2, CY - CH * z / 2, CW * z, CH * z, () -> pick(v));
        }
    }

    /** Sideways strokes move the row; everything else is a tap. */
    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent e) {
        if (gone >= 0) return true;
        double x = ux(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = x;
                from = pos;
                swiping = false;
                break;
            case MotionEvent.ACTION_MOVE:
                if (!swiping && Math.abs(x - downX) > 14) { swiping = true; skin.hot = null; }
                if (swiping) { pos = Math.max(-.3, Math.min(N - .7, from - (x - downX) / 490)); invalidate(); return true; }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (swiping) {
                    swiping = false;
                    double d = from - pos;
                    int to = Math.abs(d) < .12 ? chosen : (int) Math.round(pos + (d < 0 ? .3 : -.3));
                    pick(to);
                    invalidate();
                    return true;
                }
                break;
            default:
        }
        return super.onTouchEvent(e);
    }
}
