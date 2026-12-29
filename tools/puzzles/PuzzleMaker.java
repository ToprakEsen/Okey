package io.github.toprakesen.okey.game;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Looks for puzzles in games that bots play among themselves and writes app/src/main/res/raw/puzzles.txt.
 * tools/puzzles/make.ps1 compiles and runs it. args: file, seconds for each kind, puzzles of each kind.
 */
public final class PuzzleMaker {
    private static final class Found {
        final String head, save; final double hard; final long seed;
        Found(String head, String save, double hard, long seed) { this.head = head; this.save = save; this.hard = hard; this.seed = seed; }
    }

    public static void main(String[] a) throws Exception {
        int seconds = Integer.parseInt(a[1]), want = Integer.parseInt(a[2]);
        StringBuilder out = new StringBuilder();
        for (Puzzle.Kind k : Puzzle.Kind.values()) {
            List<Found> all = Collections.synchronizedList(new ArrayList<>());
            long end = System.nanoTime() + seconds * 1_000_000_000L;
            Thread[] ts = new Thread[Math.max(1, Runtime.getRuntime().availableProcessors() / 2)];
            for (int t = 0; t < ts.length; t++) {
                final int n = t;
                ts[t] = new Thread(() -> { for (long s = n; System.nanoTime() < end; s += ts.length) play(k, s, all); });
                ts[t].start();
            }
            for (Thread t : ts) t.join();
            all.sort(Comparator.comparingDouble((Found f) -> f.hard).thenComparingLong(f -> f.seed));
            System.out.println(k + ": " + all.size() + " found, hardness " + (all.isEmpty() ? "-" : all.get(0).hard + " to " + all.get(all.size() - 1).hard));
            // evenly from easy to hard
            for (int i = 0; i < want && !all.isEmpty(); i++) {
                Found f = all.get((int) Math.round(i * (all.size() - 1) / (double) Math.max(1, want - 1)));
                System.out.println("  " + f.hard + " seed " + f.seed);
                out.append('=').append(k).append(f.head).append('\n').append(f.save);
            }
        }
        Files.writeString(Path.of(a[0]), out.toString());
    }

    /** One hand; at most one puzzle comes out of it. */
    private static void play(Puzzle.Kind k, long seed, List<Found> all) {
        List<String> n = Rivals.shuffled(new Random(seed));
        Game g = new Game(k == Puzzle.Kind.WAIT ? Game.Mode.CLASSIC : Game.Mode.YUZBIR, n.subList(0, 4).toArray(new String[0]), 1, 20, seed * 7919 + 13);
        Bot[] b = new Bot[4];
        for (int i = 0; i < 4; i++) b[i] = new Bot(2, seed * 4 + i, Rivals.styleOf(n.get(i)));
        g.startHand();
        for (int i = 0; i < 400; i++) {
            if (g.phase == Game.Phase.DRAW) { b[g.turn].draw(g, g.turn); }
            else if (g.phase == Game.Phase.PLAY) {
                if (g.turnCount >= 4 && g.mustUse == null) {
                    Found f = look(k, g, seed);
                    if (f != null) { all.add(f); return; }
                }
                b[g.turn].play(g, g.turn);
            } else return;
        }
    }

    private static Found look(Puzzle.Kind k, Game g, long seed) {
        int p = g.turn;
        Player me = g.players[p];
        int wild = 0;
        for (Tile t : me.hand()) if (g.jokers.isWild(t)) wild++;
        if (k == Puzzle.Kind.OPEN) {
            if (me.opened || Solver.pairCount(me.hand(), g.jokers) >= 5) return null;
            int v = g.bestOpeningValue(p);
            if (v < 101 || v > 112 || g.bestOpening(p) == null) return null;
            int easy = greedy(me.hand(), g.jokers);
            if (easy >= 101) return null;
            Game shown = Game.load(turned(g, p, true), 1);
            for (int i = 0; i < 2; i++) { // the sorting keys alone must not solve it
                Puzzle.plain(shown.players[0], shown.jokers, i == 1);
                if (Puzzle.value(Puzzle.arranged(shown.players[0], shown.jokers), shown.jokers) >= 101) return null;
            }
            return new Found("", turned(g, p, true), (112 - v) + (101 - easy) * .6 + wild * 6, seed);
        }
        if (k == Puzzle.Kind.WAIT) {
            if (g.finishingTile(p) != null) return null;
            Game me0 = Game.load(turned(g, p, true), 1);
            Map<Integer, Integer> w = Puzzle.waits(me0);
            List<Integer> v = new ArrayList<>(new java.util.TreeSet<>(w.values()));
            if (v.size() < 3) return null;
            int best = v.get(v.size() - 1), next = v.get(v.size() - 2);
            if (best < 4 || next < 1) return null;
            java.util.Set<Integer> faces = new java.util.HashSet<>();
            for (Tile t : me0.players[0].hand()) if (w.get(t.id) == best) faces.add(t.fake ? 52 : t.color * 13 + t.num);
            if (faces.size() != 1) return null;
            StringBuilder s = new StringBuilder(" ");
            for (Map.Entry<Integer, Integer> e : new java.util.TreeMap<>(w).entrySet()) s.append(s.length() > 1 ? "," : "").append(e.getKey()).append(':').append(e.getValue());
            int ways = 0;
            for (int x : new java.util.TreeSet<>(w.values())) if (x > 0) ways++;
            return new Found(s.toString(), turned(g, p, true), ways * 6 - (best - next) * 1.5 + wild * 3, seed);
        }
        if (!me.opened || me.count() < 5 || me.count() > 9) return null;
        for (Player q : g.players) if (q.pairsOpened) return null;
        String save = turned(g, p, false);
        if (simple(save, true) || simple(save, false)) return null;
        List<Puzzle.Step> way = Puzzle.finish(Game.load(save, 1));
        if (way == null) return null;
        int swaps = 0;
        for (Puzzle.Step s : way) if (s.swap) swaps++;
        return new Found("", save, way.size() * 4 + me.count() + swaps * 3, seed);
    }

