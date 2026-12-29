package io.github.toprakesen.okey.game;

import static org.junit.Assert.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

/** Every puzzle in the app can be solved, and not by accident; and the hand that is watched again is the one played. */
public class PuzzleTest {
    private static List<Puzzle> all() throws Exception {
        Path p = Paths.get("src/main/res/raw/puzzles.txt");
        return Puzzle.read(new String(Files.readAllBytes(p), StandardCharsets.UTF_8));
    }

    @Test public void allAreThere() throws Exception {
        int[] n = new int[3];
        for (Puzzle p : all()) {
            n[p.kind.ordinal()]++;
            Game g = p.game("Ayşe | 1");
            assertEquals("Ayşe | 1", g.players[0].name);
            assertEquals(0, g.turn);
            assertEquals(Game.Phase.PLAY, g.phase);
        }
        assertArrayEquals(new int[]{12, 12, 12}, n);
    }

    @Test public void openings() throws Exception {
        for (Puzzle p : all()) {
            if (p.kind != Puzzle.Kind.OPEN) continue;
            Game g = p.game("A");
            Player me = g.players[0];
            assertTrue(Puzzle.value(Puzzle.arranged(me, g.jokers), g.jokers) < 101);
            for (int i = 0; i < 2; i++) {
                Puzzle.plain(me, g.jokers, i == 1);
                assertTrue("sorting solves " + p.number, Puzzle.value(Puzzle.arranged(me, g.jokers), g.jokers) < 101);
            }
            List<List<Tile>> o = g.bestOpening(0);
            List<Tile> rest = me.hand();
            for (List<Tile> m : o) rest.removeAll(m);
            me.arrange(o, rest);
            List<List<Tile>> laid = Puzzle.arranged(me, g.jokers);
            assertTrue("no " + p.number, Puzzle.value(laid, g.jokers) >= 101);
            assertNull(g.open(0, laid));
        }
    }

    @Test public void waiting() throws Exception {
        for (Puzzle p : all()) {
            if (p.kind != Puzzle.Kind.WAIT) continue;
            Game g = p.game("A");
            assertEquals(Puzzle.waits(g), p.waits);
            assertNull(g.finishingTile(0));
            java.util.Set<String> best = new java.util.HashSet<>();
            for (Tile t : g.players[0].hand()) if (p.waits.get(t.id) == p.best()) best.add(t.fake + " " + t.color + " " + t.num);
            assertEquals(1, best.size());
        }
    }

    @Test public void finishing() throws Exception {
        for (Puzzle p : all()) {
            if (p.kind != Puzzle.Kind.FINISH) continue;
            Game g = p.game("A");
            List<Puzzle.Step> way = Puzzle.finish(g);
            assertNotNull("no " + p.number, way);
            for (Puzzle.Step s : way) assertNull(s.meld < 0 ? g.layMeld(0, s.tiles) : g.addToMeld(0, s.tiles.get(0), s.meld));
            assertEquals(1, g.players[0].count());
            // back to the start, and once more
            while (g.undoable() > 0) assertTrue(g.undo());
            assertEquals(p.game("A").save(), g.save());
            for (Puzzle.Step s : Puzzle.finish(g)) assertNull(s.meld < 0 ? g.layMeld(0, s.tiles) : g.addToMeld(0, s.tiles.get(0), s.meld));
            assertNull(g.discard(0, g.players[0].hand().get(0)));
            assertEquals(0, g.last.winner);
        }
    }

    @Test public void stars() throws Exception {
        List<Puzzle> l = all();
        String s = Puzzle.with(null, l.get(0).index, 2);
        assertEquals(3, Puzzle.stars(Puzzle.with(s, 0, 3), 0));
        assertEquals(2, Puzzle.stars(Puzzle.with(s, 0, 1), 0));
        assertEquals(0, Puzzle.stars("x", 0));
        assertTrue(Puzzle.open(l, "", l.get(2)));
        assertFalse(Puzzle.open(l, "", l.get(3)));
        assertTrue(Puzzle.open(l, s, l.get(3)));
        assertFalse(Puzzle.open(l, s, l.get(15)));
    }

    /** Every frame holds all 106 tiles once; taking a move back takes its frames back too. */
    @Test public void tape() {
        for (int seed = 0; seed < 24; seed++) {
            Game g = new Game(seed % 3 == 0 ? Game.Mode.CLASSIC : Game.Mode.YUZBIR, new String[]{"A", "B", "C", "D"}, 2, 3, seed);
            Bot[] b = new Bot[4];
            for (int i = 0; i < 4; i++) b[i] = new Bot(2, seed * 4L + i);
            g.startTape();
            g.startHand();
            for (int i = 0; i < 2000 && g.phase != Game.Phase.GAME_OVER; i++) {
                if (g.phase == Game.Phase.HAND_OVER) { g.nextHand(); assertEquals(Game.EvType.DEAL, g.tape().get(0).type); }
                else if (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn);
                else if (g.turn == 0) {
                    b[0].play(g, 0);
                    List<Game.Frame> before = new ArrayList<>(g.tape());
                    if (g.undoable() > 0) {
                        while (g.undoable() > 0) g.undo();
                        assertTrue(g.tape().size() < before.size());
                        assertEquals(before.subList(0, g.tape().size()), g.tape());
                        while (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn);
                        b[0].play(g, 0);
                    }
                } else b[g.turn].play(g, g.turn);
            }
            assertEquals(Game.EvType.HAND_END, g.tape().get(g.tape().size() - 1).type);
            for (Game.Frame f : g.tape()) {
                java.util.Set<Tile> all = new java.util.HashSet<>();
                int n = f.stock;
                for (Tile[] r : f.racks) { n += r.length; all.addAll(java.util.Arrays.asList(r)); }
                for (List<Tile> p : f.piles) { n += p.size(); all.addAll(p); }
                for (Meld m : f.table) { n += m.tiles.size(); all.addAll(m.tiles); }
                assertEquals(f.type + "", n - f.stock, all.size());
                assertTrue(f.type + " " + n, n == 105 || n == 106);
            }
        }
    }

    @Test public void rivals() {
        java.util.Map<String, Integer> m = new java.util.HashMap<>();
        Records rec = new Records(new Records.Store() {
            @Override public int get(String k) { return m.getOrDefault(k, 0); }
            @Override public void set(String k, int v) { m.put(k, v); }
        });
        Game g = new Game(Game.Mode.YUZBIR, new String[]{"A", "Elif", "Kemal", "Ece"}, 1, 20, 5);
        g.startHand();
        g.phase = Game.Phase.GAME_OVER;
        int[] t = {50, 202, -101, 90};
        for (int i = 0; i < 4; i++) g.players[i].total = t[i];
        Game.HandResult r = new Game.HandResult();
        r.winner = 2;
        r.gameOver = true;
        rec.record(g, r, 1);
        assertEquals(1, rec.get("vs_Kemal"));
        assertEquals(0, rec.get("beat_Kemal"));
        assertEquals(1, rec.get("beat_Elif"));
        assertEquals(2, rec.beaten());
    }
}