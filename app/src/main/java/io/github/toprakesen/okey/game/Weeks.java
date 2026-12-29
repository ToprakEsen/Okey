package io.github.toprakesen.okey.game;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;
import java.util.TreeMap;

/** What the human played this week (from Monday on) and in the last week with a hand in it. */
public final class Weeks {
    public static final class Week {
        public final LocalDate monday;
        /** Hands played and finished, games played and won, the best opening of 101. */
        public int hands, finished, games, won, open;
        /** Days with a hand: bit 0 = Monday. */
        public int days;
        /** Games against each rival, and those the human ended before them. */
        private final TreeMap<String, int[]> rivals = new TreeMap<>();

        Week(LocalDate monday) { this.monday = monday; }

        public boolean played(int day) { return (days >> day & 1) != 0; }
        public int dayCount() { return Integer.bitCount(days); }

        /** Whom the human left behind most often; null = nobody. */
        public String beaten() { return most(true); }
        /** Who was ahead of the human most often; null = nobody. */
        public String nemesis() { return most(false); }
        /** Games won against this rival, and lost. */
        public int[] against(String name) { int[] r = rivals.get(name); return r == null ? new int[2] : new int[]{r[1], r[0] - r[1]}; }

        private String most(boolean beat) {
            String best = null;
            int n = 0;
            for (String s : rivals.keySet()) {
                int k = against(s)[beat ? 0 : 1];
                if (k > n) { n = k; best = s; }
            }
            return best;
        }

        private String save() {
            StringBuilder b = new StringBuilder();
            b.append(monday.toEpochDay());
            for (int v : new int[]{hands, finished, games, won, open, days}) b.append(';').append(v);
            b.append(';');
            for (Map.Entry<String, int[]> e : rivals.entrySet()) b.append(e.getKey()).append(':').append(e.getValue()[0]).append(':').append(e.getValue()[1]).append(',');
            return b.toString();
        }

        /** null when the text is damaged. */
        private static Week load(String s) {
            try {
                String[] f = s.split(";", -1);
                Week w = new Week(monday(LocalDate.ofEpochDay(Long.parseLong(f[0]))));
                w.hands = Integer.parseInt(f[1]);
                w.finished = Integer.parseInt(f[2]);
                w.games = Integer.parseInt(f[3]);
                w.won = Integer.parseInt(f[4]);
                w.open = Integer.parseInt(f[5]);
                w.days = Integer.parseInt(f[6]) & 127;
                for (String r : f[7].split(",")) {
                    if (r.isEmpty()) continue;
                    String[] x = r.split(":");
                    w.rivals.put(x[0], new int[]{Integer.parseInt(x[1]), Integer.parseInt(x[2])});
                }
                return w;
            } catch (RuntimeException e) {
                return null;
            }
        }
    }

    private Week now, last;

    public Weeks(String saved) {
        if (saved == null) return;
        String[] f = saved.split("\\|", -1);
        now = Week.load(f[0]);
        if (f.length > 1) last = Week.load(f[1]);
    }

    public String save() { return (now == null ? "" : now.save()) + "|" + (last == null ? "" : last.save()); }

    public static LocalDate monday(LocalDate d) { return d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)); }

    /** The week of this day; a clock set back does not begin a new one. */
    public Week now(LocalDate today) {
        LocalDate m = monday(today);
        if (now == null) now = new Week(m);
        else if (now.monday.isBefore(m)) {
            if (now.hands > 0) last = now;
            now = new Week(m);
        }
        return now;
    }

    /** The last week before this one with a hand in it, or null. */
    public Week last(LocalDate today) { now(today); return last; }

    /** Counts a finished hand. */
    public void hand(LocalDate today, Game g, Game.HandResult r) {
        Week w = now(today);
        w.hands++;
        w.days |= 1 << today.getDayOfWeek().getValue() - 1;
        if (r.winner == 0) w.finished++;
        w.open = Math.max(w.open, g.players[0].openPoints);
        if (!r.gameOver) return;
        w.games++;
        if (g.humanWon()) w.won++;
        for (int q = 1; q < 4; q++) {
            if (g.partners && q == Game.partner(0)) continue;
            int[] n = w.rivals.computeIfAbsent(g.players[q].name, k -> new int[2]);
            n[0]++;
            if (Records.ahead(g, q)) n[1]++;
        }
    }
}