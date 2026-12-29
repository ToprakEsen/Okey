package io.github.toprakesen.okey;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import io.github.toprakesen.okey.game.Weeks;

/** One week in numbers: on a page of the app, and as a picture for friends. */
final class WeekView extends View {
    private static final double TOP = 92, HIGH = 372;
    private static final int GOLD = 0xFFF4C872, SOFT = 0xBFFFFFFF, GROUND = 0x73000000;
    private static final String[] DAYS = {"Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"};
    private final Skin s;
    private final Weeks.Week w, before;
    private final LocalDate today;

    /** s: a theme's drawing of its own, with the human's name. before: to compare with, or null. */
    WeekView(Context c, Skin s, Weeks.Week w, Weeks.Week before, LocalDate today) {
        super(c);
        this.s = s; this.w = w; this.before = before; this.today = today;
        s.still = true;
        String b = w.beaten(), n = w.nemesis();
        s.name[1] = b == null ? "" : b;
        s.name[2] = n == null ? "" : n;
        setContentDescription(text());
    }

    /** "21 – 27 Aralık" */
    static String span(LocalDate monday) {
        LocalDate e = monday.plusDays(6);
        DateTimeFormatter m = DateTimeFormatter.ofPattern("d MMMM", Ink.TR);
        return (e.getMonth() == monday.getMonth() ? Integer.toString(monday.getDayOfMonth()) : m.format(monday)) + " – " + m.format(e);
    }

    /** The week in a few words. */
    String text() {
        StringBuilder b = new StringBuilder(span(w.monday)).append(": ").append(w.hands).append(" el oynadım, ").append(w.finished).append(" tanesini bitirdim");
        if (w.games > 0) b.append("\n").append(w.games).append(" oyunda ").append(w.won).append(" galibiyet");
        if (w.open > 0) b.append("\nEn yüksek açılışım: ").append(w.open);
        if (w.beaten() != null) b.append("\nEn çok geçtiğim rakip: ").append(w.beaten()).append(" (").append(w.against(w.beaten())[0]).append(" kez)");
        return b.toString();
    }

    @Override protected void onMeasure(int wide, int high) {
        int x = MeasureSpec.getSize(wide);
        setMeasuredDimension(x, (int) Math.ceil(x * HIGH / (Ink.W - 60)));
    }

    @Override protected void onDraw(Canvas c) {
        float k = getWidth() / (float) (Ink.W - 60);
        c.save();
        s.begin(c, Ink.W, Ink.H);
        c.scale(k, k);
        c.translate(-30, (float) -TOP);
        body();
        c.restore();
    }

