package io.github.toprakesen.okey.game;

import java.util.Arrays;

/**
 * Sefer: a road of twelve towns from Edirne to Kars. Every town has its own rules, rivals and three goals, each worth a star;
 * the first goal opens the way to the next town. Stars once earned stay, a town can be played again for the missing ones.
 */
public final class Trip {
    public enum Kind { OPENED, TOP_TWO, WIN, HANDS, BEST_OPEN, PAIRS, NO_FINE, UNDER }

    public static final class Goal {
        public final Kind kind;
        public final int n;

        Goal(Kind kind, int n) { this.kind = kind; this.n = n; }

        public String text(Stop s) {
            switch (kind) {
                case OPENED: return s.hands == 1 ? "Elini aç" : "Her elde açmayı başar";
                case TOP_TWO: return "İlk ikiye gir";
                case WIN: return s.partners ? "Eşinle oyunu kazan" : "Oyunu kazan";
                case HANDS: return n + " el bitir";
                case BEST_OPEN: return "En az " + n + " ile aç";
                case PAIRS: return "Bir eli çiftten aç";
                case NO_FINE: return "Hiç 101 ceza yeme";
                default: return "En çok " + n + " ceza yaz";
            }
        }
    }

    public static final class Stop {
        public final String town, about;
        /** Where it lies on the map. */
        public final double lon, lat;
        public final Game.Mode mode;
        public final boolean partners, doubling, okeyPenalty;
        public final int hands, points, level;
        public final String[] rivals;
        public final Goal[] goals;

        Stop(String town, double lon, double lat, String about, String rules, int length, int level, String rivals, Goal... goals) {
            this.town = town; this.lon = lon; this.lat = lat; this.about = about; this.level = level; this.goals = goals;
            mode = rules.contains("klasik") ? Game.Mode.CLASSIC : Game.Mode.YUZBIR;
            partners = rules.contains("eşli");
            doubling = rules.contains("katlamalı");
            okeyPenalty = rules.contains("okey cezalı");
            hands = mode == Game.Mode.CLASSIC ? 1 : length;
            points = mode == Game.Mode.CLASSIC ? length : 20;
            this.rivals = rivals.split(",");
        }

        /** "Eşli 101 · katlamalı · 3 el · Zor" */
        public String rules() {
            return (mode == Game.Mode.CLASSIC ? "Klasik · " + points + " puan" : (partners ? "Eşli 101" : "101") + (doubling ? " · katlamalı" : "") + (okeyPenalty ? " · okeyi kaptırana ceza" : "") + " · " + hands + " el")
                    + " · " + new String[]{"Kolay", "Orta", "Zor"}[level];
        }
    }

    private static Goal goal(Kind k) { return new Goal(k, 0); }

    private static Goal goal(Kind k, int n) { return new Goal(k, n); }

    public static final Stop[] STOPS = {
            new Stop("Edirne", 26.56, 41.68, "Yol buradan başlar. Tek el, sakin bir masa.", "101", 1, 0, "Elif,Burak,Ayşe", goal(Kind.OPENED), goal(Kind.TOP_TWO), goal(Kind.WIN)),
            new Stop("İstanbul", 28.98, 41.02, "Boğaza karşı klasik okey.", "klasik", 4, 0, "Zeynep,Murat,Nuran", goal(Kind.TOP_TWO), goal(Kind.WIN), goal(Kind.HANDS, 2)),
            new Stop("Bursa", 29.06, 40.19, "Çınar altında iki el.", "101", 2, 0, "Hasan,Ece,Emre", goal(Kind.TOP_TWO), goal(Kind.WIN), goal(Kind.BEST_OPEN, 115)),
            new Stop("İzmir", 27.14, 38.42, "Kordonda eşli masa: karşındaki seninle.", "eşli 101", 2, 0, "Murat,Elif,Zeynep", goal(Kind.WIN), goal(Kind.OPENED), goal(Kind.HANDS, 1)),
            new Stop("Antalya", 30.70, 36.90, "Bu masada herkes çifte gider.", "101", 2, 1, "Fatma,Selin,Cem", goal(Kind.TOP_TWO), goal(Kind.WIN), goal(Kind.PAIRS)),
            new Stop("Konya", 32.49, 37.87, "Sabır şehri: her açış bir öncekini geçmeli.", "101 katlamalı", 2, 1, "Kemal,Hasan,Derya", goal(Kind.TOP_TWO), goal(Kind.WIN), goal(Kind.OPENED)),
            new Stop("Ankara", 32.86, 39.93, "Başkentte uzun bir klasik.", "klasik", 6, 1, "Burak,Nuran,Selin", goal(Kind.TOP_TWO), goal(Kind.WIN), goal(Kind.HANDS, 2)),
            new Stop("Kayseri", 35.49, 38.73, "Okeyini kaptıran 101 yazar. Hesabını bil.", "101 okey cezalı", 3, 1, "Mehmet,Derya,Kemal", goal(Kind.TOP_TWO), goal(Kind.WIN), goal(Kind.NO_FINE)),
            new Stop("Gaziantep", 37.38, 37.06, "Eşli ve katlamalı: ortağına güven.", "eşli 101 katlamalı", 3, 1, "Ayşe,Mehmet,Emre", goal(Kind.WIN), goal(Kind.HANDS, 1), goal(Kind.BEST_OPEN, 125)),
            new Stop("Trabzon", 39.72, 40.98, "Hızlı eller: burada herkes erken açar.", "101", 3, 2, "Ayşe,Murat,Ece", goal(Kind.TOP_TWO), goal(Kind.WIN), goal(Kind.HANDS, 1)),
            new Stop("Van", 43.38, 38.49, "Göl kıyısında usta işi klasik.", "klasik", 8, 2, "Cem,Fatma,Selin", goal(Kind.TOP_TWO), goal(Kind.WIN), goal(Kind.HANDS, 2)),
            new Stop("Kars", 43.10, 40.60, "Son durak: beş el, en sert kurallar.", "101 katlamalı okey cezalı", 5, 2, "Derya,Hasan,Mehmet", goal(Kind.WIN), goal(Kind.HANDS, 1), goal(Kind.UNDER, 500)),
    };

