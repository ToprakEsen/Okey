package io.github.toprakesen.okey.game;

import static org.junit.Assert.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.Test;

/** The modes for playing alone: lesson, hand of the day, cup, hand summary. */
public class SoloTest {
    private static final String[] N = {"A", "B", "C", "D"};

    /** 21 or 22 tiles by name, out of one real set. */
    private static List<Tile> take(List<Tile> all, String s) {
        List<Tile> l = new ArrayList<>();
        for (String x : s.split(" ")) {
            Tile hit = null;
            for (Tile t : all) if (t.toString().equals(x)) { hit = t; break; }
            assertNotNull(x, hit);
            all.remove(hit);
            l.add(hit);
        }
        return l;
    }

    // ------------------------------------------------------------------ lesson

    @Test public void lessonRunsToTheEnd() {
        Lesson l = new Lesson("Ben");
        Game g = l.game;
        g.setListener(l::onEvent);
        assertEquals(21, g.players[0].count());
        assertFalse(l.allows(Lesson.Act.DRAW, null));
        l.sorted();
        assertEquals(Lesson.Step.DRAW, l.step);
        assertNull(g.bestOpening(0));
        assertNull(g.drawStock(0, -1));
        assertEquals(Lesson.Step.OPEN, l.step);
        assertEquals(114, g.bestOpeningValue(0));
        assertNull(g.open(0, g.bestOpening(0)));
        assertEquals(Lesson.Step.THROW, l.step);
        assertEquals(5, g.players[0].count());
        assertTrue(l.allows(Lesson.Act.DISCARD, l.tile()));
        assertNull(g.discardPenalty(0, l.tile()));
        assertNull(g.discard(0, l.tile()));
        assertEquals(Lesson.Step.WATCH, l.step);
        for (int i = 0; i < 6; i++) l.rivalStep();
        assertEquals(0, g.turn);
        assertEquals(Lesson.Step.DRAW_AGAIN, l.step);
        assertTrue(g.players[2].opened);
        for (Player p : g.players) assertEquals(0, p.handPenalty);
        assertNull(g.drawStock(0, -1));
        assertEquals(Lesson.Step.ADD, l.step);
        assertTrue(l.meld() >= 0);
        assertNull(g.addToMeld(0, l.tile(), l.meld()));
        assertEquals(Lesson.Step.SWAP, l.step);
        assertNull(g.addToMeld(0, l.tile(), l.meld()));
        assertEquals(Lesson.Step.LAY, l.step);
        List<List<Tile>> more = g.moreMelds(0);
        assertEquals(1, more.size());
        assertNull(g.layMeld(0, more.get(0)));
        assertEquals(Lesson.Step.FINISH, l.step);
        assertEquals("[B9]", g.players[0].hand().toString());
        assertNull(g.discard(0, l.tile()));
        assertEquals(Lesson.Step.DONE, l.step);
        assertTrue(g.humanWon());
    }

    // ------------------------------------------------------------------ hand of the day

    private static Bot[] dailyBots(Game g, LocalDate d) {
        Bot[] b = new Bot[4];
        for (int i = 0; i < 4; i++) b[i] = new Bot(DailyLog.LEVEL, DailyLog.seed(d) + i, Rivals.styleOf(g.players[i].name));
        return b;
    }

    /** breaks: the hand is left and picked up again (saved, loaded, new bots) every few steps. */
    private static String playDaily(LocalDate d, boolean breaks) {
        Game g = DailyLog.game(d, "Ben");
        StringBuilder log = new StringBuilder();
        g.setListener(e -> log.append(e.type).append(e.player).append(e.tile).append(' '));
        Bot[] b = dailyBots(g, d);
        g.startHand();
        for (int n = 1; g.phase != Game.Phase.GAME_OVER; n++) {
            if (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn); else b[g.turn].play(g, g.turn);
            if (breaks && n % 3 == 0 && g.phase != Game.Phase.GAME_OVER) {
                g = Game.load(g.save(), DailyLog.seed(d));
                g.setListener(e -> log.append(e.type).append(e.player).append(e.tile).append(' '));
                b = dailyBots(g, d);
            }
        }
        return log + g.save();
    }

