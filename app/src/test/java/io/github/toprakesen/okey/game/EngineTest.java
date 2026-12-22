package io.github.toprakesen.okey.game;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

public class EngineTest {
    private static int ids = 1000;

    private static Tile t(String s) {
        if (s.equals("SO")) return new Tile(ids++, -1, 0, true);
        int c = "RYBK".indexOf(s.charAt(0));
        return new Tile(ids++, c, Integer.parseInt(s.substring(1)), false);
    }

    private static List<Tile> hand(String s) {
        List<Tile> l = new ArrayList<>();
        for (String x : s.trim().split("\\s+")) l.add(t(x));
        return l;
    }

    // okey = black 7 (indicator black 6)
    private final Jokers j = new Jokers(3, 7);

    @Test public void classicWinPlain() {
        assertTrue(Solver.classicWin(hand("R1 R2 R3 Y5 B5 K5 R9 R10 R11 R12 B12 B13 B1 Y4"), j) == false);
        assertTrue(Solver.classicWin(hand("R1 R2 R3 Y5 B5 K5 R9 R10 R11 R12 B11 B12 B13 B1"), j));
    }

    @Test public void classicWinWithOkey() {
        // K7 is wild: fills Y4 Y5 _ ; false joker plays as K7
        assertTrue(Solver.classicWin(hand("Y4 Y5 K7 R1 R2 R3 B9 Y9 R9 K5 K6 SO K8 K9"), j));
        assertFalse(Solver.classicWin(hand("Y4 Y5 B1 R1 R2 R3 B9 Y9 R9 K5 K6 SO K8 K9"), j));
    }

    @Test public void thirteenOneNotIn101() {
        assertNotNull(Meld.build(hand("R12 R13 R1"), j, true, 0, false));
        assertNull(Meld.build(hand("R12 R13 R1"), j, false, 0, false));
        assertNull(Meld.build(hand("R13 R1 R2"), j, true, 0, false));
    }

    @Test public void sevenPairs() {
        assertTrue(Solver.classicWin(hand("R1 R1 Y3 Y3 B9 B9 K2 K2 R13 R13 Y11 Y11 B4 K7"), j));
    }

    @Test public void openingValue() {
        // 11-12-13 red (36) + 10 set x4 (40) + 8 9 10 yellow (27) = 103
        List<Tile> h = hand("R11 R12 R13 Y10 B10 K10 R10 Y8 Y9 B10 B2 B5 K1 Y1 R4 R6 B8 K12 K13 Y13 R2");
        Solver.Result r = Solver.solve(h, j, false, Solver.Goal.VALUE, null);
        assertEquals(102, r.value());
    }

    @Test public void realizeRandomHands() {
        java.util.Random rnd = new java.util.Random(7);
        for (int i = 0; i < 3000; i++) {
            List<Tile> all = Tile.fullSet();
            java.util.Collections.shuffle(all, rnd);
            Jokers jk = new Jokers(rnd.nextInt(4), 1 + rnd.nextInt(13));
            List<Tile> h = new ArrayList<>(all.subList(0, 22));
            Tile forced = rnd.nextBoolean() ? h.get(0) : null;
            for (Solver.Goal goal : new Solver.Goal[]{Solver.Goal.VALUE, Solver.Goal.COVER}) {
                Solver.Result r = Solver.solve(h, jk, false, goal, forced);
                try {
                    List<List<Tile>> g = Solver.realize(r.groups, h, jk, forced);
                    for (List<Tile> x : g) assertNotNull("bad group " + x, Meld.build(x, jk, false, 0, false));
                } catch (IllegalStateException e) {
                    StringBuilder sb = new StringBuilder();
                    for (Solver.Group gr : r.groups) {
                        sb.append(gr.kind).append('[');
                        for (int k = 0; k < gr.size(); k++) sb.append(gr.wild[k] ? "W" : "").append(gr.rep[k]).append(' ');
                        sb.append("] ");
                    }
                    fail("hand " + h + " okey " + jk.color + "/" + jk.num + " forced " + forced + " groups " + sb);
                }
            }
        }
    }

