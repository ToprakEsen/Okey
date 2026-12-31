package io.github.toprakesen.okey.game;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * A league that lasts a week: the human and eleven rivals, seven rounds at tables of four. The human plays whenever there is time;
 * the other two tables of a round are drawn by lot, so everybody has always played the same number of games. On Monday the best three
 * go up and the last three go down. A week without a single game changes nothing.
 */
public final class League {
    public static final String ME = "*";
    public static final String[] NAMES = {"Mahalle Ligi", "İlçe Ligi", "Türkiye Ligi", "Ustalar Ligi"};
    public static final int SIZE = 12, ROUNDS = 7, MOVE = 3, HANDS = 2, START = 6;
    /** For the first to the last at a table. */
    private static final int[] POINTS = {5, 3, 1, 0}, LEVEL = {0, 1, 2, 2};

    public static final class Row {
        public final String name;
        private final int[] places = new int[4];
        /** How strong this rival is this week, and how often the human has met them. */
        private double form;
        private int met;

        private Row(String name) { this.name = name; }

        public boolean me() { return name.equals(ME); }
        public int first() { return places[0]; }
        public int points() { int n = 0; for (int i = 0; i < 4; i++) n += places[i] * POINTS[i]; return n; }
    }

    /** How an earlier week ended; move: 1 up, -1 down. */
    public static final class Past {
        public final LocalDate monday;
        public final int tier, place, move;

        private Past(LocalDate monday, int tier, int place, int move) { this.monday = monday; this.tier = tier; this.place = place; this.move = move; }

        public String text() {
            return NAMES[tier] + "'ni " + place + ". bitirdin" + (move > 0 ? ": " + NAMES[tier + 1] + "'ne çıktın!" : move < 0 ? ": " + NAMES[tier - 1] + "'ne düştün." : ".");
        }
    }

    private int tier, played;
    private LocalDate monday;
    private long seed;
    private final List<Row> rows = new ArrayList<>();
    private Past last;

    /** What cannot be read begins in the lowest league. */
    public League(String saved, LocalDate today, long seed) {
        if (saved != null) try {
            read(saved);
            return;
        } catch (RuntimeException e) { /* a new one */ }
        tier = 0;
        last = null;
        begin(Weeks.monday(today), seed);
    }

    private void begin(LocalDate monday, long seed) {
        this.monday = monday;
        this.seed = seed;
        played = 0;
        rows.clear();
        rows.add(new Row(ME));
        for (String n : Rivals.shuffled(new Random(seed)).subList(0, SIZE - 1)) rows.add(new Row(n));
        forms();
    }

    private void forms() {
        Random r = new Random(seed ^ 0x5DEECE66DL);
        for (Row p : rows) p.form = r.nextGaussian() * 0.6;
    }

    public int tier() { return tier; }
    public String name() { return NAMES[tier]; }
    public int level() { return LEVEL[tier]; }
    /** The highest league plays 101 with rising openings. */
    public boolean doubling() { return tier == NAMES.length - 1; }
    public int played() { return played; }
    public int left() { return ROUNDS - played; }
    public LocalDate monday() { return monday; }
    /** The last week with a game in it, or null. */
    public Past last() { return last; }
    public static int points(int place) { return POINTS[place - 1]; }

    /** Best first. */
    public List<Row> table() {
        List<Row> l = new ArrayList<>(rows);
        l.sort((a, b) -> {
            if (a.points() != b.points()) return b.points() - a.points();
            for (int i = 0; i < 3; i++) if (a.places[i] != b.places[i]) return b.places[i] - a.places[i];
            return 0; // the order of the list: the human before the others
        });
        return l;
    }

    /** The human's place, from 1. */
    public int place() { return table().indexOf(rows.get(0)) + 1; }

    /** Where this place leads: 1 up, -1 down. */
    public int move(int place) { return place <= MOVE && tier < NAMES.length - 1 ? 1 : place > SIZE - MOVE && tier > 0 ? -1 : 0; }

    /** Whom the human meets in the next round: those met least so far. */
    private List<Row> opponents() {
        List<Row> l = new ArrayList<>(rows.subList(1, SIZE));
        Collections.shuffle(l, new Random(seed * 31 + played));
        l.sort((a, b) -> a.met - b.met);
        return l.subList(0, 3);
    }

