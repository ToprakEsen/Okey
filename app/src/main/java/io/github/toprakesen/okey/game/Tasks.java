package io.github.toprakesen.okey.game;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Three small tasks a day (an easy, a middling and a hard one, the same for everybody) and the level their points add up to. */
public final class Tasks {
    /** Where a hand was played. */
    public enum Place { TABLE, DAILY, CUP, TRIP, LEAGUE }

    public enum Kind {
        HANDS("3 el oyna", 3), CLASSIC("Klasik okeyde 2 el oyna", 2), PARTNERS("Eşli 101'de bir el oyna", 1), DAILY("Günün elini oyna", 1),
        OPEN("101'de 2 kez elini aç", 2), FINISH("Bir el bitir", 1), TRIP("Sefer'de bir oyun bitir", 1), CLEAN("101'de elini aç, hiç ceza taşı atma", 1), TOP_TWO("Bir oyunu ilk ikide bitir", 1),
        BIG_OPEN("101'de en az 120 ile aç", 1), PAIRS("101'de bir eli çiftten aç", 1), WIN("Bir oyun kazan", 1), LOW("101'de bir eli 30 cezadan azla kapat", 1),
        FINISH_TWO("2 el bitir", 2), HARD("Zor rakiplere karşı bir el bitir", 1), PARTNERS_WIN("Eşli 101'de oyun kazan", 1);

        public final String text;
        public final int need;

        Kind(String text, int need) { this.text = text; this.need = need; }
    }

    // sizes without a common divisor: the same three meet again only after 140 days
    private static final Kind[][] POOL = {
            {Kind.HANDS, Kind.CLASSIC, Kind.PARTNERS, Kind.DAILY},
            {Kind.OPEN, Kind.FINISH, Kind.TRIP, Kind.CLEAN, Kind.TOP_TWO},
            {Kind.BIG_OPEN, Kind.PAIRS, Kind.WIN, Kind.LOW, Kind.FINISH_TWO, Kind.HARD, Kind.PARTNERS_WIN}};
    /** Points of the easy, the middling and the hard task, of all three on one day, of every hand and of a game won. */
    public static final int[] POINTS = {20, 30, 50};
    public static final int ALL = 50, HAND = 5, GAME = 15;
    private static final String[] TITLES = {"Çaylak", "Müdavim", "Kalfa", "Usta", "Üstat", "Okey Piri"};
    private static final int[] FROM = {1, 3, 5, 8, 12, 20};

    private long day;
    private final int[] have = new int[3];
    private int points;

    public Tasks(String saved) {
        if (saved == null) return;
        try {
            String[] f = saved.split(";"), h = f[1].split(",");
            long d = Long.parseLong(f[0]);
            int p = Integer.parseInt(f[2]);
            int[] n = {Integer.parseInt(h[0]), Integer.parseInt(h[1]), Integer.parseInt(h[2])};
            if (p < 0 || p > 100_000_000) return;
            day = d;
            points = p;
            for (int i = 0; i < 3; i++) have[i] = Math.max(0, n[i]);
        } catch (RuntimeException ignored) { /* starts again */ }
    }

    public String save() { return day + ";" + have[0] + "," + have[1] + "," + have[2] + ";" + points; }

    public static Kind of(LocalDate d, int i) { return POOL[i][(int) Math.floorMod(d.toEpochDay() * (i == 2 ? 3 : 1), (long) POOL[i].length)]; }

    /** How far the task has come today. */
    public int have(LocalDate d, int i) { return day == d.toEpochDay() ? Math.min(have[i], of(d, i).need) : 0; }

    public boolean done(LocalDate d, int i) { return have(d, i) >= of(d, i).need; }

    public int left(LocalDate d) {
        int n = 0;
        for (int i = 0; i < 3; i++) if (!done(d, i)) n++;
        return n;
    }

    public int points() { return points; }

    /** Points at which a level begins: 0, 100, 300, 600, 1000 … */
    public static int from(int level) { return 50 * level * (level - 1); }

    public int level() {
        int l = 1;
        while (from(l + 1) <= points) l++;
        return l;
    }

    public static String title(int level) {
        String s = TITLES[0];
        for (int i = 0; i < FROM.length; i++) if (level >= FROM[i]) s = TITLES[i];
        return s;
    }

    /** Counts a finished hand. Returns what to tell the player. */
    public List<String> hand(LocalDate d, Game g, Game.HandResult r, Place place, int level) {
        List<String> say = new ArrayList<>();
        int before = level(), left = left(d);
        if (day != d.toEpochDay()) {
            day = d.toEpochDay();
            have[0] = have[1] = have[2] = 0;
        }
        points += HAND + (r.gameOver && g.humanWon() ? GAME : 0);
        for (int i = 0; i < 3; i++) {
            if (done(d, i) || !counts(of(d, i), g, r, place, level)) continue;
            have[i]++;
            if (!done(d, i)) continue;
            points += POINTS[i];
            say.add("Görev tamam: " + of(d, i).text + " · +" + POINTS[i]);
        }
        if (left > 0 && left(d) == 0) { points += ALL; say.add("Günün üç görevi de tamam · +" + ALL); }
        if (level() > before) say.add(level() + ". seviye: " + title(level()));
        return say;
    }

    private static boolean counts(Kind k, Game g, Game.HandResult r, Place place, int level) {
        Player me = g.players[0];
        boolean open = !g.classic() && me.opened;
        switch (k) {
            case HANDS: return true;
            case CLASSIC: return g.classic();
            case PARTNERS: return g.partners;
            case DAILY: return place == Place.DAILY;
            case OPEN: return open;
            case FINISH: case FINISH_TWO: return r.winner == 0;
            case TRIP: return place == Place.TRIP && r.gameOver;
            case CLEAN: return open && me.handPenalty < 101;
            case TOP_TWO: return r.gameOver && (r.ranking[0] == 0 || r.ranking[1] == 0);
            case BIG_OPEN: return open && me.openPoints >= 120;
            case PAIRS: return open && me.pairsOpened;
            case WIN: return r.gameOver && g.humanWon();
            case LOW: return open && r.delta[0] < 30;
            case HARD: return r.winner == 0 && level >= 2;
            default: return r.gameOver && g.partners && g.humanWon();
        }
    }
}