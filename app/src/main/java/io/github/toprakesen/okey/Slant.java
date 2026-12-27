package io.github.toprakesen.okey;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import android.view.DisplayCutout;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A screen of two parts: matte cloth on the left, cut off by a slanted edge that comes in from the left,
 * and the (blurred) table on the right. Everything is laid out on a stage 540 units high. One number, q,
 * runs from 0 (closed) to 1 (open) and back, and can turn round at any moment.
 */
abstract class Slant extends View {
    /** A line of the menu. Its little tile shows an icon, or a mark (a number) when icon is 0. */
    static final class Item {
        final String name, small, mark;
        final int icon, color;
        final Runnable act;
        /** How far it is chosen, 0 to 1. */
        float on;

        Item(String name, String small, int icon, String mark, int color, Runnable act) {
            this.name = name;
            this.small = small;
            this.icon = icon;
            this.mark = mark;
            this.color = color;
            this.act = act;
        }
    }

    /** The sound settings that can be changed here. */
    interface Audio {
        boolean sound();
        void sound(boolean on);
        int level(boolean music);
        void level(boolean music, int level);
    }

    final class Hit {
        final RectF r;
        /** How fast the thing rises to the right. */
        final float slope;
        final Item item;
        final Runnable act;

        Hit(float l, float t, float rr, float b, float slope, Item item, Runnable act) {
            r = new RectF(l, t, rr, b);
            this.slope = slope;
            this.item = item;
            this.act = act;
        }

        boolean at(float x, float y) { return r.contains(x, y + slope * x); }
    }

    static final String[] LEVELS = {"Kapalı", "Kısık", "Normal", "Yüksek"};
    private static final int SOFT = 0xFFC3D4D0;

