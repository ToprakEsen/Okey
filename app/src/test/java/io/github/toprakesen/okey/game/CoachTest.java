package io.github.toprakesen.okey.game;

import static org.junit.Assert.*;

import java.util.Map;
import java.util.TreeMap;

import org.junit.Test;

public class CoachTest {
    private static final String[] N = {"A", "B", "C", "D"};
    // 11-12-13 red (36), 10-11-12 blue (33), 1-2-3 yellow (6): 75 and odd tiles
    private static final String HAND = "R11 R12 R13 B10 B11 B12 Y1 Y2 Y3 K9 R9 R2 B5 K1 R4 B7 Y6 K3 B2 K12 R6";

    private static Coach.Mistake find(Coach c, String title) {
        for (Coach.Mistake m : c.mistakes) if (m.title.equals(title)) return m;
        return null;
    }

    @Test public void waitingWithAnOpenHand() {
        Coach c = new Coach(SoloTest.play(HAND + " B2", "K1", null, "Y9 B5", "K13 K13"));
        Coach.Mistake m = c.mistakes.get(0);
        assertEquals("Açmadan bekledin", m.title);
        assertEquals(2, m.round);
        assertEquals("202 ceza", m.cost);
    }

    @Test public void discardNotTaken() {
        Coach.Mistake m = new Coach(SoloTest.play(HAND + " B2", "K1", "Y9", "K13 B5")).mistakes.get(0);
        assertEquals("Soldaki taşı almadın", m.title);
        assertEquals("Y9", m.better.toString());
    }

    @Test public void brokenRun() {
        Coach.Mistake m = find(new Coach(SoloTest.play(HAND + " B2", "R12", null, "K13 B5")), "Perini bozdun");
        assertNotNull(m);
        assertEquals("R12", m.did.toString());
        assertNotEquals("R12", m.better.toString());
        assertEquals(1, m.round);
    }

    /** What only the next draw showed is luck, not a mistake. */
    @Test public void luckIsNotBlamed() {
        Coach c = new Coach(SoloTest.play(HAND + " B2", "R9", null, "Y9 B5", "K13 K13"));
        for (Coach.Mistake m : c.mistakes) assertFalse(m.why, m.why.contains("tutsaydın"));
    }

    private static Coach.Mistake worst;

    /** Good players make fewer mistakes than careless ones; every mistake can be read and points into the tape. */
    private static double[] sample(int level, int from, int games, Map<String, String> texts, long[] slow) {
        double hands = 0, n = 0, judged = 0, right = 0;
        for (int s = from; s < from + games; s++) {
            Game g = new Game(s % 3 == 0 ? Game.Mode.CLASSIC : Game.Mode.YUZBIR, N, 3, 4, s);
            g.startTape();
            Bot[] b = {new Bot(level, s), new Bot(1, s + 1), new Bot(1, s + 2), new Bot(1, s + 3)};
            g.startHand();
            while (true) {
                if (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn);
                else if (g.phase == Game.Phase.PLAY) b[g.turn].play(g, g.turn);
                else {
                    long t = System.nanoTime();
                    Coach c = new Coach(g.review);
                    slow[0] = Math.max(slow[0], System.nanoTime() - t);
                    slow[1] += System.nanoTime() - t;
                    hands++;
                    n += c.mistakes.size();
                    judged += c.judged;
                    right += c.right;
                    assertTrue(c.mistakes.size() <= Coach.MOST && c.right <= c.judged);
                    int last = Integer.MAX_VALUE;
                    for (Coach.Mistake m : c.mistakes) {
                        assertTrue(m.weight <= last);
                        last = m.weight;
                        String x = m.title + " | " + m.why + " | " + m.cost;
                        assertFalse(x, x.contains("null taş") || x.contains(" 0. ") || m.round < 1);
                        assertTrue(x + " " + m.frame, m.frame >= 0 && m.frame < g.tape().size());
                        Game.Frame f = g.tape().get(m.frame);
                        if (m.advice.equals("bunu at") && m.better != null)
                            for (Meld q : f.table) assertEquals(x, 0, q.canAdd(m.better, g.jokers));
                        if (m.did != null) assertTrue(x, java.util.Arrays.asList(f.racks[0]).contains(m.did));
                        texts.put((g.classic() ? "K " : "101 ") + m.title, x + " [" + m.weight + "]");
                        texts.merge("# " + (g.classic() ? "K " : "101 ") + m.title, "1", (p, q) -> "" + (Integer.parseInt(p) + 1));
                    }
                    for (Review.Insight i : c.remarks) texts.put("~ " + i.text.replaceAll("[0-9]+|kırmızı|sarı|mavi|siyah", "#"), i.text);
                    if (g.phase == Game.Phase.GAME_OVER) break;
                    g.nextHand();
                }
            }
        }
        return new double[]{n / hands, right / judged, hands};
    }

    @Test public void betterPlayersHearLess() {
        long[] slow = new long[2];
        Map<String, String> t = new TreeMap<>(), u = new TreeMap<>();
        double[] weak = sample(0, 0, 45, t, slow), strong = sample(2, 0, 45, u, slow);
        System.out.printf("coach: careless %.2f mistakes, %.0f%% right; good %.2f, %.0f%% (%.0f hands each), slowest %d ms, mean %d ms%n",
                weak[0], weak[1] * 100, strong[0], strong[1] * 100, weak[2], slow[0] / 1000000, slow[1] / 1000000 / (long) (weak[2] + strong[2]));
        for (Map.Entry<String, String> e : t.entrySet()) System.out.println("  " + e);
        System.out.println(" good:");
        for (Map.Entry<String, String> e : u.entrySet()) System.out.println("  " + e);
        assertTrue(weak[0] > strong[0] && weak[1] < strong[1]);
        assertTrue(strong[1] > .8);
    }
}