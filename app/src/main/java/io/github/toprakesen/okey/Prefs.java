package io.github.toprakesen.okey;

import android.content.Context;
import android.content.SharedPreferences;

/** Settings and statistics. */
final class Prefs {
    private final SharedPreferences sp;

    Prefs(Context c) { sp = c.getSharedPreferences("okey", Context.MODE_PRIVATE); }

    String name() { return sp.getString("name", "Sen"); }
    void name(String v) { sp.edit().putString("name", v == null || v.trim().isEmpty() ? "Sen" : v.trim()).apply(); }

    /** 0 kolay, 1 orta, 2 zor */
    int level() { return sp.getInt("level", 1); }
    void level(int v) { sp.edit().putInt("level", v).apply(); }

    int hands101() { return sp.getInt("hands101", 3); }
    void hands101(int v) { sp.edit().putInt("hands101", v).apply(); }

    int startPoints() { return sp.getInt("startPoints", 20); }
    void startPoints(int v) { sp.edit().putInt("startPoints", v).apply(); }

    /** 101 katlamalı: every opening has to beat the earlier ones. */
    boolean doubling() { return sp.getBoolean("doubling", false); }
    void doubling(boolean v) { sp.edit().putBoolean("doubling", v).apply(); }

    /** 101: losing an okey laid on the table to a rival costs 101. */
    boolean okeyPenalty() { return sp.getBoolean("okeyPenalty", false); }
    void okeyPenalty(boolean v) { sp.edit().putBoolean("okeyPenalty", v).apply(); }

    /** The theme, index into Skin.NAMES. Who played before there were many of them keeps theirs; new players begin with Kahvehane. */
    int skin() {
        if (sp.contains("masa")) return sp.getInt("masa", 0);
        // the order of 1.12, without Otağ and with Tuhaf in the third place
        if (sp.contains("skin")) return new int[]{Skin.KAHVE, Skin.KECE, Skin.TUHAF, Skin.CINI, Skin.SERIT, Skin.MASKE}[Math.max(0, Math.min(5, sp.getInt("skin", 0)))];
        if (sp.contains("look")) return sp.getInt("look", 0) == 1 ? Skin.MASKE : Skin.KECE;
        return played() ? Skin.KECE : Skin.KAHVE;
    }
    void skin(int v) { sp.edit().putInt("masa", v).apply(); }

    /** Another theme every day, one after the other. */
    boolean daySkin() { return sp.getBoolean("daySkin", false); }
    void daySkin(boolean v) { sp.edit().putBoolean("daySkin", v).apply(); }

    /** The theme to show now. */
    int skinNow() { return daySkin() ? (int) Math.floorMod(java.time.LocalDate.now().toEpochDay(), (long) Skin.NAMES.length) : skin(); }

    /** Tasks.save */
    String tasks() { return sp.getString("tasks", null); }
    void tasks(String v) { sp.edit().putString("tasks", v).apply(); }

    /** Everything as text; when the last look for updates was is this phone's own affair. */
    String backup() {
        java.util.Map<String, Object> m = new java.util.HashMap<>(sp.getAll());
        m.remove("lastUpdateCheck");
        m.remove("seenVersion");
        return io.github.toprakesen.okey.game.Backup.write(m);
    }

    /** Puts what a backup holds in the place of everything here. */
    boolean restore(java.util.Map<String, Object> m) {
        String seen = seenVersion();
        SharedPreferences.Editor e = sp.edit().clear();
        if (seen != null) e.putString("seenVersion", seen);
        for (java.util.Map.Entry<String, Object> x : m.entrySet()) {
            Object v = x.getValue();
            if (v instanceof Integer) e.putInt(x.getKey(), (Integer) v);
            else if (v instanceof Long) e.putLong(x.getKey(), (Long) v);
            else if (v instanceof Boolean) e.putBoolean(x.getKey(), (Boolean) v);
            else e.putString(x.getKey(), (String) v);
        }
        return e.commit();
    }

    /** The version whose news was told last; null = never. */
    String seenVersion() { return sp.getString("seenVersion", null); }
    void seenVersion(String v) { sp.edit().putString("seenVersion", v).apply(); }

    /** The app was used here before the themes came. */
    boolean played() { return sp.contains("lessonOffered"); }

    /** The themes were introduced. */
    boolean themesShown() { return sp.getBoolean("themesShown", false); }
    void themesShown(boolean v) { sp.edit().putBoolean("themesShown", v).apply(); }

    /** Index into Themes. */
    int theme() { return sp.getInt("theme", 0); }
    void theme(int v) { sp.edit().putInt("theme", v).apply(); }

    /** Index into Themes.RACKS. */
    int rack() { return sp.getInt("rack", 0); }
    void rack(int v) { sp.edit().putInt("rack", v).apply(); }

    /** Index into Themes.TILES. */
    int tiles() { return sp.getInt("tiles", TileArt.THEMED); }
    void tiles(int v) { sp.edit().putInt("tiles", v).apply(); }

    /** The human's face, see AvatarArt. */
    int avatar() { return sp.getInt("avatar", 0); }
    void avatar(int v) {
        SharedPreferences.Editor e = sp.edit().putInt("avatar", v);
        if (v < AvatarArt.FACES) e.putInt("face", v);
        e.apply();
        AvatarArt.choose(v, face());
    }
    /** The last face among them (the others are icons of the theme). */
    int face() { return sp.getInt("face", avatar() < AvatarArt.FACES ? avatar() : 0); }

