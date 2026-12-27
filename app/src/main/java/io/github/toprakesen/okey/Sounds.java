package io.github.toprakesen.okey;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.Random;

/**
 * Recordings (CC0, see README). Tiles: on the wooden rack, on the table, against each other.
 * Everything else (res/raw/ui_*) is played on real instruments: keys, warnings, winning and losing.
 */
final class Sounds {
    private final SoundPool pool;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private final Clip wood, table, tile, slam, shuffle;
    private final Clip click, select, start, warn, penalty, opened, bonus, handWin, handLose, gameLose, tick;
    private final Clip[] gameWin;
    static final String[] TUNES = {"Roman havası", "Oyun havası", "Karışık"};
    boolean enabled = true;
    /** Which of TUNES is played when a game is won. */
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
        this.ambience = ambience;
        tuneOver = () -> ambience.duck(false);
        pool = new SoundPool.Builder().setMaxStreams(10).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        wood = clip(c, R.raw.wood1, R.raw.wood2, R.raw.wood3, R.raw.wood4);
        table = clip(c, R.raw.table1, R.raw.table2, R.raw.table3, R.raw.table4);
        tile = clip(c, R.raw.tile1, R.raw.tile2, R.raw.tile3, R.raw.tile4, R.raw.tile5);
        slam = clip(c, R.raw.slam1, R.raw.slam2);
        shuffle = clip(c, R.raw.shuffle);
        click = clip(c, R.raw.ui_click1, R.raw.ui_click2, R.raw.ui_click3);
        select = clip(c, R.raw.ui_select);
        start = clip(c, R.raw.ui_start);
        warn = clip(c, R.raw.ui_warn);
        penalty = clip(c, R.raw.ui_penalty);
        opened = clip(c, R.raw.ui_opened);
        bonus = clip(c, R.raw.ui_bonus);
        handWin = clip(c, R.raw.ui_handwin);
        handLose = clip(c, R.raw.ui_handlose);
        gameWin = new Clip[]{clip(c, R.raw.ui_gamewin), clip(c, R.raw.ui_gamewin2)};
        gameLose = clip(c, R.raw.ui_gamelose);
        tick = clip(c, R.raw.ui_tick);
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
    void table(long delay, float pan) { later(delay, () -> play(table, 0.85f, pan)); }

    /** A tile knocked on the table: the last tile of a hand, the indicator. */
    void slam(long delay) { later(delay, () -> play(slam, 1f, 0)); }

    private long layEnd;

    /** Melds laid tile by tile, "step" ms apart; tiles added at the same moment queue up instead of sounding at once. */
    void lay(int n, long delay, long step, float pan) {
        long now = SystemClock.uptimeMillis(), wait = Math.max(delay, layEnd - now);
        boolean fresh = wait == delay;
        layEnd = now + wait + n * step;
        for (int i = 0; i < n; i++) {
            boolean first = i == 0 && fresh;
            later(wait + i * step, () -> { if (first) play(table, 0.7f, pan); else play(tile, 0.5f, pan); });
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
    void click() { play(click, 1f, 0); }

    /** One of several choices, a switch. */
    void select() { play(select, 1f, 0); }

    /** The first hand of a game is dealt. */
    void start(long delay) { later(delay, () -> play(start, 1f, 0)); }

    /** Something is not allowed. */
    void warn() { play(warn, 1f, 0); }

    void penalty(long delay) { later(delay, () -> play(penalty, 1f, 0)); }

    /** The human opened the hand. */
    void opened(long delay) { later(delay, () -> play(opened, 1f, 0)); }

    /** The human took the okey off the table. */
    void bonus(long delay) { later(delay, () -> play(bonus, 1f, 0)); }

    void hand(boolean won, long delay) { later(delay, () -> play(won ? handWin : handLose, 1f, 0)); }

    void game(boolean won, long delay) {
        later(delay, () -> {
            stopTune();
            tuneStream = play(won ? gameWin[tune < gameWin.length ? tune : rnd.nextInt(gameWin.length)] : gameLose, 1f, 0);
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
    void tick() { play(tick, 1f, 0); }

    /** Nothing that was planned is heard after the table is left. */
    void hush() { stopTune(); handler.removeCallbacksAndMessages(null); pool.autoPause(); }

    void release() { hush(); pool.release(); }
}