package io.github.toprakesen.okey.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.stream.IntStream;

public class TripTest {
    private static final String ALL = "7,7,7,7,7,7,7,7,7,7,7,7,;0;0,0,0,0,0,0"; // as saved before there was a way back;

    /** Plays a town with a bot of this level on the human's chair; saves and loads between the hands. */
    private static Trip play(Trip t, int stop, int level, long seed) {
        Game g = t.start(stop, "Sen", seed);
        Bot[] b = new Bot[4];
        for (int i = 0; i < 4; i++) b[i] = new Bot(i == 0 ? level : Trip.STOPS[stop].level, seed * 4 + i, Rivals.styleOf(g.players[i].name));
        g.startHand();
        for (int i = 0; i < 20000; i++) {
            if (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn);
            else if (g.phase == Game.Phase.PLAY) b[g.turn].play(g, g.turn);
            else {
                t.hand(g, g.last);
                if (g.phase == Game.Phase.GAME_OVER) return t;
                String s = t.save();
                t = Trip.load(s);
                assertEquals(s, t.save());
                g.nextHand();
            }
        }
        throw new AssertionError("never ends: " + stop);
    }

    /** Nobody should be stuck on the road, and no star should be a gift or out of reach. */
    @Test public void everyGoalCanBeReached() {
        int games = 60;
        String[] report = new String[Trip.STOPS.length];
        IntStream.range(0, Trip.STOPS.length).parallel().forEach(i -> {
            int[] got = new int[3];
            for (int n = 0; n < games; n++) {
                Trip t = play(Trip.load(road(i)), i, 1, n * 131L + i);
                for (int k = 0; k < 3; k++) if (t.has(i, k)) got[k]++;
            }
            report[i] = Trip.STOPS[i].town + " " + Arrays.toString(got);
        });
        String all = String.join("\n", report);
        System.out.println(all);
        for (String r : report) {
            int[] n = Arrays.stream(r.substring(r.indexOf('[') + 1, r.length() - 1).split(", ")).mapToInt(Integer::parseInt).toArray();
            assertTrue(all, n[0] >= games * 0.2);
            for (int x : n) assertTrue(all, x >= games * 0.05 && x < games);
        }
    }

    /** All towns before this one are passed. */
    private static String road(int stop) {
        StringBuilder b = new StringBuilder();
        for (int k = 0; k < Trip.STOPS.length; k++) b.append(k < stop ? "1," : "0,");
        return b + ";0;0,0,0,0,0,0";
    }
    @Test public void theFirstGoalOpensTheRoad() {
        Trip t = new Trip();
        assertEquals(1, t.open());
        for (int n = 0; !t.passed(0); n++) { assertEquals(1, t.open()); t = play(t, 0, 2, n); }
        assertEquals(2, t.open());
        assertEquals(1, t.done());
        assertTrue((t.fresh & 1) != 0);
        // what was earned stays
        int had = t.stars();
        for (int n = 0; n < 5; n++) { t = play(t, 0, 0, 900 + n); assertTrue(t.stars() >= had); had = t.stars(); }
    }

    @Test public void theRoadIsWellMade() {
        for (Trip.Stop s : Trip.STOPS) {
            assertEquals(3, s.goals.length);
            assertEquals(3, Arrays.stream(s.rivals).distinct().count());
            for (Trip.Goal o : s.goals) assertTrue(o.text(s).length() > 5);
        }
        assertEquals(36, Trip.load(ALL).stars());
        assertEquals(13, Trip.load(ALL).open());
        assertEquals(12, Trip.load(ALL).done(0));
        assertEquals(0, Trip.load(ALL).done(1));
        assertEquals(24, Trip.STOPS.length);
        assertEquals(24, Arrays.stream(Trip.STOPS).map(s -> s.town).distinct().count());
        Trip t = Trip.load(ALL);
        t.start(12, "Sen", 1);
        assertEquals(t.save(), Trip.load(t.save()).save());
        for (String bad : new String[]{"", "x", "1,2;0;0", "9,0,0,0,0,0,0,0,0,0,0,0,;0;0,0,0,0,0,0", "0,0,0,0,0,0,0,0,0,0,0,0,;12;0,0,0,0,0,0"}) assertEquals(0, Trip.load(bad).stars());
    }

    @Test public void theWayBackHasItsOwnRules() {
        Trip t = Trip.load(road(23));
        Game g = t.start(13, "Sen", 1); // Diyarbakır
        assertEquals(121, g.pointsBar(0));
        assertEquals(6, g.pairsBar(2));
        g.startHand();
        g = Game.load(g.save(), 2);
        assertEquals(121, g.pointsBar(0));
        assertEquals(6, g.pairsBar(0));
        assertEquals(60, t.start(18, "Sen", 1).players[0].total); // Sivas
        assertEquals(4, t.start(15, "Sen", 1).players[0].total); // Malatya
        assertEquals("Hamle başına 20 saniye · ipucu ve geri alma yok", Trip.STOPS[23].twist());
        assertEquals("İpucu ve geri alma yok", Trip.STOPS[14].twist());
        for (int i = 0; i < Trip.ROAD; i++) assertEquals(null, Trip.STOPS[i].twist());
    }
}
