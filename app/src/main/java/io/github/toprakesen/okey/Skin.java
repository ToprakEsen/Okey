package io.github.toprakesen.okey;

import android.content.Context;
import android.graphics.Typeface;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import io.github.toprakesen.okey.game.Jokers;
import io.github.toprakesen.okey.game.Tile;

/**
 * A theme: where everything lies on the table and what it looks like (GameView asks for it), and the
 * main menu, settings, pause and end screens (shown by SkinView). Subclasses only draw.
 */
abstract class Skin extends Ink {
    static final int KAHVE = 0, KECE = 1, OTAG = 2, CINI = 3, SERIT = 4, TUHAF = 5, MASKE = 6, ROBOT = 7;
    static final String[] NAMES = {"Kahve", "Keçe", "Otağ", "Çini", "Şerit", "Tuhaf", "Maske", "Robot"};
    /** Name and description on the introduction. */
    static final String[][] ABOUT = {
            {"Kahvehane", "Ahşap masa, pirinç tuşlar, tüten çay. Skor kâğıda elle yazılır."},
            {"Keçe", "Koyu keçe, lamba ışığı, ince altın çizgiler. Sakin ve şık."},
            {"Otağ", "Kilim dokuması, koçboynuzu, tuğlar, bozkırda koşan atlılar."},
            {"Çini", "Kobalt mavisi, laleler, turkuaz ıstaka. İznik çinilerinden."},
            {"Şerit", "Süs yok, her oyuncuya ayrı bir sütun. En sade ve en okunaklısı."},
            {"Tuhaf", "Manga panelleri, arkanda dikilen bir hayalet, yumruk yağmuru, duran zaman."},
            {"Maske", "Kesik harfler, maskeler, kırmızı ve siyah. Kalpleri değil, eli çal."},
            {"Robot", "Krom ve altın kasklar, dönen plaklar, ışıktan bir piramit. Müziğin sesi açık."}};
    /** The cloth of cards and pages: top, middle, bottom. */
    private static final int[][] CLOTH = {{0xFF4A2C15, 0xFF3A2110, 0xFF241309}, null, {0xFF26406A, 0xFF1C3050, 0xFF121F36},
            {0xFF1D58AD, 0xFF113D85, 0xFF0A2657}, {0xFF2A3034, 0xFF20262A, 0xFF171B1D}, {0xFF4A2391, 0xFF35166F, 0xFF1F0A4D}, {0xFF1D1D22, 0xFF131317, 0xFF0B0B0D}, {0xFF23263A, 0xFF171928, 0xFF0B0C14}};

    static int[] cloth(int skin, int theme) { return CLOTH[skin] != null ? CLOTH[skin] : Look.cloth(theme); }

    static Skin of(int i, Context c, Prefs prefs) {
        fonts(c);
        Skin s;
        switch (i) {
            case KECE: s = new SkinKece(); break;
            case OTAG: s = new SkinOtag(); break;
            case TUHAF: s = new SkinTuhaf(); break;
            case CINI: s = new SkinCini(); break;
            case SERIT: s = new SkinSerit(); break;
            case MASKE: s = new SkinMaske(); break;
            case ROBOT: s = new SkinRobot(); break;
            default: s = new SkinKahve(); i = KAHVE;
        }
        s.id = i;
        s.avatar = prefs.avatar();
        s.group = s.avatar / AvatarArt.FACES;
        s.name[0] = prefs.name();
        s.felt = prefs.theme();
        s.board = prefs.rack();
        s.art.big = prefs.bigTiles();
        s.art.theme = s.faces.theme = i;
        s.still = !android.animation.ValueAnimator.areAnimatorsEnabled();
        s.place();
        return s;
    }

    int id;
    /** The player's own table colour and rack (Themes). */
    int felt, board;

    // ------------------------------------------------------------------ the table: places

