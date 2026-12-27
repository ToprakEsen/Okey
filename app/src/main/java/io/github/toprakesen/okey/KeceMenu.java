package io.github.toprakesen.okey;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;

/**
 * Keçe's main menu: a coffeehouse table in the evening. A lamp goes on and swings, tiles are dealt onto
 * the rack and spell OKEY (now and then they turn into a run), tea steams in the corner. Everything is a
 * function of the time since the start and is laid out on a stage of 1200 by 540 units; the keys are
 * invisible child views, so that touch and screen readers work as usual.
 */
final class KeceMenu extends ViewGroup {
    /** Something to press. */
    static final class Item {
        final String name, about;
        final Runnable act;

        Item(String name, String about, Runnable act) { this.name = name; this.about = about; this.act = act; }
    }

    /** The invisible key over a drawn one. */
    private final class Key extends View {
        final RectF at = new RectF();
        /** How far it is lifted, 0 to 1. */
        float on;

        Key(Context c, float x, float y, float w, float h, String says, OnClickListener l) {
            super(c);
            at.set(x, y, x + w, y + h);
            setContentDescription(says);
            setOnClickListener(l);
        }

        @Override public void setPressed(boolean p) { super.setPressed(p); KeceMenu.this.invalidate(); }
    }

    private static final float SW = 1200, SH = 540, SETTLED = 2.9f;
    /** The long opening is played once per run of the app. */
    private static boolean played;

    private static final String[] LETTERS = {"O", "K", "E", "Y"}, RUN = {"7", "8", "9", "*"};
    private static final int[] LETTER_INK = {0, 1, 2, 3};
    private static final float[] LETTER_X = {104, 200, 290, 386}, LETTER_ROT = {-3, 1.5f, -1.2f, 3};
    // x, y, width, colour, number, angle: faint tiles around the edges
    private static final float[][] BACK = {{45, 60, 95, 3, 7, -14}, {355, 8, 72, 2, 3, 10}, {746, 12, 66, 3, 8, -6}, {1150, 85, 96, 1, 13, 17},
            {284, 532, 82, 1, 5, -13}, {942, 536, 78, 0, 9, 8}, {1175, 440, 92, 2, 2, -15}};
    private static final float[] CARD_X = {485, 714, 942};
    private static final int[][] CARD_COLORS = {{0xFFBD7C2D, 0xFF7A4112}, {0xFF2E839D, 0xFF17455D}, {0xFF8D5BAB, 0xFF4E2B67}};
    private static final int[][] FAN_INK = {{0, 0, 0}, {2, 3, 1}};
    private static final String[][] FAN = {{"5", "6", "7"}, {"11", "11", "11"}};
    private static final int[] ORDER = {0, 2, 1};
    private static final float CW = 211, CH = 219, KW = 326, KH = 73, BW = 173, BH = 54;
    private static final int[] CHIP_ICON = {Marks.GEAR, Marks.BOOK, 0, Marks.BARS}, CHIP_INK = {0xFF24282B, 0xFF1C5DB3, 0xFF1F7A45, Look.RED};

    private final Sounds sounds;
    private final int theme;
    private final String day;
    private final Item resume;
    private final List<Item> games, extras, small;
    private final List<Key> keys = new ArrayList<>();
    private final Key resumeKey, footKey;
    private final boolean calm = !ValueAnimator.areAnimatorsEnabled();
    private final TileArt art = new TileArt();
    private final AvatarArt avatars = new AvatarArt();
    private final Marks marks = new Marks();
    private final Paint fill = marks.fill, line = marks.line, text = marks.text, copy = new Paint();
    private final Path path = new Path(), ring = new Path(), part = new Path(), glass = new Path();
    private final RectF r = new RectF();
    private final PathMeasure measure = new PathMeasure();
    private final PorterDuffXfermode screen = new PorterDuffXfermode(PorterDuff.Mode.SCREEN);

