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
        /** A few characters for the medal. */
        public final String mark;
        public final int have, need;

        Achievement(String mark, String title, String detail, int have, int need) {
            this.mark = mark; this.title = title; this.detail = detail; this.have = have; this.need = need;
        }

        public boolean done() { return have >= need; }
    }

    private final Store st;

    public Records(Store st) { this.st = st; }

    public int get(String key) { return st.get(key); }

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
            for (int q = 1; q < 4; q++) {
                if (g.partners && q == Game.partner(0)) continue;
                add("vs_" + g.players[q].name);
                if (ahead(g, q)) add("beat_" + g.players[q].name);
            }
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

    /** Did the human end the game before this rival? */
    static boolean ahead(Game g, int q) {
        if (g.partners) return g.humanWon();
        return g.classic() ? g.players[0].total > g.players[q].total : g.players[0].total < g.players[q].total;
    }

    /** Rivals left behind at least once. */
    public int beaten() {
        int n = 0;
        for (String s : Rivals.names()) if (st.get("beat_" + s) > 0) n++;
        return n;
    }

    /** Raises a counter to this value (never lowers it). Returns what was just achieved. */
    public List<Achievement> reach(String key, int value) {
        List<Achievement> before = achievements();
        max(key, value);
        List<Achievement> now = achievements(), fresh = new ArrayList<>();
        for (int i = 0; i < now.size(); i++) if (now.get(i).done() && !before.get(i).done()) fresh.add(now.get(i));
        return fresh;
    }

    public List<Achievement> achievements() {
        List<Achievement> l = new ArrayList<>();
        int won = gamesWon();
        l.add(new Achievement("1", "İlk zafer", "Bir oyun kazan", won, 1));
        l.add(new Achievement("10", "Usta", "10 oyun kazan", won, 10));
        l.add(new Achievement("50", "Efsane", "50 oyun kazan", won, 50));
        l.add(new Achievement("3×", "Seri başı", "Üst üste 3 oyun kazan", st.get("best_streak"), 3));
        l.add(new Achievement("5×", "Durdurulamaz", "Üst üste 5 oyun kazan", st.get("best_streak"), 5));
        l.add(new Achievement("Zor", "Dişli rakip", "Zor seviyede bir oyun kazan", st.get("hard_won"), 1));
        l.add(new Achievement("Eş", "İyi ortak", "5 eşli oyun kazan", st.get("esli_won"), 5));
        l.add(new Achievement("★", "Okeyi çakan", "Okey atarak bir el bitir", st.get("okey_finish"), 1));
        l.add(new Achievement("Çift", "Çifte giden", "Çiftten bir el bitir", st.get("pairs_finish"), 1));
        l.add(new Achievement("El", "Elden", "101'de açtığın sırada eli bitir", st.get("in_one"), 1));
        l.add(new Achievement("150", "Büyük açılış", "101'de en az 150 ile aç", st.get("best_open"), 150));
        l.add(new Achievement("100", "Emektar", "100 el oyna", st.get("hands"), 100));
        l.add(new Achievement("Kupa", "Kupa sahibi", "Bir turnuva kazan", st.get("cups"), 1));
        l.add(new Achievement("Lig", "Lig birincisi", "Bir lig haftasını birinci bitir", st.get("league_first"), 1));
        l.add(new Achievement("Üst", "Ustalar arasında", "Ustalar Ligi'ne yüksel", st.get("league_tier"), League.NAMES.length - 1));
        l.add(new Achievement("Yol", "Seferin sonu", "Sefer'de Kars'a varıp son durağı geç", st.get("trip_done"), Trip.ROAD));
        l.add(new Achievement("Dön", "Dönüş yolcusu", "Sefer'in dönüş yolunu da bitir", st.get("trip_back"), Trip.ROAD));
        l.add(new Achievement("30", "Yıldız avcısı", "Sefer'de 30 yıldız topla", st.get("trip_stars"), 30));
        l.add(new Achievement("Sv", "Görev adamı", "Görevlerle 10. seviyeye ulaş", st.get("task_level"), 10));
        l.add(new Achievement("Gün", "Günün birincisi", "Günün elinde birinci ol", st.get("daily_first"), 1));
        l.add(new Achievement("7", "Müdavim", "7 gün üst üste günün elini oyna", st.get("daily_streak"), 7));
        l.add(new Achievement("15", "Mahallenin gözdesi", "Her rakibi en az bir kez geride bırak", beaten(), Rivals.names().size()));
        l.add(new Achievement("?", "Bulmacacı", "10 bulmaca çöz", st.get("puzzles"), 10));
        l.add(new Achievement("★★★", "Keskin göz", "20 bulmacayı üç yıldızla çöz", st.get("puzzles_clean"), 20));
        return l;
    }
}