    /** Things by their middle and width; areas by their corner. */
    static final class At {
        final double x, y, w, h;
        At(double x, double y, double w, double h) { this.x = x; this.y = y; this.w = w; this.h = h; }
    }
    static At at(double x, double y, double w) { return new At(x, y, w, w * 1.36); }
    static At at(double x, double y, double w, double h) { return new At(x, y, w, h); }

    /** Tiles of the hand: width, the first one's middle, steps. */
    final double tw = 54, hx = 185, hy = 398, dx = 59.8, dy = 85;
    final At rack = at(142, 352, 916, 180);
    At stock, ind, okey, al, at, meld, menu, score;
    final At[] seat = new At[4], pile = new At[4], sort = new At[2];
    /** Largest width of a tile on the table; between melds; between rows. */
    double mw = 42, gapX = 13, gapY = 11;
    /** Şerit: every player has a column. */
    boolean lanes;
    At lane(int i) { return meld; }
    /** The row of keys: right end, top, height, gap. */
    double btnX = 1050, btnY = 305, btnH = 40, btnGap = 10;
    /** Colours: whose turn / where to; edge of the okey; edge of a tile that fits; speech bubble. */
    int glow = 0xFFF4C24F, okRim = GOLD, fits = 0xFF4FD37A, bubble = 0xFFF7F1E3, bubbleInk = 0xFF24282B;
    /** Letters straight on the table. */
    int ink = WHITE;

    abstract void place();

    // ------------------------------------------------------------------ the table: what is going on (filled in by GameView)

    int turn = -1;
    final int[] count = new int[4], total = new int[4];
    final boolean[] opened = new boolean[4];
    /** What is left of the turn, 1 to 0. */
    final double[] left = {0, 0, 0, 0};
    boolean classic, partners;
    /** The hand is worth so much; -1 = not shown. bar: needed to open. */
    int gauge = -1, bar = 101;
    /** "101 okey", "El 1/3", "0 ceza". */
    String kind = "", lap = "", pen = "";
    /** When the turn began; what happened and when (seconds). */
    double turnAt, noteAt = -9;
    /** "ek" (tiles added), "ac" (hand opened) or "at" (discarded): some themes shout. */
    String deed = "";
    boolean drawing;
    /** The status line may be so wide. */
    double room = 300;

    boolean mine() { return turn == 0; }

    abstract void bg();
    void under() { }
    abstract void seat(int i);
    abstract void me();
    abstract void status(String s);
    abstract double btnW(String s, boolean main);
    abstract void btn(String s, double x, double y, double w, double h, boolean main, boolean hit);
    abstract void mark(int owner, double x, double y, double w, double h);
    abstract void pocket(double x, double y, double w, String s);
    abstract void sortKey(int i, boolean hit);
    void front() { }

    /** Under a message on the table; a: opacity. */
    void sign(double x, double y, double w, double h, int col, double a) {
        rr(x, y + 4, w, h, h / 2); fill(black(.3 * a));
        rr(x, y, w, h, h / 2); fill(at(col, a));
    }
    Typeface signFace() { return MED; }

    /** A rival says something. */
    void talk(String s, int i, double a) {
        At s0 = seat[i];
        double w = wid(s, 17, MED) + 28, x = Math.max(8, Math.min(W - w - 8, s0.x - 20)), y = s0.y + 32, tip = Math.max(x + 16, Math.min(x + w - 16, s0.x - 8));
        save();
        ga *= a;
        rr(x, y + 3, w, 36, 14); fill(black(.25));
        rr(x, y, w, 36, 14); fill(bubble);
        poly(tip, y - 8, tip + 14, y + 3, tip - 6, y + 3); fill(bubble);
        txt(s, x + w / 2, y + 24, 17, bubbleInk, MID, MED);
        restore();
    }

    /** The human's face at the table: its middle. */
    double faceX() { return lanes ? 72 : seat[0].x; }
    double faceY() { return lanes ? 408 : seat[0].y; }

