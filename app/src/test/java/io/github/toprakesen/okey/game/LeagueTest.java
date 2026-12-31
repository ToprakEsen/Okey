package io.github.toprakesen.okey.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;

public class LeagueTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 28);
    private static final int[] WIN = {0, 1, 2, 3}, LOSE = {3, 1, 2, 0};

    private static League play(League l, int games, int[] ranking) {
        for (int i = 0; i < games; i++) {
            l.finish(ranking);
            String s = l.save();
            l = new League(s, MONDAY, 99);
            assertEquals(s, l.save());
        }
        return l;
    }

    private static int games(League l) {
        int n = 0;
        for (League.Row r : l.table()) n += r.points();
        return n;
    }

    @Test public void everybodyPlaysEveryRound() {
        for (int seed = 0; seed < 200; seed++) {
            League l = new League(null, MONDAY.plusDays(3), seed);
            assertEquals(MONDAY, l.monday());
            Set<String> met = new HashSet<>();
            for (int k = 1; k <= League.ROUNDS; k++) {
                assertEquals(Arrays.toString(l.rivals()), Arrays.toString(new League(l.save(), MONDAY, 5).rivals()));
                assertEquals(3, new HashSet<>(Arrays.asList(l.rivals())).size());
                met.addAll(Arrays.asList(l.rivals()));
                l = play(l, 1, new int[]{k % 4, (k + 1) % 4, (k + 2) % 4, (k + 3) % 4});
                assertEquals(k, l.played());
                assertEquals(27 * k, games(l)); // three tables, nine points each
            }
            assertEquals(League.SIZE - 1, met.size());
            String done = l.save();
            l.finish(WIN);
            assertEquals(done, l.save());
        }
    }

    @Test public void theBestGoUpAndTheLastGoDown() {
        League l = play(new League(null, MONDAY, 3), 7, WIN);
        assertEquals(1, l.place());
        assertEquals(35, l.table().get(0).points());
        assertFalse(l.roll(MONDAY.plusDays(6))); // Sunday
        assertTrue(l.roll(MONDAY.plusDays(7)));
        assertEquals(1, l.tier());
        assertEquals(0, l.played());
        assertEquals(1, l.last().move);
        assertEquals(MONDAY, l.last().monday);
        assertTrue(l.last().text().contains("İlçe Ligi'ne çıktın"));
        l = new League(l.save(), MONDAY, 1);
        assertEquals(1, l.last().place);
        l = play(l, 7, LOSE);
        assertEquals(League.SIZE, l.place());
        assertTrue(l.roll(MONDAY.plusDays(15)));
        assertEquals(0, l.tier());
        assertEquals(-1, l.last().move);
        l = play(l, 7, LOSE); // nothing below
        l.roll(MONDAY.plusDays(21));
        assertEquals(0, l.tier());
        for (int w = 4; w < 9; w++) { l = play(l, 7, WIN); l.roll(MONDAY.plusWeeks(w)); }
        assertEquals(3, l.tier()); // nothing above
        assertTrue(l.game(Game.Mode.YUZBIR, "Sen", 1).doubling);
    }

    @Test public void aWeekOffChangesNothingAndMissedGamesArePlayedWithoutYou() {
        League l = play(new League(null, MONDAY, 8), 7, WIN);
        l.roll(MONDAY.plusWeeks(1));
        l.roll(MONDAY.plusWeeks(6)); // nothing played in between
        assertEquals(1, l.tier());
        assertEquals(MONDAY, l.last().monday);
        l = play(l, 1, LOSE);
        l.roll(MONDAY.plusWeeks(7));
        assertTrue(l.last().place > 6);
        // a clock set back a little begins nothing, one that was years ahead does not lock the league
        assertFalse(l.roll(MONDAY.plusWeeks(6)));
        assertTrue(l.roll(MONDAY.minusWeeks(100)));
        assertEquals(MONDAY.minusWeeks(100), l.monday());
    }

    @Test public void damagedTextBeginsAnew() {
        String good = play(new League(null, MONDAY, 8), 2, WIN).save();
        for (String s : new String[]{"", "x", "9" + good.substring(1), good.replace("*", "Ali"), good.substring(0, good.length() / 2), good.replaceFirst(";2;", ";1;")}) {
            League l = new League(s, MONDAY, 4);
            assertEquals(s, 0, l.played());
            assertEquals(0, l.tier());
            assertNull(l.last());
            assertEquals(League.SIZE, l.table().size());
        }
        assertNotNull(new League(null, MONDAY, 4).rivals());
    }

    /** Who plays like the rivals goes up now and then; who plays better, often; and nobody always. */
    @Test public void goingUpIsWorthSomething() {
        int weeks = 48;
        for (int mode = 0; mode < 2; mode++) {
            final Game.Mode m = Game.Mode.values()[mode];
            int[] up = new int[3];
            for (int level = 0; level < 3; level++) {
                final int mine = level;
                up[level] = (int) IntStream.range(0, weeks).parallel().filter(w -> {
                    League l = new League(null, MONDAY, w * 77L);
                    Random r = new Random(w);
                    while (l.left() > 0) {
                        Game g = l.game(m, "Sen", r.nextLong());
                        Bot[] b = new Bot[4];
                        for (int i = 0; i < 4; i++) b[i] = new Bot(i == 0 ? mine : l.level(), r.nextLong(), Rivals.styleOf(g.players[i].name));
                        g.startHand();
                        while (g.phase != Game.Phase.GAME_OVER) {
                            if (g.phase == Game.Phase.HAND_OVER) g.nextHand();
                            else if (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn);
                            else b[g.turn].play(g, g.turn);
                        }
                        l.finish(g.last.ranking);
                    }
                    return l.move(l.place()) == 1;
                }).count();
            }
            System.out.println(m + " goes up in " + weeks + " weeks, by level: " + Arrays.toString(up));
            assertTrue(up[0] >= weeks * 0.08 && up[0] <= weeks * 0.5);
            assertTrue(up[2] > up[0] && up[2] < weeks);
        }
    }
}
