package io.github.toprakesen.okey.game;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.Test;

/** Taking moves back, and the count of the tiles that have come out. */
public class UndoTest {
    private static final String[] N = {"A", "B", "C", "D"};

    private static Game game(int s) {
        Game g = new Game(s % 4 == 0 ? Game.Mode.CLASSIC : Game.Mode.YUZBIR, N, 2, 6, s, s % 4 == 1, s % 4 == 2);
        g.okeyPenalty = s % 2 == 0;
        return g;
    }

    private static void counted(Game g) {
        int[][] n = g.seen();
        int out = 0, mine = 0;
        for (int i = 0; i < 53; i++) {
            assertTrue("face " + i, n[0][i] + n[1][i] <= 2);
            out += n[0][i];
            mine += n[1][i];
        }
        int others = 0;
        for (int p = 1; p < 4; p++) others += g.players[p].count();
        assertEquals(g.players[0].count(), mine);
        assertEquals(106 - g.stock.size() - others - mine, out);
    }

    /** After every move of seat 0 all of it is taken back step by step, and played again in the same way. */
    @Test public void everyMoveCanBeTakenBack() {
        int undone = 0, discards = 0, taken = 0, laid = 0;
        for (int s = 0; s < 60; s++) {
            Game g = game(s);
            Bot[] b = new Bot[4];
            for (int i = 0; i < 4; i++) b[i] = new Bot(1, s * 4L + i);
            g.startHand();
            for (int n = 0; n < 2000 && g.phase != Game.Phase.GAME_OVER; n++) {
                if (g.phase == Game.Phase.HAND_OVER) { assertEquals(0, g.undoable()); assertFalse(g.undo()); g.nextHand(); continue; }
                int p = g.turn;
                counted(g);
                if (p != 0) {
                    if (g.phase == Game.Phase.DRAW) { b[p].draw(g, p); assertEquals("a rival drew", 0, g.undoable()); }
                    else b[p].play(g, p);
                    continue;
                }
                if (g.canShow(0)) assertNull(g.showIndicator(0)); // that stays shown
                boolean draw = g.phase == Game.Phase.DRAW;
                String before = g.save();
                int had = g.undoable();
                if (draw) b[0].draw(g, 0); else b[0].play(g, 0);
                if (g.phase == Game.Phase.HAND_OVER || g.phase == Game.Phase.GAME_OVER) continue;
                String after = g.save();
                if (draw && g.mustUse == null && !g.classic() || draw && g.stock.size() < stock(before)) { assertEquals("seen from the pile", 0, g.undoable()); continue; }
                if (draw) taken++; else { discards++; if (g.players[0].opened) laid++; }
                if (stock(before) != g.stock.size()) continue; // gave the tile back and drew after all
                assertTrue(g.undoable() > (draw ? 0 : had));
                while (g.undoable() > (draw ? 0 : had)) { assertTrue(g.undo()); undone++; counted(g); }
                assertEquals(before, g.save());
                if (draw) b[0].draw(g, 0); else b[0].play(g, 0);
                assertEquals(after, g.save());
            }
        }
        System.out.println("undone " + undone + ", discards " + discards + ", taken " + taken + ", after opening " + laid);
        assertTrue(discards > 200 && taken > 10 && laid > 20);
    }

    @Test public void severalMeldsAreOneMove() {
        int quick = 0, melds = 0;
        for (int s = 1; s < 400 && (quick < 10 || melds < 10); s++) {
            Game g = new Game(Game.Mode.YUZBIR, N, 1, 20, s);
            Bot[] b = new Bot[4];
            for (int i = 0; i < 4; i++) b[i] = new Bot(1, s * 4L + i);
            g.startHand();
            while (g.phase != Game.Phase.GAME_OVER) {
                int p = g.turn;
                if (g.phase == Game.Phase.DRAW) { if (p == 0) g.drawStock(0, -1); else b[p].draw(g, p); continue; }
                if (p == 0) {
                    List<List<Tile>> open = g.players[0].opened ? null : g.bestOpening(0);
                    if (open != null) assertNull(g.open(0, open));
                    if (g.players[0].opened) {
                        String before = g.save();
                        int had = g.undoable();
                        List<List<Tile>> more = g.moreMelds(0);
                        if (!more.isEmpty() && g.layMelds(0, more) == null) {
                            melds++;
                            assertEquals(had + 1, g.undoable());
                            g.undo();
                            assertEquals(before, g.save());
                        }
                        if (g.quickAdd(0) > 0) {
                            quick++;
                            assertEquals(had + 1, g.undoable());
                            g.undo();
                            assertEquals(before, g.save());
                        } else assertEquals(had, g.undoable());
                    }
                }
                b[p].play(g, p);
            }
        }
        assertTrue(quick + " " + melds, quick >= 10 && melds >= 10);
    }

    private static int stock(String save) {
        for (String l : save.split("\n")) if (l.startsWith("stock=")) return l.length() == 6 ? 0 : l.split(",").length;
        throw new AssertionError();
    }

    /** The summary of the hand does not remember a move that was taken back. */
    @Test public void penaltyIsForgotten() {
        for (int s = 1; s < 200; s++) {
            Game g = new Game(Game.Mode.YUZBIR, N, 1, 20, s);
            g.dealer = 3; // seat 0 begins
            g.startHand();
            Tile okey = null;
            for (Tile t : g.players[0].hand()) if (g.jokers.isWild(t)) okey = t;
            if (okey == null) continue;
            assertNull(g.discard(0, okey));
            assertEquals(101, g.players[0].handPenalty);
            assertTrue(g.undo());
            assertEquals(0, g.players[0].handPenalty);
            assertTrue(g.players[0].has(okey));
            for (Review.Insight i : g.review.insights()) assertFalse(i.text, i.text.contains("Okey attın"));
            return;
        }
        fail("no okey dealt");
    }
}