    final Sounds sounds;
    final Audio audio;
    final int[] cloth;
    final int dark;
    final boolean calm = !ValueAnimator.areAnimatorsEnabled();
    private final Marks marks = new Marks();
    final Paint fill = marks.fill, line = marks.line, text = marks.text;
    final Path path = marks.path;
    final RectF box = marks.box;
    final List<Hit> hits = new ArrayList<>();
    private final Paint copy = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final BitmapShader grain = new BitmapShader(grain(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
    private final Shader clothShade, goldShade = new LinearGradient(0, 0, 0, 540, new int[]{0xFFFBE3A8, 0xFFE8B04B, 0xFFB97F2A}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
    private final Shader glintShade = new LinearGradient(0, 0, 0, 120, new int[]{0x00FFFFFF, 0xF2FFF6DF, 0x00FFF6DF}, new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP);

    /** Units to pixels, width in units, the edge at the top and at the bottom, room for a camera cut-out. */
    float u = 1, W = 1200, xt = 560, xb = 760, in;
    float q;
    long now;
    private long last, settled;
    private boolean open = true, busy;
    private final int openMs, closeMs;
    private final Bitmap table;
    Hit down;
    private float downX, downY;
    private final float[] knob = new float[3];
    /** Called when it is fully open, starts to close, is closed. */
    Runnable onOpened, onClosing, onClosed;

    /** behind: drawn blurred on the right; null = the screen has a background of its own. */
    Slant(Context c, Sounds sounds, Audio audio, int theme, View behind, int openMs, int closeMs) {
        super(c);
        this.sounds = sounds;
        this.audio = audio;
        this.openMs = openMs;
        this.closeMs = closeMs;
        cloth = Look.cloth(theme);
        dark = Look.dark(theme);
        clothShade = new LinearGradient(0, 0, 0, 540, cloth, null, Shader.TileMode.CLAMP);
        Matrix half = new Matrix();
        half.setScale(0.5f, 0.5f);
        grain.setLocalMatrix(half);
        table = behind == null || behind.getWidth() == 0 ? null : blurred(behind);
        if (audio != null) {
            knob[0] = audio.sound() ? 1 : 0;
            knob[1] = audio.level(false);
            knob[2] = audio.level(true);
        }
        setClickable(true);
    }

    // ------------------------------------------------------------------ opening and closing

    boolean isOpen() { return open; }

    void close() {
        if (!open) return;
        open = false;
        down = null;
        if (onClosing != null) onClosing.run();
        invalidate();
    }

    void reopen() { open = true; busy = false; invalidate(); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { measure(); }

    private void measure() {
        if (getHeight() == 0) return;
        u = getHeight() / 540f;
        W = getWidth() / u;
        xt = Math.min(560, 0.52f * W);
        xb = Math.min(760, 0.72f * W);
        in = 0;
        if (Build.VERSION.SDK_INT >= 28) {
            WindowInsets wi = getRootWindowInsets();
            DisplayCutout cut = wi == null ? null : wi.getDisplayCutout();
            if (cut != null) in = Math.min(40, Math.max(0, cut.getSafeInsetLeft() / u - 34));
        }
        hits.clear();
        arrange();
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); post(this::measure); }

    abstract void arrange();

    abstract void paint(Canvas c, float q);

    /** Something still moves by itself. */
    boolean lively() { return false; }

    float edge(float y) { return xt + (xb - xt) * y / 540; }

    static float clamp(float x) { return Math.max(0, Math.min(1, x)); }

    static float out(float x) { x = 1 - clamp(x); return 1 - x * x * x; }

    static float back(float x, float k) { x = clamp(x) - 1; return 1 + (k + 1) * x * x * x + k * x * x; }

    @Override protected void onDraw(Canvas c) {
        now = SystemClock.uptimeMillis();
        long dt = last == 0 ? 0 : Math.min(34, now - last);
        last = now;
        float goal = open ? 1 : 0;
        if (q != goal) {
            float step = dt / (float) (calm ? 150 : open ? openMs : closeMs);
            q = open ? Math.min(1, q + step) : Math.max(0, q - step);
            if (q == goal) {
                settled = now;
                Runnable r = open ? onOpened : onClosed;
                if (r != null) post(r);
            }
        }
        boolean moving = q != goal;
        if (table != null) {
            copy.setAlpha(Math.round(255 * clamp(q * 2)));
            box.set(0, 0, getWidth(), getHeight());
            c.drawBitmap(table, null, box, copy);
            c.drawColor(Math.round(255 * 0.22f * q) << 24);
        }
        moving |= step(0, audio != null && audio.sound() ? 1 : 0, dt) | step(1, audio == null ? 0 : audio.level(false), dt) | step(2, audio == null ? 0 : audio.level(true), dt);
        c.save();
        c.scale(u, u);
        if (calm && q < 1) {
            c.saveLayerAlpha(0, 0, W, 540, Math.round(255 * q));
            paint(c, 1);
            c.restore();
        } else paint(c, q);
        c.restore();
        if (moving || lively()) postInvalidateOnAnimation();
        else if (!calm) postInvalidateDelayed(33);
    }

    private boolean step(int i, float to, long dt) {
        float d = to - knob[i];
        if (d == 0) return false;
        knob[i] = Math.abs(d) < 0.01f || calm ? to : knob[i] + d * Math.min(1, dt / 60f);
        return true;
    }

    // ------------------------------------------------------------------ touch

    private Hit find(float x, float y) {
        for (Hit h : hits) if (h.at(x, y)) return h;
        return null;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX() / u, y = e.getY() / u;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (!open || busy) return true;
                downX = x;
                downY = y;
                down = find(x, y);
                if (down != null && down.item != null) chosen(down.item);
                invalidate();
                return true;
            case MotionEvent.ACTION_UP: {
                Hit h = down;
                down = null;
                invalidate();
                if (!open || busy) return true;
                if (h != null) { if (h.at(x, y)) act(h); }
                else if (table != null && downX > edge(downY) + 15 && x > edge(y) + 15) { sounds.click(); close(); }
                performClick();
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                down = null;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    @Override public boolean performClick() { return super.performClick(); }

    void chosen(Item i) { }

    private void act(Hit h) {
        if (h.item == null) { h.act.run(); return; }
        sounds.click();
        busy = true; // the choice is seen for a moment
        postDelayed(() -> { busy = false; if (isAttachedToWindow()) h.act.run(); }, 110);
    }

    // ------------------------------------------------------------------ the sound settings

    void soundHits(float ses, float sesRight, float murmur, float music, float from, float edge1, float edge2) {
        hits.add(new Hit(20, ses, sesRight, ses + (sesRight < 200 ? 110 : 52), 0, null, () -> { audio.sound(!audio.sound()); sounds.select(); }));
        for (int k = 0; k < 2; k++) {
            float y = k == 0 ? murmur : music, right = k == 0 ? edge1 : edge2, w = (right - from) / 4;
            for (int i = 0; i < 4; i++) {
                final int lv = i;
                final boolean m = k == 1;
                hits.add(new Hit(from + i * w, y - 3, from + (i + 1) * w, y + 55, 0, null, () -> {
                    if (!audio.sound()) return;
                    audio.level(m, lv);
                    sounds.select();
                }));
            }
        }
    }

    void drawSwitch(Canvas c, float x, float y, float a) {
        float k = knob[0];
        fill.setShader(null);
        fill.setColor(TileArt.withAlpha(Look.mix(Look.mix(dark, 0xFF000000, 0.2f), 0xFFC48B2F, k), a));
        box.set(x, y, x + 60, y + 32);
        c.drawRoundRect(box, 16, 16, fill);
        fill.setColor(TileArt.withAlpha(0x60000000, a));
        c.drawCircle(x + 16 + 28 * k, y + 18, 13, fill);
        fill.setColor(TileArt.withAlpha(0xFFF4F0E4, a));
        c.drawCircle(x + 16 + 28 * k, y + 16, 13, fill);
    }

    /** Four levels on a line; the chosen one is gold and underlined. */
    void drawLevels(Canvas c, boolean music, float l, float right, float y, float a) {
        if (!audio.sound()) a *= 0.38f;
        float w = (right - l) / 4, pos = knob[music ? 2 : 1];
        fill.setShader(null);
        fill.setColor(TileArt.withAlpha(0x26FFFFFF, a));
        c.drawRect(l, y + 42, right, y + 44, fill);
        fill.setColor(TileArt.withAlpha(0xFFEDBB5C, a));
        box.set(l + pos * w, y + 41, l + (pos + 1) * w, y + 45);
        c.drawRoundRect(box, 2, 2, fill);
        text.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < 4; i++) {
            boolean on = i == audio.level(music);
            write(c, LEVELS[i], l + (i + 0.5f) * w, y + 26, 19, on ? Look.MEDIUM : Typeface.DEFAULT, TileArt.withAlpha(on ? 0xFFF8D68F : SOFT, a));
        }
        text.setTextAlign(Paint.Align.LEFT);
    }

    // ------------------------------------------------------------------ parts

    float write(Canvas c, String s, float x, float y, float size, Typeface face, int color) { return marks.write(c, s, x, y, size, face, color); }

    float width(String s, float size, Typeface face) { return marks.width(s, size, face); }

    /** Everything left of the edge, moved to the right by a at the top and by b at the bottom. */
    void side(float a, float b) {
        path.reset();
        path.moveTo(-260, -2);
        path.lineTo(xt + a, -2);
        path.lineTo(xb + b, 542);
        path.lineTo(-260, 542);
        path.close();
    }

    void drawCloth(Canvas c) {
        side(0, 0);
        fill.setColor(0xFF000000);
        fill.setShader(clothShade);
        c.drawPath(path, fill);
        fill.setShader(grain);
        c.drawPath(path, fill);
        fill.setShader(null);
    }

    void drawGoldSide(Canvas c, float a, float b) {
        side(a, b);
        fill.setColor(0xFF000000);
        fill.setShader(goldShade);
        c.drawPath(path, fill);
        fill.setShader(null);
    }

    /** Shadow of the cloth on the table, outside the edge. */
    void drawShade(Canvas c, float from, float width) {
        float dx = xb - xt, k = 1 / (float) Math.hypot(dx, 540);
        fill.setColor(0xFF000000);
        fill.setShader(new LinearGradient(xt + from, 0, xt + from + 540 * k * width, -dx * k * width, new int[]{0x8C000000, 0x33000000, 0}, new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP));
        path.reset();
        path.moveTo(edge(-1) + from - 4, -1);
        path.lineTo(edge(-1) + from + width * 1.2f, -1);
        path.lineTo(edge(541) + from + width * 1.2f, 541);
        path.lineTo(edge(541) + from - 4, 541);
        path.close();
        c.drawPath(path, fill);
        fill.setShader(null);
    }

    /** The edge as a line, drawn from the top down as far as d. */
    void edgeLine(Canvas c, float off, float w, float d, boolean gold) {
        if (d <= 0) return;
        line.setStrokeWidth(w);
        line.setColor(gold ? 0xFF000000 : 0x80E8B04B);
        line.setShader(gold ? goldShade : null);
        float b = -3 + 546 * d;
        c.drawLine(edge(-3) + off, -3, edge(b) + off, b, line);
        line.setShader(null);
    }

    /** A gleam running down the edge every few seconds. */
    void drawGlint(Canvas c, float off) {
        if (calm || q < 1) return;
        float k = (now - settled) % 7000 / 1100f;
        if (k >= 1) return;
        float len = (float) Math.hypot(xb - xt, 540), e = k * k * (3 - 2 * k);
        c.save();
        c.translate(xt + off, 0);
        c.rotate((float) Math.toDegrees(Math.atan2(-(xb - xt), 540)));
        c.translate(0, -120 + e * (len + 120));
        fill.setColor(0xFF000000);
        fill.setAlpha(Math.round(255 * Math.min(1, Math.min(k, 1 - k) * 5)));
        fill.setShader(glintShade);
        c.drawRect(-2.5f, 0, 2.5f, 120, fill);
        fill.setShader(null);
        c.restore();
    }

    void drawTile(Canvas c, float a) { marks.drawTile(c, a); }

    void drawFace(Canvas c, String s, int color) { marks.drawFace(c, s, color); }

    void drawIcon(Canvas c, Item it) { marks.drawIcon(c, it.icon, it.mark, it.color); }

    // ------------------------------------------------------------------ pictures

    private static Bitmap felt;

    /** Short fibres of the cloth, light and dark. */
    private static synchronized Bitmap grain() {
        if (felt != null) return felt;
        int n = 256;
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStrokeWidth(1.6f);
        Random r = new Random(7);
        for (int i = 0; i < 2600; i++) {
            p.setColor(r.nextBoolean() ? Math.round(r.nextFloat() * 19) << 24 | 0xD8F0E8 : Math.round(r.nextFloat() * 33) << 24);
            double a = r.nextFloat() * Math.PI * 2;
            float x = r.nextFloat() * n, y = r.nextFloat() * n, l = 3 + r.nextFloat() * 6, dx = (float) Math.cos(a) * l, dy = (float) Math.sin(a) * l;
            for (int ox = -n; ox <= n; ox += n) for (int oy = -n; oy <= n; oy += n) c.drawLine(x + ox, y + oy, x + ox + dx, y + oy + dy, p);
        }
        return felt = b;
    }

    /** A small copy of the view, softened: works on every Android version. */
    private static Bitmap blurred(View v) {
        int w = Math.min(Look.karma ? 1000 : 820, v.getWidth()) / 2 * 2, h = Math.max(2, Math.round(w * v.getHeight() / (float) v.getWidth()) / 2 * 2);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.scale(w / (float) v.getWidth(), h / (float) v.getHeight());
        v.draw(c);
        Bitmap s = Bitmap.createScaledBitmap(b, w / 2, h / 2, true).copy(Bitmap.Config.ARGB_8888, true);
        w /= 2;
        h /= 2;
        int[] px = new int[w * h], to = new int[w * h];
        s.getPixels(px, 0, w, 0, 0, w, h);
        for (int pass = 0; pass < (Look.karma ? 2 : 3); pass++) {
            soften(px, to, w, h, 1);
            soften(to, px, w, h, w);
        }
        s.setPixels(px, 0, w, 0, 0, w, h);
        return s;
    }

    /** Each pixel becomes the mean of itself and its two neighbours, d apart (1: beside, w: above and below). */
    private static void soften(int[] from, int[] to, int w, int h, int d) {
        for (int y = 0, i = 0; y < h; y++)
            for (int x = 0; x < w; x++, i++) {
                int a = from[(d == 1 ? x > 0 : y > 0) ? i - d : i], b = from[i], c = from[(d == 1 ? x < w - 1 : y < h - 1) ? i + d : i];
                int r = ((a >> 16 & 255) + (b >> 16 & 255) + (c >> 16 & 255)) / 3, g = ((a >> 8 & 255) + (b >> 8 & 255) + (c >> 8 & 255)) / 3, e = ((a & 255) + (b & 255) + (c & 255)) / 3;
                to[i] = 0xFF000000 | r << 16 | g << 8 | e;
            }
    }
}