    @Test public void dailyIsTheSameForEverybody() {
        LocalDate d = LocalDate.of(2026, 12, 25);
        for (int i = 0; i < 12; i++) assertEquals(playDaily(d.plusDays(i), false), playDaily(d.plusDays(i), true));
        assertNotEquals(playDaily(d, false), playDaily(d.plusDays(1), false));
    }

    @Test public void dailyLog() {
        LocalDate d = LocalDate.of(2026, 3, 1);
        DailyLog l = new DailyLog(null);
        assertEquals(0, l.streak(d));
        assertNull(l.best());
        assertTrue(l.add(d, 40, 2));
        assertFalse(l.add(d, -101, 1)); // only the first try counts
        assertTrue(l.add(d.minusDays(1), 202, 4));
        l.add(d.minusDays(3), -101, 1);
        l = new DailyLog(l.save() + ";broken:1;x:y:z");
        assertEquals(3, l.played());
        assertArrayEquals(new int[]{40, 2}, l.get(d));
        assertEquals(2, l.streak(d));
        assertEquals(2, l.streak(d.plusDays(1))); // not played yet today
        assertEquals(0, l.streak(d.plusDays(2)));
        assertEquals(-101, (int) l.best());
    }

    // ------------------------------------------------------------------ cup

    @Test public void cupRounds() {
        Random r = new Random(3);
        Cup c = Cup.start(Game.Mode.YUZBIR, r);
        assertEquals(16, new java.util.HashSet<>(c.rounds.get(0)).size());
        assertEquals("Ben", c.game("Ben", 1).players[0].name);
        for (int n : new int[]{8, 4}) {
            c.finish(new int[]{2, 0, 1, 3}, r); // second place is enough
            assertTrue(c.running());
            assertEquals(n, c.alive().size());
            assertEquals(n, new java.util.HashSet<>(c.alive()).size());
            assertEquals(Cup.ME, c.alive().get(0));
            assertEquals(c.save(), Cup.load(c.save()).save());
        }
        assertEquals(2, c.level());
        Cup second = Cup.load(c.save());
        second.finish(new int[]{1, 0, 2, 3}, r); // but not in the final
        assertTrue(second.out);
        c.finish(new int[]{0, 1, 2, 3}, r);
        assertTrue(c.won);
        assertTrue(Cup.load(c.save()).won);
        Cup out = Cup.start(Game.Mode.CLASSIC, r);
        out.finish(new int[]{1, 2, 0, 3}, r);
        assertTrue(out.out);
        assertEquals(8, out.alive().size());
        assertNull(Cup.load(null));
        assertNull(Cup.load("x;y"));
    }

    // ------------------------------------------------------------------ hand summary

    /** Seat 0 plays the given turns: each is "drawn discard"; the others throw what they draw. Okey is black 7. */
    private static Review play(String start, String first, String neighbour, String... turns) {
        Game g = new Game(Game.Mode.YUZBIR, N, 1, 20, 1);
        g.startHand();
        List<Tile> all = Tile.fullSet();
        g.indicator = take(all, "K6").get(0);
        g.jokers = new Jokers(g.indicator);
        List<Tile> mine = take(all, start), pile = new ArrayList<>();
        Tile[][] me = new Tile[turns.length][];
        for (int i = 0; i < turns.length; i++) {
            me[i] = new Tile[]{take(all, turns[i].split(" ")[0]).get(0)};
        }
        Tile offered = neighbour == null ? null : take(all, neighbour).get(0);
        for (int i = 0; i < turns.length; i++) {
            for (int k = 0; k < 3; k++) pile.add(k == 2 && i == 0 && offered != null ? offered : all.remove(0));
            pile.add(me[i][0]);
        }
        java.util.Collections.reverse(pile);
        g.stock.clear();
        g.stock.addAll(all.subList(0, 8));
        g.stock.addAll(pile);
        for (int p = 1; p < 4; p++) g.players[p].arrange(new ArrayList<>(), all.subList(8 + p * 5, 13 + p * 5));
        for (Player p : g.players) p.opened = false;
        g.players[0].arrange(new ArrayList<>(), mine);
        g.turn = 0;
        g.turnCount = 0;
        g.phase = Game.Phase.PLAY;
        g.review = new Review();
        g.review.begin(g);
        throwTile(g, first);
        for (String t : turns) {
            for (int p = 1; p < 4; p++) {
                assertNull(g.drawStock(p, -1));
                List<Tile> h = g.players[p].hand();
                g.phase = Game.Phase.PLAY;
                assertNull(g.discard(p, h.get(h.size() - 1)));
            }
            assertNull(g.drawStock(0, -1));
            throwTile(g, t.split(" ")[1]);
        }
        g.review.end(g, 1);
        return g.review;
    }

