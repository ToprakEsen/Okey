package io.github.toprakesen.okey.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;

public class WeeksTest {
    private static final LocalDate TUESDAY = LocalDate.of(2026, 12, 29);

    /** Plays a game; every hand is counted on this day, with the app closed in between. */
    private static Weeks play(Weeks w, LocalDate d, long seed, boolean partners, int[] sum) {
        Game g = new Game(partners ? Game.Mode.YUZBIR : Game.Mode.CLASSIC, new String[]{"Sen", "Elif", "Kemal", "Derya"}, 1, 4, seed, partners, false);
        Bot[] b = new Bot[4];
        for (int i = 0; i < 4; i++) b[i] = new Bot(i == 0 ? 2 : 0, seed * 4 + i);
        g.startHand();
        while (true) {
            if (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn);
            else if (g.phase == Game.Phase.PLAY) b[g.turn].play(g, g.turn);
            else {
                w.hand(d, g, g.last);
                w = new Weeks(w.save());
                sum[0]++;
                if (g.last.winner == 0) sum[1]++;
                if (g.phase == Game.Phase.GAME_OVER) break;
                g.nextHand();
            }
        }
        if (g.humanWon()) sum[2]++;
        for (int q = 1; q < 4; q++) if (!(partners && q == 2) && Records.ahead(g, q)) sum[3]++;
        return w;
    }

    @Test public void countsHandsGamesAndRivals() {
        Weeks w = new Weeks(null);
        int[] sum = new int[4];
        for (int i = 0; i < 6; i++) w = play(w, TUESDAY.plusDays(i % 2 * 3), i, i % 3 == 2, sum);
        Weeks.Week n = w.now(TUESDAY.plusDays(5)); // Sunday
        assertEquals(LocalDate.of(2026, 12, 28), n.monday);
        assertEquals(sum[0], n.hands);
        assertEquals(sum[1], n.finished);
        assertEquals(6, n.games);
        assertEquals(sum[2], n.won);
        assertEquals(2, n.dayCount());
        assertTrue(n.played(1) && n.played(4) && !n.played(0));
        int beat = 0, met = 0;
        for (String s : new String[]{"Elif", "Kemal", "Derya"}) { beat += n.against(s)[0]; met += n.against(s)[0] + n.against(s)[1]; }
        assertEquals(sum[3], beat);
        assertEquals(4 * 3 + 2 * 2, met);
        if (n.beaten() != null) for (String s : new String[]{"Elif", "Kemal", "Derya"}) assertTrue(n.against(n.beaten())[0] >= n.against(s)[0]);
        assertNull(w.last(TUESDAY));
    }

    @Test public void aNewWeekKeepsTheLastOneThatWasPlayed() {
        Weeks w = play(new Weeks(null), TUESDAY, 1, false, new int[4]);
        int hands = w.now(TUESDAY).hands;
        assertEquals(0, w.now(TUESDAY.plusDays(6)).hands); // Monday
        assertEquals(hands, w.last(TUESDAY.plusDays(6)).hands);
        assertEquals(hands, new Weeks(w.save()).last(TUESDAY.plusDays(20)).hands); // empty weeks in between do not count
        assertEquals(LocalDate.of(2027, 1, 18), w.now(TUESDAY.plusDays(20)).monday);
        assertEquals(LocalDate.of(2027, 1, 18), w.now(TUESDAY).monday); // a clock set back
    }

    @Test public void damagedTextDoesNoHarm() {
        for (String s : new String[]{"", "|", "x", "1;2;3|4", "20816;1;1;1;1;1;1;Elif:x:1|"}) {
            Weeks w = new Weeks(s);
            assertNotNull(w.now(TUESDAY));
            assertFalse(w.now(TUESDAY).played(1));
            assertNull(w.last(TUESDAY));
        }
    }
}