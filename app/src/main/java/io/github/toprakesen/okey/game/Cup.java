package io.github.toprakesen.okey.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * A knock-out tournament: 16 players at tables of four. The best two of each table go on (16, 8, 4) and meet those of the table beside it;
 * whoever wins the last table wins the cup. The human is "*" and always sits at the first table.
 */
public final class Cup {
    public static final String ME = "*";
    public static final String[] ROUNDS = {"İlk tur", "Yarı final", "Final"};
    private static final int[] HANDS = {1, 2, 3}, POINTS = {4, 6, 8};

    public final Game.Mode mode;
    /** Who played in each round (16, 8, 4 names; every four are one table), last the winner alone. */
    public final List<List<String>> rounds = new ArrayList<>();
    public int round;
    public boolean won, out;

    private Cup(Game.Mode mode) { this.mode = mode; }

    public static Cup start(Game.Mode mode, Random rnd) {
        List<String> l = Rivals.shuffled(rnd);
        l.add(0, ME);
        Cup c = new Cup(mode);
        c.rounds.add(l);
        return c;
    }

    /** Who is still in. */
    public List<String> alive() { return rounds.get(rounds.size() - 1); }

    public boolean running() { return !won && !out; }

    /** Rivals get stronger each round. */
    public int level() { return round; }

    public int hands() { return HANDS[round]; }

    public int points() { return POINTS[round]; }

    public Game game(String myName, long seed) {
        String[] names = {myName, alive().get(1), alive().get(2), alive().get(3)};
        return new Game(mode, names, hands(), points(), seed);
    }

    /** The human's table is over. ranking: seats from best to worst. The other tables are drawn by lot. */
    public void finish(int[] ranking, Random rnd) {
        if (!running()) return;
        List<String> alive = alive();
        if (round == 2) {
            won = ranking[0] == 0;
            out = !won;
            rounds.add(Collections.singletonList(alive.get(ranking[0])));
            return;
        }
        List<String> next = new ArrayList<>(Arrays.asList(alive.get(ranking[0]), alive.get(ranking[1])));
        for (int t = 4; t < alive.size(); t += 4) {
            List<String> table = new ArrayList<>(alive.subList(t, t + 4));
            Collections.shuffle(table, rnd);
            next.addAll(table.subList(0, 2));
        }
        out = !next.remove(ME);
        if (!out) next.add(0, ME); // two tables next to each other meet in one
        rounds.add(next);
        if (!out) round++;
    }

    public String save() {
        StringBuilder b = new StringBuilder(mode.name() + ";" + round + ";" + (won ? "won" : out ? "out" : "on"));
        for (List<String> r : rounds) b.append(';').append(String.join(",", r));
        return b.toString();
    }

    /** Null when there is nothing (readable) to load. */
    public static Cup load(String s) {
        if (s == null) return null;
        try {
            String[] f = s.split(";");
            Cup c = new Cup(Game.Mode.valueOf(f[0]));
            c.round = Integer.parseInt(f[1]);
            c.won = f[2].equals("won");
            c.out = f[2].equals("out");
            for (int i = 3; i < f.length; i++) c.rounds.add(new ArrayList<>(Arrays.asList(f[i].split(","))));
            for (int i = 0; i < c.rounds.size(); i++) if (c.rounds.get(i).size() != (i == 3 ? 1 : 16 >> i)) return null;
            if (c.round < 0 || c.round > 2 || c.rounds.size() != c.round + (c.running() ? 1 : 2) || c.running() && !c.alive().get(0).equals(ME)) return null;
            return c;
        } catch (RuntimeException e) {
            return null;
        }
    }
}