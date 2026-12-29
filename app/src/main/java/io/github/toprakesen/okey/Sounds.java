package io.github.toprakesen.okey;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.SparseArray;

import java.util.Random;

/**
 * Recordings (CC0, see README). Tiles: on the wooden rack, on the table, against each other.
 * Everything else (res/raw/ui_*) is played on real instruments: keys, warnings, winning and losing.
 * Otağ has a set of its own (res/raw/o_*): kopuz, horsehead fiddle, shaman drum, jaw harp and throat singing;
 * Tuhaf (t_*) has fists, brass and a growling air, Maske (m_*) acid jazz, cards and cuts, both made by tools/sounds/tuhaf_maske.py;
 * so has Robot (res/raw/r_*): disco bass, electric piano, guitar and a singing robot, all made by tools/sounds/robot.py.
 */
final class Sounds {
    private final SoundPool pool;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private final Clip wood, tile, shuffle;
    /** What a theme can change. */
    private static final class Set {
        Clip table, slam, click, select, start, warn, penalty, opened, bonus, handWin, handLose, gameLose, tick;
        Clip[] gameWin;
    }
    private final Context context;
    private final Set coffee = new Set();
    private final SparseArray<Set> sets = new SparseArray<>();
    private Set now = coffee;

    /** The names of the winning tunes in the theme shown. */
    static String[] tunes() {
        switch (Look.skin) {
            case Skin.OTAG: return new String[]{"At koşusu", "Toy havası", "Karışık"};
            case Skin.TUHAF: return new String[]{"Poz", "Altın piyano", "Karışık"};
            case Skin.MASKE: return new String[]{"Kaçış", "Toplu saldırı", "Karışık"};
            case Skin.ROBOT: return new String[]{"Disko", "Robot şarkısı", "Karışık"};
            default: return new String[]{"Roman havası", "Oyun havası", "Karışık"};
        }
    }
    boolean enabled = true;
    /** Which of tunes() is played when a game is won. */
    int tune;
    private int tuneStream;
    private static final long TUNE_MS = 5400;
    /** Steps back while a tune is played. */
    private final Ambience ambience;
    private final Runnable tuneOver;

    /** A few takes of the same sound, so that no two moves in a row sound alike. */
    private static final class Clip {
        final int[] ids;
        int last = -1;

        Clip(int... ids) { this.ids = ids; }
    }

    Sounds(Context c, Ambience ambience) {
        context = c.getApplicationContext();
        this.ambience = ambience;
        tuneOver = () -> ambience.duck(false);
        pool = new SoundPool.Builder().setMaxStreams(10).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        wood = clip(c, R.raw.wood1, R.raw.wood2, R.raw.wood3, R.raw.wood4);
        coffee.table = clip(c, R.raw.table1, R.raw.table2, R.raw.table3, R.raw.table4);
        tile = clip(c, R.raw.tile1, R.raw.tile2, R.raw.tile3, R.raw.tile4, R.raw.tile5);
        coffee.slam = clip(c, R.raw.slam1, R.raw.slam2);
        shuffle = clip(c, R.raw.shuffle);
        coffee.click = clip(c, R.raw.ui_click1, R.raw.ui_click2, R.raw.ui_click3);
        coffee.select = clip(c, R.raw.ui_select);
        coffee.start = clip(c, R.raw.ui_start);
        coffee.warn = clip(c, R.raw.ui_warn);
        coffee.penalty = clip(c, R.raw.ui_penalty);
        coffee.opened = clip(c, R.raw.ui_opened);
        coffee.bonus = clip(c, R.raw.ui_bonus);
        coffee.handWin = clip(c, R.raw.ui_handwin);
        coffee.handLose = clip(c, R.raw.ui_handlose);
        coffee.gameWin = new Clip[]{clip(c, R.raw.ui_gamewin), clip(c, R.raw.ui_gamewin2)};
        coffee.gameLose = clip(c, R.raw.ui_gamelose);
        coffee.tick = clip(c, R.raw.ui_tick);
    }

