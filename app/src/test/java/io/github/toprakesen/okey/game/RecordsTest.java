package io.github.toprakesen.okey.game;

import static org.junit.Assert.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class RecordsTest {
    private final Map<String, Integer> m = new HashMap<>();
    private final Records rec = new Records(new Records.Store() {
        @Override public int get(String k) { return m.containsKey(k) ? m.get(k) : 0; }
        @Override public void set(String k, int v) { m.put(k, v); }
    });

    private static Game game(int mine, int others) {
        Game g = new Game(Game.Mode.YUZBIR, new String[]{"A", "B", "C", "D"}, 1, 20, 5);
        g.startHand();
        g.phase = Game.Phase.GAME_OVER;
        for (int i = 0; i < 4; i++) g.players[i].total = i == 0 ? mine : others;
        return g;
    }

    private static Game.HandResult result(int winner, boolean over) {
        Game.HandResult r = new Game.HandResult();
        r.winner = winner;
        r.gameOver = over;
        return r;
    }

    @Test public void winsStreaksAndAchievements() {
        Game won = game(-101, 202), lost = game(202, -101);
        won.players[0].openPoints = 151;
        Game.HandResult r = result(0, true);
        r.okey = r.inOne = true;
        List<Records.Achievement> a = rec.record(won, r, 2);
        StringBuilder names = new StringBuilder();
        for (Records.Achievement x : a) names.append(x.title).append(',');
        assertEquals("İlk zafer,Dişli rakip,Okeyi çakan,Elden,Büyük açılış,", names.toString());
        // the same things again are not news
        assertTrue(rec.record(won, r, 2).isEmpty());
        assertEquals("Seri başı", rec.record(won, result(0, true), 1).get(0).title);
        rec.record(lost, result(1, true), 1);
        assertEquals(0, (int) m.get("streak"));
        assertEquals(3, (int) m.get("best_streak"));
        assertEquals(4, (int) m.get("yuzbir_played"));
        assertEquals(3, rec.gamesWon());
        assertEquals(3, (int) m.get("hands_won"));
    }

    @Test public void reach() {
        assertTrue(rec.reach("daily_streak", 6).isEmpty());
        assertEquals("Müdavim", rec.reach("daily_streak", 7).get(0).title);
        assertTrue(rec.reach("daily_streak", 1).isEmpty());
        assertEquals(7, rec.get("daily_streak"));
    }

    @Test public void handInTheMiddleIsNotAGame() {
        rec.record(game(0, 0), result(2, false), 1);
        assertEquals(1, (int) m.get("hands"));
        assertNull(m.get("yuzbir_played"));
        assertNull(m.get("hands_won"));
    }
}
