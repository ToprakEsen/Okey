package io.github.toprakesen.okey.game;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

/** 101: who opened with sets/runs may lay pairs once somebody else has opened with pairs. */
public class PairsAfterRunsTest {
    private static int ids = 5000;
    private final Jokers j = new Jokers(3, 7); // okey = black 7

    private static List<Tile> hand(String s) {
        List<Tile> l = new ArrayList<>();
        for (String x : s.trim().split("\\s+")) l.add(new Tile(ids++, "RYBK".indexOf(x.charAt(0)), Integer.parseInt(x.substring(1)), false));
        return l;
    }

    /** Seat 0 opened with sets/runs and is to play; opener (or -1) opened with pairs. */
    private Game game(String rack, int opener) {
        Game g = new Game(Game.Mode.YUZBIR, new String[]{"A", "B", "C", "D"}, 3, 20, 1);
        g.startHand();
        g.jokers = j;
        g.turn = 0;
        g.phase = Game.Phase.PLAY;
        g.players[0].opened = true;
        g.players[0].arrange(new ArrayList<>(), hand(rack));
        if (opener >= 0) g.players[opener].opened = g.players[opener].pairsOpened = true;
        return g;
    }

    /** The same, but seat 0 is to draw and may take this discard. */
    private Game discard(String rack, int opener, String tile) {
        Game g = game(rack, opener);
        g.phase = Game.Phase.DRAW;
        g.discards[3].addAll(hand(tile));
        return g;
    }

    private static void layAll(Game g) {
        for (List<Tile> m : g.moreMelds(0)) assertNull(g.layMeld(0, m));
    }

    private int okeys(Game g) {
        int n = 0;
        for (Tile t : g.players[0].hand()) if (j.isWild(t)) n++;
        return n;
    }

    @Test public void onlyWithAPairsOpener() {
        Game no = game("R5 R5 Y1 B9", -1);
        assertFalse(no.pairsAllowed(0));
        assertTrue(no.moreMelds(0).isEmpty());
        String e = no.layMeld(0, no.players[0].hand().subList(0, 2));
        assertTrue(e, e.contains("çiftten açan"));
        assertEquals(4, no.players[0].count());
        for (int q = 1; q < 4; q++) { // rival or the one across
            Game g = game("R5 R5 Y1 B9", q);
            assertNull(g.layMeld(0, g.players[0].hand().subList(0, 2)));
            assertEquals(Meld.PAIR, g.table.get(0).kind);
            assertEquals(0, g.table.get(0).owner);
            assertFalse(g.players[0].pairsOpened);
            assertNotNull(g.layMeld(0, g.players[0].hand())); // yellow 1, blue 9
        }
        Game closed = game("R5 R5 Y1 B9", 1);
        closed.players[0].opened = false;
        assertFalse(closed.pairsAllowed(0));
        assertNotNull(closed.layMeld(0, closed.players[0].hand().subList(0, 2)));
    }

    @Test public void pairsOpenerStillLaysOnlyPairs() {
        Game g = game("R5 R6 R7 Y1", 0);
        assertTrue(g.pairsAllowed(0));
        assertNotNull(g.layMeld(0, g.players[0].hand().subList(0, 3)));
        assertTrue(g.moreMelds(0).isEmpty());
    }

    @Test public void runsFirstThenPairs() {
        Game g = game("R1 R2 R3 Y9 Y9 B4 K12", 2);
        List<List<Tile>> m = g.moreMelds(0);
        assertEquals(2, m.size());
        assertEquals(3, m.get(0).size());
        assertEquals(2, m.get(1).size());
        layAll(g);
        assertEquals(2, g.players[0].count());
        // the run would leave two tiles, the pairs leave one: that ends the hand
        Game f = game("R5 R5 R6 R7 R7", 2);
        layAll(f);
        assertEquals(1, f.players[0].count());
        assertNull(f.discard(0, f.players[0].hand().get(0)));
        assertEquals(0, f.last.winner);
        assertFalse(f.last.pairs);
    }

    @Test public void alwaysATileToDiscard() {
        for (String h : new String[]{"R5 R5", "R5 R5 Y9 Y9", "R1 R2 R3 Y9 Y9", "R1 R2 R3 R4 Y9 Y9", "K7 K7", "R5 K7"}) {
            Game g = game(h, 1);
            layAll(g);
            assertTrue(h, g.players[0].count() >= 1);
        }
    }