    /** The recordings of a theme that has its own, in the order load() takes them; null: those of the coffeehouse. */
    private static int[] recordings(int skin) {
        switch (skin) {
            case Skin.OTAG: return new int[]{R.raw.o_table1, R.raw.o_table2, R.raw.o_table3, R.raw.o_table4, R.raw.o_slam1, R.raw.o_slam2, R.raw.o_click1, R.raw.o_click2, R.raw.o_click3,
                    R.raw.o_select, R.raw.o_start, R.raw.o_warn, R.raw.o_penalty, R.raw.o_opened, R.raw.o_bonus, R.raw.o_handwin,
                    R.raw.o_handlose, R.raw.o_gamewin, R.raw.o_gamewin2, R.raw.o_gamelose, R.raw.o_tick};
            case Skin.TUHAF: return new int[]{R.raw.t_table1, R.raw.t_table2, R.raw.t_table3, R.raw.t_table4, R.raw.t_slam1, R.raw.t_slam2, R.raw.t_click1, R.raw.t_click2, R.raw.t_click3,
                    R.raw.t_select, R.raw.t_start, R.raw.t_warn, R.raw.t_penalty, R.raw.t_opened, R.raw.t_bonus, R.raw.t_handwin,
                    R.raw.t_handlose, R.raw.t_gamewin, R.raw.t_gamewin2, R.raw.t_gamelose, R.raw.t_tick};
            case Skin.MASKE: return new int[]{R.raw.m_table1, R.raw.m_table2, R.raw.m_table3, R.raw.m_table4, R.raw.m_slam1, R.raw.m_slam2, R.raw.m_click1, R.raw.m_click2, R.raw.m_click3,
                    R.raw.m_select, R.raw.m_start, R.raw.m_warn, R.raw.m_penalty, R.raw.m_opened, R.raw.m_bonus, R.raw.m_handwin,
                    R.raw.m_handlose, R.raw.m_gamewin, R.raw.m_gamewin2, R.raw.m_gamelose, R.raw.m_tick};
            case Skin.ROBOT: return new int[]{R.raw.r_table1, R.raw.r_table2, R.raw.r_table3, R.raw.r_table4, R.raw.r_slam1, R.raw.r_slam2, R.raw.r_click1, R.raw.r_click2, R.raw.r_click3,
                    R.raw.r_select, R.raw.r_start, R.raw.r_warn, R.raw.r_penalty, R.raw.r_opened, R.raw.r_bonus, R.raw.r_handwin,
                    R.raw.r_handlose, R.raw.r_gamewin, R.raw.r_gamewin2, R.raw.r_gamelose, R.raw.r_tick};
            default: return null;
        }
    }

    /** The sounds of a theme; loaded when they are first wanted. */
    void voices(int skin) {
        int[] r = recordings(skin);
        if (r == null) { now = coffee; return; }
        Set s = sets.get(skin);
        if (s == null) sets.put(skin, s = load(r));
        now = s;
    }

    private Set load(int[] r) {
        Context c = context;
        Set s = new Set();
        s.table = clip(c, r[0], r[1], r[2], r[3]);
        s.slam = clip(c, r[4], r[5]);
        s.click = clip(c, r[6], r[7], r[8]);
        s.select = clip(c, r[9]);
        s.start = clip(c, r[10]);
        s.warn = clip(c, r[11]);
        s.penalty = clip(c, r[12]);
        s.opened = clip(c, r[13]);
        s.bonus = clip(c, r[14]);
        s.handWin = clip(c, r[15]);
        s.handLose = clip(c, r[16]);
        s.gameWin = new Clip[]{clip(c, r[17]), clip(c, r[18])};
        s.gameLose = clip(c, r[19]);
        s.tick = clip(c, r[20]);
        return s;
    }

    private Clip clip(Context c, int... res) {
        int[] ids = new int[res.length];
        for (int i = 0; i < res.length; i++) ids[i] = pool.load(c, res[i], 1);
        return new Clip(ids);
    }

    /** pan: -1 left … 1 right. */
    private int play(Clip k, float volume, float pan) {
        if (!enabled) return 0;
        int n = k.ids.length, i = rnd.nextInt(n);
        if (n > 1 && i == k.last) i = (i + 1) % n;
        k.last = i;
        float v = volume * (n > 1 ? 0.88f + rnd.nextFloat() * 0.12f : 1f), rate = n > 1 ? 0.96f + rnd.nextFloat() * 0.08f : 1f;
        return pool.play(k.ids[i], v * Math.min(1f, 1f - pan), v * Math.min(1f, 1f + pan), 1, 0, rate);
    }