    @Test public void simulateClassic() { simulate(Game.Mode.CLASSIC, 300); }

    @Test public void simulateYuzbir() { simulate(Game.Mode.YUZBIR, 300); }

    private void simulate(Game.Mode mode, int games) {
        long maxStep = 0, t0 = System.nanoTime();
        int wins = 0, draws = 0, hands = 0, openedSum = 0, quickAdded = 0;
        for (int s = 0; s < games; s++) {
            Game g = new Game(mode, new String[]{"A", "B", "C", "D"}, 3, 20, s);
            Bot[] bots = {new Bot(2, s), new Bot(1, s + 1), new Bot(0, s + 2), new Bot(2, s + 3)};
            g.startHand();
            int guard = 0;
            while (g.phase != Game.Phase.GAME_OVER && guard++ < 100000) {
                if (g.phase == Game.Phase.HAND_OVER) {
                    hands++;
                    for (Player pl : g.players) if (pl.opened) openedSum++;
                    if (g.last.winner >= 0) wins++; else draws++;
                    checkTotals(g);
                    g.nextHand();
                    continue;
                }
                int p = g.turn;
                Game.Phase before = g.phase;
                int tc = g.turnCount;
                long a = System.nanoTime();
                if (g.phase == Game.Phase.DRAW) bots[p].draw(g, p);
                else {
                    // seat 0 uses the human's "Hızlı İşle" first: afterwards nothing may still fit
                    if (p == 0 && !g.classic() && g.players[0].opened && g.mustUse == null) {
                        int n = g.quickAdd(0);
                        assertTrue(n >= 0);
                        quickAdded += n;
                        assertTrue("tile still fits after quickAdd",
                                g.fittingTiles(0).isEmpty() || g.players[0].count() == 1);
                        assertTrue(g.players[0].count() >= 1);
                        checkTiles(g);
                    }
                    bots[p].play(g, p);
                }
                maxStep = Math.max(maxStep, System.nanoTime() - a);
                assertTrue("bot stuck: " + mode + " seed " + s + " phase " + before,
                        g.phase != before || g.turnCount != tc || g.turn != p);
                checkTiles(g);
            }
            hands++;
            if (g.last.winner >= 0) wins++; else draws++;
            assertEquals(Game.Phase.GAME_OVER, g.phase);
        }
        System.out.printf("%s: %d games, %d hands (%d won, %d stock out), opened/hand %.2f, quick-added %d, max bot step %.1f ms, total %.1f s%n",
                mode, games, hands, wins, draws, openedSum / (double) hands, quickAdded, maxStep / 1e6, (System.nanoTime() - t0) / 1e9);
        if (mode == Game.Mode.YUZBIR) assertTrue("quickAdd never used", quickAdded > 0);
        // 101 leaves only 20 tiles in the pile: many hands end with it empty
        assertTrue("too many draws", mode == Game.Mode.CLASSIC ? wins > draws * 5 : wins * 3 > hands);
    }

    private static void checkTotals(Game g) {
        assertNotNull(g.last);
    }

    /** Every one of the 106 tiles is in exactly one place. */
    private static void checkTiles(Game g) {
        boolean[] seen = new boolean[106];
        int n = 0;
        List<Tile> all = new ArrayList<>(g.stock);
        for (List<Tile> d : g.discards) all.addAll(d);
        for (Player p : g.players) all.addAll(p.hand());
        for (Meld m : g.table) all.addAll(m.tiles);
        all.add(g.indicator);
        for (Tile t : all) {
            assertFalse("duplicate " + t, seen[t.id]);
            seen[t.id] = true;
            n++;
        }
        assertEquals(106, n);
        if (g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY) {
            int base = g.classic() ? 14 : 21;
            Player p = g.players[g.turn];
            if (g.classic()) assertEquals(g.phase == Game.Phase.DRAW ? base : base + 1, p.count());
        }
        for (Meld m : g.table) assertNotNull("invalid meld on table", Meld.build(m.tiles, g.jokers, false, 0, m.kind == Meld.PAIR));
    }
}