    public String[] rivals() {
        List<Row> l = opponents();
        return new String[]{l.get(0).name, l.get(1).name, l.get(2).name};
    }

    public Game game(Game.Mode mode, String me, long seed) {
        String[] r = rivals();
        return new Game(mode, new String[]{me, r[0], r[1], r[2]}, HANDS, START, seed, false, doubling());
    }

    /** The human's game of this round is over. ranking: seats from best to worst, as in game(). */
    public void finish(int[] ranking) {
        if (left() == 0) return;
        List<Row> t = new ArrayList<>(opponents());
        t.add(0, rows.get(0));
        for (int i = 0; i < 4; i++) t.get(ranking[i]).places[i]++;
        others(t.subList(1, 4));
    }

    /** A round without the human: the three play it among themselves. */
    private void absent() {
        List<Row> t = new ArrayList<>(opponents());
        draw(t, new Random(seed * 37 + played));
        others(t);
    }

    private void others(List<Row> met) {
        List<Row> rest = new ArrayList<>(rows.subList(1, SIZE));
        rest.removeAll(met);
        for (Row r : met) r.met++;
        Random rnd = new Random(seed * 41 + played);
        Collections.shuffle(rest, rnd);
        for (int i = 0; i < rest.size(); i += 4) draw(rest.subList(i, i + 4), rnd);
        played++;
    }

    private static void draw(List<Row> table, Random rnd) {
        double[] v = new double[table.size()];
        Integer[] o = new Integer[v.length];
        for (int i = 0; i < v.length; i++) { v[i] = table.get(i).form + rnd.nextGaussian(); o[i] = i; }
        Arrays.sort(o, (a, b) -> Double.compare(v[b], v[a]));
        for (int i = 0; i < o.length; i++) table.get(o[i]).places[i]++;
    }

    /** When a new week has begun, ends the old league and starts the next one; true when it did. */
    public boolean roll(LocalDate today) {
        LocalDate m = Weeks.monday(today);
        if (m.equals(monday) || m.equals(monday.minusWeeks(1))) return false; // a clock set back a little begins nothing
        if (m.isAfter(monday) && played > 0) {
            while (left() > 0) absent();
            int place = place(), move = move(place);
            last = new Past(monday, tier, place, move);
            tier += move;
        }
        begin(m, seed * 0x5851F42DL + m.toEpochDay());
        return true;
    }

    public String save() {
        StringBuilder b = new StringBuilder().append(tier).append(';').append(monday.toEpochDay()).append(';').append(seed).append(';').append(played).append(';');
        for (Row r : rows) {
            b.append(r.name).append(':').append(r.met);
            for (int n : r.places) b.append(':').append(n);
            b.append(',');
        }
        b.append(';');
        if (last != null) b.append(last.monday.toEpochDay()).append(':').append(last.tier).append(':').append(last.place).append(':').append(last.move);
        return b.toString();
    }

    private void read(String s) {
        String[] f = s.split(";", -1);
        tier = between(f[0], 0, NAMES.length - 1);
        monday = Weeks.monday(LocalDate.ofEpochDay(Long.parseLong(f[1])));
        seed = Long.parseLong(f[2]);
        played = between(f[3], 0, ROUNDS);
        rows.clear();
        int games = 0;
        for (String x : f[4].split(",")) {
            String[] v = x.split(":");
            Row r = new Row(v[0]);
            r.met = between(v[1], 0, ROUNDS);
            for (int i = 0; i < 4; i++) games += r.places[i] = between(v[2 + i], 0, ROUNDS);
            rows.add(r);
        }
        if (rows.size() != SIZE || !rows.get(0).me() || games > SIZE * played) throw new IllegalArgumentException("table");
        forms();
        if (f[5].isEmpty()) return;
        String[] p = f[5].split(":");
        int t = between(p[1], 0, NAMES.length - 1), move = between(p[3], -1, 1);
        between(Integer.toString(t + move), 0, NAMES.length - 1);
        last = new Past(LocalDate.ofEpochDay(Long.parseLong(p[0])), t, between(p[2], 1, SIZE), move);
    }

    private static int between(String s, int min, int max) {
        int n = Integer.parseInt(s);
        if (n < min || n > max) throw new IllegalArgumentException(s);
        return n;
    }
}