    Bitmap picture() {
        Bitmap b = Bitmap.createBitmap(1600, 720, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        s.begin(c, 1600, 720);
        s.page();
        s.txt("Haftanın özeti", 34, 58, 36, Ink.WHITE, Ink.LEFT, s.signFace());
        s.txt(span(w.monday), 1166, 56, 24, GOLD, Ink.RIGHT, Ink.MED);
        body();
        s.txt("Okey", 1166, 512, 22, SOFT, Ink.RIGHT, Ink.MED);
        return b;
    }

    private void card(double x, double y, double wide, double high) {
        if (Look.slanted) s.para(x + 4, y, wide - 8, high, 9); else s.rr(x, y, wide, high, 18);
        s.fill(GROUND);
        s.stroke(Ink.white(.13), 1.4);
    }

    private void number(int i, String big, String small, String more, int col) {
        double x = 392 + i % 3 * 262, y = TOP + i / 3 * 124;
        card(x, y, 250, 114);
        s.txt(big, x + 125, y + 56, 46, col, Ink.MID, Ink.MED, 220);
        s.txt(small, x + 125, y + 80, 17, Ink.WHITE, Ink.MID, Ink.SANS, 226);
        if (more != null) s.txt(more, x + 125, y + 101, 14.5, SOFT, Ink.MID, Ink.SANS, 226);
    }

    private String than(int now, int then) {
        if (before == null) return null;
        int d = now - then;
        return d == 0 ? "önceki haftayla aynı" : "önceki haftadan " + Math.abs(d) + (d > 0 ? " fazla" : " az");
    }

    private void body() {
        // who, and on which days
        card(30, TOP, 350, 362);
        s.person(205, TOP + 92, 58, 0);
        s.txt(s.name[0], 205, TOP + 186, 27, Ink.WHITE, Ink.MID, Ink.MED, 310);
        int d = w.dayCount();
        s.txt(d == 0 ? "bu hafta henüz oynamadın" : d == 7 ? "her gün masadaydın!" : d + " gün masadaydın", 205, TOP + 214, 17.5, SOFT, Ink.MID, Ink.SANS, 310);
        for (int i = 0; i < 7; i++) {
            double x = 67 + i * 46, y = TOP + 272;
            boolean on = w.played(i), now = w.monday.plusDays(i).equals(today);
            s.circ(x, y, 17); s.fill(on ? GOLD : Ink.white(.08));
            if (now) { s.circ(x, y, 21); s.stroke(GOLD, 2); }
            if (on) { s.star(x, y, 10); s.fill(0xFF3A2408); }
            s.txt(DAYS[i], x, y + 42, 15, now ? GOLD : SOFT, Ink.MID, now ? Ink.MED : Ink.SANS);
        }
        number(0, Integer.toString(w.hands), "el oynadın", than(w.hands, before == null ? 0 : before.hands), Ink.WHITE);
        number(1, Integer.toString(w.finished), "eli sen bitirdin", than(w.finished, before == null ? 0 : before.finished), GOLD);
        number(2, w.won + " / " + w.games, "oyun kazandın", w.games == 0 ? null : "yüzde " + Math.round(w.won * 100.0 / w.games), Ink.WHITE);
        card(392, TOP + 124, 250, 238);
        s.txt(w.open == 0 ? "–" : Integer.toString(w.open), 517, TOP + 236, 74, GOLD, Ink.MID, Ink.MED, 220);
        s.txt("en yüksek açılışın", 517, TOP + 274, 17, Ink.WHITE, Ink.MID, Ink.SANS, 226);
        s.txt(w.open == 0 ? "101'de henüz açmadın" : w.open >= 150 ? "usta işi" : w.open >= 120 ? "güzel el" : "101 yetiyordu", 517, TOP + 298, 14.5, SOFT, Ink.MID, Ink.SANS, 226);
        rival(0, w.beaten(), "En çok geçtiğin", 0xFF8FE3B0);
        rival(1, w.nemesis(), "Seni en çok geçen", 0xFFFF9C8E);
    }

    private void rival(int i, String n, String what, int col) {
        double y = TOP + 124 + i * 124;
        card(654, y, 512, 114);
        s.txt(what, 778, y + 34, 17, SOFT, Ink.LEFT, Ink.SANS, 250);
        if (n == null) {
            s.circ(712, y + 57, 38); s.fill(Ink.white(.08));
            s.txt("?", 712, y + 70, 36, SOFT, Ink.MID, Ink.MED);
            s.txt(w.games == 0 ? "bir oyun bitir, görelim" : i == 0 ? "bu hafta kimse" : "kimse geçemedi!", 778, y + 72, 25, Ink.WHITE, Ink.LEFT, Ink.MED, 370);
            return;
        }
        s.person(712, y + 57, 40, i + 1);
        s.txt(n, 778, y + 70, 31, Ink.WHITE, Ink.LEFT, Ink.MED, 230);
        int[] r = w.against(n);
        s.txt(r[0] + " – " + r[1], 1140, y + 62, 36, col, Ink.RIGHT, Ink.MED);
        s.txt("önünde – arkasında", 1140, y + 88, 14.5, SOFT, Ink.RIGHT, Ink.SANS);
    }
}