    private final Shader[] cardShade = new Shader[3];
    private final Shader boardShade, ledgeShade;
    private final Shader keyShade = down(-KH / 2, KH / 2, 0xBF061F1A, 0xD9031310);
    private final Shader goldShade = down(-29, 29, 0xFFF9DA92, 0xFFE9B550, 0xFFD39630);
    private final Shader gleamShade = new LinearGradient(-30, 0, 30, 0, new int[]{0x00FFFFFF, 0xBFFFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
    private final Shader sheenShade = new LinearGradient(-45, 0, 45, 0, new int[]{0x00FFF0CD, 0x38FFF0CD, 0x00FFF0CD}, null, Shader.TileMode.CLAMP);
    private final Shader teaShade = down(-46, 2, 0xFFC8481A, 0xFF8E2408, 0xFF6A1704);
    private final Shader lampShade = down(-6, 26, 0xFFD79A3C, 0xFF8A5519, 0xFF5E360C);
    private final Shader dimShade = new RadialGradient(0, 0, 830, new int[]{0x00030A09, 0x0A030A09, 0x66030A09}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
    private final Shader warmShade = new RadialGradient(0, 0, 470, new int[]{0x80FFC46E, 0x2BF0A046, 0x00F0963C}, new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP);

    private Bitmap scene;
    private float u = 1, ox, oy;
    private long t0, last;
    /** When the window came up, and when it was first drawn: the opening waits until Android's start picture is gone. */
    private long shown, asked;
    private String foot = "";
    private Runnable onFoot;
    /** The lamp: its angle, place and brightness; where its light falls. */
    private float lampA, lampX, lampY, lampOn, lightX, lightY;
    /** The card that grows into the table, and since when. */
    private int zoom = -1;
    private long zoomAt;

    /**
     * resume: the unfinished game, or null; games: three cards; extras: today's hand and the tournament;
     * small: the four keys below. grow: a chosen card fills the screen before its game starts.
     */
    KeceMenu(Context c, Sounds sounds, int theme, int rack, int day, Item resume, List<Item> games, List<Item> extras, List<Item> small, boolean grow) {
        super(c);
        this.sounds = sounds;
        this.theme = theme;
        this.day = Integer.toString(day);
        this.resume = resume;
        this.games = games;
        this.extras = extras;
        this.small = small;
        setWillNotDraw(false);
        int[] wood = Themes.rack(rack);
        boardShade = down(225, 285, wood[1], wood[2]);
        ledgeShade = down(270, 297, Look.mix(wood[0], 0xFFFFE0B0, 0.25f), wood[1], wood[2]);
        for (int i = 0; i < 3; i++) cardShade[i] = down(-CH / 2, CH / 2, CARD_COLORS[i]);
        for (int i = 0; i < 3; i++) {
            final int n = i;
            add(CARD_X[i], 72, CW, CH, games.get(i), grow && !calm ? () -> grow(n) : games.get(i).act);
        }
        for (int i = 0; i < 2; i++) add(485 + 343 * i, 306, KW, KH, extras.get(i), extras.get(i).act);
        for (int i = 0; i < 4; i++) add(229 + 189.5f * i, 437, BW, BH, small.get(i), small.get(i).act);
        resumeKey = resume == null ? null : add(112, 350, 318, 60, resume, resume.act);
        footKey = add(380, 495, 440, 45, new Item("Güncellemeleri denetle", null, null), () -> { if (onFoot != null) onFoot.run(); });
        glass.moveTo(-17, -56);
        glass.cubicTo(-18, -38, -8, -34, -10, -24);
        glass.cubicTo(-12, -14, -18, -10, -12, 1);
        glass.lineTo(12, 1);
        glass.cubicTo(18, -10, 12, -14, 10, -24);
        glass.cubicTo(8, -34, 18, -38, 17, -56);
        glass.close();
        r.set(-KW / 2, -KH / 2, KW / 2, KH / 2);
        ring.addRoundRect(r, 24, 24, Path.Direction.CW);
        measure.setPath(ring, true);
    }

    private static Shader down(float top, float bottom, int... colors) { return new LinearGradient(0, top, 0, bottom, colors, null, Shader.TileMode.CLAMP); }

    private Key add(float x, float y, float w, float h, Item it, Runnable act) {
        Key k = new Key(getContext(), x, y, w, h, it.about == null ? it.name : it.name + ", " + it.about, v -> {
            if (zoom >= 0) return;
            sounds.click();
            act.run();
        });
        keys.add(k);
        addView(k);
        return k;
    }

    private void grow(int i) {
        zoom = i;
        zoomAt = SystemClock.uptimeMillis();
        invalidate();
        postDelayed(() -> { if (isAttachedToWindow()) games.get(i).act.run(); }, 400);
    }

    /** The line at the bottom (version, updates). */
    void foot(String s, Runnable tap) {
        foot = s;
        onFoot = tap;
        footKey.setContentDescription(s);
        invalidate();
    }

    // ------------------------------------------------------------------ layout

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), MeasureSpec.getSize(h));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int right, int b) {
        for (Key k : keys)
            k.layout(Math.round((k.at.left + ox) * u), Math.round((k.at.top + oy) * u), Math.round((k.at.right + ox) * u), Math.round((k.at.bottom + oy) * u));
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        if (w == 0 || h == 0) return;
        u = Math.min(w / SW, h / SH);
        ox = (w / u - SW) / 2;
        oy = (h / u - SH) / 2;
        scene = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Textures.table(new Canvas(scene), w, h, theme);
    }