    private void later(long ms, Runnable r) { if (ms <= 0) r.run(); else handler.postDelayed(r, ms); }

    /** Two tiles touching, softly: a tile picked out, a key pressed. */
    void tap() { play(tile, 0.35f, 0); }

    /** A tile put on the rack. */
    void rack(long delay) { later(delay, () -> play(wood, 0.8f, 0)); }

    /** A rival takes a tile. */
    void take(long delay, float pan) { later(delay, () -> play(wood, 0.4f, pan)); }

    /** A tile put down on the table. */
    void table(long delay, float pan) { later(delay, () -> play(now.table, 0.85f, pan)); }

    /** A tile knocked on the table: the last tile of a hand, the indicator. */
    void slam(long delay) { later(delay, () -> play(now.slam, 1f, 0)); }

    private long layEnd;

    /** Melds laid tile by tile, "step" ms apart; tiles added at the same moment queue up instead of sounding at once. */
    void lay(int n, long delay, long step, float pan) {
        long now = SystemClock.uptimeMillis(), wait = Math.max(delay, layEnd - now);
        boolean fresh = wait == delay;
        layEnd = now + wait + n * step;
        for (int i = 0; i < n; i++) {
            boolean first = i == 0 && fresh;
            later(wait + i * step, () -> { if (first) play(this.now.table, 0.7f, pan); else play(tile, 0.5f, pan); });
        }
    }

    /** Tiles pushed together on the rack. */
    void sort() {
        for (int i = 0; i < 5; i++) {
            float v = 0.55f - i * 0.06f;
            later(40 + i * 48L + rnd.nextInt(16), () -> play(tile, v, 0));
        }
        rack(250);
    }

    void shuffle() { play(shuffle, 0.8f, 0); }

    /** Tiles dealt onto the rack one after another. */
    void deal(int n, long delay, long step) {
        for (int i = 0; i < n; i++) later(delay + i * step + rnd.nextInt(14), () -> play(wood, 0.45f, 0));
    }

    /** A key or a card on a menu: a tile set down softly on wood. */
    void click() { play(now.click, 1f, 0); }

    /** One of several choices, a switch. */
    void select() { play(now.select, 1f, 0); }

    /** The first hand of a game is dealt. */
    void start(long delay) { later(delay, () -> play(now.start, 1f, 0)); }

    /** Something is not allowed. */
    void warn() { play(now.warn, 1f, 0); }

    void penalty(long delay) { later(delay, () -> play(now.penalty, 1f, 0)); }

    /** The human opened the hand. */
    void opened(long delay) { later(delay, () -> play(now.opened, 1f, 0)); }

    /** The human took the okey off the table. */
    void bonus(long delay) { later(delay, () -> play(now.bonus, 1f, 0)); }

    void hand(boolean won, long delay) { later(delay, () -> play(won ? now.handWin : now.handLose, 1f, 0)); }

    void game(boolean won, long delay) {
        later(delay, () -> {
            stopTune();
            tuneStream = play(won ? now.gameWin[tune < now.gameWin.length ? tune : rnd.nextInt(now.gameWin.length)] : now.gameLose, 1f, 0);
            if (tuneStream == 0) return;
            ambience.duck(true);
            handler.postDelayed(tuneOver, TUNE_MS);
        });
    }

    /** The tune at the end of a game does not go on over the next one. */
    void stopTune() {
        if (tuneStream == 0) return;
        pool.stop(tuneStream);
        tuneStream = 0;
        handler.removeCallbacks(tuneOver);
        ambience.duck(false);
    }

    /** The last seconds of a turn. */
    void tick() { play(now.tick, 1f, 0); }

    /** Nothing that was planned is heard after the table is left. */
    void hush() { stopTune(); handler.removeCallbacksAndMessages(null); pool.autoPause(); }

    void release() { hush(); pool.release(); }
}