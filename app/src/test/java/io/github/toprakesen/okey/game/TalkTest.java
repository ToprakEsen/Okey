package io.github.toprakesen.okey.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public class TalkTest {
    @Test public void everybodyAnswersEverythingInTheirOwnWay() {
        Random rnd = new Random(1);
        for (Talk.Line l : Talk.Line.values()) {
            Set<String> own = new HashSet<>();
            for (Rivals.Style s : Rivals.Style.values()) {
                Set<String> all = new HashSet<>();
                for (int i = 0; i < 200; i++) all.add(Talk.answer(l, s, false, rnd));
                assertEquals(l + " " + s, 3, all.size()); // one of their own, two that anybody says
                own.addAll(all);
                for (String a : all) assertTrue(a, a.length() > 3 && a.length() <= 26); // fits into a bubble
            }
            assertEquals(Rivals.Style.values().length + 2, own.size());
        }
    }

    @Test public void theRightOneAnswers() {
        Random rnd = new Random(2);
        for (boolean partners : new boolean[]{false, true}) {
            Game g = new Game(Game.Mode.YUZBIR, new String[]{"Sen", "Elif", "Kemal", "Derya"}, 1, 20, 5, partners, false);
            g.startHand();
            for (int i = 0; i < 200; i++) for (Talk.Line l : Talk.Line.values()) {
                int p = Talk.who(l, g, 3, rnd);
                assertTrue(p >= 1 && p <= 3);
                if (l == Talk.Line.PRAISE) assertEquals(3, p);
                if (l == Talk.Line.NUDGE && g.turn > 0) assertEquals(g.turn, p);
            }
        }
    }
}