    /** What the human says, above their face. */
    void talk(String s, double a) {
        double w = wid(s, 18, MED) + 32, x = 12, y = faceY() - 92, tip = faceX() + 4;
        save();
        ga *= a;
        rr(x, y + 3, w, 38, 14); fill(black(.3));
        rr(x, y, w, 38, 14); fill(bubble);
        poly(tip - 9, y + 34, tip + 11, y + 34, tip - 2, y + 50); fill(bubble);
        txt(s, x + w / 2, y + 25.5, 18, bubbleInk, MID, MED);
        restore();
    }

    /** The small sign beside the face: a tap opens what can be said. */
    void talkKey(boolean hit) {
        double x = faceX() + 36, y = faceY() - 30;
        dot(x, y + 2, 15, black(.35));
        circ(x, y, 15); fill(hit ? at(bubble, .7) : bubble); stroke(bubbleInk, 1.6);
        poly(x - 9, y + 9, x - 12, y + 19, x - 1, y + 14); fill(bubble);
        for (int i = -1; i < 2; i++) dot(x + i * 6.5, y, 2.4, bubbleInk);
    }

    static String tas(int n) { return n + " taş"; }

    // ------------------------------------------------------------------ the screens: what they show (filled in by MainActivity)

    static final class Item {
        final String name, about, icon;
        final int color;
        final Runnable act;
        /** icon: an icon's name or a short word; color: of INK. */
        Item(String name, String about, String icon, int color, Runnable act) { this.name = name; this.about = about; this.icon = icon; this.color = color; this.act = act; }
    }

    static final class Row {
        static final int LEVELS = 0, TOGGLE = 1, FACE = 2, NAME = 3;
        final int kind;
        /** about of a NAME: what stands on the key instead of the player's name. */
        final String label, about;
        final String[] opts;
        final IntSupplier get;
        final IntConsumer set;
        /** Not in force now. */
        BooleanSupplier faint = () -> false;
        Row(int kind, String label, String about, String[] opts, IntSupplier get, IntConsumer set) {
            this.kind = kind; this.label = label; this.about = about; this.opts = opts; this.get = get; this.set = set;
        }
    }

    static final class Tab {
        final String name, icon;
        final List<Row> rows = new ArrayList<>();
        Tab(String name, String icon) { this.name = name; this.icon = icon; }
    }

    /** How a hand (or the game) ended, or the score table. */
    static final class Result {
        String head, sub = "", detail = "", unit = "ceza";
        /** The human won. table: only the scores. */
        boolean mine, table;
        /** Who won; -1 = nobody. */
        int winner = -1;
        int[] order;
        final String[] delta = new String[4], total = new String[4];
        /** Partners: both teams' totals. */
        String teams;
        /** share: a small round key of its own. */
        Item next, home, more, share;
        final List<String> fresh = new ArrayList<>();
        List<Tile> hand;
        Jokers jokers;
    }

    Item resume, quick, daily, cup;
    Item[] games = new Item[0], small = new Item[0];
    String foot = "";
    Runnable onFoot, onBack;
    List<Tab> tabs = new ArrayList<>();
    int tab;
    String title = "", about = "", accent;
    List<Item> items = new ArrayList<>();
    List<Row> audio = new ArrayList<>();
    Result res;

    abstract void menu(double t);
    abstract void settings(double t);
    abstract void pause(double t);
    abstract void end(double t);
    /** Behind lists and other plain pages: dark enough for white letters. */
    abstract void page();

    /** The key of the introduction: "Kahvehane ile başla". */
    abstract void startKey(String s, double x, double y, double w, double h, Runnable act);

    static final Object[] SERI = {"11", 2, "11", 3, "11", 1}, KLASIK = {"5", 0, "6", 0, "7", 0};
    static final LocalDate DAY = LocalDate.now();
    static final String DD = Integer.toString(DAY.getDayOfMonth()), MM = DAY.format(DateTimeFormatter.ofPattern("MMMM", TR)), WD = DAY.format(DateTimeFormatter.ofPattern("EEEE", TR));