    // ------------------------------------------------------------------ time

    private static float clamp(float x) { return Math.max(0, Math.min(1, x)); }

    private static float out(float x) { x = 1 - clamp(x); return 1 - x * x * x; }

    private static float smooth(float x) { x = clamp(x); return x * x * (3 - 2 * x); }

    private static float back(float x, float k) { x = clamp(x) - 1; return 1 + (k + 1) * x * x * x + k * x * x; }

    private static float mix(float a, float b, float k) { return a + (b - a) * k; }

    private static float sin(float x) { return (float) Math.sin(x); }

    /** Up and down again while x runs from 0 to 1. */
    private static float hump(float x) { return x <= 0 || x >= 1 ? 0 : sin((float) Math.PI * x); }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        if (t0 == 0) {
            if (asked == 0) asked = now;
            if (shown == 0 && hasWindowFocus()) shown = now;
            if (played || calm) t0 = now - (long) (SETTLED * 1000);
            else if (shown != 0 && now - shown > 450 || now - asked > 2000) { t0 = now; played = true; }
        }
        float t = t0 == 0 ? 0 : calm ? SETTLED : (now - t0) / 1000f, dt = last == 0 ? 0 : Math.min(34, now - last);
        last = now;
        boolean moving = zoom >= 0;
        for (Key k : keys) {
            float to = k.isPressed() ? 1 : 0;
            if (k.on == to) continue;
            k.on = calm ? to : to > k.on ? Math.min(1, k.on + dt / 90) : Math.max(0, k.on - dt / 160);
            moving |= k.on != to;
        }
        if (scene != null) c.drawBitmap(scene, 0, 0, copy);
        c.save();
        c.scale(u, u);
        c.translate(ox, oy);
        lamp(t);
        drawBack(c, t);
        drawLogo(c, t - 0.5f);
        drawTea(c, t);
        drawStack(c, t);
        for (int i = 0; i < 3; i++) drawCard(c, i, t);
        for (int i = 0; i < 2; i++) drawExtra(c, i, t);
        for (int i = 0; i < 4; i++) drawSmall(c, i, t);
        float a = out((t - 1.8f) / 0.5f);
        center(c, foot, 600, 519, 16, Typeface.DEFAULT, TileArt.withAlpha(0xFFCFDEDA, (0.62f + 0.3f * footKey.on) * a), 430);
        drawLight(c, t);
        if (zoom >= 0) drawZoom(c, (now - zoomAt) / 1000f);
        c.restore();
        if (calm) { if (moving) postInvalidateOnAnimation(); return; }
        // smooth while something quick happens; the lamp alone needs fewer frames
        float cycle = (t - 4.5f) % 9;
        if (moving || t < 4 || t > 4.5f && (cycle < 1.1f || cycle > 4.1f && cycle < 5.3f || cycle > 6.4f && cycle < 7.8f)) postInvalidateOnAnimation();
        else postInvalidateDelayed(24);
    }

    // ------------------------------------------------------------------ parts

    /** Text around x, made smaller where it would be wider than room. */
    private void center(Canvas c, String s, float x, float y, float size, Typeface face, int color, float room) {
        text.setTextAlign(Paint.Align.CENTER);
        float w = marks.width(s, size, face);
        marks.write(c, s, x, y, w > room ? size * room / w : size, face, color);
        text.setTextAlign(Paint.Align.LEFT);
    }

    private void left(Canvas c, String s, float x, float y, float size, Typeface face, int color, float room) {
        float w = marks.width(s, size, face);
        marks.write(c, s, x, y, w > room ? size * room / w : size, face, color);
    }

    private void box(Canvas c, float l, float t, float rr, float b, float rad, int color) {
        fill.setShader(null);
        fill.setColor(color);
        r.set(l, t, rr, b);
        c.drawRoundRect(r, rad, rad, fill);
    }

    private void box(Canvas c, float l, float t, float rr, float b, float rad, Shader s) {
        fill.setColor(0xFF000000);
        fill.setShader(s);
        r.set(l, t, rr, b);
        c.drawRoundRect(r, rad, rad, fill);
        fill.setShader(null);
    }

    /**
     * A tile around cx, cy. flip: 0 shows the face, 0.5 the edge, 1 the back; lift: how high it is over the table;
     * gleam: 0 to 1, a light passing over it; shade: the lamp throws its shadow.
     */
    private void tile(Canvas c, float cx, float cy, float w, int ink, String s, float rot, float flip, float lift, float gleam, boolean shade) {
        float h = w * 1.36f, cos = (float) Math.cos(Math.PI * flip), sx = Math.max(0.04f, Math.abs(cos));
        if (shade) {
            float dx = Math.max(-6, Math.min(6, (cx - lampX) * 0.03f)), dy = Math.max(2, Math.min(8, (cy - lampY) * 0.035f));
            c.save();
            c.translate(cx + dx + lift * 0.25f, cy + dy + lift * 0.55f);
            c.rotate(rot);
            c.scale(sx, 1);
            for (int e = 1; e <= 3; e++) box(c, -w / 2 - e, -h / 2 - e, w / 2 + e, h / 2 + e, w * 0.17f, 0x1C000000);
            c.restore();
        }
        c.save();
        c.translate(cx, cy);
        c.rotate(rot);
        c.scale(sx, 1);
        c.save();
        c.scale(1 / u, 1 / u); // the pictures of tiles are kept in pixels
        r.set(-w * u / 2, -h * u / 2, w * u / 2, h * u / 2);
        if (cos < 0) art.back(c, r, 1f); else art.faceText(c, r, ink, s);
        c.restore();
        if (gleam > 0 && gleam < 1) {
            path.reset();
            r.set(-w / 2, -h / 2, w / 2, h / 2);
            path.addRoundRect(r, w * 0.15f, w * 0.15f, Path.Direction.CW);
            c.clipPath(path);
            c.translate(mix(-w * 1.3f, w * 1.3f, gleam), 0);
            c.skew(-0.35f, 0);
            fill.setColor(0xFF000000);
            fill.setShader(gleamShade);
            c.drawRect(-30, -h, 30, h, fill);
            fill.setShader(null);
        }
        c.restore();
    }

    private void drawBack(Canvas c, float t) {
        for (int i = 0; i < BACK.length; i++) {
            float[] b = BACK[i];
            float a = 0.16f * out((t - 0.1f - i * 0.05f) / 0.8f), w = b[2] * u, h = w * 1.36f;
            if (a <= 0) continue;
            float x = b[0] + sin(t * 0.35f + i * 1.7f) * 9, y = b[1] + sin(t * 0.28f + i * 2.1f + 1.6f) * 10;
            // those of the right and lower borders stay there on other screen shapes
            x += x > 1000 ? ox : x < 200 ? -ox : 0;
            y += y > 400 ? oy : -oy;
            c.save();
            c.translate(x, y);
            c.rotate(b[5] + sin(t * 0.3f + i) * 4);
            c.scale(1 / u, 1 / u);
            r.set(-w / 2, -h / 2, w / 2, h / 2);
            art.faceOf(c, r, (int) b[3], (int) b[4], false, false, a);
            c.restore();
        }
    }

    private void drawLogo(Canvas c, float t) {
        box(c, 47, 225, 442, 285, 8, boardShade);
        logoTiles(c, t, false);
        box(c, 47, 274, 442, 302, 8, 0x40000000);
        box(c, 47, 270, 442, 297, 7, ledgeShade);
        fill.setColor(0x59FFDCAA);
        c.drawRect(53, 271, 436, 272.5f, fill);
        logoTiles(c, t, true);
        float a = out((t - 0.7f) / 0.5f);
        if (a <= 0) return;
        center(c, "Üç rakibe karşı, internetsiz ve reklamsız", 257, 331, 17, Typeface.DEFAULT, TileArt.withAlpha(0xFFCFDEDA, 0.88f * a), 330);
        if (resume != null) drawResume(c, out((t - 1.1f) / 0.5f));
    }

    /** The tiles standing on the rack, or those still flying to it (they pass in front of its ledge). */
    private void logoTiles(Canvas c, float t, boolean flying) {
        for (int i = 0; i < 4; i++) {
            float k = (t - 0.2f - i * 0.16f) / 0.7f;
            if (k <= 0 || k < 0.6f != flying) continue;
            float e = out(k), x = mix(620, LETTER_X[i], e), y = mix(600, 215, e) - 120 * sin((float) Math.PI * e);
            float rot = LETTER_ROT[i] + (1 - e) * 430, lift = 40 * (1 - e), flip = 1 - smooth((t - 1.25f - i * 0.12f) / 0.4f);
            String s = LETTERS[i];
            int ink = LETTER_INK[i];
            if (t > 4) { // turns into a run, and back
                float m = (t - 4) % 9, a = smooth((m - i * 0.15f) / 0.5f), b = smooth((m - 4.2f - i * 0.15f) / 0.5f), f = a - b;
                if (f > 0.5f) { s = RUN[i]; ink = 0; }
                flip = f <= 0.5f ? f : 1 - f;
                float up = hump(a < 1 ? a : b);
                y -= 14 * up;
                lift = 16 * up;
            }
            float gleam = t < 4 ? (t - 2.4f - i * 0.12f) / 0.7f : t > 10 ? ((t - 10.6f) % 9 - i * 0.12f) / 0.7f : 0;
            tile(c, x, y, 82, ink, s, rot, flip, lift, gleam, true);
        }
    }

    private void drawResume(Canvas c, float a) {
        if (a <= 0) return;
        c.save();
        c.translate(resumeKey.at.centerX(), resumeKey.at.centerY() + (1 - a) * 30);
        c.scale(1 - 0.03f * resumeKey.on, 1 - 0.03f * resumeKey.on);
        if (a < 1) c.saveLayerAlpha(-170, -40, 170, 44, Math.round(255 * a));
        box(c, -157, -25, 157, 34, 29, 0x4D000000);
        box(c, -159, -29, 159, 29, 29, goldShade);
        if (resumeKey.on > 0) box(c, -159, -29, 159, 29, 29, TileArt.withAlpha(0xFF000000, 0.14f * resumeKey.on));
        fill.setColor(Look.cloth(theme)[0]);
        c.drawCircle(-130, 0, 22, fill);
        path.reset();
        path.moveTo(-136, -10);
        path.lineTo(-136, 10);
        path.lineTo(-120, 0);
        path.close();
        fill.setColor(0xFFF6CF7C);
        c.drawPath(path, fill);
        left(c, resume.name, -94, resume.about == null ? 8 : -1, 23, Look.MEDIUM, 0xFF241804, 230);
        if (resume.about != null) left(c, resume.about, -94, 19, 15.5f, Typeface.DEFAULT, 0xB3241804, 230);
        if (a < 1) c.restore();
        c.restore();
    }

    /** The heap the tiles are dealt from. */
    private void drawStack(Canvas c, float t) {
        float a = clamp((t - 0.35f) / 0.2f), gone = clamp((t - 2) / 0.3f);
        if (a <= 0 || gone >= 1) return;
        for (int i = 3; i >= 0; i--) tile(c, 620 - i * 2, 560 + oy - i * 5 + (1 - a + gone) * 70, 70, 0, "", 0, 1, 0, 0, false);
    }

    private void drawCard(Canvas c, int i, float t) {
        float s0 = 1.25f + i * 0.13f, k = (t - s0) / 0.6f, on = keys.get(i).on;
        if (k <= 0) return;
        float a = clamp(k * 2.5f), x = CARD_X[i] + CW / 2, y = 72 + CH / 2 + (1 - back(k, 1.2f)) * 70 - 4 * on;
        c.save();
        c.translate(x, y);
        c.scale(1 - 0.03f * on, 1 - 0.03f * on);
        if (a < 1) c.saveLayerAlpha(-CW / 2 - 20, -CH / 2 - 20, CW / 2 + 20, CH / 2 + 30, Math.round(255 * a));
        float dx = (x - lampX) * 0.018f;
        for (int e = 1; e <= 3; e++) box(c, -CW / 2 - e * 2 + dx, -CH / 2 - e * 2 + 8, CW / 2 + e * 2 + dx, CH / 2 + e * 2 + 8, 28, 0x1A000000);
        box(c, -CW / 2, -CH / 2, CW / 2, CH / 2, 26, cardShade[i]);
        line.setColor(TileArt.withAlpha(0xFFFFEBBE, 0.28f + 0.5f * on));
        line.setStrokeWidth(1.2f + on);
        c.drawRoundRect(r, 26, 26, line);

        float open = out((t - s0 - 0.35f) / 0.6f), breath = sin(t * 1.1f + i * 1.4f) * 0.5f + 0.5f, wide = 0.35f + 0.65f * open + 0.05f * breath + 0.18f * on;
        if (i < 2) for (int j : ORDER) {
            int e = j - 1;
            tile(c, e * 54 * wide, -33 + Math.abs(e) * 4 - 9 * on * (1 - 0.3f * Math.abs(e)), 57, FAN_INK[i][j], FAN[i][j], e * 11 * wide, 0, 0, 0, false);
        } else {
            avatars.eyes = (t + 1.7f) % 3.6f < 0.13f ? 0.15f : 1;
            person(c, -41 * open, -35 - 4 * on, "Ayşe", 0xFFE2A93F);
            avatars.eyes = (t + 3.1f) % 4.3f < 0.13f ? 0.15f : 1;
            person(c, 41 * open, -35 - 4 * on, "Emre", 0xFFD9694F);
        }
        center(c, games.get(i).name, 0, 61, 24, Look.MEDIUM, 0xFFFFFFFF, CW - 24);
        center(c, games.get(i).about, 0, 85, 16, Typeface.DEFAULT, 0xBFFFFFFF, CW - 24);
        float m = ((t - 4.2f - i * 0.25f) % 9) / 0.9f;
        if (t > 4 && m > 0 && m < 1) {
            path.reset();
            r.set(-CW / 2, -CH / 2, CW / 2, CH / 2);
            path.addRoundRect(r, 26, 26, Path.Direction.CW);
            c.save();
            c.clipPath(path);
            c.translate(mix(-200, 200, m), 0);
            c.skew(-0.3f, 0);
            fill.setColor(0xFF000000);
            fill.setShader(sheenShade);
            c.drawRect(-45, -CH / 2, 45, CH / 2, fill);
            fill.setShader(null);
            c.restore();
        }
        if (a < 1) c.restore();
        c.restore();
    }

    private void person(Canvas c, float x, float y, String name, int color) {
        fill.setShader(null);
        fill.setColor(0x40000000);
        c.drawCircle(x + 1, y + 4, 43, fill);
        avatars.portrait(c, x, y, 43, name, -1, color);
    }

    private void drawExtra(Canvas c, int i, float t) {
        float a = out((t - 1.7f - i * 0.12f) / 0.5f);
        if (a <= 0) return;
        Key k = keys.get(3 + i);
        c.save();
        c.translate(k.at.centerX(), k.at.centerY() + (1 - a) * 36);
        c.scale(1 - 0.02f * k.on, 1 - 0.02f * k.on);
        if (a < 1) c.saveLayerAlpha(-KW / 2 - 4, -KH / 2 - 4, KW / 2 + 4, KH / 2 + 4, Math.round(255 * a));
        box(c, -KW / 2, -KH / 2, KW / 2, KH / 2, 24, keyShade);
        line.setColor(TileArt.withAlpha(0xFFE8B04B, 0.55f + 0.4f * k.on));
        line.setStrokeWidth(1.4f);
        c.drawPath(ring, line);
        if (!calm && t > 2.6f) { // a spark running along the border
            float len = measure.getLength(), head = (t * 120 + i * len / 2) % len;
            line.setStrokeWidth(2.4f);
            line.setColor(0x40FFE7AC);
            spark(c, head, 70, len);
            line.setColor(0x99FFE7AC);
            spark(c, head, 36, len);
            line.setColor(0xFFFFE7AC);
            spark(c, head, 12, len);
        }
        float x = -KW / 2 + 43;
        if (i == 0) drawCalendar(c, x, t); else drawCup(c, x, t);
        left(c, extras.get(i).name, -KW / 2 + 84, -3, 21, Look.MEDIUM, 0xFFFFFFFF, KW - 100);
        left(c, extras.get(i).about, -KW / 2 + 84, 21, 16, Typeface.DEFAULT, 0xFFF0C56F, KW - 100);
        if (a < 1) c.restore();
        c.restore();
    }

    private void spark(Canvas c, float head, float size, float len) {
        part.reset();
        measure.getSegment(Math.max(0, head - size), head, part, true);
        if (head < size) measure.getSegment(len - size + head, len, part, true);
        c.drawPath(part, line);
    }

    /** Today's leaf; now and then a new one is turned over. */
    private void drawCalendar(Canvas c, float x, float t) {
        box(c, x - 20, -22, x + 20, 22, 7, 0xFFF6EFDE);
        box(c, x - 20, -22, x + 20, -8, 7, 0xFFC9453B);
        fill.setColor(0xFFC9453B);
        c.drawRect(x - 20, -15, x + 20, -8, fill);
        box(c, x - 12, -26, x - 8, -17, 2, 0xFFF6EFDE);
        box(c, x + 8, -26, x + 12, -17, 2, 0xFFF6EFDE);
        center(c, day, x, 15, 20, Look.MEDIUM, 0xFF24282B, 36);
        float turn = t > 2.5f ? hump((t - 2.5f) % 6 / 0.45f) : 0;
        if (turn <= 0) return;
        c.save();
        c.translate(x, -8);
        c.scale(1, (float) Math.cos(turn * 1.45f));
        box(c, -20, 0, 20, 30, 5, 0xFFFFFAF0);
        center(c, day, 0, 23, 20, Look.MEDIUM, 0xFF24282B, 36);
        c.restore();
    }

    private void drawCup(Canvas c, float x, float t) {
        c.save();
        c.translate(x, 22);
        if (t > 3.4f) c.rotate(sin((float) Math.PI * 3 * clamp((t - 3.4f) % 6 / 0.8f)) * 5);
        Fx.trophy(c, path, fill, 0, 0, 46);
        float p = (t - 3.6f) % 6;
        if (t > 3.6f && p < 0.9f) {
            c.translate(11, -40);
            c.rotate(p * 57);
            fill.setColor(TileArt.withAlpha(0xFFFFF6D8, hump(p / 0.9f)));
            Fx.sparkle(c, path, fill, 0, 0, 10);
        }
        c.restore();
    }

    private void drawSmall(Canvas c, int i, float t) {
        float a = out((t - 1.95f - i * 0.07f) / 0.5f);
        if (a <= 0) return;
        Key k = keys.get(5 + i);
        c.save();
        c.translate(k.at.left, k.at.top + (1 - a) * 30 - 2 * k.on);
        if (a < 1) c.saveLayerAlpha(-4, -10, BW + 4, BH + 4, Math.round(255 * a));
        box(c, 0, 0, BW, BH, 27, TileArt.withAlpha(0xFFFFFFFF, 0.16f + 0.14f * k.on));
        line.setColor(0x40FFFFFF);
        line.setStrokeWidth(1);
        c.drawRoundRect(r, 27, 27, line);
        float hop = t > 5 ? hump((t - 5 - i * 0.12f) % 8 / 0.5f) : 0;
        c.save();
        c.translate(44, 27 - 5 * hop - 3 * k.on);
        c.rotate(6 * hop - 8 * k.on);
        c.scale(0.78f, 0.78f);
        c.translate(-19.5f, -24.5f);
        marks.drawTile(c, 1);
        marks.drawIcon(c, CHIP_ICON[i], "?", CHIP_INK[i]);
        c.restore();
        left(c, small.get(i).name, 71, 34, 19, Look.MEDIUM, 0xFFFFFFFF, BW - 84);
        if (a < 1) c.restore();
        c.restore();
    }

    // ------------------------------------------------------------------ the evening

    private void lamp(float t) {
        lampOn = t < 0.35f ? 0 : t < 0.42f ? 0.7f : t < 0.55f ? 0.15f : clamp(0.6f + (t - 0.55f) * 2);
        float amp = 0.05f + 0.2f * (float) Math.exp(-Math.max(0, t - 0.4f) * 0.45f);
        lampA = calm ? 0 : sin((t - 0.3f) * 1.55f) * amp;
        lampX = 455 + sin(lampA) * 92;
        lampY = -60 - oy + (float) Math.cos(lampA) * 92;
        lightX = lampX + sin(lampA) * 330 + 60;
        lightY = lampY + 70;
    }

    private void drawTea(Canvas c, float t) {
        float a = out((t - 1.3f) / 0.6f);
        if (a <= 0) return;
        c.save();
        c.translate(60, 424);
        if (a < 1) c.saveLayerAlpha(-70, -140, 60, 24, Math.round(255 * a));
        fill.setShader(null);
        oval(c, (60 - lampX) * 0.03f, 8, 44, 10, 0x47000000);
        oval(c, 0, 4, 38, 9, 0xFFE9E2D2);
        oval(c, 0, 3, 30, 6.5f, 0xFFB8473A);
        oval(c, 0, 2.5f, 24, 5, 0xFFF3ECDC);
        fill.setColor(0x29FFFFFF);
        c.drawPath(glass, fill);
        c.save();
        c.clipPath(glass);
        float top = -46 + (calm ? 0 : sin(t * 1.4f) * 0.5f);
        fill.setColor(0xFF000000);
        fill.setShader(teaShade);
        c.drawRect(-20, top, 20, 4, fill);
        fill.setShader(null);
        fill.setColor(0x80FFBE78);
        c.drawRect(-20, top, 20, top + 2, fill);
        fill.setColor(0x59FFFFFF);
        c.drawRect(-12, -54, -9, -2, fill);
        c.restore();
        line.setColor(0x8CFFFFFF);
        line.setStrokeWidth(1.2f);
        c.drawPath(glass, line);
        if (!calm) for (int j = 0; j < 4; j++) { // steam
            float p = (t * 0.24f + j * 0.25f) % 1, x = (j - 1.5f) * 6;
            line.setColor(TileArt.withAlpha(0xFFFFFAF0, 0.24f * hump(p)));
            line.setStrokeWidth(4 + 6 * p);
            path.reset();
            for (int n = 0; n <= 8; n++) {
                float px = x + sin(t * 1.5f + j * 2 + n * 0.45f) * (2.5f + 4 * p), py = -60 - 52 * p - n * 4;
                if (n == 0) path.moveTo(px, py); else path.lineTo(px, py);
            }
            c.drawPath(path, line);
        }
        if (a < 1) c.restore();
        c.restore();
    }

    private void oval(Canvas c, float x, float y, float w, float h, int color) {
        fill.setColor(color);
        r.set(x - w, y - h, x + w, y + h);
        c.drawOval(r, fill);
    }

    /** Dusk with the pool of light in it, dust in the light, and the lamp itself. */
    private void drawLight(Canvas c, float t) {
        float x0 = -ox - 1, y0 = -oy - 1, x1 = SW + ox + 1, y1 = SH + oy + 1;
        fill.setShader(null);
        if (lampOn < 1) {
            fill.setColor(TileArt.withAlpha(0xFF030A09, 0.88f * (1 - lampOn)));
            c.drawRect(x0, y0, x1, y1, fill);
        }
        c.save();
        c.translate(lightX + 40, lightY + 130);
        fill.setColor(0xFF000000);
        fill.setAlpha(Math.round(255 * lampOn));
        fill.setShader(dimShade);
        c.drawRect(x0 - lightX - 40, y0 - lightY - 130, x1 - lightX - 40, y1 - lightY - 130, fill);
        c.restore();
        c.save();
        c.translate(mix(lampX, lightX, 0.4f), lampY + 40);
        fill.setColor(0xFF000000);
        fill.setAlpha(Math.round(255 * lampOn));
        fill.setShader(warmShade);
        fill.setXfermode(screen);
        c.drawCircle(0, 0, 470, fill);
        fill.setXfermode(null);
        fill.setShader(null);
        c.restore();
        if (!calm) for (int i = 0; i < 30; i++) {
            float x = lampX + (i * 137.5f) % 700 - 300 + sin(t * 0.3f + i) * 26, y = ((i * 61.8f - t * 7 * (1 + i % 3 * 0.3f)) % 430 + 430) % 430 + 40;
            fill.setColor(TileArt.withAlpha(0xFFFFDCA0, lampOn * 0.36f * (0.5f + 0.5f * sin(t * 1.2f + i * 2))));
            c.drawCircle(x, y, 1 + i % 3 * 0.6f, fill);
        }
        line.setColor(0xFF17110C);
        line.setStrokeWidth(3);
        c.drawLine(455, -62 - oy, lampX, lampY, line);
        c.save();
        c.translate(lampX, lampY);
        c.rotate((float) -Math.toDegrees(lampA));
        oval(c, 0, 25, 14, 9, TileArt.withAlpha(0xFFFFE2A0, 0.25f + 0.75f * lampOn));
        path.reset();
        path.moveTo(-9, -6);
        path.lineTo(9, -6);
        path.quadTo(18, 8, 44, 25);
        path.lineTo(-44, 25);
        path.quadTo(-18, 8, -9, -6);
        path.close();
        fill.setColor(0xFF000000);
        fill.setShader(lampShade);
        c.drawPath(path, fill);
        fill.setShader(null);
        fill.setColor(TileArt.withAlpha(0xFFFFE2A0, 0.8f * lampOn));
        c.drawRect(-43, 24, 43, 26, fill);
        c.restore();
    }

    /** The chosen card grows until it covers everything. */
    private void drawZoom(Canvas c, float s) {
        float e = smooth(s / 0.38f), x = CARD_X[zoom];
        r.set(mix(x, -ox, e), mix(72, -oy, e), mix(x + CW, SW + ox, e), mix(72 + CH, SH + oy, e));
        fill.setColor(0xFF000000);
        fill.setAlpha(Math.round(255 * clamp(s * 10)));
        c.save();
        float cx = r.centerX(), cy = r.centerY(), k = r.height() / CH;
        r.offset(-cx, -cy);
        r.set(r.left, -CH / 2, r.right, CH / 2);
        c.translate(cx, cy);
        c.save();
        c.scale(1, k); // the shading was made for the card
        fill.setShader(cardShade[zoom]);
        float rad = mix(26, 0, e);
        c.drawRoundRect(r, rad, rad / k, fill);
        fill.setShader(null);
        c.restore();
        center(c, games.get(zoom).name, 0, mix(61, 20, e), mix(24, 58, e), Look.MEDIUM, 0xFFFFFFFF, SW);
        c.restore();
    }
}
