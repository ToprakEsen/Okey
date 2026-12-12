package io.github.toprakesen.okey;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;

/** Tile clack and a short win chime, synthesised once into the cache folder (no audio assets). */
final class Sounds {
    private static final int RATE = 22050;
    private final SoundPool pool;
    private final int clack, chime;
    private final Random rnd = new Random();
    boolean enabled = true;

    Sounds(Context c) {
        pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        clack = load(c, "clack.wav", clackPcm());
        chime = load(c, "chime.wav", chimePcm());
    }

    void clack() { if (enabled && clack > 0) pool.play(clack, 0.8f, 0.8f, 1, 0, 0.85f + rnd.nextFloat() * 0.3f); }

    void chime() { if (enabled && chime > 0) pool.play(chime, 0.7f, 0.7f, 1, 0, 1f); }

    void release() { pool.release(); }

    private int load(Context c, String name, short[] pcm) {
        try {
            File f = new File(c.getCacheDir(), name);
            if (!f.exists()) writeWav(f, pcm);
            return pool.load(f.getAbsolutePath(), 1);
        } catch (IOException e) {
            return 0;
        }
    }

    /** A hard, short knock: filtered noise plus two damped resonances. */
    private static short[] clackPcm() {
        int n = RATE * 70 / 1000;
        short[] s = new short[n];
        Random r = new Random(3);
        double lp = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) RATE;
            double env = Math.exp(-t * 90);
            lp += (r.nextGaussian() - lp) * 0.35;
            double v = lp * 0.5 + Math.sin(2 * Math.PI * 1850 * t) * 0.5 * Math.exp(-t * 140) + Math.sin(2 * Math.PI * 920 * t) * 0.35;
            s[i] = (short) Math.max(-32767, Math.min(32767, v * env * 22000));
        }
        return s;
    }

    private static short[] chimePcm() {
        double[] notes = {659.25, 830.61, 987.77, 1318.5};
        int step = RATE * 110 / 1000, n = step * notes.length + RATE / 2;
        short[] s = new short[n];
        for (int k = 0; k < notes.length; k++)
            for (int i = 0; i + k * step < n; i++) {
                double t = i / (double) RATE;
                double v = Math.sin(2 * Math.PI * notes[k] * t) * Math.exp(-t * 5) * 0.22;
                int idx = i + k * step;
                s[idx] = (short) Math.max(-32767, Math.min(32767, s[idx] + v * 32767));
            }
        return s;
    }

    private static void writeWav(File f, short[] pcm) throws IOException {
        ByteBuffer b = ByteBuffer.allocate(44 + pcm.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + pcm.length * 2).put("WAVE".getBytes());
        b.put("fmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1).putInt(RATE).putInt(RATE * 2)
                .putShort((short) 2).putShort((short) 16);
        b.put("data".getBytes()).putInt(pcm.length * 2);
        for (short v : pcm) b.putShort(v);
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(b.array()); }
    }
}