    @Test public void okeyIsKeptUnlessItEndsTheHand() {
        Game keep = game("R5 R5 K7 Y1 B9 K12", 1);
        layAll(keep);
        assertEquals(1, okeys(keep));
        assertEquals(4, keep.players[0].count());
        Game end = game("R5 R5 K7 Y1 B9", 1);
        layAll(end);
        assertEquals(1, end.players[0].count());
        assertEquals(1, end.players[0].hand().get(0).num); // the higher one went into the pair
        assertNull(end.discard(0, end.players[0].hand().get(0)));
        assertEquals(0, end.last.winner);
    }

    @Test public void discardThatMakesAPair() {
        assertNotNull(discard("R5 Y1 B9", -1, "R5").takeDiscard(0, -1));
        Game g = discard("R5 Y1 B9", 1, "R5");
        assertNull(g.takeDiscard(0, -1));
        layAll(g);
        assertNull(g.mustUse);
        assertEquals(2, g.players[0].count());
        // the twin sits in a run: the pair comes first, because the taken tile has to be laid
        Game run = discard("R5 R6 R7 Y1 B9", 1, "R7");
        assertNull(run.takeDiscard(0, -1));
        layAll(run);
        assertNull(run.mustUse);
        // two tiles in all: nothing would be left to discard
        assertNotNull(discard("R5", 1, "R5").takeDiscard(0, -1));
    }

    @Test public void discardPairedWithTheOkey() {
        Game g = discard("K7 Y1 B9 K12", 1, "R5");
        assertNull(g.takeDiscard(0, -1));
        layAll(g);
        assertNull(g.mustUse);
        assertEquals(0, okeys(g));
        // a bot does not give its okey for that, but takes a twin, and the tile that ends the hand
        assertFalse(new Bot(2, 1).suggestTake(discard("K7 Y1 B9 K12", 1, "R5"), 0));
        assertTrue(new Bot(2, 1).suggestTake(discard("R5 Y1 B9 K12", 1, "R5"), 0));
        Game end = discard("K7 Y1", 1, "R5");
        Bot b = new Bot(2, 1);
        b.draw(end, 0);
        b.play(end, 0);
        assertEquals(0, end.last.winner);
    }

    /** Whatever may be taken can be laid; a hand of random tiles never lays all of them. */
    @Test public void takenTileCanAlwaysBeLaid() {
        java.util.Random rnd = new java.util.Random(3);
        int taken = 0;
        for (int i = 0; i < 3000; i++) {
            List<Tile> all = Tile.fullSet();
            java.util.Collections.shuffle(all, rnd);
            Game g = game("R1", 1);
            g.phase = Game.Phase.DRAW;
            int n = 4 + rnd.nextInt(9);
            g.players[0].arrange(new ArrayList<>(), new ArrayList<>(all.subList(0, n)));
            g.discards[3].add(all.get(n));
            if (g.takeDiscard(0, -1) != null) continue;
            taken++;
            layAll(g);
            assertNull("hand " + all.subList(0, n + 1), g.mustUse);
            assertTrue(g.players[0].count() >= 1);
        }
        assertTrue("taken " + taken, taken > 300);
    }

    @Test public void botLaysItsPairs() {
        Game g = game("R5 R5 Y9 Y9 B1 K12", 1);
        new Bot(2, 1).play(g, 0);
        assertEquals(2, g.table.size());
        assertEquals(1, g.players[0].count());
        assertFalse(g.players[0].pairsOpened);
        String s = g.save();
        assertTrue(s.contains("m=2|0|")); // kind pair, owner 0
    }

    /** Whole games: pairs of players who opened with sets/runs do come up, and every game ends. */
    @Test public void inBotGames() {
        int[] laid = {0};
        for (int s = 0; s < 25; s++) {
            Game g = new Game(Game.Mode.YUZBIR, new String[]{"A", "B", "C", "D"}, 3, 20, s);
            Bot[] b = new Bot[4];
            for (int i = 0; i < 4; i++) b[i] = new Bot(2, s * 4L + i, i == 1 ? Rivals.Style.PAIRS : Rivals.Style.BALANCED);
            g.startHand();
            int guard = 0;
            while (g.phase != Game.Phase.GAME_OVER && guard++ < 5000) {
                if (g.phase == Game.Phase.HAND_OVER) {
                    for (Meld m : g.table) if (m.kind == Meld.PAIR && !g.players[m.owner].pairsOpened) laid[0]++;
                    g.nextHand();
                } else if (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn);
                else b[g.turn].play(g, g.turn);
            }
            assertEquals("seed " + s, Game.Phase.GAME_OVER, g.phase);
        }
        System.out.println("pairs laid by openers with runs: " + laid[0]);
        assertTrue(laid[0] > 0);
    }
}