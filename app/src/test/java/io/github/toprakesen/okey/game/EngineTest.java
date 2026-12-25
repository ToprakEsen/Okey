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

    /** Seat 0 has opened and holds these tiles; the melds lie on the table. okey = black 7. */
    private Game table(String rack, String... melds) {
        Game g = new Game(Game.Mode.YUZBIR, new String[]{"A", "B", "C", "D"}, 3, 20, 1);
        g.startHand();
        g.jokers = j;
        g.turn = 0;
        g.phase = Game.Phase.PLAY;
        g.players[0].opened = true;
        g.players[0].arrange(new ArrayList<>(), hand(rack));
        for (String m : melds) g.table.add(Meld.build(hand(m), j, false, 1, true));
        return g;
    }

    @Test public void takeOkeyFromRun() {
        // the okey stands for red 13
        Game g = table("R13 R10 Y1", "R11 R12 K7");
        Tile r13 = g.players[0].hand().stream().filter(x -> x.num == 13).findFirst().get();
        assertSame(r13, g.okeyTaker(0));
        assertNotNull(g.discardPenalty(0, r13));
        int slot = g.players[0].slotOf(r13);
        assertNull(g.addToMeld(0, r13, 0));
        assertEquals(3, g.players[0].count());
        assertTrue(j.isWild(g.players[0].rack[slot]));
        assertSame(r13, g.table.get(0).tiles.get(2));
        assertNull(g.okeyTaker(0));
        // in the middle too, and the false joker is a plain black 7
        Game k = table("SO Y1", "K6 K7 K8");
        assertNull(k.addToMeld(0, k.okeyTaker(0), 0));
        assertTrue(k.table.get(0).tiles.get(1).fake);
    }

    @Test public void takeOkeyFromSetNeedsFourTiles() {
        Game g = table("R12 K12 Y1", "Y12 B12 K7");
        assertNull(g.okeyTaker(0)); // could be red or black
        assertEquals(2, g.quickAdd(0)); // the first completes the four, the second takes the okey
        assertEquals(2, g.players[0].count());
        assertEquals(4, g.table.get(0).tiles.size());
        for (int i = 0; i < 4; i++) { // colours in order
            assertFalse(j.isWild(g.table.get(0).tiles.get(i)));
            assertEquals(i, g.table.get(0).tiles.get(i).color);
        }
        assertTrue(g.players[0].hand().stream().anyMatch(j::isWild));
    }

    @Test public void takeOkeyFromPairAndLimits() {
        Game g = table("R5 Y1", "R5 K7");
        assertNull(g.addToMeld(0, g.okeyTaker(0), 0));
        assertNotNull(Meld.build(g.table.get(0).tiles, j, false, 0, true));
        // two okeys as a pair stand for nothing; an okey is never swapped for an okey
        assertNull(table("SO R5", "K7 K7").okeyTaker(0));
        assertNull(table("K7 R5", "R11 R12 K7").okeyTaker(0));
        // not before opening
        Game n = table("R13 Y1", "R11 R12 K7");
        n.players[0].opened = false;
        assertNotNull(n.addToMeld(0, n.okeyTaker(0), 0));
        // with the last tile it is allowed, the okey is then thrown to finish
        Game last = table("R13", "R11 R12 K7");
        assertNull(last.addToMeld(0, last.okeyTaker(0), 0));
        assertNull(last.discard(0, last.players[0].hand().get(0)));
        assertTrue(last.last.okey);
    }

    @Test public void lostOkeyPenalty() {
        // off: nobody pays
        Game off = table("R13 Y1", "R11 R12 K7");
        assertNull(off.addToMeld(0, off.okeyTaker(0), 0));
        assertEquals(0, off.players[1].handPenalty);
        // on: seat 1 laid it
        Game on = table("R13 Y1", "R11 R12 K7");
        on.okeyPenalty = true;
        assertNull(on.addToMeld(0, on.okeyTaker(0), 0));
        assertEquals(101, on.players[1].handPenalty);
        assertEquals(0, on.players[0].handPenalty);
        // seat 0 added the okey to seat 1's run itself: taking it back is free
        Game own = table("K7 R13 Y1", "R10 R11 R12");
        own.okeyPenalty = true;
        for (Tile t : own.players[0].hand()) if (j.isWild(t)) assertNull(own.addToMeld(0, t, 0));
        assertNull(own.addToMeld(0, own.okeyTaker(0), 0));
        for (Player p : own.players) assertEquals(0, p.handPenalty);
        // seat 2 added it to seat 1's run: seat 2 pays, not the owner of the run; also after a save
        Game g = new Game(Game.Mode.YUZBIR, new String[]{"A", "B", "C", "D"}, 3, 20, 5);
        g.okeyPenalty = true;
        g.startHand();
        assertTrue(Game.load(g.save(), 1).okeyPenalty);
        assertFalse(Game.load(g.save().replace("okeyPenalty=1\n", "").replace("okeyBy=\n", ""), 1).okeyPenalty); // old save
        Game two = table("R13 Y1", "R10 R11 R12");
        two.okeyPenalty = true;
        two.turn = 2;
        two.players[2].opened = true;
        two.players[2].arrange(new ArrayList<>(), hand("K7 Y1"));
        for (Tile t : two.players[2].hand()) if (j.isWild(t)) assertNull(two.addToMeld(2, t, 0));
        two.turn = 0;
        assertNull(two.addToMeld(0, two.okeyTaker(0), 0));
        assertEquals(101, two.players[2].handPenalty);
        assertEquals(0, two.players[1].handPenalty);
        // eşli: the partner's okey is free
        Game e = new Game(Game.Mode.YUZBIR, new String[]{"A", "B", "C", "D"}, 3, 20, 1, true, false);
        e.startHand();
        e.okeyPenalty = true; e.jokers = j; e.turn = 0; e.phase = Game.Phase.PLAY;
        e.players[0].opened = true;
        e.players[0].arrange(new ArrayList<>(), hand("R13 Y1"));
        e.table.add(Meld.build(hand("R11 R12 K7"), j, false, 2, false));
        assertNull(e.addToMeld(0, e.okeyTaker(0), 0));
        assertEquals(0, e.players[2].handPenalty);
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

    @Test public void doublingBars() {
        Game g = new Game(Game.Mode.YUZBIR, new String[]{"A", "B", "C", "D"}, 3, 20, 1, false, true);
        g.startHand();
        assertEquals(101, g.pointsBar(0));
        g.players[1].opened = true; g.players[1].openPoints = 120;
        g.players[2].opened = true; g.players[2].pairsOpened = true; g.players[2].openPairs = 6;
        assertEquals(121, g.pointsBar(0));
        assertEquals(7, g.pairsBar(0));
        assertEquals(101, g.pointsBar(1)); // nobody else opened with points
        // eşli: seat 0's partner (2) has opened, so seat 0 needs only the base; seat 3 must beat team 0
        Game e = new Game(Game.Mode.YUZBIR, new String[]{"A", "B", "C", "D"}, 3, 20, 1, true, true);
        e.startHand();
        e.players[2].opened = true; e.players[2].openPoints = 130;
        assertEquals(101, e.pointsBar(0));
        assertEquals(131, e.pointsBar(3));
        assertEquals(131, e.pointsBar(1));
        // without katlamalı the bar never moves
        Game f = new Game(Game.Mode.YUZBIR, new String[]{"A", "B", "C", "D"}, 3, 20, 1, true, false);
        f.startHand();
        f.players[1].opened = true; f.players[1].openPoints = 150;
        assertEquals(101, f.pointsBar(0));
    }

    @Test public void saveRoundTripNames() {
        Game g = new Game(Game.Mode.YUZBIR, new String[]{"Ç|ağ=la\nx", "B", "C", "D"}, 5, 20, 3, true, true);
        g.startHand();
        String s = g.save();
        Game h = Game.load(s, 9);
        assertEquals(s, h.save());
        assertEquals("Ç|ağ=la\nx", h.players[0].name);
        assertTrue(h.partners && h.doubling);
        try { Game.load("nonsense", 1); fail(); } catch (IllegalArgumentException expected) { }
        try { Game.load(s.replace("p2=", "q2="), 1); fail(); } catch (IllegalArgumentException expected) { }
    }

    /** Bot games with seeds from .. from+games-1; the Sim*Test classes call this so they can run side by side. */
    static void simulate(Game.Mode mode, int from, int games, boolean partners, boolean doubling) {
        long maxStep = 0, t0 = System.nanoTime();
        int wins = 0, draws = 0, hands = 0, openedSum = 0, quickAdded = 0, saves = 0, partnerZero = 0;
        Bot hinter = new Bot(2, 77);
        int[] okeysTaken = {0}, okeysPaid = {0};
        Game.Listener counter = e -> { if (e.type == Game.EvType.TAKE_OKEY) okeysTaken[0]++; if (e.type == Game.EvType.PENALTY && e.text.contains("kaptırdı")) okeysPaid[0]++; };
        for (int s = from; s < from + games; s++) {
            Game g = new Game(mode, new String[]{"A", "B", "C", "D"}, 3, 20, s, partners, doubling);
            Bot[] bots = {new Bot(2, s), new Bot(1, s + 1), new Bot(0, s + 2), new Bot(2, s + 3)};
            g.setListener(counter);
            g.okeyPenalty = s % 2 == 0;
            g.startHand();
            int guard = 0;
            while (g.phase != Game.Phase.GAME_OVER && guard++ < 100000) {
                // save and load now and then, and play on with the loaded copy
                if (guard % 9 == 0 && (g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY)) {
                    String sv = g.save();
                    Game loaded = Game.load(sv, s * 31L + guard);
                    assertEquals(sv, loaded.save());
                    g = loaded;
                    g.setListener(counter);
                    saves++;
                    checkTiles(g);
                }
                if (g.phase == Game.Phase.HAND_OVER) {
                    if (partners && g.last != null && g.last.winner >= 0) {
                        int pt = Game.partner(g.last.winner);
                        assertEquals(g.players[pt].handPenalty, g.last.delta[pt] - 0);
                        partnerZero++;
                    }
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
                if (p == 0) {
                    // the hint button asks a bot; it must not change the game
                    String sv = g.save();
                    if (g.phase == Game.Phase.DRAW) hinter.suggestTake(g, 0);
                    else assertTrue(g.players[0].has(hinter.suggestDiscard(g, 0)));
                    assertEquals(sv, g.save());
                }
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
            if (partners) {
                int[] r = g.ranking();
                assertEquals(Game.team(r[0]), Game.team(r[1]));
                assertTrue(g.teamTotal(Game.team(r[0])) <= g.teamTotal(Game.team(r[2])));
                assertEquals(g.humanWon(), g.teamTotal(0) < g.teamTotal(1));
            } else if (!g.classic()) assertEquals(g.humanWon(), g.ranking()[0] == 0);
        }
        System.out.printf("%s%s%s: %d games, %d hands (%d won, %d stock out), opened/hand %.2f, quick-added %d, okeys taken %d, saves %d, max bot step %.1f ms, total %.1f s%n",
                mode, partners ? " eşli" : "", doubling ? " katlamalı" : "", games, hands, wins, draws, openedSum / (double) hands, quickAdded, okeysTaken[0], saves,
                maxStep / 1e6, (System.nanoTime() - t0) / 1e9);
        assertTrue(saves > games);
        if (partners) assertTrue("partner scoring never checked", partnerZero > 0);
        if (mode == Game.Mode.YUZBIR) assertTrue("quickAdd never used", quickAdded > 0);
        assertEquals("okeys taken off the table", mode == Game.Mode.YUZBIR, okeysTaken[0] > 0);
        assertEquals("okey penalties", mode == Game.Mode.YUZBIR, okeysPaid[0] > 0);
        assertTrue(okeysPaid[0] <= okeysTaken[0]);
        // 101 leaves only 20 tiles in the pile: many hands end with it empty
        // katlamalı: every opening has to beat the last one, so fewer players open and more hands run dry
        assertTrue("too many draws", mode == Game.Mode.CLASSIC ? wins > draws * 5 : doubling ? wins * 6 > hands : wins * 4 > hands); // about 1 in 3 is normal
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
