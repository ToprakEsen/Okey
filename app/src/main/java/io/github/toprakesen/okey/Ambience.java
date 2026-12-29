package io.github.toprakesen.okey;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;

/**
 * What is heard behind the game: the murmur of a coffeehouse and quiet music, (Otağ) the wind of the steppe and a kopuz, (Tuhaf) an uneasy street, (Maske) rain on the window of a jazz club, or (Robot) a club next door and its band. Main thread only.
 * MediaPlayer leaves a short gap when it loops, so each recording ends in a fade (music: in the last
 * notes ringing out) and a second player starts it again on top of that; a few ms more or less do not matter.
 * Asks for no audio focus: whoever listens to music of their own keeps it, and ours stays off.
 */
final class Ambience {
    private static final float[] VOLUME = {0f, 0.14f, 0.3f, 0.6f};
    private static final int STEP_MS = 40;

    private final Context context;
    private final AudioManager audio;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Loop murmur = new Loop(R.raw.bg_murmur, 3000), music = new Loop(R.raw.bg_music, 5000);
    private boolean running, ducked, ticking, othersPlay;

    Ambience(Context c) {
        context = c.getApplicationContext();
        audio = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
    }

    /** What belongs to a theme. */
    void voices(int skin) {
        murmur.use(skin == Skin.OTAG ? R.raw.o_steppe : skin == Skin.TUHAF ? R.raw.t_club : skin == Skin.MASKE ? R.raw.m_club : skin == Skin.ROBOT ? R.raw.r_club : R.raw.bg_murmur);
        music.use(skin == Skin.OTAG ? R.raw.o_music : skin == Skin.TUHAF ? R.raw.t_music : skin == Skin.MASKE ? R.raw.m_music : skin == Skin.ROBOT ? R.raw.r_music : R.raw.bg_music);
        wake();
    }

    /** 0 off, 1 quiet, 2 normal, 3 loud. */
    void murmur(int level) { murmur.level(level); wake(); }

    void music(int level) { music.level(level); wake(); }

    /** Starts, or goes on where pause() stopped. */
    void start() {
        if (running) return;
        running = true;
        // our own players are silent here, so this is somebody else's music
        othersPlay = audio != null && audio.isMusicActive();
        wake();
    }

    /** Stops at once (the app is left); start() goes on from here. */
    void pause() {
        running = false;
        handler.removeCallbacksAndMessages(null);
        ticking = false;
        murmur.pause();
        music.pause();
    }

    /** Steps back while a tune is played or the game is paused, and comes back afterwards. */
    void duck(boolean on) { ducked = on; wake(); }

    void release() {
        pause();
        murmur.drop();
        music.drop();
    }

    private void wake() {
        if (!running || ticking) return;
        ticking = true;
        handler.post(this::tick);
    }

    private void tick() {
        ticking = false;
        if (!running) return;
        boolean moving = murmur.step(ducked ? 0.35f : 1f) | music.step(othersPlay ? 0f : ducked ? 0.12f : 1f);
        if (!moving && !murmur.active() && !music.active()) return; // all off: woken by the next setting
        ticking = true;
        handler.postDelayed(this::tick, moving ? STEP_MS : Math.min(murmur.untilNext(), music.untilNext()));
    }

    /** One recording played over and over by two players taking turns. */
    private final class Loop {
        final int overlap;
        int res;
        /** Playing now, and the one still fading out. */
        MediaPlayer now, old;
        float target, volume;
        boolean broken;

        Loop(int res, int overlapMs) { this.res = res; overlap = overlapMs; }

        void level(int l) { target = VOLUME[Math.max(0, Math.min(VOLUME.length - 1, l))]; }

        void use(int other) {
            if (res == other) return;
            res = other;
            broken = false;
            drop(); // the other one comes in softly
        }

        boolean active() { return now != null; }

        /** Ms until this needs another look, so that the next round starts on the beat. */
        long untilNext() {
            try {
                return now == null ? 200 : Math.max(10, Math.min(200, now.getDuration() - overlap - now.getCurrentPosition()));
            } catch (IllegalStateException e) {
                return 200;
            }
        }

        /** Moves the volume towards its goal and hands over near the end; true while the volume still changes. */
        boolean step(float duck) {
            float goal = target * duck;
            if (broken || (goal == 0 && now == null)) return false;
            if (now == null && (now = open()) == null) return false;
            float d = goal - volume, max = 0.02f;
            volume = Math.abs(d) <= max ? goal : volume + Math.signum(d) * max;
            try {
                if (goal == 0 && volume == 0) { drop(); return false; }
                now.setVolume(volume, volume);
                if (old != null) old.setVolume(volume, volume);
                if (!now.isPlaying() && now.getCurrentPosition() < now.getDuration() - overlap) now.start();
                else if (now.getDuration() - now.getCurrentPosition() <= overlap) {
                    MediaPlayer next = open();
                    if (next == null) { drop(); return false; }
                    close(old);
                    old = now;
                    now = next;
                    now.setVolume(volume, volume);
                    now.start();
                } else if (old != null && !old.isPlaying()) { close(old); old = null; }
            } catch (IllegalStateException e) {
                fail();
                return false;
            }
            return volume != goal;
        }

        private MediaPlayer open() {
            MediaPlayer p = null;
            try {
                p = MediaPlayer.create(context, res, new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(), AudioManager.AUDIO_SESSION_ID_GENERATE);
                if (p != null && p.getDuration() <= overlap * 2) { close(p); p = null; }
                if (p != null) p.setOnErrorListener((x, what, extra) -> { if (x == now || x == old) fail(); return true; });
            } catch (RuntimeException e) {
                close(p);
                p = null;
            }
            if (p == null) broken = true;
            return p;
        }

        /** A phone that cannot play it stays silent. */
        private void fail() { broken = true; drop(); }

        void pause() {
            close(old);
            old = null;
            volume = 0; // comes back softly
            try {
                if (now != null && now.isPlaying()) now.pause();
            } catch (IllegalStateException e) {
                fail();
            }
        }

        void drop() {
            close(old);
            close(now);
            old = now = null;
            volume = 0;
        }

        private void close(MediaPlayer p) { if (p != null) p.release(); }
    }
}