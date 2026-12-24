package io.github.toprakesen.okey.game;

import java.util.ArrayList;
import java.util.List;

/**
 * The human's statistics and achievements. Counters live in a {@link Store}; achievements are worked
 * out from the counters, so there is nothing else to keep.
 */
public final class Records {
    public interface Store {
        int get(String key);
        void set(String key, int value);
    }

    public static final class Achievement {
        public final String title, detail;
        public final int have, need;

        Achievement(String title, String detail, int have, int need) {
            this.title = title; this.detail = detail; this.have = have; this.need = need;
        }

        public boolean done() { return have >= need; }
    }

    private final Store st;

    public Records(Store st) { this.st = st; }

    private void add(String key) { st.set(key, st.get(key) + 1); }

    private void max(String key, int v) { if (v > st.get(key)) st.set(key, v); }

    public int gamesWon() { return st.get("classic_won") + st.get("yuzbir_won") + st.get("esli_won"); }

    /** Counts a finished hand (and the game, when it was the last one). Returns what was just achieved. */
    public List<Achievement> record(Game g, Game.HandResult r, int level) {
        List<Achievement> before = achievements();
        add("hands");
        if (r.winner == 0) {
            add("hands_won");
            if (r.okey) add("okey_finish");
            if (r.pairs) add("pairs_finish");
            if (r.inOne) add("in_one");
        }
        max("best_open", g.players[0].openPoints);
        if (r.gameOver) {
            String m = g.classic() ? "classic" : g.partners ? "esli" : "yuzbir";
            add(m + "_played");
            if (g.humanWon()) {
                add(m + "_won");
                if (level >= 2) add("hard_won");
                add("streak");
                max("best_streak", st.get("streak"));
            } else st.set("streak", 0);
        }
        List<Achievement> now = achievements(), fresh = new ArrayList<>();
        for (int i = 0; i < now.size(); i++) if (now.get(i).done() && !before.get(i).done()) fresh.add(now.get(i));
        return fresh;
    }

    public List<Achievement> achievements() {
        List<Achievement> l = new ArrayList<>();
        int won = gamesWon();
        l.add(new Achievement("İlk zafer", "Bir oyun kazan", won, 1));
        l.add(new Achievement("Usta", "10 oyun kazan", won, 10));
        l.add(new Achievement("Efsane", "50 oyun kazan", won, 50));
        l.add(new Achievement("Seri başı", "Üst üste 3 oyun kazan", st.get("best_streak"), 3));
        l.add(new Achievement("Durdurulamaz", "Üst üste 5 oyun kazan", st.get("best_streak"), 5));
        l.add(new Achievement("Dişli rakip", "Zor seviyede bir oyun kazan", st.get("hard_won"), 1));
        l.add(new Achievement("İyi ortak", "5 eşli oyun kazan", st.get("esli_won"), 5));
        l.add(new Achievement("Okeyi çakan", "Okey atarak bir el bitir", st.get("okey_finish"), 1));
        l.add(new Achievement("Çifte giden", "Çiftten bir el bitir", st.get("pairs_finish"), 1));
        l.add(new Achievement("Elden", "101'de açtığın sırada eli bitir", st.get("in_one"), 1));
        l.add(new Achievement("Büyük açılış", "101'de en az 150 ile aç", st.get("best_open"), 150));
        l.add(new Achievement("Emektar", "100 el oyna", st.get("hands"), 100));
        return l;
    }
}
