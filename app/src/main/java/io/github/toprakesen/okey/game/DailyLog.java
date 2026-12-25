package io.github.toprakesen.okey.game;

import java.time.LocalDate;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/** "Günün eli": the same 101 hand for everybody on a day, and what the human made of each. */
public final class DailyLog {
    /** Rivals are of medium strength for everybody, whatever the settings say. */
    public static final int LEVEL = 1;
    private static final int KEEP = 400;

    /** Penalty and place, by date. */
    private final TreeMap<LocalDate, int[]> days = new TreeMap<>();

    public DailyLog(String saved) {
        if (saved == null) return;
        for (String x : saved.split(";")) {
            String[] f = x.split(":");
            if (f.length != 3) continue;
            try {
                days.put(LocalDate.parse(f[0]), new int[]{Integer.parseInt(f[1]), Integer.parseInt(f[2])});
            } catch (RuntimeException ignored) { /* a damaged entry is left out */ }
        }
    }

    public String save() {
        while (days.size() > KEEP) days.pollFirstEntry();
        StringBuilder b = new StringBuilder();
        for (Map.Entry<LocalDate, int[]> e : days.entrySet())
            b.append(b.length() > 0 ? ";" : "").append(e.getKey()).append(':').append(e.getValue()[0]).append(':').append(e.getValue()[1]);
        return b.toString();
    }

    public static long seed(LocalDate day) { return day.toEpochDay() * 1_000_003L + 101; }

    public static Game game(LocalDate day, String myName) {
        return new Game(Game.Mode.YUZBIR, Rivals.table(myName, new Random(seed(day) + 1)), 1, 20, seed(day));
    }

    /** {penalty, place} or null. */
    public int[] get(LocalDate day) { return days.get(day); }

    /** Only the first result of a day counts. */
    public boolean add(LocalDate day, int penalty, int place) {
        if (days.containsKey(day)) return false;
        days.put(day, new int[]{penalty, place});
        return true;
    }

    public int played() { return days.size(); }

    /** Days in a row up to today (or yesterday, while today's hand is still to be played). */
    public int streak(LocalDate today) {
        LocalDate d = days.containsKey(today) ? today : today.minusDays(1);
        int n = 0;
        while (days.containsKey(d)) { n++; d = d.minusDays(1); }
        return n;
    }

    public Integer best() {
        Integer b = null;
        for (int[] r : days.values()) if (b == null || r[0] < b) b = r[0];
        return b;
    }
}