    private static void throwTile(Game g, String s) {
        for (Tile t : g.players[0].hand()) if (t.toString().equals(s)) { assertNull(g.discard(0, t)); return; }
        fail("no " + s);
    }

    private static String texts(Review r) {
        StringBuilder b = new StringBuilder();
        for (Review.Insight i : r.insights()) b.append(i.text).append('\n');
        return b.toString();
    }

    // 11-12-13 red (36), 10-11-12 blue (33), 1-2-3 yellow (6): 75 and odd tiles
    private static final String HAND = "R11 R12 R13 B10 B11 B12 Y1 Y2 Y3 K9 R9 R2 B5 K1 R4 B7 Y6 K3 B2 K12 R6";

    @Test public void summaryOfThrownTile() {
        // red 9 is thrown first, then yellow 9 comes to black 9: with it 75 + 27
        assertTrue(texts(play(HAND + " B2", "R9", null, "Y9 B5", "K13 K13"))
                .startsWith("1. turda attığın kırmızı 9 taşını tutsaydın 2. turda 102 ile açabilirdin, bu elde hiç açmadın."));
        // a tile that would not have helped is not blamed
        String s = texts(play(HAND + " B2", "K1", null, "K13 B5"));
        assertEquals("Açmaya en çok 1. turda yaklaştın: 75 / 101.\n", s);
    }
    @Test public void summaryOfMissedOpening() {
        // the 9s are complete after drawing yellow 9, but nothing was opened
        String s = texts(play(HAND + " B2", "K1", null, "Y9 B5", "K13 K13"));
        assertTrue(s, s.startsWith("2. turda 102 ile açabilirdin, bu elde hiç açmadın."));
    }

    @Test public void summaryOfDiscardNotTaken() {
        String s = texts(play(HAND + " B2", "K1", "Y9", "K13 B5"));
        assertTrue(s, s.startsWith("2. turda soldaki sarı 9 taşını alsaydın 102 ile açabilirdin"));
    }

    /** Whatever the summary claims for bot games: it can be read, and names a turn that existed. */
    @Test public void summaryOfManyHands() {
        int hands = 0, said = 0, missed = 0;
        long worst = 0;
        java.util.TreeMap<String, String> samples = new java.util.TreeMap<>();
        for (int s = 0; s < 40; s++) {
            Game g = new Game(s % 4 == 0 ? Game.Mode.CLASSIC : Game.Mode.YUZBIR, N, 2, 4, s);
            Bot[] b = {new Bot(0, s), new Bot(1, s + 1), new Bot(1, s + 2), new Bot(1, s + 3)};
            g.startHand();
            while (true) {
                if (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn);
                else if (g.phase == Game.Phase.PLAY) b[g.turn].play(g, g.turn);
                else {
                    hands++;
                    long t = System.nanoTime();
                    List<Review.Insight> l = g.review.insights();
                    worst = Math.max(worst, System.nanoTime() - t);
                    if (!l.isEmpty()) said++;
                    for (Review.Insight i : l) {
                        if (i.text.contains("açabilirdin") || i.text.contains("bitirebilirdin")) missed++;
                        assertFalse(i.text, i.text.contains("null") || i.text.contains(" 0. "));
                        samples.put(i.text.replaceAll("[0-9]+|kırmızı|sarı|mavi|siyah", "#"), i.text);
                    }
                    if (g.phase == Game.Phase.GAME_OVER) break;
                    g.nextHand();
                }
            }
        }
        System.out.println("summaries: " + hands + " hands, " + said + " with text, " + missed + " missed chances, slowest " + worst / 1000000 + " ms");
        for (String x : samples.values()) System.out.println("  " + x);
        assertTrue(said * 10 >= hands * 9);
        assertTrue(missed > 0);
    }
}