    /** The biggest key of a menu: the unfinished game, or 101 at once. */
    Item main() { return resume != null ? resume : quick; }
    String line() { return accent == null ? about : about + " · " + accent.substring(0, 1).toLowerCase(TR) + accent.substring(1); }
    /** End screens: where it was, with the teams' points; whom to show large (-1 = nobody); are there tiles to show. */
    String where() { return res.teams == null ? res.sub : res.sub + " · " + res.teams; }
    int best() { return res.table ? res.order[0] : res.winner; }
    /** The large number beside best(): what the hand brought; its points where a winner gets nothing for it. */
    String prize() { return res.table || res.unit.equals("puan") ? res.total[best()] : res.delta[best()]; }
    /** For the picture that is sent to friends: the keys are left out. */
    boolean bare;
    /** Sends the picture of this screen; (x, y): its middle. */
    void shareKey(double x, double y) {
        if (res.share == null || bare) return;
        boolean hit = key(res.share.name, x - 27, y - 27, 54, 54, res.share.act);
        dot(x, y + 2, 21, black(.35));
        dot(x, y, 21, hit ? 0xFF55606A : 0xF0262C33);
        circ(x, y, 20); stroke(white(.55), 1.6);
        ico("share", x - 1, y, 23, WHITE, 2);
    }

    boolean strip() { return res.hand != null && !res.hand.isEmpty(); }

    // ------------------------------------------------------------------ keys and movement of the screens

    static final class Spot {
        final String name;
        final double x, y, w, h;
        final Runnable act;
        Spot(String name, double x, double y, double w, double h, Runnable act) { this.name = name; this.x = x; this.y = y; this.w = w; this.h = h; this.act = act; }
        boolean at(double px, double py) { return px >= x && px <= x + w && py >= y && py <= y + h; }
    }
    final List<Spot> spots = new ArrayList<>();
    /** The key under the finger. */
    Spot hot;
    /** The screen came at this second. */
    double since;
    /** How far things glide in this frame. */
    double glide = 1;

    /** Draws on the stage of another one, for a part of its screen. */
    void join(Skin o) {
        g = o.g; S = o.S; ga = o.ga; now = o.now; still = o.still; hot = o.hot; since = o.since;
        x0 = o.x0; y0 = o.y0; x1 = o.x1; y1 = o.y1;
        spots.clear();
    }

    /** Something to touch; says whether it is pressed. */
    boolean key(String name, double x, double y, double w, double h, Runnable act) {
        spots.add(new Spot(name, x, y, w, h, act));
        return hot != null && Math.abs(hot.x - x) < .5 && Math.abs(hot.y - y) < .5;
    }

    double en(int i, double t) { return en(i, t, .055, .45, .12); }
    double en(int i, double t, double step) { return en(i, t, step, .45, .12); }
    /** The i-th thing comes in: 0 to 1. */
    double en(int i, double t, double step, double d, double at) { return still ? 1 : out((t - at - i * step) / d); }
    double come(double t, double d) { return still ? 1 : out(t / d); }

    private final Map<String, Double> glides = new HashMap<>();
    double an(String k, double to) {
        Double v = glides.get(k);
        double n = v == null || still ? to : v + (to - v) * glide;
        glides.put(k, n);
        return n;
    }

    void pick(int i) { if (tab != i) { tab = i; since = now - .4; } }

    void footer(double x, double y, int al, int col) {
        double w = txt(foot, x, y, 13.5, col, al, SANS, 520);
        key(foot, al == LEFT ? x : al == MID ? x - w / 2 : x - w, y - 18, w, 26, onFoot);
    }

    // ------------------------------------------------------------------ lines of the settings, in the hand of the theme

    /** Which faces the settings show, AvatarArt.GROUPS. */
    int group;