    /** Goals reached in each town, one bit each. */
    private final int[] stars = new int[STOPS.length];
    /** The town whose game is going on (or was last played), and what happened in it so far. */
    public int at;
    private int wins, opens, best, pairs, fines, hands;
    /** Stars earned with the last game. */
    public int fresh;

    /** How many towns can be played. */
    public int open() {
        int n = 1;
        while (n < STOPS.length && passed(n - 1)) n++;
        return n;
    }

    public boolean passed(int i) { return (stars[i] & 1) != 0; }

    public boolean has(int i, int goal) { return (stars[i] >> goal & 1) != 0; }

    public int stars(int i) { return Integer.bitCount(stars[i]); }

    public int stars() {
        int n = 0;
        for (int s : stars) n += Integer.bitCount(s);
        return n;
    }

    /** Towns left behind. */
    public int done() {
        int n = 0;
        for (int i = 0; i < stars.length; i++) if (passed(i)) n++;
        return n;
    }

    /** A new game in this town. */
    public Game start(int i, String me, long seed) {
        if (i < 0 || i >= open()) throw new IllegalArgumentException("closed: " + i);
        at = i;
        wins = opens = best = pairs = fines = hands = 0;
        Stop s = STOPS[i];
        Game g = new Game(s.mode, new String[]{me, s.rivals[0], s.rivals[1], s.rivals[2]}, s.hands, s.points, seed, s.partners, s.doubling);
        g.okeyPenalty = s.okeyPenalty;
        return g;
    }

    /** A hand is over; with the last one the goals are counted. */
    public void hand(Game g, Game.HandResult r) {
        Player me = g.players[0];
        hands++;
        if (r.winner == 0) wins++;
        if (me.opened) opens++;
        if (me.pairsOpened) pairs++;
        best = Math.max(best, me.openPoints);
        if (me.handPenalty >= 101) fines++;
        fresh = 0;
        if (!r.gameOver) return;
        int got = 0;
        for (int k = 0; k < 3; k++) if (reached(STOPS[at].goals[k], g, r)) got |= 1 << k;
        fresh = got & ~stars[at];
        stars[at] |= got;
    }

    private boolean reached(Goal o, Game g, Game.HandResult r) {
        switch (o.kind) {
            case OPENED: return opens == hands;
            case TOP_TWO: return r.ranking[0] == 0 || r.ranking[1] == 0;
            case WIN: return g.humanWon();
            case HANDS: return wins >= o.n;
            case BEST_OPEN: return best >= o.n;
            case PAIRS: return pairs > 0;
            case NO_FINE: return fines == 0;
            default: return g.players[0].total <= o.n;
        }
    }

    public String save() {
        StringBuilder b = new StringBuilder();
        for (int s : stars) b.append(s).append(',');
        return b + ";" + at + ";" + wins + "," + opens + "," + best + "," + pairs + "," + fines + "," + hands;
    }

    /** What cannot be read starts at the beginning. */
    public static Trip load(String s) {
        Trip t = new Trip();
        if (s == null) return t;
        try {
            String[] f = s.split(";");
            int[] st = numbers(f[0]), n = numbers(f[2]);
            if (st.length != STOPS.length || n.length != 6) return t;
            int at = Integer.parseInt(f[1]);
            for (int x : st) if (x < 0 || x > 7) return t;
            if (at < 0 || at >= STOPS.length) return t;
            System.arraycopy(st, 0, t.stars, 0, st.length);
            t.at = at;
            t.wins = n[0]; t.opens = n[1]; t.best = n[2]; t.pairs = n[3]; t.fines = n[4]; t.hands = n[5];
        } catch (RuntimeException e) {
            return new Trip();
        }
        return t;
    }

    private static int[] numbers(String s) { return Arrays.stream(s.split(",")).mapToInt(Integer::parseInt).toArray(); }
}