    boolean bigTiles() { return sp.getBoolean("bigTiles", false); }
    void bigTiles(boolean v) { sp.edit().putBoolean("bigTiles", v).apply(); }

    /** The okey stands face down on the rack. */
    boolean okeyDown() { return sp.getBoolean("okeyDown", false); }
    void okeyDown(boolean v) { sp.edit().putBoolean("okeyDown", v).apply(); }

    /** Seconds the human has for a turn; 0 = no limit. */
    int turnSeconds() { return sp.getInt("turnSeconds", 0); }
    void turnSeconds(int v) { sp.edit().putInt("turnSeconds", v).apply(); }

    /** How fast the rivals play and the tiles are dealt: 0 slow, 1 normal, 2 fast. */
    int speed() { return sp.getInt("speed", 1); }
    void speed(int v) { sp.edit().putInt("speed", v).apply(); }

    /** Speech bubbles of the computer players. */
    boolean chatter() { return sp.getBoolean("chatter", true); }
    void chatter(boolean v) { sp.edit().putBoolean("chatter", v).apply(); }

    /** The game left unfinished (Game.save text), or null. */
    String savedGame() { return sp.getString("save", null); }
    String savedSummary() { return sp.getString("saveSummary", ""); }
    void saveGame(String data, String summary) { sp.edit().putString("save", data).putString("saveSummary", summary).apply(); }
    void clearSave() { sp.edit().remove("save").remove("saveSummary").apply(); }

    /** Günün eli: results (DailyLog), and the day and text of a hand left unfinished. */
    String daily() { return sp.getString("daily", null); }
    void daily(String v) { sp.edit().putString("daily", v).apply(); }
    String dailyDay() { return sp.getString("dailyDay", ""); }
    String dailySave() { return sp.getString("dailySave", null); }
    void dailySave(String day, String data) { sp.edit().putString("dailyDay", day).putString("dailySave", data).apply(); }

    /** The tournament (Cup.save) and its game left unfinished. */
    String cup() { return sp.getString("cup", null); }
    void cup(String v) { sp.edit().putString("cup", v).apply(); }
    String cupSave() { return sp.getString("cupSave", null); }
    void cupSave(String v) { sp.edit().putString("cupSave", v).apply(); }

    /** Sefer (Trip.save) and its game left unfinished. */
    String trip() { return sp.getString("trip", null); }
    String tripSave() { return sp.getString("tripSave", null); }
    void trip(String road, String game) { sp.edit().putString("trip", road).putString("tripSave", game).apply(); }

    /** The league (League.save), its game left unfinished, and whether it is played as classic okey. */
    String league() { return sp.getString("league", null); }
    String leagueSave() { return sp.getString("leagueSave", null); }
    void league(String table, String game) { sp.edit().putString("league", table).putString("leagueSave", game).apply(); }
    boolean leagueClassic() { return sp.getBoolean("leagueClassic", false); }
    void leagueClassic(boolean v) { sp.edit().putBoolean("leagueClassic", v).apply(); }

    /** What the menu's key opens: 0 tournament, 1 league, 2 Sefer; -1 = not chosen yet. */
    int cupPage() { return sp.getInt("cupPage", -1); }
    void cupPage(int v) { sp.edit().putInt("cupPage", v).apply(); }

    /** Stars of the puzzles (Puzzle.with). */
    String puzzles() { return sp.getString("puzzles", ""); }
    void puzzles(String v) { sp.edit().putString("puzzles", v).apply(); }

    /** Weeks.save, and the Monday (epoch day) of the last week that was told about. */
    String weeks() { return sp.getString("weeks", null); }
    void weeks(String v) { sp.edit().putString("weeks", v).apply(); }
    long weekTold() { return sp.getLong("weekTold", 0); }
    void weekTold(long v) { sp.edit().putLong("weekTold", v).apply(); }

    /** The first lesson was offered. */
    boolean lessonOffered() { return sp.getBoolean("lessonOffered", false); }
    void lessonOffered(boolean v) { sp.edit().putBoolean("lessonOffered", v).apply(); }

    boolean sound() { return sp.getBoolean("sound", true); }
    void sound(boolean v) { sp.edit().putBoolean("sound", v).apply(); }
    /** Coffeehouse murmur and music behind the game: 0 off … 3 loud, see Ambience. */
    int murmur() { return sp.getInt("murmur", 2); }
    void murmur(int v) { sp.edit().putInt("murmur", v).apply(); }
    int music() { return sp.getInt("music", 2); }
    void music(int v) { sp.edit().putInt("music", v).apply(); }
    /** Tune when a game is won: 0 and 1 as in Sounds, 2 = either. */
    int winTune() { return sp.getInt("winTune", 0); }
    void winTune(int v) { sp.edit().putInt("winTune", v).apply(); }

    boolean haptics() { return sp.getBoolean("haptics", true); }
    void haptics(boolean v) { sp.edit().putBoolean("haptics", v).apply(); }

    boolean autoUpdate() { return sp.getBoolean("autoUpdate", true); }
    void autoUpdate(boolean v) { sp.edit().putBoolean("autoUpdate", v).apply(); }

    long lastUpdateCheck() { return sp.getLong("lastUpdateCheck", 0); }
    void lastUpdateCheck(long v) { sp.edit().putLong("lastUpdateCheck", v).apply(); }

    int stat(String key) { return sp.getInt("stat_" + key, 0); }
    void stat(String key, int v) { sp.edit().putInt("stat_" + key, v).apply(); }
}