    /** Edge of the chosen face, of the others, and behind them. */
    int[] fr = {0xFFF4C872, 0xFF6D7F82, 0x59000000};
    void lab(String s, double x, double y, double max) { txt(s, x, y, 19, WHITE, LEFT, MED, max); }
    void sub(String s, double x, double y, double max) { txt(s, x, y, 15.5, 0xFFC3D4D0, LEFT, SANS, max); }
    void track(double x, double y, double w, int n, double p) { box(x, y + 19, w, 2, white(.16)); rr(x + p * w / n, y + 18, w / n, 4, 2); fill(0xFFEDBB5C); }
    /** k: how far it is chosen. */
    void opt(String s, double x, double y, double w, boolean on, boolean hit, double k) { txt(s, x, y + 6, 18, on ? 0xFFF8D68F : hit ? WHITE : 0xFFC3D4D0, MID, on ? MED : SANS, w - 8); }
    void tog(double x, double y, double p, boolean on) { tog(x, y, p, 0x80000000, 0xFFC48B2F, 0xFFF4F0E4); }
    void tog(double x, double y, double p, int off, int on, int knob) {
        rr(x, y - 15, 58, 30, 15); fill(off);
        fill(at(on, p));
        dot(x + 15 + 28 * p, y + 2, 12, black(.3));
        dot(x + 15 + 28 * p, y, 12, knob);
    }

    static double weigh(Row r, boolean st) { return r.kind == Row.FACE ? st ? 2.4 : 2.7 : 1; }

    /** st: the choices stand under the name. */
    private void row(Row o, double x, double y, double w, double h, double lw, boolean st) {
        float keep = ga;
        if (o.faint.getAsBoolean()) ga *= .4f;
        double yc = y + h / 2, ox = st ? x : x + lw, ow = st ? w : w - lw, oy = st ? y + h * .68 : yc;
        lab(o.label, x, st ? y + h * (o.kind == Row.FACE ? .1 : .3) : yc + 6, st ? (o.kind == Row.TOGGLE ? w - 80 : w) : lw - 14);
        int v = o.get.getAsInt();
        if (o.kind == Row.FACE) {
            int from = group * AvatarArt.FACES, each = AvatarArt.FACES / 2;
            double s = Math.min(ow / each, 84), lh = h * (st ? .38 : .47);
            if (st) oy = y + h * .59;
            for (int j = 0; j < AvatarArt.FACES; j++) {
                final int k = from + j, i = k;
                double cx = ox + s * (j % each + .5), cy = oy + (j / each - .5) * lh, r = Math.min(s * .42, lh * .45);
                boolean hit = key("Avatar: " + AvatarArt.describe(i) + (i == v ? ", seçili" : ""), cx - s / 2, cy - r - 2, s, 2 * r + 4, () -> o.set.accept(k));
                double on = an("f" + i, v == i ? 1 : 0);
                look(cx, cy, r * (1 + .1 * on - (hit ? .08 : 0)), i, v == i ? fr[0] : fr[1], fr[2]);
                if (on > .05) ring(cx, cy, r * 1.16, 1, fr[0], 2.2 * on, 0);
            }
        } else if (o.kind == Row.NAME) {
            String says = o.about != null ? o.about : name[0];
            boolean hit = key(o.label + ": " + says, ox, oy - h * .42, ow, h * .84, () -> o.set.accept(0));
            double fw = Math.min(ow, 300);
            track(ox, oy, fw, 1, 0);
            opt(says, ox + fw / 2, oy, fw, true, hit, 1);
        } else if (o.kind == Row.LEVELS) {
            // many choices in a narrow column: on two lines
            int n = o.opts.length, lines = st && ow < 300 && n > 5 ? 2 : 1, each = (n + lines - 1) / lines;
            double s = ow / each, lh = lines == 1 ? 0 : 37, top = lines == 1 ? oy : y + h * .3 + 28;
            for (int j = 0; j < lines; j++) {
                save();
                if (lines > 1) g.clipRect((float) ox, (float) (top + j * lh - 18), (float) (ox + ow), (float) (top + j * lh + 18));
                track(ox, top + j * lh, ow, each, v / each == j ? an("p" + o.label, v % each) : -99);
                restore();
            }
            for (int i = 0; i < n; i++) {
                final int k = i;
                double cy = top + i / each * lh, hh = lines == 1 ? h * (st ? .56 : .84) : lh;
                boolean hit = key(o.label + ": " + o.opts[i] + (i == v ? ", seçili" : ""), ox + i % each * s, cy - hh / 2, s, hh, () -> o.set.accept(k));
                opt(o.opts[i], ox + (i % each + .5) * s, cy, s, v == i, hit, an(o.label + i, v == i ? 1 : 0));
            }
        } else {
            key(o.label + (v == 1 ? ": açık" : ": kapalı"), x, y + 2, w, h - 4, () -> o.set.accept(1 - o.get.getAsInt()));
            double p = an("t" + o.label, v);
            if (st) {
                tog(x + w - 62, y + h * .42, p, v == 1);
                if (o.about != null) sub(o.about, x, y + h * .68, w - 70);
            } else {
                tog(ox, yc, p, v == 1);
                sub(o.about != null ? o.about : v == 1 ? "Açık" : "Kapalı", ox + 76, yc + 5, ow - 78);
            }
        }
        ga = keep;
    }

