package io.github.toprakesen.okey.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;

public class TasksTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 27);

    @Test public void everyTaskHasItsTurn() {
        EnumSet<Tasks.Kind> seen = EnumSet.noneOf(Tasks.Kind.class);
        for (int n = 0; n < 7; n++) for (int i = 0; i < 3; i++) {
            Tasks.Kind k = Tasks.of(DAY.plusDays(n), i);
            seen.add(k);
            assertNotEquals(k, Tasks.of(DAY.plusDays(n + 1), i)); // never the same two days running
        }
        assertEquals(EnumSet.allOf(Tasks.Kind.class), seen);
        Tasks.of(LocalDate.of(1960, 1, 1), 2); // a wrong clock does no harm
    }

    @Test public void tasksCountOnceAndBeginAnewEachDay() {
        Tasks t = new Tasks(null);
        int hands = 0, finished = 0;
        LocalDate d = DAY;
        for (int n = 0; n < 60; n++) {
            boolean classic = n % 3 == 0, partners = n % 3 == 1;
            Game g = new Game(classic ? Game.Mode.CLASSIC : Game.Mode.YUZBIR, new String[]{"Sen", "Elif", "Kemal", "Derya"}, 1, 2, n, partners, false);
            Bot[] b = new Bot[4];
            for (int i = 0; i < 4; i++) b[i] = new Bot(i == 0 ? 2 : 0, n * 4 + i);
            g.startHand();
            while (true) {
                if (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn);
                else if (g.phase == Game.Phase.PLAY) b[g.turn].play(g, g.turn);
                else {
                    int before = t.points(), left = t.left(d);
                    List<String> say = t.hand(d, g, g.last, n % 2 == 0 ? Tasks.Place.TRIP : Tasks.Place.DAILY, 2);
                    hands++;
                    int now = left - t.left(d);
                    finished += now;
                    assertTrue(t.points() >= before + Tasks.HAND + now * 20);
                    assertTrue(say.size() >= now);
                    t = new Tasks(t.save()); // the app was closed
                    assertEquals(left - now, t.left(d));
                    if (g.phase == Game.Phase.GAME_OVER) break;
                    g.nextHand();
                }
            }
            if (n % 6 == 5) { d = d.plusDays(1); assertEquals(3, t.left(d)); }
        }
        assertTrue(hands + " " + finished, finished >= 15 && finished <= 30);
    }

    @Test public void levels() {
        assertEquals(1, new Tasks(null).level());
        assertEquals(1, new Tasks("1;0,0,0;99").level());
        assertEquals(2, new Tasks("1;0,0,0;100").level());
        assertEquals(5, new Tasks("1;0,0,0;1000").level());
        assertEquals("Kalfa", Tasks.title(5));
        for (String bad : new String[]{"", "x;y", "1;0,0;5", "1;0,0,0;-4", "1;a,0,0;7"}) assertEquals(0, new Tasks(bad).points());
    }
}