    /** What the keys of the table do by themselves, in either order. */
    private static boolean simple(String save, boolean addFirst) {
        Game g = Game.load(save, 1);
        for (int i = 0; i < 6; i++) {
            if (addFirst || i > 0) g.quickAdd(0);
            g.layMelds(0, g.moreMelds(0));
        }
        g.quickAdd(0);
        return g.players[0].count() == 1;
    }

    /** The biggest meld, then the biggest of the rest, and so on: how people begin. */
    private static int greedy(List<Tile> hand, Jokers j) {
        List<Tile> h = new ArrayList<>(hand);
        int sum = 0;
        while (true) {
            List<Tile> best = null;
            int bv = 0;
            int n = h.size();
            for (int c = 0; c < 4; c++) for (int lo = 1; lo <= 11; lo++) for (int hi = lo + 2; hi <= 13; hi++) {
                List<Tile> m = pick(h, j, c, lo, hi);
                if (m == null) continue;
                Meld b = Meld.build(m, j, false, 0, false);
                if (b != null && b.value() > bv) { bv = b.value(); best = m; }
            }
            for (int num = 1; num <= 13; num++) {
                List<Tile> m = new ArrayList<>();
                for (int c = 0; c < 4; c++) for (Tile t : h) if (!j.isWild(t) && j.c(t) == c && j.n(t) == num) { m.add(t); break; }
                if (m.size() >= 3 && num * m.size() > bv) { bv = num * m.size(); best = m; }
            }
            if (best == null || h.size() == best.size()) return sum;
            sum += bv;
            h.removeAll(best);
            if (h.size() == n) return sum;
        }
    }

    private static List<Tile> pick(List<Tile> h, Jokers j, int c, int lo, int hi) {
        List<Tile> m = new ArrayList<>();
        for (int n = lo; n <= hi; n++) {
            Tile f = null;
            for (Tile t : h) if (!j.isWild(t) && j.c(t) == c && j.n(t) == n) { f = t; break; }
            if (f == null) return null;
            m.add(f);
        }
        return m;
    }

    /** The game as this player sees it from seat 0; sorted: the tiles by colour only, so that nothing is given away. */
    private static String turned(Game g, int p, boolean sorted) {
        List<Tile> h = g.players[p].hand();
        Solver.sortPlain(h, g.jokers);
        g.players[p].arrange(Collections.emptyList(), h);
        StringBuilder b = new StringBuilder();
        String[] ps = new String[4], ds = new String[4];
        for (String l : g.save().split("\n")) {
            if (l.matches("p\\d=.*")) { ps[(l.charAt(1) - '0' - p + 4) % 4] = l.substring(3); continue; }
            if (l.matches("d\\d=.*")) { ds[(l.charAt(1) - '0' - p + 4) % 4] = l.substring(3); continue; }
            if (l.startsWith("turn=") || l.startsWith("dealer=")) { int eq = l.indexOf('='); l = l.substring(0, eq + 1) + (Integer.parseInt(l.substring(eq + 1)) - p + 4) % 4; }
            else if (l.startsWith("show=")) l = "show=0,0,0,0";
            else if (l.startsWith("okeyBy=") && l.length() > 7) {
                StringBuilder o = new StringBuilder("okeyBy=");
                for (String x : l.substring(7).split(",")) o.append(o.length() > 7 ? "," : "").append(x.split("-")[0]).append('-').append((Integer.parseInt(x.split("-")[1]) - p + 4) % 4);
                l = o.toString();
            } else if (l.startsWith("m=")) { String[] f = l.split("\\|", 3); l = f[0] + "|" + (Integer.parseInt(f[1]) - p + 4) % 4 + "|" + f[2]; }
            b.append(l).append('\n');
        }
        for (int i = 0; i < 4; i++) b.append("p").append(i).append('=').append(ps[i]).append('\n').append("d").append(i).append('=').append(ds[i]).append('\n');
        return b.toString();
    }
}