    /** How far to the right a line may go at a height; for slanted panels. */
    interface Edge { double at(double y); }

    void rows(List<Row> list, double x, double y, double w, double h, double lw, double t, double max, boolean st, double from, Edge edge) {
        double need = 0;
        for (Row r : list) need += weigh(r, st);
        double rh = Math.min(max, h / need), yy = y;
        for (int i = 0; i < list.size(); i++) {
            Row r = list.get(i);
            double rowH = rh * weigh(r, st), at = yy;
            part(en(i, t), from, 0, () -> row(r, x, at, edge != null ? edge.at(at) - x : w, rowH, lw, st));
            yy += rowH;
        }
    }
    void rows(List<Row> list, double x, double y, double w, double h, double lw, double t, double max) { rows(list, x, y, w, h, lw, t, max, false, 40, null); }
    void line(Row r, double x, double y, double w, double h, double lw) { row(r, x, y, w, h, lw, false); }

    // ------------------------------------------------------------------ parts of the end screens

    /** The winner's tiles in a row between a and b. */
    void strip(double a, double b, double y, double max) {
        if (res.hand == null || res.hand.isEmpty()) return;
        double units = 0;
        for (Tile t : res.hand) units += t == null ? .4 : 1;
        double w = Math.min(max, (b - a) / units), x = (a + b) / 2 - w * units / 2;
        for (Tile t : res.hand) {
            if (t == null) { x += w * .4; continue; }
            tile(x + w / 2, y, w * .93, t.fake ? "*" : Integer.toString(t.num), t.fake ? 0 : t.color, 0, 1, res.jokers.isWild(t) ? okRim : 0, false, -1);
            x += w;
        }
    }

    /** "Yeni başarım", one after the other, sliding in at the bottom. */
    void medals(double t, double y) { medals(t, 600, y, 1100); }
    void medals(double t, double cx, double y, double max) {
        if (res.fresh.isEmpty() || !still && t < 1.2) return;
        double k = still ? 1 : t - 1.2;
        int n = res.fresh.size(), i = (int) (k / 3.2) % n;
        double e = k % 3.2, a = still ? 1 : n == 1 ? out(k / .4) : Math.min(out(e / .4), cl((3.2 - e) / .3));
        String s = res.fresh.get(i);
        double w = Math.min(max, wid(s, 18, MED) + 74);
        part(a, 0, 40, () -> {
            sign(cx - w / 2, y, w, 38, 0xFF7A4E0E, 1);
            trophy(cx - w / 2 + 30, y + 18, 24);
            txt(s, cx + 18, y + 25, 18, 0xFFFFF3DC, MID, MED, w - 74);
        });
    }
}
