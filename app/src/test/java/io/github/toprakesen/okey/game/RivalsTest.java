package io.github.toprakesen.okey.game;

import static org.junit.Assert.*;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

import org.junit.Test;

/** Do the characters really play differently, and is none of them hopeless? */
public class RivalsTest {
    private static final Rivals.Style[] S = Rivals.Style.values();

    @Test public void namesHaveCharacters() {
        String[] t = Rivals.table("Ben", new Random(1));
        assertEquals(4, new java.util.HashSet<>(java.util.Arrays.asList(t)).size());
        assertEquals(Rivals.Style.PAIRS, Rivals.styleOf("Fatma"));
        assertEquals(Rivals.Style.BALANCED, Rivals.styleOf("?"));
    }

    @Test public void charactersDiffer() {
        Map<Rivals.Style, double[]> m = new EnumMap<>(Rivals.Style.class); // hands, opened, pairs, turn sum, wins, points, openings with an okey, discards before opening, their numbers
        for (Rivals.Style s : S) m.put(s, new double[9]);
        for (int n = 0; n < 420; n++) {
            Game g = new Game(Game.Mode.YUZBIR, new String[]{"A", "B", "C", "D"}, 1, 20, n);
            Bot[] b = new Bot[4];
            Rivals.Style[] st = new Rivals.Style[4];
            for (int i = 0; i < 4; i++) { st[i] = S[(n + i * (1 + n / 6 % 5)) % S.length]; b[i] = new Bot(2, n * 4L + i, st[i]); }
            g.setListener(e -> {
                if (e.type == Game.EvType.OPEN)
                    for (Meld x : g.table) if (x.owner == e.player) for (Tile t : x.tiles) if (g.jokers.isWild(t)) { m.get(st[e.player])[6]++; return; }
                if (e.type == Game.EvType.DISCARD && !g.players[e.player].opened) { m.get(st[e.player])[7]++; m.get(st[e.player])[8] += g.jokers.n(e.tile); }
            });
            g.startHand();
            int guard = 0;
            while (g.phase != Game.Phase.GAME_OVER) {
                assertTrue("stuck", guard++ < 1000);
                if (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn); else b[g.turn].play(g, g.turn);
            }
            for (int i = 0; i < 4; i++) {
                double[] d = m.get(st[i]);
                d[0]++;
                if (g.players[i].opened) { d[1]++; d[3] += g.players[i].openTurn / 4 + 1; }
                if (g.players[i].pairsOpened) d[2]++;
                if (g.last.winner == i) d[4]++;
                d[5] += g.last.delta[i];
            }
        }
        for (Rivals.Style s : S) {
            double[] d = m.get(s);
            System.out.printf("%-9s opened %.0f%%, pairs %.0f%%, turn %.1f, won %.0f%%, points %.0f, opens with okey %.0f%%, throws %.1f%n", s, 100 * d[1] / d[0], 100 * d[2] / d[0], d[3] / d[1], 100 * d[4] / d[0], d[5] / d[0], 100 * d[6] / d[1], d[8] / d[7]);
        }
        double[] bal = m.get(Rivals.Style.BALANCED), pairs = m.get(Rivals.Style.PAIRS), pat = m.get(Rivals.Style.PATIENT);
        double[] keep = m.get(Rivals.Style.KEEPER);
        assertTrue("pairs", pairs[2] / pairs[0] > 2 * bal[2] / bal[0]);
        double[] light = m.get(Rivals.Style.LIGHT);
        assertTrue("light", light[8] / light[7] > 1.2 * bal[8] / bal[7]);
        assertTrue("keeper", keep[6] / keep[1] < 0.8 * bal[6] / bal[1]);
        assertTrue("patient", pat[3] / pat[1] > bal[3] / bal[1]);
        for (double[] d : m.values()) assertTrue("opens too rarely", d[1] / d[0] > 0.25);
    }
}