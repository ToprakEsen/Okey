package io.github.toprakesen.okey;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import io.github.toprakesen.okey.game.Bot;
import io.github.toprakesen.okey.game.Game;
import io.github.toprakesen.okey.game.Lesson;
import io.github.toprakesen.okey.game.Meld;
import io.github.toprakesen.okey.game.Player;
import io.github.toprakesen.okey.game.Rivals;
import io.github.toprakesen.okey.game.Solver;
import io.github.toprakesen.okey.game.Tile;

/**
 * The table: three computer players (right, top, left), the pile and indicator at the top, discard
 * piles in the corners, the 101 melds in the middle and the player's two-row rack at the bottom.
 * Tiles are dragged on the rack, to the right-hand pile (discard), to the middle (classic finish)
 * or onto a meld (101 işleme); taps select, a double tap discards.
 */
@SuppressLint("ViewConstructor")
final class GameView extends View implements Game.Listener {

    interface Host {
        void onMenu();
        void onHandEnd(Game.HandResult r);
        /** Called at once when a hand ends, before the result is shown. */
        void onHandOver(Game.HandResult r);
        void confirm(String message, String yes, Runnable onYes);
    }

    private final Game g;
    private final Bot[] bots = new Bot[4];
    private final Bot hintBot = new Bot(2, 4242);
    private final Host host;
    /** Shown in the corner instead of the kind of game ("Günün eli", "Yarı final"). */
    String tag;
    /** The first lesson: says what to do next and lets nothing else happen. */
    private Lesson lesson;
    private final Prefs prefs;
    private final Sounds sounds;
    private final TileArt art = new TileArt();
    private final AvatarArt avatars = new AvatarArt();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final float dp;

    // layout
    private float W, H, tw, th, ptw, pth, margin, seatR, myR, btnH;
    private final RectF rack = new RectF();
    private final RectF[] slots = new RectF[Player.SLOTS];
    private final RectF stockRect = new RectF(), indRect = new RectF(), okeyRect = new RectF();
    private final RectF[] piles = new RectF[4];
    private final float[] seatX = new float[4], seatY = new float[4];
    private final RectF meldArea = new RectF(), finishZone = new RectF(), menuBtn = new RectF(), scoreBtn = new RectF();
    private float statusY;

    // paints
    private final Paint copy = new Paint(), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** Cloth, wooden edge and rack, painted once per size. */
    private Bitmap scene;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dash = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmp = new RectF(), tmp2 = new RectF();

    // buttons
    private static final class Btn {
        final String label; final Runnable act; final boolean primary; final RectF r = new RectF();
        Btn(String label, boolean primary, Runnable act) { this.label = label; this.primary = primary; this.act = act; }
    }
    private final List<Btn> buttons = new ArrayList<>();
    private Btn pressed;
    private float btnText;
    private final RectF runBtn = new RectF(), pairBtn = new RectF();
    private final Paint sideFill = new Paint(Paint.ANTI_ALIAS_FLAG), goldFill = new Paint(Paint.ANTI_ALIAS_FLAG), glassFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long flipStart;

    // hints recomputed when the state changes
    private Tile finishTile;
    private int openValue = -1;
    private boolean pairsReady;

    // interaction
    private final Set<Tile> selected = new LinkedHashSet<>();
    private enum Src { NONE, RACK, STOCK, DISCARD }
    private Src src = Src.NONE;
    private int dragSlot = -1;
    private Tile dragTile;
    private boolean dragging;
    private float downX, downY, curX, curY, grabDX, grabDY;
    private long lastTapTime;
    private Tile lastTapTile;
    private boolean suppressFly;

    // animation
    private static final class Fly {
        Tile t; boolean face; float x0, y0, w0, x1, y1, w1; long start, dur;
        /** toTable: the place on the table may still move while it flies. wait: visible before it starts. */
        boolean toTable, wait;
    }
    private final List<Fly> flies = new ArrayList<>();
    private final Set<Integer> hidden = new HashSet<>();
    private final DecelerateInterpolator ease = new DecelerateInterpolator(1.6f);
    private String banner;
    private int bannerColor;
    private long bannerUntil;

    // speech bubbles of the computer players
    private final String[] says = new String[4];
    private final long[] saysUntil = new long[4];
    private final java.util.Random rnd = new java.util.Random();

    // turn limit: counts only while the table has the focus (not under a dialog or in the background)
    private final long turnLimit;
    private long turnLeft, lastTick;
    private int timedTurn = -1;

    private final List<RectF> meldBoxes = new ArrayList<>();
    private final List<List<RectF>> meldTiles = new ArrayList<>();

    GameView(Context c, Game game, int level, long seed, Host host, Prefs prefs, Sounds sounds) {
        super(c);
        this.g = game;
        this.host = host;
        this.prefs = prefs;
        this.sounds = sounds;
        dp = c.getResources().getDisplayMetrics().density;
        art.big = prefs.bigTiles();
        turnLimit = prefs.turnSeconds() * 1000L;
        turnLeft = turnLimit;
        for (int i = 1; i < 4; i++) bots[i] = new Bot(level, seed + i, Rivals.styleOf(g.players[i].name));
        for (int i = 0; i < Player.SLOTS; i++) slots[i] = new RectF();
        for (int i = 0; i < 4; i++) piles[i] = new RectF();
        text.setTypeface(Look.karma ? Look.HEAD : Look.MEDIUM);
        stroke.setStyle(Paint.Style.STROKE);
        dash.setStyle(Paint.Style.STROKE);
        g.setListener(this);
        seeTable();
        setHapticFeedbackEnabled(true);
    }

    /** A new game deals the first hand; a saved one carries on where it was left. */
    void start() {
        if (lesson != null) dealShown();
        else if (g.handNo == 0) g.startHand();
        else if (g.phase == Game.Phase.HAND_OVER) g.nextHand();
        refresh();
        if (turnLimit > 0) { lastTick = SystemClock.uptimeMillis(); handler.post(clock); }
    }

    void teach(Lesson l) { lesson = l; }

    /** Does the lesson allow this now? Otherwise it says what comes first. */
    private boolean may(Lesson.Act a, Tile t) {
        if (lesson == null || lesson.allows(a, t)) return true;
        note(lesson.step == Lesson.Step.WATCH ? "Önce rakipler oynasın." : "Önce: " + lesson.title());
        return false;
    }

    private boolean paused;

    /** Nobody plays and no time runs while the pause screen is open. */
    void pause(boolean on) {
        paused = on;
        if (!on) refresh();
    }

    private final Path platePath = new Path();

    /** The ground of keys and signs: round in Keçe, a leaning plate in Karma. */
    private void plate(Canvas c, RectF r, float rad, Paint p) {
        if (!Look.karma) { c.drawRoundRect(r, rad, rad, p); return; }
        Look.plate(platePath, r.left, r.top, r.right, r.bottom, Math.min(dp * 8, Math.min(r.height() * 0.3f, r.width() * 0.12f)));
        c.drawPath(platePath, p);
    }

    void stop() {
        handler.removeCallbacksAndMessages(null);
        g.setListener(null);
    }

    void nextHand() {
        g.nextHand();
        refresh();
    }

    // ------------------------------------------------------------------ layout

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        W = w; H = h;
        margin = H * 0.022f;
        tw = Math.min(W * 0.80f / 15.4f, H * 0.165f / 1.36f);
        th = tw * 1.36f;
        float rackW = tw * 15 + tw * 0.5f, rackH = th * 2 + th * 0.26f;
        rack.set(W / 2 - rackW / 2, H - rackH - margin * 0.4f, W / 2 + rackW / 2, H - margin * 0.4f);
        for (int i = 0; i < Player.SLOTS; i++) {
            int row = i / Player.COLS, col = i % Player.COLS;
            float x = rack.left + tw * 0.25f + col * tw;
            float y = rack.top + th * 0.07f + row * (th + th * 0.1f);
            slots[i].set(x + tw * 0.03f, y, x + tw * 0.97f, y + th);
        }
        float side = rack.left;
        ptw = Math.min(tw * 0.85f, side - margin * 2);
        pth = ptw * 1.36f;
        seatR = H * 0.052f;
        btnH = H * 0.078f;

        // right of the rack: the pile to discard on, under it both sorting keys; left: the pile to take from
        float sbH = Math.min(rackH * 0.27f, H * 0.1f), sbW = Math.min(side - margin, H * 0.19f), sbGap = sbH * 0.1f;
        float sbTop = rack.bottom - sbH * 2 - sbGap;
        float rx = (rack.right + W) / 2;
        runBtn.set(rx - sbW / 2, sbTop, rx + sbW / 2, sbTop + sbH);
        pairBtn.set(runBtn.left, rack.bottom - sbH, runBtn.right, rack.bottom);
        setPile(0, rx, sbTop - pth * 0.36f - pth / 2);
        setPile(3, side / 2, sbTop - pth * 0.36f - pth / 2);
        // the human sits under the pile to take from, across from the sorting keys
        myR = Math.min(seatR, (sbH * 2 + sbGap) / 4f);
        seatX[0] = side / 2; seatY[0] = sbTop + myR * 1.15f;
        int[] woodCol = Themes.rack(prefs.rack());
        sideFill.setShader(new LinearGradient(0, 0, 0, sbH, woodCol[0], woodCol[2], Shader.TileMode.CLAMP));
        float by = rack.top - btnH - margin * 0.5f;
        goldFill.setShader(new LinearGradient(0, by, 0, by + btnH, 0xFFF8D486, 0xFFD6962E, Shader.TileMode.CLAMP));
        glassFill.setShader(new LinearGradient(0, by, 0, by + btnH, 0x4DFFFFFF, 0x1FFFFFFF, Shader.TileMode.CLAMP));
        setPile(1, W * 0.86f, H * 0.17f);
        setPile(2, W * 0.14f, H * 0.17f);

        seatX[1] = W - margin - seatR * 1.3f; seatY[1] = H * 0.43f;
        seatX[3] = margin + seatR * 1.3f; seatY[3] = H * 0.43f;
        seatX[2] = W / 2 - tw * 1.6f; seatY[2] = margin + seatR;

        float sx = W / 2 + tw * 0.6f, sy = margin * 0.6f;
        stockRect.set(sx, sy, sx + ptw, sy + pth);
        indRect.set(stockRect.right + ptw * 0.45f, sy, stockRect.right + ptw * 1.45f, sy + pth);
        float ow2 = ptw * 0.62f;
        okeyRect.set(indRect.right + ptw * 0.5f, sy + pth - ow2 * 1.36f, indRect.right + ptw * 0.5f + ow2, sy + pth);

        menuBtn.set(margin, margin, margin + H * 0.085f, margin + H * 0.085f);
        scoreBtn.set(W - margin - H * 0.26f, margin, W - margin, margin + H * 0.085f);

        statusY = rack.top - btnH - margin * 1.5f - btnH * 0.1f;
        meldArea.set(W * 0.105f, H * 0.255f, W * 0.895f, statusY - margin * 2.2f);
        float fw = ptw * 1.5f, fh = pth * 1.25f, fcy = (H * 0.25f + statusY) / 2;
        finishZone.set(W / 2 - fw / 2, fcy - fh / 2, W / 2 + fw / 2, fcy + fh / 2);

        scene = Bitmap.createBitmap(Math.max(1, w), Math.max(1, h), Bitmap.Config.ARGB_8888);
        Canvas sc = new Canvas(scene);
        Textures.table(sc, W, H, prefs.theme());
        Textures.frame(sc, W, H, prefs.rack());
        Textures.rack(sc, rack, th * 0.16f, prefs.rack(), th * 0.07f, slots[0].bottom - th * 0.02f, slots[Player.COLS].bottom - th * 0.02f);
    }

    private void setPile(int i, float cx, float cy) {
        piles[i].set(cx - ptw / 2, cy - pth / 2, cx + ptw / 2, cy + pth / 2);
    }

    // ------------------------------------------------------------------ drawing

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float pulse = (float) (0.5 + 0.5 * Math.sin(now / 260.0));
        if (scene != null) c.drawBitmap(scene, 0, 0, copy);

        drawTopBar(c);
        for (int s = 0; s < 4; s++) drawSeat(c, s, now);
        drawStock(c, pulse);
        for (int p = 0; p < 4; p++) drawPile(c, p, pulse);
        if (!g.classic()) drawMelds(c);
        else drawFinishZone(c);
        layoutButtons();
        if (gaugeShown()) drawGauge(c); else gauge.setEmpty();
        drawStatus(c, now);
        for (Btn b : buttons) drawButton(c, b);
        drawRack(c, pulse);
        art.moving = true; drawFlies(c, now); art.moving = false;
        if (now < shuffleEnd) drawShuffle(c, now);
        if (dragging && dragTile != null) drawHeld(c, now);
        drawSparks(c, now);
        if (lesson != null) drawGuide(c, now);
        for (int s = 1; s < 4; s++) drawBubble(c, s, now);
        drawBanner(c, now);
        // keep the turn pulse and animations moving
        if (!flies.isEmpty() || dragging || !sparks.isEmpty() || now < dealUntil || now < noteStart + 400) postInvalidateOnAnimation();
        else if (g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY || now < bannerUntil || now < noteUntil
                || now < Math.max(saysUntil[1], Math.max(saysUntil[2], saysUntil[3]))) postInvalidateDelayed(33);
    }

    // ------------------------------------------------------------------ shuffling, the held tile, sparkles, notes

    private long shuffleStart, shuffleEnd, dealUntil;
    private static final long SHUFFLE = 1000, GATHER = 240;

    private boolean dealing() { return SystemClock.uptimeMillis() < dealUntil; }

    /** Closed tiles stirred on the table before a hand, then swept together into the pile. */
    private void drawShuffle(Canvas c, long now) {
        float t = (now - shuffleStart) / 1000f, in = Math.min(1f, t / 0.16f);
        float gather = Math.max(0f, 1 - (shuffleEnd - now) / (float) GATHER);
        gather = gather * gather * (3 - 2 * gather);
        int n = 18;
        art.moving = true;
        for (int i = 0; i < n; i++) {
            float ring = 0.3f + 0.7f * ((i * 7) % n) / n;
            double ang = i * 2.39996 + t * (i % 2 == 0 ? 3.4 : -2.7) * (1.3 - ring * 0.5);
            float x = W / 2 + (float) Math.cos(ang) * ring * H * 0.34f, y = H * 0.41f + (float) Math.sin(ang) * ring * H * 0.13f;
            x += (stockRect.centerX() - x) * gather;
            y += (stockRect.centerY() - y) * gather;
            float turn = (i * 47 + t * (i % 3 == 0 ? 170 : -120)) % 360 * (1 - gather), w = ptw * (0.6f + 0.4f * in);
            c.save();
            c.rotate(turn, x, y);
            tmp.set(x - w / 2, y - w * 0.68f, x + w / 2, y + w * 0.68f);
            art.back(c, tmp, in);
            c.restore();
        }
        art.moving = false;
    }

    private float tilt, tiltTo;
    private long liftStart;

    private float heldX() { return curX - grabDX + tw / 2; }
    private float heldY() { return curY - grabDY + th / 2; }

    /** The tile under the finger: a little larger, leaning into the movement, with a longer shadow. */
    private void drawHeld(Canvas c, long now) {
        tilt += (tiltTo - tilt) * 0.22f;
        tiltTo *= 0.9f;
        float lift = ease.getInterpolation(Math.min(1f, (now - liftStart) / 140f)), k = 1 + 0.1f * lift;
        float x = heldX(), y = heldY(), w = tw * k, h = th * k;
        c.save();
        c.rotate(tilt, x, y - h * 0.3f);
        fill.setColor(0x17000000);
        for (int i = 1; i <= 4; i++) {
            float g2 = tw * 0.035f * i, off = th * 0.12f * lift;
            tmp.set(x - w / 2 + off * 0.5f - g2, y - h / 2 + off - g2, x + w / 2 + off * 0.5f + g2, y + h / 2 + off + g2);
            c.drawRoundRect(tmp, tw * 0.18f + g2, tw * 0.18f + g2, fill);
        }
        tmp.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2);
        if (src == Src.STOCK || (src == Src.RACK && okeyDown() && g.jokers.isWild(dragTile))) art.back(c, tmp, 1f);
        else art.face(c, tmp, dragTile, g.jokers, g.jokers.isWild(dragTile), false, 1f);
        c.restore();
    }

    /** The tile that was let go settles in its slot. */
    private void settle(Tile t) {
        int s = g.players[0].slotOf(t);
        if (s < 0) return;
        dropFly(t);
        fly(t, !(okeyDown() && g.jokers.isWild(t)), heldX(), heldY(), tw * 1.1f, slots[s].centerX(), slots[s].centerY(), slots[s].width(), 0, 150);
    }

    /** Golden sparks around an okey: x, y, direction, distance, size, start. */
    private final List<float[]> sparks = new ArrayList<>();
    private final Path sparkPath = new Path();
    private long sparkBase;

    private void burst(float x, float y, long delay) {
        long now = SystemClock.uptimeMillis();
        if (sparks.isEmpty()) sparkBase = now;
        float at = now - sparkBase + delay;
        for (int i = 0; i < 18; i++)
            sparks.add(new float[]{x, y, (float) (i * Math.PI / 9 + rnd.nextFloat() * 0.3), tw * (0.8f + rnd.nextFloat() * 0.9f), tw * (0.1f + rnd.nextFloat() * 0.14f), at + rnd.nextInt(160)});
        sparks.add(new float[]{x, y, 0, tw * 1.25f, 0, at}); // size 0: the ring
        invalidate();
    }

    private void drawSparks(Canvas c, long now) {
        for (int i = sparks.size() - 1; i >= 0; i--) {
            float[] s = sparks.get(i);
            float k = (now - sparkBase - s[5]) / 750f;
            if (k < 0) continue;
            if (k >= 1) { sparks.remove(i); continue; }
            float e = ease.getInterpolation(k), d = s[3] * (0.45f + 0.55f * e);
            if (s[4] == 0) {
                stroke.setColor(TileArt.withAlpha(0xFFFFD877, 0.75f * (1 - k)));
                stroke.setStrokeWidth(tw * 0.09f * (1 - k));
                c.drawCircle(s[0], s[1], d, stroke);
            } else {
                fill.setColor(TileArt.withAlpha(i % 3 == 0 ? 0xFFFFFFFF : 0xFFFFD257, 1 - k * k));
                Fx.sparkle(c, sparkPath, fill, s[0] + (float) Math.cos(s[2]) * d, s[1] + (float) Math.sin(s[2]) * d, s[4] * (float) Math.sin(Math.PI * (0.25 + 0.75 * k)));
            }
        }
    }

    private String note;
    private long noteStart = -1000, noteUntil;

    /** Tells the player why something did not work, in the place of the status line. */
    void note(String s) {
        note = s;
        noteStart = SystemClock.uptimeMillis();
        noteUntil = noteStart + 1600 + s.length() * 35L;
        haptic();
        sounds.warn();
        invalidate();
    }

    private void drawTopBar(Canvas c) {
        // menu button
        fill.setColor(Look.karma ? 0xB3000000 : 0x26FFFFFF);
        plate(c, menuBtn, menuBtn.height() * 0.3f, fill);
        fill.setColor(0xFFFFFFFF);
        float cx = menuBtn.centerX(), cy = menuBtn.centerY(), lw = menuBtn.width() * 0.42f, lh = menuBtn.height() * 0.06f;
        for (int i = -1; i <= 1; i++) c.drawRoundRect(cx - lw / 2, cy + i * lh * 3.2f - lh / 2, cx + lw / 2, cy + i * lh * 3.2f + lh / 2, lh, lh, fill);

        // score / hand info
        fill.setColor(Look.karma ? 0xB3000000 : 0x26FFFFFF);
        plate(c, scoreBtn, scoreBtn.height() * 0.3f, fill);
        text.setColor(0xFFFFFFFF);
        text.setTextAlign(Paint.Align.CENTER);
        String top = g.classic() ? tag != null ? tag : "Klasik" : (tag != null ? tag : g.partners ? "Eşli" : "101") + (g.doubling ? " katlamalı" : "") + " · El " + g.handNo + "/" + g.handsTotal;
        String bottom = g.classic() ? g.players[0].total + " puan"
                : g.partners ? "Biz " + g.teamTotal(0) + " · Onlar " + g.teamTotal(1) : g.players[0].total + " ceza";
        fitText(top, scoreBtn.width() * 0.9f, scoreBtn.height() * 0.3f);
        c.drawText(top, scoreBtn.centerX(), scoreBtn.top + scoreBtn.height() * 0.42f, text);
        text.setColor(TileArt.GOLD);
        fitText(bottom, scoreBtn.width() * 0.9f, scoreBtn.height() * 0.3f);
        c.drawText(bottom, scoreBtn.centerX(), scoreBtn.top + scoreBtn.height() * 0.8f, text);
    }

    /** Sets the text size to at most max, smaller if the text would be wider than width. */
    private void fitText(String s, float width, float max) {
        text.setTextSize(max);
        float w = text.measureText(s);
        if (w > width) text.setTextSize(max * width / w);
    }

    private void drawSeat(Canvas c, int s, long now) {
        Player p = g.players[s];
        float seatR = s == 0 ? myR : this.seatR;
        float x = seatX[s], y = seatY[s];
        boolean turn = g.turn == s && (g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY);
        int col = TileArt.seatColor(s);
        if (turn && now >= dealUntil) {
            if (Look.karma) { // a star turning behind who plays
                Look.star(platePath, x + seatR * 0.1f, y + seatR * 0.1f, seatR * 1.52f, seatR * 0.8f, now % 9000 / 9000f * 360);
                fill.setColor(Look.RED);
                c.drawPath(platePath, fill);
                Look.star(platePath, x, y, seatR * 1.48f, seatR * 0.78f, now % 9000 / 9000f * 360);
                fill.setColor(0xFFF2C063);
                c.drawPath(platePath, fill);
            }
            // whose turn it is: a running arc; with a time limit the human's ring shows what is left
            float rr = seatR * 1.14f;
            tmp.set(x - rr, y - rr, x + rr, y + rr);
            stroke.setStrokeWidth(seatR * 0.12f);
            stroke.setColor(TileArt.withAlpha(col, 0.28f));
            c.drawCircle(x, y, rr, stroke);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            if (s == 0 && timing()) {
                stroke.setColor(turnLeft <= 5000 ? 0xFFFF6B55 : 0xFFFFE3A6);
                c.drawArc(tmp, -90, 360f * Math.max(0f, turnLeft / (float) turnLimit), false, stroke);
            } else {
                float a = now % 1400 / 1400f * 360;
                for (int i = 0; i < 4; i++) {
                    stroke.setColor(TileArt.withAlpha(0xFFFFFFFF, 0.25f * (i + 1)));
                    c.drawArc(tmp, a + i * 26, 27, false, stroke);
                }
            }
            stroke.setStrokeCap(Paint.Cap.BUTT);
        }
        avatars.portrait(c, x, y, seatR, p.name, s == 0 ? prefs.avatar() : -1, col);
        text.setTextAlign(Paint.Align.CENTER);

        // name, tile count, status under the avatar (above it for the top seat's right side)
        text.setTextSize(seatR * 0.42f);
        text.setColor(0xFFFFFFFF);
        float ny = y + seatR * 1.62f;
        String name = g.partners && s == 2 ? p.name + " · eşin" : p.name;
        if (g.partners && s == 2) text.setColor(TileArt.GOLD);
        if (s == 0) fitText(name, rack.left * 0.9f, seatR * 0.42f);
        if (s == 2) { text.setTextAlign(Paint.Align.LEFT); c.drawText(name, x + seatR * 1.35f, y - seatR * 0.05f, text); }
        else c.drawText(name, x, ny, text);
        String info = p.count() + " taş · " + (g.classic() ? p.total + " p" : p.total + " c");
        text.setTextSize(seatR * 0.34f);
        text.setColor(0xCCFFFFFF);
        if (s == 2) c.drawText(info, x + seatR * 1.35f, y + seatR * 0.45f, text);
        else c.drawText(info, x, ny + seatR * 0.48f, text);
        if (!g.classic() && p.opened) {
            String b = p.pairsOpened ? "ÇİFT" : "AÇTI";
            text.setTextSize(seatR * 0.3f);
            float bw = text.measureText(b) + seatR * 0.35f, bh = seatR * 0.46f;
            float bx = s == 2 ? x + seatR * 1.35f : x - bw / 2, by = s == 2 ? y + seatR * 0.62f : ny + seatR * 0.72f;
            fill.setColor(p.pairsOpened ? 0xFF9D8DF1 : 0xFF3FB27F);
            tmp.set(bx, by, bx + bw, by + bh);
            plate(c, tmp, bh / 2, fill);
            text.setColor(0xFF0B2E2A);
            text.setTextAlign(Paint.Align.CENTER);
            c.drawText(b, tmp.centerX(), tmp.bottom - bh * 0.27f, text);
        }
    }

    private void say(int seat, String... lines) {
        if (seat == 0 || !prefs.chatter()) return;
        says[seat] = lines[rnd.nextInt(lines.length)];
        saysUntil[seat] = SystemClock.uptimeMillis() + SAY_MS;
    }

    /** Beside the top avatar, above the side ones: there it never covers the melds. Long lines are broken in two. */
    private void drawBubble(Canvas c, int s, long now) {
        if (says[s] == null || now > saysUntil[s]) return;
        float a = Math.min(1f, (saysUntil[s] - now) / 300f), grow = Math.min(1f, (now - saysUntil[s] + SAY_MS) / 180f);
        float size = seatR * 0.46f, pad = seatR * 0.7f, max = s == 2 ? W : meldArea.left - margin * 1.2f;
        text.setTextSize(size);
        text.setTextAlign(Paint.Align.CENTER);
        String one = says[s], two = null;
        if (text.measureText(one) + pad > max) {
            int cut = -1;
            for (int i = one.indexOf(' '); i >= 0; i = one.indexOf(' ', i + 1))
                if (cut < 0 || Math.abs(i - one.length() / 2) < Math.abs(cut - one.length() / 2)) cut = i;
            if (cut > 0) { two = one.substring(cut + 1); one = one.substring(0, cut); }
        }
        float tw2 = Math.max(text.measureText(one), two == null ? 0 : text.measureText(two));
        if (tw2 + pad > max) { size *= (max - pad) / tw2; text.setTextSize(size); tw2 = max - pad; }
        float w = tw2 + pad, h = size * (two == null ? 2.05f : 3.2f), tx, ty;
        if (s == 2) {
            tx = seatX[s] - seatR * 1.35f; ty = seatY[s];
            tmp.set(tx - seatR * 0.22f - w, ty - h / 2, tx - seatR * 0.22f, ty + h / 2);
        } else {
            tx = seatX[s]; ty = seatY[s] - seatR * 1.32f;
            float left = s == 3 ? margin * 0.6f : W - margin * 0.6f - w;
            tmp.set(left, ty - seatR * 0.24f - h, left + w, ty - seatR * 0.24f);
        }
        c.save();
        c.scale(0.6f + 0.4f * grow, 0.6f + 0.4f * grow, tx, ty);
        fill.setColor(TileArt.withAlpha(0xFFF7F1E3, a));
        float rad = size * 0.85f, q = seatR * 0.18f;
        sparkPath.reset();
        sparkPath.addRoundRect(tmp, rad, rad, Path.Direction.CW);
        if (s == 2) { sparkPath.moveTo(tmp.right - 1, ty - q); sparkPath.lineTo(tx, ty); sparkPath.lineTo(tmp.right - 1, ty + q); }
        else { sparkPath.moveTo(tx + q, tmp.bottom - 1); sparkPath.lineTo(tx, ty); sparkPath.lineTo(tx - q, tmp.bottom - 1); }
        sparkPath.close();
        c.drawPath(sparkPath, fill);
        text.setColor(TileArt.withAlpha(0xFF22252A, a));
        if (two == null) c.drawText(one, tmp.centerX(), tmp.centerY() + size * 0.35f, text);
        else {
            c.drawText(one, tmp.centerX(), tmp.centerY() - size * 0.22f, text);
            c.drawText(two, tmp.centerX(), tmp.centerY() + size * 0.95f, text);
        }
        c.restore();
    }

    private static final long SAY_MS = 2600;

    private boolean myDraw() { return g.turn == 0 && g.phase == Game.Phase.DRAW; }
    private boolean myPlay() { return g.turn == 0 && g.phase == Game.Phase.PLAY; }

    private void drawStock(Canvas c, float pulse) {
        long now = SystemClock.uptimeMillis();
        int n = g.stock.size();
        if (now < shuffleEnd) return; // still being stirred
        if (n > 0) {
            int layers = Math.min(3, n);
            for (int i = layers - 1; i >= 0; i--) {
                tmp.set(stockRect);
                tmp.offset(i * ptw * 0.05f, i * ptw * 0.05f);
                art.back(c, tmp, 1f);
            }
            if (myDraw() && now >= dealUntil && (lesson == null || lesson.step != Lesson.Step.SORT)) glow(c, stockRect, pulse);
        } else {
            dash.setColor(0x44FFFFFF);
            dash.setStrokeWidth(dp * 1.5f);
            dash.setPathEffect(new DashPathEffect(new float[]{dp * 5, dp * 4}, 0));
            c.drawRoundRect(stockRect, ptw * 0.13f, ptw * 0.13f, dash);
        }
        label(c, n + " taş", stockRect.centerX(), stockRect.bottom + pth * 0.24f);
        if (g.indicator != null) {
            // the indicator is turned over once the tiles are on the pile
            float k = Math.min(1f, (now - shuffleEnd) / 380f);
            c.save();
            c.scale(Math.max(0.04f, (float) Math.abs(Math.cos(Math.PI * k))), 1f, indRect.centerX(), indRect.centerY());
            if (k < 0.5f) art.back(c, indRect, 1f); else art.face(c, indRect, g.indicator, g.jokers, false, false, 1f);
            c.restore();
            if (k < 1f) return;
            label(c, "Gösterge", indRect.centerX(), indRect.bottom + pth * 0.24f);
            art.faceOf(c, okeyRect, g.jokers.color, g.jokers.num, true, false, 1f);
            label(c, "Okey", okeyRect.centerX(), indRect.bottom + pth * 0.24f);
        }
    }

    private void label(Canvas c, String s, float x, float y) {
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(pth * 0.17f);
        text.setColor(0xB3FFFFFF);
        c.drawText(s, x, y, text);
    }

    private void glow(Canvas c, RectF r, float pulse) {
        stroke.setColor(TileArt.withAlpha(TileArt.GOLD, 0.45f + 0.5f * pulse));
        stroke.setStrokeWidth(dp * 3f);
        tmp2.set(r.left - dp * 4, r.top - dp * 4, r.right + dp * 4, r.bottom + dp * 4);
        c.drawRoundRect(tmp2, r.width() * 0.18f, r.width() * 0.18f, stroke);
    }

    private void drawPile(Canvas c, int p, float pulse) {
        RectF r = piles[p];
        List<Tile> pile = g.discards[p];
        int shown = 0;
        Tile top = null;
        for (int i = pile.size() - 1; i >= 0 && shown < 2; i--) {
            Tile t = pile.get(i);
            if (hidden.contains(t.id)) continue;
            if (top == null) top = t;
            shown++;
        }
        if (top == null) {
            dash.setColor(0x33FFFFFF);
            dash.setStrokeWidth(dp * 1.5f);
            dash.setPathEffect(new DashPathEffect(new float[]{dp * 5, dp * 4}, 0));
            c.drawRoundRect(r, ptw * 0.13f, ptw * 0.13f, dash);
        } else {
            if (pile.size() > 1) {
                Tile under = pile.get(pile.size() - 2);
                if (!hidden.contains(under.id) && under != top) {
                    tmp.set(r);
                    tmp.offset(-ptw * 0.08f, -ptw * 0.08f);
                    art.face(c, tmp, under, g.jokers, false, false, 0.55f);
                }
            }
            art.face(c, r, top, g.jokers, g.jokers.isWild(top), false, 1f);
        }
        if (p == 3 && myDraw() && g.takeable(0) != null) glow(c, r, pulse);
        if (p == 0 && myPlay() && !dealing()) {
            dash.setColor(TileArt.withAlpha(TileArt.GOLD, 0.6f));
            dash.setStrokeWidth(dp * 2f);
            dash.setPathEffect(new DashPathEffect(new float[]{dp * 6, dp * 4}, 0));
            tmp.set(r.left - dp * 4, r.top - dp * 4, r.right + dp * 4, r.bottom + dp * 4);
            c.drawRoundRect(tmp, ptw * 0.2f, ptw * 0.2f, dash);
        }
        String l = p == 0 ? "At" : p == 3 ? "Al" : null;
        if (l != null) label(c, l, r.centerX(), r.bottom + pth * 0.28f);
    }

    private void drawFinishZone(Canvas c) {
        if (!myPlay() || dealing()) return;
        boolean hot = dragging && src == Src.RACK && finishZone.contains(curX, curY);
        dash.setColor(hot ? TileArt.GOLD : 0x55FFFFFF);
        dash.setStrokeWidth(dp * 2f);
        dash.setPathEffect(new DashPathEffect(new float[]{dp * 7, dp * 5}, 0));
        c.drawRoundRect(finishZone, ptw * 0.25f, ptw * 0.25f, dash);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(pth * 0.18f);
        text.setColor(hot ? TileArt.GOLD : 0x88FFFFFF);
        c.drawText("Bitir", finishZone.centerX(), finishZone.centerY() + pth * 0.06f, text);
    }

    /** Melds of one player next to each other on one row. */
    private static final class Panel {
        final int owner; final List<Integer> melds = new ArrayList<>(); final RectF r = new RectF(); float w;
        Panel(int owner) { this.owner = owner; }
    }
    private final List<Panel> panels = new ArrayList<>();
    /** Where each tile on the table is drawn (tile id). */
    private final java.util.Map<Integer, RectF> tableRects = new java.util.HashMap<>();

    /** Melds grouped by player, runs before sets before pairs, as large as they fit; every player on an own row if possible. */
    private void layoutMelds() {
        meldBoxes.clear();
        meldTiles.clear();
        panels.clear();
        tableRects.clear();
        if (g.table.isEmpty()) return;
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < g.table.size(); i++) {
            order.add(i);
            meldBoxes.add(new RectF());
            meldTiles.add(new ArrayList<>());
        }
        order.sort((a, b) -> {
            Meld x = g.table.get(a), y = g.table.get(b);
            if (x.owner != y.owner) return x.owner - y.owner;
            int kx = x.kind == Meld.RUN ? 0 : x.kind == Meld.SET ? 1 : 2, ky = y.kind == Meld.RUN ? 0 : y.kind == Meld.SET ? 1 : 2;
            if (kx != ky) return kx - ky;
            if (kx == 0) return x.color != y.color ? x.color - y.color : x.start - y.start;
            return x.num != y.num ? x.num - y.num : x.color - y.color;
        });
        float mw = tw * 0.66f;
        for (int attempt = 0; attempt < 18; attempt++) {
            if (tryLayoutMelds(order, mw, true, false) || tryLayoutMelds(order, mw, false, false)) return;
            mw *= 0.94f;
        }
        tryLayoutMelds(order, mw, false, true);
    }

    private boolean tryLayoutMelds(List<Integer> order, float mw, boolean ownRows, boolean force) {
        float mh = mw * 1.36f, gap = mw * 0.32f, pad = mw * 0.16f, panelGap = mw * 0.3f, rowGap = mh * 0.12f, rowH = mh + pad * 2;
        List<List<Panel>> rows = new ArrayList<>();
        List<Panel> row = null;
        Panel cur = null;
        float used = 0;
        for (int i : order) {
            Meld m = g.table.get(i);
            float w = m.tiles.size() * mw;
            boolean same = cur != null && cur.owner == m.owner;
            float need = same ? gap + w : (used > 0 ? panelGap : 0) + w + pad * 2;
            if (row == null || (!same && ownRows) || used + need > meldArea.width()) {
                row = new ArrayList<>();
                rows.add(row);
                used = 0;
                same = false;
                need = w + pad * 2;
            }
            if (!same) { cur = new Panel(m.owner); cur.w = w + pad * 2; row.add(cur); }
            else cur.w += gap + w;
            cur.melds.add(i);
            used += need;
        }
        float total = rows.size() * rowH + (rows.size() - 1) * rowGap;
        if (total > meldArea.height() && !force) return false;
        float y = meldArea.top + Math.max(0, (meldArea.height() - total) / 2);
        for (List<Panel> ps : rows) {
            float width = panelGap * (ps.size() - 1);
            for (Panel p : ps) width += p.w;
            float x = meldArea.centerX() - width / 2;
            for (Panel p : ps) {
                p.r.set(x, y, x + p.w, y + rowH);
                panels.add(p);
                float mx = x + pad;
                for (int i : p.melds) {
                    List<Tile> ts = g.table.get(i).tiles;
                    for (int k = 0; k < ts.size(); k++) {
                        RectF t = new RectF(mx + mw * 0.03f, y + pad, mx + mw * 0.97f, y + pad + mh);
                        meldTiles.get(i).add(t);
                        tableRects.put(ts.get(k).id, t);
                        mx += mw;
                    }
                    meldBoxes.get(i).set(mx - ts.size() * mw - gap / 2, y, mx + gap / 2, y + rowH);
                    mx += gap;
                }
                x += p.w + panelGap;
            }
            y += rowH + rowGap;
        }
        return true;
    }

    private void drawMelds(Canvas c) {
        layoutMelds();
        int hot = dragging && src == Src.RACK ? meldAt(curX, curY) : -1;
        for (Panel p : panels) {
            float rad = Look.karma ? dp * 2 : p.r.height() * 0.14f;
            int col = TileArt.seatColor(p.owner);
            fill.setColor(0x33000000);
            c.drawRoundRect(p.r, rad, rad, fill);
            fill.setColor(TileArt.withAlpha(col, 0.14f));
            c.drawRoundRect(p.r, rad, rad, fill);
            stroke.setColor(TileArt.withAlpha(col, 0.55f));
            stroke.setStrokeWidth(dp);
            if (Look.karma) { // a thick bar in the player's colour instead of a frame
                fill.setColor(col);
                c.drawRect(p.r.left, p.r.top, p.r.left + dp * 3, p.r.bottom, fill);
            } else c.drawRoundRect(p.r, rad, rad, stroke);
        }
        for (int i = 0; i < meldTiles.size() && i < g.table.size(); i++) {
            Meld m = g.table.get(i);
            if (i == hot) {
                RectF box = meldBoxes.get(i);
                fill.setColor(TileArt.withAlpha(TileArt.GOLD, 0.45f));
                c.drawRoundRect(box, box.height() * 0.12f, box.height() * 0.12f, fill);
            }
            List<RectF> rs = meldTiles.get(i);
            for (int k = 0; k < rs.size(); k++) {
                Tile t = m.tiles.get(k);
                if (hidden.contains(t.id)) continue;
                art.face(c, rs.get(k), t, g.jokers, g.jokers.isWild(t), false, 1f);
            }
        }
        if (g.table.isEmpty() && !dealing()) {
            text.setTextAlign(Paint.Align.CENTER);
            text.setTextSize(pth * 0.17f);
            text.setColor(0x55FFFFFF);
            c.drawText("Açılan perler burada görünür · Açmak için en az 101 ya da 5 çift", W / 2, meldArea.centerY(), text);
        }
    }

    /** Tiles already shown on the table, so that only new ones fly there. */
    private final Set<Integer> tableSeen = new HashSet<>();
    /** The slot each tile of the rack was last drawn in. */
    private final java.util.Map<Integer, Integer> slotSeen = new java.util.HashMap<>();

    private void seeTable() {
        tableSeen.clear();
        for (Meld m : g.table) for (Tile t : m.tiles) tableSeen.add(t.id);
    }

    /** Lets tiles that were just laid glide from the hand to their place on the table. */
    private void flyToTable(int player) {
        if (W == 0) { seeTable(); return; }
        layoutMelds();
        long now = SystemClock.uptimeMillis();
        int n = 0;
        for (Panel p : panels) for (int i : p.melds) for (Tile t : g.table.get(i).tiles) {
            if (!tableSeen.add(t.id)) continue;
            RectF to = tableRects.get(t.id);
            Integer slot = slotSeen.get(t.id);
            boolean mine = player == 0, dropped = mine && dragging;
            float x = dropped ? curX : mine && slot != null ? slots[slot].centerX() : mine ? rack.centerX() : seatX[player];
            float y = dropped ? curY : mine && slot != null ? slots[slot].centerY() : mine ? rack.top : seatY[player];
            dropFly(t);
            fly(t, true, x, y, mine ? tw : ptw * 0.5f, to.centerX(), to.centerY(), to.width(), now + n * 24L, dropped ? 160 : 340);
            Fly f = flies.get(flies.size() - 1);
            f.toTable = true;
            f.wait = mine;
            n++;
        }
        if (n > 0) sounds.lay(Math.min(n, 12), player == 0 && dragging ? 130 : 300, n > 12 ? 24L * n / 12 : 48, pan(player));
    }

    /** Which side a player is heard from. */
    private static float pan(int player) { return player == 1 ? 0.6f : player == 3 ? -0.6f : 0; }

    private void dropFly(Tile t) {
        for (int i = flies.size() - 1; i >= 0; i--) if (flies.get(i).t == t) flies.remove(i);
        hidden.remove(t.id);
    }

    /** After the rack was sorted: tiles glide to their new slots. */
    private void slideRack() {
        for (int i = 0; i < Player.SLOTS; i++) {
            Tile t = g.players[0].rack[i];
            Integer from = t == null ? null : slotSeen.get(t.id);
            if (from == null || from == i) continue;
            dropFly(t);
            fly(t, !(okeyDown() && g.jokers.isWild(t)), slots[from].centerX(), slots[from].centerY(), slots[from].width(), slots[i].centerX(), slots[i].centerY(), slots[i].width(), 0, 240);
        }
    }
    private int meldAt(float x, float y) {
        for (int i = 0; i < meldBoxes.size(); i++) if (meldBoxes.get(i).contains(x, y)) return i;
        return -1;
    }

    private String statusText() {
        long now = SystemClock.uptimeMillis();
        if (now < dealUntil) return "Taşlar dağıtılıyor…";
        if (g.phase == Game.Phase.HAND_OVER || g.phase == Game.Phase.GAME_OVER) return "El bitti";
        if (g.turn != 0) return g.players[g.turn].name + " oynuyor…";
        if (g.phase == Game.Phase.DRAW)
            return g.takeable(0) != null ? "Sıra sende: desteden çek ya da soldaki taşı al" : "Sıra sende: desteden taş çek";
        if (g.classic()) {
            if (finishTile != null) return "Elin bitiyor! Taşı ortadaki Bitir alanına sürükle";
            return "Bir taş at: sağdaki alana sürükle ya da iki kez dokun";
        }
        Player me = g.players[0];
        if (g.mustUse != null) return "Aldığın taşı bu el yere koymalısın (Aç / " + layLabel() + " / perlere sürükle)";
        if (!me.opened) return openValue >= g.pointsBar(0) ? "Elini açabilirsin ya da bir taş at" : "Bir taş at: sağdaki alana sürükle ya da iki kez dokun";
        if (g.okeyTaker(0) != null) return "Altın işaretli taşla yerdeki okeyi alabilirsin: Hızlı İşle ya da pere sürükle";
        return g.fittingTiles(0).isEmpty() ? (me.pairsOpened ? "Çift koyabilir" : g.pairsAllowed(0) ? "Per ya da çift koyabilir" : "Per açabilir") + " ya da bir taş atabilirsin"
                : "Yeşil taşlar işlenebilir: Hızlı İşle ya da pere sürükle · sonra bir taş at";
    }

    // ------------------------------------------------------------------ what the hand is worth

    private final RectF gauge = new RectF();
    private Set<Tile> gaugeHand;
    private int gaugeValue;

    /** 101, until the hand is opened: points of the melds in hand, always in the same place, whoever plays. */
    private boolean gaugeShown() {
        return !g.classic() && lesson == null && !dealing() && !g.players[0].opened && (g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY);
    }

    private void drawGauge(Canvas c) {
        Set<Tile> hand = new HashSet<>(g.players[0].hand());
        if (!hand.equals(gaugeHand)) { // only when the tiles changed: the search is not free
            gaugeHand = hand;
            gaugeValue = Math.max(0, g.bestOpeningValue(0));
        }
        int bar = g.pointsBar(0);
        boolean ready = gaugeValue >= bar;
        float h = btnH * 0.66f, pad = h * 0.42f, big = h * 0.6f, small = h * 0.42f;
        String label = "Elin", value = Integer.toString(gaugeValue), of = " / " + bar;
        text.setTextAlign(Paint.Align.LEFT);
        text.setTextSize(small);
        float lw = text.measureText(label) + h * 0.22f, ow = text.measureText(of);
        text.setTextSize(big);
        float vw = Math.max(text.measureText(value), text.measureText("000")); // the width stays while the number changes
        gauge.set(rack.left, statusY - h / 2, rack.left + pad * 2 + lw + vw + ow, statusY + h / 2);
        float rad = h * 0.3f, base = gauge.top + h * 0.62f;
        fill.setColor(ready ? 0xE61F7A4D : Look.karma ? 0xB3000000 : 0x66000000);
        plate(c, gauge, rad, fill);
        float x = gauge.left + pad;
        text.setTextSize(small);
        text.setColor(0xCCFFFFFF);
        c.drawText(label, x, base, text);
        c.drawText(of, x + lw + vw, base, text);
        text.setTextSize(big);
        text.setColor(ready ? 0xFFFFFFFF : TileArt.GOLD);
        c.drawText(value, x + lw + vw - text.measureText(value), base, text);
        // how far it is to the opening
        float th2 = h * 0.09f, y = gauge.bottom - h * 0.2f, full = gauge.width() - pad * 2;
        fill.setColor(0x33FFFFFF);
        tmp.set(x, y, x + full, y + th2);
        c.drawRoundRect(tmp, th2, th2, fill);
        if (gaugeValue > 0) {
            fill.setColor(ready ? 0xFFFFFFFF : TileArt.GOLD);
            tmp.right = x + full * Math.min(1f, gaugeValue / (float) bar);
            c.drawRoundRect(tmp, th2, th2, fill);
        }
    }

    // ------------------------------------------------------------------ the lesson

    private final RectF coach = new RectF();
    private String coachText;
    private android.text.StaticLayout coachLines;

    /** Card above the rack: which step this is, what to do and why. */
    private void drawCoach(Canvas c) {
        String title = lesson.title(), about = lesson.text();
        if (about.isEmpty()) return;
        fill.setColor(0xF2FFF3DC);
        float rad = coach.height() * 0.2f;
        plate(c, coach, rad, fill);
        float r = coach.height() * 0.24f, x = coach.left + coach.height() * 0.42f;
        fill.setColor(0xFF1F6F5C);
        c.drawCircle(x, coach.centerY() - r * 0.3f, r, fill);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(r * 1.1f);
        text.setColor(0xFFFFFFFF);
        c.drawText(Integer.toString(lesson.number()), x, coach.centerY() + r * 0.1f, text);
        text.setTextSize(r * 0.62f);
        text.setColor(0xFF6B5A3C);
        c.drawText(lesson.number() + " / " + Lesson.COUNT, x, coach.centerY() + r * 1.45f, text);
        float left = coach.left + coach.height() * 0.84f, size = coach.height() * 0.2f;
        text.setTextAlign(Paint.Align.LEFT);
        text.setTextSize(size * 1.12f);
        text.setColor(0xFF2A1B08);
        c.drawText(title, left, coach.top + size * 1.4f, text);
        int width = (int) (coach.right - left - size * 0.6f);
        if (!about.equals(coachText) || coachLines.getWidth() != width) {
            coachText = about;
            android.text.TextPaint p = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(0xFF4A3A20);
            // two lines at most: smaller when it would need more
            for (float s = size * 1.14f; ; s *= 0.95f) {
                p.setTextSize(s);
                coachLines = android.text.StaticLayout.Builder.obtain(about, 0, about.length(), p, width).build();
                if (coachLines.getLineCount() <= 2 || s < size * 0.5f) break;
            }
        }
        c.save();
        c.translate(left, coach.top + size * 1.75f);
        coachLines.draw(c);
        c.restore();
    }

    /** A finger showing the move: a ring where to tap, or a dot gliding from the tile to its place. */
    private void drawGuide(Canvas c, long now) {
        if (dealing() || dragging || !flies.isEmpty() || g.turn != 0) return;
        RectF from = null, to = null;
        Tile t = lesson.tile();
        if (t != null) {
            int s = g.players[0].slotOf(t);
            if (s < 0) return;
            from = slots[s];
            int m = lesson.meld();
            to = m < 0 ? piles[0] : m < meldBoxes.size() ? meldBoxes.get(m) : null;
            if (to == null) return;
            float pulse = (float) (0.5 + 0.5 * Math.sin(now / 260.0));
            glow(c, from, pulse);
            if (m >= 0) glow(c, to, pulse);
        } else if (lesson.step == Lesson.Step.SORT) from = runBtn;
        else if (lesson.step == Lesson.Step.DRAW || lesson.step == Lesson.Step.DRAW_AGAIN) from = stockRect;
        else for (Btn b : buttons) if (b.primary) from = b.r;
        if (from == null) return;
        float k = now % 1700 / 1700f, r = tw * 0.3f;
        if (to == null) {
            float e = ease.getInterpolation(k);
            stroke.setColor(TileArt.withAlpha(0xFFFFFFFF, 0.9f * (1 - k)));
            stroke.setStrokeWidth(dp * 3);
            c.drawCircle(from.centerX(), from.centerY(), r * (0.6f + 1.5f * e), stroke);
            fill.setColor(0xB3FFFFFF);
            c.drawCircle(from.centerX(), from.centerY(), r * 0.6f, fill);
            return;
        }
        float e = Math.min(1f, Math.max(0f, (k - 0.12f) / 0.62f));
        e = e * e * (3 - 2 * e);
        float a = k > 0.85f ? (1 - k) / 0.15f : Math.min(1f, k / 0.1f);
        for (int i = 6; i >= 0; i--) {
            float q = Math.max(0f, e - i * 0.05f), x = from.centerX() + (to.centerX() - from.centerX()) * q, y = from.centerY() + (to.centerY() - from.centerY()) * q;
            fill.setColor(TileArt.withAlpha(0xFFFFFFFF, a * (i == 0 ? 0.85f : 0.2f - i * 0.025f)));
            c.drawCircle(x, y, r * (1 - i * 0.08f), fill);
        }
        stroke.setColor(TileArt.withAlpha(0xFF1F6F5C, a));
        stroke.setStrokeWidth(dp * 2);
        c.drawCircle(from.centerX() + (to.centerX() - from.centerX()) * e, from.centerY() + (to.centerY() - from.centerY()) * e, r, stroke);
    }

    private void drawStatus(Canvas c, long now) {
        if (now < shuffleEnd) return; // the tiles are stirred right there
        if (lesson != null && !dealing()) { drawCoach(c); if (now >= noteUntil) return; }
        if (now < noteUntil) {
            float a = Math.min(1f, (noteUntil - now) / 250f), t = (now - noteStart) / 1000f;
            float statusY = lesson == null ? this.statusY : coach.top - btnH * 0.45f; // not over the coach's card
            float shake = t < 0.36f ? (float) Math.sin(t * 52) * dp * 6 * (1 - t / 0.36f) : 0;
            text.setTextAlign(Paint.Align.CENTER);
            fitText(note, W * 0.84f, btnH * 0.38f);
            float w = text.measureText(note) + btnH * 1.7f, h = btnH * 0.74f, x = W / 2 + shake;
            tmp.set(x - w / 2, statusY - h / 2, x + w / 2, statusY + h / 2);
            fill.setColor(TileArt.withAlpha(0xFFFFF3DC, a));
            plate(c, tmp, h / 2, fill);
            text.setColor(TileArt.withAlpha(0xFF2A1B08, a));
            c.drawText(note, x + btnH * 0.3f, statusY + text.getTextSize() * 0.35f, text);
            float r = h * 0.3f, ix = tmp.left + h * 0.52f;
            fill.setColor(TileArt.withAlpha(0xFFD0514A, a));
            c.drawCircle(ix, statusY, r, fill);
            text.setTextSize(r * 1.5f);
            text.setColor(TileArt.withAlpha(0xFFFFFFFF, a));
            c.drawText("!", ix, statusY + r * 0.54f, text);
            return;
        }
        String s = statusText();
        if (timing()) s += " · " + (turnLeft + 999) / 1000 + " sn";
        text.setTextAlign(Paint.Align.CENTER);
        float room = gauge.isEmpty() ? W * 0.9f : W - 2 * (gauge.right + btnH * 0.2f); // centred, clear of the gauge
        fitText(s, room - btnH * 0.8f, btnH * 0.36f);
        float w = text.measureText(s) + btnH * 0.8f, h = btnH * 0.62f;
        tmp.set(W / 2 - w / 2, statusY - h / 2, W / 2 + w / 2, statusY + h / 2);
        fill.setColor(Look.karma ? 0x99000000 : 0x4D000000);
        plate(c, tmp, h / 2, fill);
        text.setColor(g.turn == 0 ? 0xFFFFFFFF : 0xB3FFFFFF);
        c.drawText(s, W / 2, statusY + btnH * 0.13f, text);
    }

    private void drawRack(Canvas c, float pulse) {
        float rad = th * 0.16f;
        if (g.turn == 0 && !dealing() && (g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY)) {
            stroke.setColor(TileArt.withAlpha(TileArt.GOLD, 0.35f + 0.4f * pulse));
            stroke.setStrokeWidth(dp * 2.5f);
            c.drawRoundRect(rack, rad, rad, stroke);
        }
        if (timing()) {
            // time left, along the top edge of the rack
            float x0 = rack.left + rad, full = rack.width() - rad * 2, k = Math.max(0f, turnLeft / (float) turnLimit);
            fill.setColor(turnLeft <= 5000 ? 0xFFE5533D : TileArt.GOLD);
            tmp.set(x0, rack.top - dp * 2, x0 + full * k, rack.top + dp * 2);
            c.drawRoundRect(tmp, dp * 2, dp * 2, fill);
        }
        Player me = g.players[0];
        int hoverSlot = dragging && (src != Src.NONE) ? slotAt(curX, curY) : -1;
        if (hoverSlot >= 0) {
            fill.setColor(0x33FFFFFF);
            c.drawRoundRect(slots[hoverSlot], tw * 0.12f, tw * 0.12f, fill);
        }
        // 101: tiles that fit a meld on the table are marked (also a warning: discarding one costs 101)
        Set<Tile> islek = new HashSet<>(g.fittingTiles(0));
        List<RectF> marks = new ArrayList<>(), okeyMarks = new ArrayList<>(); // drawn last, so a neighbour does not cover the glow
        for (int i = 0; i < Player.SLOTS; i++) {
            Tile t = me.rack[i];
            if (t != null) slotSeen.put(t.id, i);
            if (t == null || hidden.contains(t.id)) continue;
            if (dragging && src == Src.RACK && i == dragSlot) continue;
            boolean sel = selected.contains(t);
            tmp.set(slots[i]);
            if (sel) tmp.offset(0, -th * 0.12f);
            boolean must = t == g.mustUse;
            if (g.jokers.isWild(t) && !must) drawOkey(c, tmp, t, sel);
            else art.face(c, tmp, t, g.jokers, must, sel, 1f);
            if (islek.contains(t) && !sel) (g.takesOkey(t) ? okeyMarks : marks).add(new RectF(tmp));
        }
        for (RectF m : marks) art.islekMark(c, m, pulse, false);
        for (RectF m : okeyMarks) art.islekMark(c, m, pulse, true);
    }

    private void drawFlies(Canvas c, long now) {
        for (int i = flies.size() - 1; i >= 0; i--) {
            Fly f = flies.get(i);
            float k = Math.min(1f, (now - f.start) / (float) f.dur);
            if (k < 0) { if (!f.wait) continue; k = 0; }
            RectF to = f.toTable ? tableRects.get(f.t.id) : null;
            if (to != null) { f.x1 = to.centerX(); f.y1 = to.centerY(); f.w1 = to.width(); }
            if (k >= 1f) { flies.remove(i); hidden.remove(f.t.id); continue; }
            float e = ease.getInterpolation(k);
            float x = f.x0 + (f.x1 - f.x0) * e, y = f.y0 + (f.y1 - f.y0) * e, w = f.w0 + (f.w1 - f.w0) * e;
            tmp.set(x - w / 2, y - w * 0.68f, x + w / 2, y + w * 0.68f);
            if (f.face) art.face(c, tmp, f.t, g.jokers, g.jokers.isWild(f.t), false, 1f);
            else art.back(c, tmp, 1f);
        }
    }

    private void drawBanner(Canvas c, long now) {
        if (banner == null || now > bannerUntil) return;
        float a = Math.min(1f, (bannerUntil - now) / 300f);
        text.setTextAlign(Paint.Align.CENTER);
        fitText(banner, W * 0.86f, btnH * 0.4f);
        float w = text.measureText(banner) + btnH, h = btnH * 0.8f;
        // between the top row (pile, indicator) and the melds
        float y = Math.min(H * 0.215f, meldArea.top - h * 0.55f);
        tmp.set(W / 2 - w / 2, y - h / 2, W / 2 + w / 2, y + h / 2);
        if (Look.karma) {
            fill.setColor(TileArt.withAlpha(0xFF000000, 0.7f * a));
            tmp.offset(dp * 4, dp * 4);
            plate(c, tmp, h / 2, fill);
            tmp.offset(-dp * 4, -dp * 4);
        }
        fill.setColor(TileArt.withAlpha(bannerColor, 0.92f * a));
        plate(c, tmp, h / 2, fill);
        text.setColor(TileArt.withAlpha(0xFFFFFFFF, a));
        c.drawText(banner, W / 2, y + btnH * 0.14f, text);
    }

    private void showBanner(String s, int color) { showBanner(s, color, 2200); }

    private void showBanner(String s, int color, long ms) {
        banner = s;
        bannerColor = color;
        bannerUntil = SystemClock.uptimeMillis() + ms;
        invalidate();
    }

    // ------------------------------------------------------------------ buttons

    private void layoutButtons() {
        buttons.clear();
        boolean live = g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY;
        if (!live || dealing()) return;
        Player me = g.players[0];
        if (lesson != null) { lessonButtons(); return; }
        if (hasOkey()) buttons.add(new Btn("Okeyi Çevir", false, this::flipOkey));
        if (myDraw() || myPlay()) buttons.add(new Btn("İpucu", false, this::hint));
        if (g.canShow(0)) buttons.add(new Btn("Göster", true, () -> act(g.showIndicator(0))));
        if (myPlay()) {
            if (g.classic()) {
                if (finishTile != null || selected.size() == 1) buttons.add(new Btn("Bitir", finishTile != null, this::finishClassic));
            } else {
                if (g.mustUse != null) buttons.add(new Btn("Geri Bırak", false, () -> act(g.returnDiscard(0))));
                if (!me.opened) {
                    buttons.add(new Btn(openValue >= 0 ? "Aç (" + openValue + ")" : "Aç", openValue >= g.pointsBar(0), this::openRuns));
                    buttons.add(new Btn("Çift Aç", pairsReady, this::openPairs));
                } else {
                    int fit = me.count() > 1 ? g.fittingTiles(0).size() : g.okeyTaker(0) != null ? 1 : 0;
                    if (fit > 0) buttons.add(new Btn("Hızlı İşle (" + fit + ")", true, this::quickAdd));
                    buttons.add(new Btn(selected.size() >= 2 ? "Seçileni Aç" : layLabel(), false, this::layMelds));
                }
            }
            if (selected.size() == 1) buttons.add(new Btn("At", false, () -> tryDiscard(selected.iterator().next())));
        }
        btnText = btnH * 0.38f;
        float pad = btnH * 0.9f, gap = btnH * 0.22f, total;
        float[] ws = new float[buttons.size()];
        for (int pass = 0; ; pass++) {
            text.setTextSize(btnText);
            total = -gap;
            for (int i = 0; i < buttons.size(); i++) { ws[i] = text.measureText(Look.key(buttons.get(i).label)) * (Look.karma ? 1.12f : 1f) + pad; total += ws[i] + gap; }
            // many buttons on a narrow screen: make them smaller rather than run off the edge
            if (total <= W * 0.97f || pass > 6) break;
            btnText *= 0.9f; pad *= 0.85f; gap *= 0.85f;
        }
        float x = W / 2 - total / 2, y = rack.top - btnH - margin * 0.5f;
        for (int i = 0; i < buttons.size(); i++) { buttons.get(i).r.set(x, y, x + ws[i], y + btnH); x += ws[i] + gap; }
        sortButtons();
    }

    /** The key that lays what the hand still has; somebody opened with pairs: pairs too. */
    private String layLabel() {
        return g.players[0].pairsOpened ? "Çift Koy" : g.pairsAllowed(0) ? "Per / Çift Aç" : "Per Aç";
    }

    /** In the lesson only the key that is needed stands beside the coach's card. */
    private void lessonButtons() {
        Btn b = null;
        if (lesson.step == Lesson.Step.OPEN) b = new Btn("Aç (" + openValue + ")", true, this::openRuns);
        if (lesson.step == Lesson.Step.LAY) b = new Btn("Per Aç", true, this::layMelds);
        btnText = btnH * 0.42f;
        text.setTextSize(btnText);
        float w = b == null ? 0 : text.measureText(Look.key(b.label)) + btnH * 1.2f, gap = b == null ? 0 : btnH * 0.35f, cw = Math.min(W * 0.62f, H * 1.25f);
        float x = W / 2 - (cw + gap + w) / 2, bottom = rack.top - margin * 0.6f;
        coach.set(x, statusY - btnH * 0.42f, x + cw, bottom);
        if (b != null) {
            b.r.set(coach.right + gap, coach.centerY() - btnH / 2, coach.right + gap + w, coach.centerY() + btnH / 2);
            buttons.add(b);
        }
        sortButtons();
    }

    private void sortButtons() {
        Btn runs = new Btn(RUNS, false, this::sortRuns), pairs = new Btn(PAIRS, false, this::sortPairs);
        runs.r.set(runBtn);
        pairs.r.set(pairBtn);
        buttons.add(runs);
        buttons.add(pairs);
    }

    private static final String RUNS = "Seri Diz", PAIRS = "Çift Diz";

    /** Wooden key right of the rack with small tiles showing what it does. */
    private void drawSortButton(Canvas c, Btn b, boolean down) {
        RectF r = b.r;
        float rad = r.height() * (Look.karma ? 0.05f : 0.2f), push = down ? r.height() * 0.03f : 0;
        fill.setColor(0x66000000);
        tmp.set(r.left, r.top + dp * 3, r.right, r.bottom + dp * 2);
        c.drawRoundRect(tmp, rad, rad, fill);
        tmp.set(r.left, r.top + push, r.right, r.bottom + push);
        c.save();
        c.translate(0, tmp.top);
        c.drawRoundRect(tmp.left, 0, tmp.right, tmp.height(), rad, rad, sideFill);
        c.restore();
        if (down) { fill.setColor(0x33000000); c.drawRoundRect(tmp, rad, rad, fill); }
        stroke.setColor(0x99F0C878);
        stroke.setStrokeWidth(dp * 1.2f);
        c.drawRoundRect(tmp, rad, rad, stroke);
        boolean runs = b.label.equals(RUNS);
        int n = runs ? 3 : 2;
        float h = r.height() * 0.48f, w = h / 1.36f, gap = w * 0.1f, x = r.centerX() - (n * w + (n - 1) * gap) / 2, y = r.top + r.height() * 0.09f + push;
        for (int i = 0; i < n; i++) {
            tmp.set(x, y, x + w, y + h);
            art.faceOf(c, tmp, runs ? 2 : 0, runs ? i + 1 : 7, false, false, 1f);
            x += w + gap;
        }
        text.setTextAlign(Paint.Align.CENTER);
        text.setColor(prefs.rack() == 1 ? 0xFF33200A : 0xFFFFF3DC); // dark on the light oak
        fitText(Look.key(b.label), r.width() * 0.88f, r.height() * 0.29f);
        c.drawText(Look.key(b.label), r.centerX(), r.bottom - r.height() * 0.12f + push, text);
    }

    private boolean hasOkey() { return okeys() > 0; }

    private int okeys() {
        int n = 0;
        for (Tile t : g.players[0].rack) if (t != null && g.jokers.isWild(t)) n++;
        return n;
    }

    /** The lesson always shows the okey. */
    private boolean okeyDown() { return lesson == null && prefs.okeyDown(); }

    /** Turns the okey on the rack over, like players do at a real table. */
    private void flipOkey() {
        if (lesson != null) return;
        prefs.okeyDown(!prefs.okeyDown());
        flipStart = SystemClock.uptimeMillis();
        sounds.rack(140);
        invalidate();
    }

    /** An okey on the rack: face up or turned over, squeezed sideways while it turns. */
    private void drawOkey(Canvas c, RectF r, Tile t, boolean sel) {
        float k = Math.min(1f, (SystemClock.uptimeMillis() - flipStart) / 280f);
        boolean down = okeyDown() == (k >= 0.5f);
        c.save();
        if (k < 1f) {
            c.scale(Math.max(0.04f, (float) Math.abs(Math.cos(Math.PI * k))), 1f, r.centerX(), r.centerY());
            postInvalidateOnAnimation();
        }
        if (down) art.turned(c, r, sel);
        else art.face(c, r, t, g.jokers, true, sel, 1f);
        c.restore();
    }

    private void drawButton(Canvas c, Btn b) {
        boolean down = pressed != null && pressed.label.equals(b.label);
        if (b.label.equals(RUNS) || b.label.equals(PAIRS)) { drawSortButton(c, b, down); return; }
        if (Look.karma) { drawKarmaButton(c, b, down); return; }
        if (b.primary) {
            fill.setColor(0x4D000000);
            tmp.set(b.r.left, b.r.top + dp * 2, b.r.right, b.r.bottom + dp * 2);
            c.drawRoundRect(tmp, btnH / 2, btnH / 2, fill);
        }
        c.save();
        c.translate(0, b.r.top - (rack.top - btnH - margin * 0.5f)); // the shading was made for the usual row
        c.drawRoundRect(b.r.left, rack.top - btnH - margin * 0.5f, b.r.right, rack.top - margin * 0.5f, btnH / 2, btnH / 2, b.primary ? goldFill : glassFill);
        c.restore();
        if (down) { fill.setColor(b.primary ? 0x33000000 : 0x33FFFFFF); c.drawRoundRect(b.r, btnH / 2, btnH / 2, fill); }
        if (!b.primary) {
            stroke.setColor(0x40FFFFFF);
            stroke.setStrokeWidth(dp);
            c.drawRoundRect(b.r, btnH / 2, btnH / 2, stroke);
        }
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(btnText);
        text.setColor(b.primary ? 0xFF1C1408 : 0xFFFFFFFF);
        c.drawText(b.label, b.r.centerX(), b.r.centerY() + btnH * 0.13f, text);
    }

    /** A dark plate; what matters most is gold with a red one under it, and lights up when pressed. */
    private void drawKarmaButton(Canvas c, Btn b, boolean down) {
        if (b.primary) {
            tmp.set(b.r);
            tmp.offset(dp * 4, dp * 4);
            fill.setColor(Look.RED);
            plate(c, tmp, 0, fill);
        }
        if (b.primary && !down) {
            c.save();
            c.translate(0, b.r.top - (rack.top - btnH - margin * 0.5f)); // the shading was made for the usual row
            tmp.set(b.r.left, rack.top - btnH - margin * 0.5f, b.r.right, rack.top - margin * 0.5f);
            plate(c, tmp, 0, goldFill);
            c.restore();
        } else {
            fill.setColor(down ? b.primary ? Look.CREAM : 0xFFF2C063 : 0xCC04110F);
            plate(c, b.r, 0, fill);
        }
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(btnText * 1.12f);
        text.setColor(b.primary || down ? Look.INK : 0xFFFFFFFF);
        c.drawText(Look.key(b.label), b.r.centerX(), b.r.centerY() + btnText * 0.4f, text);
    }

    // ------------------------------------------------------------------ actions

    private void act(String err) {
        if (err != null) note(err);
        else selected.clear(); // the sound comes with the game event
        refresh();
    }

    private void sortRuns() {
        if (!may(Lesson.Act.SORT, null)) return;
        arrangeRuns();
        if (lesson != null) lesson.sorted();
    }

    private void sortPairs() { if (may(Lesson.Act.OTHER, null)) arrangePairs(); }

    private void arrangeRuns() {
        Player me = g.players[0];
        List<Tile> h = me.hand();
        List<List<Tile>> groups = new ArrayList<>();
        List<Tile> pool = new ArrayList<>(h);
        if (!g.classic()) {
            // 101: the sets/runs worth the most points first (what "Aç" would lay), or all that can be laid now
            List<List<Tile>> best = g.pairsAllowed(0) && !me.pairsOpened ? g.moreMelds(0) : Solver.realize(Solver.solve(h, g.jokers, false, Solver.Goal.VALUE, null).groups, h, g.jokers, null);
            for (List<Tile> x : best) { groups.add(x); pool.removeAll(x); }
        }
        Solver.Result r = Solver.solve(pool, g.jokers, g.classic(), Solver.Goal.BOT, null);
        // full sets/runs first, then two-tile starts
        for (int pass = 0; pass < 2; pass++)
            for (Solver.Group gr : r.groups) {
                if ((gr.kind == Solver.PART) != (pass == 1)) continue;
                List<Tile> one = new ArrayList<>();
                for (int k = 0; k < gr.size(); k++)
                    for (Tile t : pool)
                        if (gr.wild[k] ? g.jokers.isWild(t) : (!g.jokers.isWild(t) && g.jokers.idx(t) == gr.rep[k])) { one.add(t); pool.remove(t); break; }
                groups.add(one);
            }
        Solver.sortPlain(pool, g.jokers);
        me.arrange(groups, pool);
        slideRack();
        sounds.sort();
        invalidate();
    }

    private void arrangePairs() {
        Player me = g.players[0];
        List<Tile> h = me.hand();
        List<List<Tile>> pairs = Solver.pairGroups(h, g.jokers);
        List<Tile> rest = new ArrayList<>(h);
        for (List<Tile> p : pairs) rest.removeAll(p);
        Solver.sortPlain(rest, g.jokers);
        me.arrange(pairs, rest);
        slideRack();
        sounds.sort();
        invalidate();
    }

    private void finishClassic() {
        Tile t = selected.size() == 1 ? selected.iterator().next() : finishTile;
        if (t == null) return;
        if (finishTile != null && selected.size() == 1 && g.finishClassic(0, t) != null) t = finishTile;
        act(g.finishClassic(0, t));
    }

    private void openRuns() {
        List<List<Tile>> o = g.bestOpening(0);
        if (o == null) {
            note(g.mustUse != null
                    ? "Aldığın taşla birlikte 101'e ulaşan bir açılış yok. Geri bırakabilirsin."
                    : "Açmak için perlerin toplamı en az " + g.pointsBar(0) + " olmalı (şu an " + Math.max(openValue, 0) + ").");
            return;
        }
        int total = 0;
        for (List<Tile> x : o) { Meld m = Meld.build(x, g.jokers, false, 0, false); if (m != null) total += m.value(); }
        final List<List<Tile>> fo = o;
        if (lesson != null) { act(g.open(0, fo)); return; }
        host.confirm(o.size() + " per ile " + total + " puan açılacak. Açılsın mı?", "Aç", () -> act(g.open(0, fo)));
    }

    private void openPairs() {
        List<List<Tile>> o = g.bestPairs(0);
        if (o == null) { note("Çiftten açmak için en az " + g.pairsBar(0) + " çift gerekli (" + Solver.pairCount(g.players[0].hand(), g.jokers) + " var)."); return; }
        final List<List<Tile>> fo = o;
        host.confirm(o.size() + " çiftle açılacak. Çiftten açanın cezaları iki kat yazılır ve sonra yalnız çift koyabilir. Açılsın mı?",
                "Çift Aç", () -> act(g.openPairs(0, fo)));
    }

    private void quickAdd() {
        int[] pen = new int[4];
        for (int q = 0; q < 4; q++) pen[q] = g.players[q].handPenalty;
        int had = okeys(), n = g.quickAdd(0);
        if (n < 0) { note("Şu an işleyemezsin."); return; }
        if (n == 0) { note("İşlenecek taş yok."); return; }
        String s = n + " taş işlendi" + (okeys() > had ? ", okeyi aldın!" : "");
        for (int q = 1; q < 4; q++) if (g.players[q].handPenalty > pen[q]) s += " " + g.players[q].name + ": +" + (g.players[q].handPenalty - pen[q]) + " ceza";
        showBanner(s, 0xFF2E7D6A);
        act(null);
    }

    /** İpucu: asks a strong bot what it would do and says it (a tile to discard gets selected). */
    private void hint() {
        sounds.click();
        final int color = 0xFF2E5F7D;
        if (myDraw()) {
            Tile d = g.takeable(0);
            boolean take = hintBot.suggestTake(g, 0);
            showBanner(take ? "İpucu: soldaki " + tileName(d) + " taşını al" : "İpucu: desteden taş çek", color, 3500);
            return;
        }
        if (!myPlay()) return;
        Player me = g.players[0];
        String s = null;
        Tile pick = null;
        if (g.classic()) {
            if (finishTile != null) { pick = finishTile; s = "elin bitiyor! " + tileName(pick) + " taşını Bitir alanına sürükle"; }
        } else if (g.mustUse != null) {
            if (me.opened) s = "aldığın taşı bir pere işle ya da " + layLabel() + " tuşuna bas";
            else if (g.bestOpening(0) != null) s = "aldığın taşla açabilirsin: Aç'a bas";
            else if (g.bestPairs(0) != null) s = "aldığın taşla çiftten açabilirsin: Çift Aç'a bas";
            else s = "aldığın taşla açamıyorsun: Geri Bırak'a bas";
        } else if (!me.opened) {
            if (openValue >= g.pointsBar(0)) s = "açabilirsin: Aç'a bas (" + openValue + " puan)";
            else if (Solver.pairCount(me.hand(), g.jokers) > g.pairsBar(0)) s = "çiftten açabilirsin: Çift Aç'a bas";
        } else if (g.okeyTaker(0) != null) s = tileName(g.okeyTaker(0)) + " taşını perdeki okeyin yerine koy, okey senin olsun";
        else if (me.count() > 1 && !g.fittingTiles(0).isEmpty()) s = "işlenecek taşların var: Hızlı İşle'ye bas";
        else if (me.count() > 2 && !g.moreMelds(0).isEmpty()) s = (g.moreMelds(0).get(0).size() == 2 ? "elindeki çifti" : "elindeki peri") + " yere koyabilirsin: " + layLabel() + " tuşuna bas";
        if (s == null) {
            pick = hintBot.suggestDiscard(g, 0);
            if (pick == null) return;
            s = tileName(pick) + " taşını at (seçtim: At'a bas ya da iki kez dokun)";
        }
        if (pick != null) { selected.clear(); selected.add(pick); }
        showBanner("İpucu: " + s, color, 3500);
    }

    private String tileName(Tile t) {
        if (t == null) return "";
        if (g.jokers.isWild(t)) return "okey";
        if (t.fake) return "sahte okey";
        return Tile.COLOR_NAMES[t.color].toLowerCase(new java.util.Locale("tr")) + " " + t.num;
    }

    private void layMelds() {
        if (selected.size() >= 2) { act(g.layMeld(0, new ArrayList<>(selected))); return; }
        List<List<Tile>> more = g.moreMelds(0);
        if (more.isEmpty()) { note(g.players[0].pairsOpened ? "Elinde koyabileceğin çift yok." : "Elinde açılacak per " + (g.pairsAllowed(0) ? "ya da çift " : "") + "yok. Taşları seçip ya da perlere sürükleyerek işleyebilirsin."); return; }
        String err = null;
        for (List<Tile> m : more) { String e = g.layMeld(0, m); if (e != null) err = e; }
        act(err);
    }

    private void tryDiscard(Tile t) {
        if (!may(Lesson.Act.DISCARD, t)) return;
        String pen = g.discardPenalty(0, t);
        if (pen != null) { host.confirm(pen + " Yine de atılsın mı?", "At", () -> doDiscard(t)); return; }
        doDiscard(t);
    }

    private void doDiscard(Tile t) {
        String e = g.discard(0, t);
        if (e != null) { note(e); refresh(); return; }
        selected.clear();
        refresh();
    }

    /** Recompute hints and let the computer players move if it is their turn. */
    private void refresh() {
        finishTile = null;
        openValue = -1;
        pairsReady = false;
        if (myPlay()) {
            if (g.classic()) finishTile = g.finishingTile(0);
            else if (!g.players[0].opened) {
                openValue = g.bestOpeningValue(0);
                pairsReady = Solver.pairCount(g.players[0].hand(), g.jokers) >= g.pairsBar(0);
            }
        } else if (!g.classic() && g.turn == 0 && !g.players[0].opened && g.phase == Game.Phase.DRAW) {
            openValue = g.bestOpeningValue(0);
        }
        selected.removeIf(t -> !g.players[0].has(t));
        pump();
        invalidate();
    }

    private boolean timing() { return turnLimit > 0 && lesson == null && !autoplay && !dealing() && (myDraw() || myPlay()); }

    private final Runnable clock = new Runnable() {
        @Override public void run() {
            long now = SystemClock.uptimeMillis(), passed = now - lastTick;
            lastTick = now;
            if (timing()) {
                int turn = g.handNo * 1000 + g.turnCount;
                if (turn != timedTurn) { timedTurn = turn; turnLeft = turnLimit; }
                else if (hasWindowFocus() && !paused) {
                    long before = turnLeft;
                    turnLeft -= Math.min(passed, 500);
                    if (turnLeft <= 5000 && turnLeft > 0 && before / 1000 != turnLeft / 1000) { haptic(); sounds.tick(); }
                    if (turnLeft <= 0) timeUp();
                }
            }
            handler.postDelayed(this, 200);
        }
    };

    /** Out of time: draws if needed and discards what the hint would. */
    private void timeUp() {
        dragging = false; src = Src.NONE; dragTile = null; pressed = null;
        if (g.mustUse != null) g.returnDiscard(0);
        if (myDraw()) g.drawStock(0, -1);
        if (myPlay()) {
            Tile t = hintBot.suggestDiscard(g, 0);
            if (t != null) g.discard(0, t);
        }
        selected.clear();
        showBanner("Süre doldu, taş senin yerine atıldı", 0xFFB23A3A);
        refresh();
    }

    private final Runnable botStep = new Runnable() {
        @Override public void run() {
            if (paused || g.phase != Game.Phase.DRAW && g.phase != Game.Phase.PLAY) return;
            int p = g.turn;
            // demo "101el": hand over to the human as soon as seat 0 has opened
            if (p == 0 && autoplay && handOverWhenOpened && g.players[0].opened && g.phase == Game.Phase.PLAY) {
                autoplay = false;
                refresh();
                return;
            }
            if (p == 0 && !autoplay) return;
            if (lesson != null) lesson.rivalStep();
            else if (g.phase == Game.Phase.DRAW) bots[p].draw(g, p);
            else bots[p].play(g, p);
            refresh();
        }
    };

    private void pump() {
        handler.removeCallbacks(botStep);
        if (!paused && (g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY) && (g.turn != 0 || autoplay))
            handler.postDelayed(botStep, Math.max(0, dealUntil - SystemClock.uptimeMillis()) + (autoplay ? 120 : g.phase == Game.Phase.DRAW ? 600 : 750));
    }

    /** Test mode (adb: am start ... --es demo classic|101): a bot plays seat 0 too, quickly. */
    void setAutoplay(boolean on, boolean untilOpened) {
        autoplay = on;
        handOverWhenOpened = untilOpened;
        if (on) bots[0] = new Bot(2, 99);
        pump();
    }

    /** Test mode (--es demo 101okey): plays unseen up to a turn where seat 0 can take an okey off the table. */
    void skipToOkey() {
        g.setListener(null);
        bots[0] = new Bot(2, 99);
        for (int i = 0; i < 4000 && g.phase != Game.Phase.GAME_OVER; i++) {
            int p = g.turn;
            if (g.phase == Game.Phase.HAND_OVER) g.nextHand();
            else if (g.phase == Game.Phase.DRAW) bots[p].draw(g, p);
            else if (p == 0 && g.players[0].opened && g.mustUse == null && g.okeyTaker(0) != null) break;
            else bots[p].play(g, p);
        }
        g.setListener(this);
        seeTable();
        refresh();
    }

    private boolean autoplay, handOverWhenOpened;
    private static final java.util.Locale TR = new java.util.Locale("tr");

    /** Tiles are stirred and dealt; at the start of a game the rivals say what they are like. */
    private void dealShown() {
        selected.clear();
        flies.clear();
        hidden.clear();
        tableSeen.clear();
        slotSeen.clear();
        sparks.clear();
        shuffleStart = SystemClock.uptimeMillis();
        shuffleEnd = autoplay ? shuffleStart : shuffleStart + SHUFFLE;
        if (!autoplay) sounds.shuffle();
        long t0 = shuffleEnd + 60;
        int k = 0;
        for (int i = 0; i < Player.SLOTS; i++) {
            Tile t = g.players[0].rack[i];
            if (t == null) continue;
            fly(t, true, stockRect.centerX(), stockRect.centerY(), ptw, slots[i].centerX(), slots[i].centerY(), tw, t0 + k * 28L, 320);
            // everybody gets tiles in turn
            for (int p = 1; p < 4 && k < 14; p++) {
                Tile o = g.players[p].hand().get(k);
                fly(o, false, stockRect.centerX(), stockRect.centerY(), ptw, seatX[p], seatY[p], ptw * 0.5f, t0 + k * 28L + p * 7L, 300);
            }
            k++;
        }
        dealUntil = autoplay ? shuffleStart : t0 + k * 28L + 320;
        if (!autoplay) sounds.deal(k / 2, t0 + 290 - shuffleStart, 56);
        if (!autoplay && g.handNo == 1) sounds.start(dealUntil - shuffleStart + 80);
        for (int i = 0; i < Player.SLOTS && !autoplay; i++) {
            Tile t = g.players[0].rack[i];
            if (t != null && g.jokers.isWild(t)) burst(slots[i].centerX(), slots[i].centerY(), dealUntil - shuffleStart);
        }
        if (g.handNo == 1 && !autoplay && lesson == null)
            for (int p = 1; p < 4; p++) {
                final int seat = p;
                handler.postDelayed(() -> { say(seat, style(seat).greeting); invalidate(); }, dealUntil - shuffleStart + p * 350L);
            }
    }

    private Rivals.Style style(int seat) { return Rivals.styleOf(g.players[seat].name).in(g.mode); }

    // ------------------------------------------------------------------ game events → animation

    @Override public void onEvent(Game.Event e) {
        if (lesson != null) lesson.onEvent(e);
        switch (e.type) {
            case DEAL:
                dealShown();
                break;
            case DRAW_STOCK:
            case TAKE_DISCARD: {
                boolean stock = e.type == Game.EvType.DRAW_STOCK;
                RectF from = stock ? stockRect : piles[Game.prev(e.player)];
                if (e.player == 0) {
                    int s = g.players[0].slotOf(e.tile);
                    if (s >= 0) {
                        if (suppressFly) settle(e.tile);
                        else fly(e.tile, true, from.centerX(), from.centerY(), ptw, slots[s].centerX(), slots[s].centerY(), tw, 0, 300);
                        if (g.jokers.isWild(e.tile)) burst(slots[s].centerX(), slots[s].centerY(), suppressFly ? 120 : 260);
                    }
                } else fly(e.tile, !stock, from.centerX(), from.centerY(), ptw, seatX[e.player], seatY[e.player], ptw * 0.6f, 0, 380);
                if (e.player == 0) sounds.rack(suppressFly ? 0 : 270); else sounds.take(330, pan(e.player));
                break;
            }
            case DISCARD: {
                RectF to = piles[e.player];
                if (e.player != 0) fly(e.tile, true, seatX[e.player], seatY[e.player], ptw * 0.6f, to.centerX(), to.centerY(), ptw, 0, 380);
                else if (suppressFly) fly(e.tile, true, heldX(), heldY(), tw * 1.1f, to.centerX(), to.centerY(), ptw, 0, 150);
                else {
                    Integer s = slotSeen.get(e.tile.id);
                    fly(e.tile, true, s == null ? rack.centerX() : slots[s].centerX(), s == null ? rack.top : slots[s].centerY(), tw, to.centerX(), to.centerY(), ptw, 0, 260);
                }
                // heard when the tile lands
                sounds.table(e.player != 0 ? 340 : suppressFly ? 110 : 220, e.player == 0 ? 0.3f : pan(e.player));
                break;
            }
            case SHOW:
                showBanner(e.text, 0xFF2E7D6A);
                sounds.slam(0);
                break;
            case OPEN:
                showBanner(e.text, TileArt.seatColor(e.player) == TileArt.GOLD ? 0xFFB07F22 : 0xFF2E5F7D);
                if (e.player == 0) {
                    sounds.opened(420);
                    if (g.partners) say(2, "Aferin ortak!", "Güzel açtın!");
                    else say(1 + rnd.nextInt(3), "Vay, erken açtın!", "Eline sağlık");
                } else say(e.player, "Açtım!", "Hadi bakalım", "Sıra sizde");
                break;
            case TAKE_OKEY: {
                tableSeen.remove(e.tile.id);
                RectF from = e.meld < meldTiles.size() && e.pos < meldTiles.get(e.meld).size() ? meldTiles.get(e.meld).get(e.pos) : stockRect;
                if (e.player == 0) {
                    int s = g.players[0].slotOf(e.tile);
                    if (s >= 0) fly(e.tile, true, from.centerX(), from.centerY(), from.width(), slots[s].centerX(), slots[s].centerY(), tw, 0, 450);
                    if (s >= 0) burst(slots[s].centerX(), slots[s].centerY(), 400);
                    showBanner("Yerdeki okeyi aldın!", 0xFFB07F22);
                    say(g.partners ? 2 : 1 + rnd.nextInt(3), g.partners ? "Süpersin ortak!" : "Okeyi kaptın!");
                } else {
                    fly(e.tile, true, from.centerX(), from.centerY(), from.width(), seatX[e.player], seatY[e.player], ptw * 0.6f, 0, 550);
                    burst(seatX[e.player], seatY[e.player], 480);
                    showBanner(e.text, 0xFF2E5F7D);
                    say(e.player, "Okey benim!", "Bunu alayım");
                }
                if (e.player == 0) { sounds.rack(420); sounds.bonus(520); } else sounds.take(500, pan(e.player));
                break;
            }
            case RETURN_DISCARD:
                sounds.table(0, -0.4f);
                break;
            default:
                break;
        }
        if (e.type == Game.EvType.OPEN || e.type == Game.EvType.MELD || e.type == Game.EvType.ADD || e.type == Game.EvType.TAKE_OKEY) {
            // a tile still flying to a seat may already be on the table: show it there at once
            Set<Integer> onTable = new HashSet<>();
            for (Meld m : g.table) for (Tile t : m.tiles) onTable.add(t.id);
            for (int i = flies.size() - 1; i >= 0; i--)
                if (!flies.get(i).toTable && onTable.contains(flies.get(i).t.id)) { hidden.remove(flies.get(i).t.id); flies.remove(i); }
            flyToTable(e.player);
            // what is left after opening closes up
            if (e.type == Game.EvType.OPEN && e.player == 0) { if (g.players[0].pairsOpened) arrangePairs(); else arrangeRuns(); }
        }
        switch (e.type) {
            case PENALTY:
                showBanner(e.text, 0xFFB23A3A);
                if (e.player == 0) sounds.penalty(200);
                if (e.player != 0) say(e.player, "Eyvah!", "Hay aksi!");
                else if (e.text.toLowerCase(TR).contains("okeyini kaptırdı")) break; // the taker already speaks
                else if (e.text.toLowerCase(TR).contains("okey")) say(g.partners ? 2 : 1, g.partners ? "Ortak, okey attın!" : "Okey attın ha!");
                else say(g.partners ? 2 : 1, g.partners ? "Ortak, o işlekti!" : "O taş işlekti!");
                break;
            case HAND_END: {
                if (e.player >= 0) sounds.slam(e.player == 0 && suppressFly ? 0 : 300);
                final Game.HandResult r = g.last;
                // the last hand is followed by the sound of the whole game, on the result card
                if (!r.gameOver && r.winner >= 0) sounds.hand(r.winner == 0 || g.partners && r.winner == 2, 480);
                if (r.winner > 0) say(r.winner, r.okey ? "Okeyle bitirdim!" : "Bitti!", r.okey ? "Okey de benden!" : "Bu el benim!");
                else if (r.winner == 0) {
                    if (g.partners) say(2, "İşte bu ortak!", "Harikasın!");
                    else say(1 + rnd.nextInt(3), "Helal olsun!", "Şanslısın!", "Tebrikler");
                }
                host.onHandOver(r);
                handler.postDelayed(() -> host.onHandEnd(r), r.winner >= 0 && prefs.chatter() ? 1900 : 1100);
                break;
            }
            default:
                break;
        }
        invalidate();
    }

    private void fly(Tile t, boolean face, float x0, float y0, float w0, float x1, float y1, float w1, long start, long dur) {
        Fly f = new Fly();
        f.t = t; f.face = face;
        f.x0 = x0; f.y0 = y0; f.w0 = w0; f.x1 = x1; f.y1 = y1; f.w1 = w1;
        f.start = start > 0 ? start : SystemClock.uptimeMillis();
        f.dur = dur;
        flies.add(f);
        hidden.add(t.id);
    }

    // ------------------------------------------------------------------ touch

    private int slotAt(float x, float y) {
        if (!tmp2Contains(rack, x, y, th * 0.4f)) return -1;
        int col = (int) Math.floor((x - slots[0].left) / tw);
        col = Math.max(0, Math.min(Player.COLS - 1, col));
        int row = y < (slots[0].bottom + slots[Player.COLS].top) / 2 ? 0 : 1;
        return row * Player.COLS + col;
    }

    private static boolean tmp2Contains(RectF r, float x, float y, float pad) {
        return x >= r.left - pad && x <= r.right + pad && y >= r.top - pad && y <= r.bottom + pad;
    }

    private void haptic() {
        if (prefs.haptics()) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent ev) {
        float x = ev.getX(), y = ev.getY();
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                downX = curX = x; downY = curY = y;
                dragging = false;
                src = Src.NONE;
                pressed = null;
                for (Btn b : buttons) if (b.r.contains(x, y)) { pressed = b; invalidate(); return true; }
                if (menuBtn.contains(x, y) || scoreBtn.contains(x, y)) return true;
                if (g.phase != Game.Phase.DRAW && g.phase != Game.Phase.PLAY || dealing()) return true;
                Player me = g.players[0];
                for (int i = Player.SLOTS - 1; i >= 0; i--) {
                    Tile t = me.rack[i];
                    if (t == null) continue;
                    tmp.set(slots[i]);
                    if (selected.contains(t)) tmp.offset(0, -th * 0.12f);
                    if (tmp.contains(x, y)) {
                        src = Src.RACK; dragSlot = i; dragTile = t;
                        grabDX = x - tmp.left; grabDY = y - tmp.top;
                        return true;
                    }
                }
                if (myDraw()) {
                    if (padded(stockRect, x, y) && !g.stock.isEmpty()) { src = Src.STOCK; dragTile = g.stock.get(g.stock.size() - 1); }
                    else if (padded(piles[3], x, y) && g.takeable(0) != null) { src = Src.DISCARD; dragTile = g.takeable(0); }
                    grabDX = tw / 2; grabDY = th / 2;
                }
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                tiltTo = Math.max(-14f, Math.min(14f, tiltTo + (x - curX) / dp * 0.7f));
                curX = x; curY = y;
                if (src != Src.NONE && !dragging && Math.hypot(x - downX, y - downY) > dp * 8) {
                    dragging = true;
                    tilt = tiltTo = 0;
                    liftStart = SystemClock.uptimeMillis();
                    haptic();
                }
                if (dragging) invalidate();
                return true;
            }
            case MotionEvent.ACTION_UP: {
                curX = x; curY = y;
                if (pressed != null) {
                    Btn b = pressed;
                    pressed = null;
                    if (b.r.contains(x, y)) { haptic(); b.act.run(); }
                    invalidate();
                    return true;
                }
                if (menuBtn.contains(x, y) && menuBtn.contains(downX, downY)) { sounds.click(); host.onMenu(); return true; }
                if (scoreBtn.contains(x, y) && scoreBtn.contains(downX, downY)) { sounds.click(); host.onHandEnd(null); return true; }
                if (dragging) drop(x, y);
                else tap();
                dragging = false;
                src = Src.NONE;
                dragTile = null;
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                dragging = false; src = Src.NONE; dragTile = null; pressed = null;
                invalidate();
                return true;
        }
        return super.onTouchEvent(ev);
    }

    private boolean padded(RectF r, float x, float y) { return tmp2Contains(r, x, y, dp * 10); }

    private void tap() {
        Player me = g.players[0];
        switch (src) {
            case STOCK: if (may(Lesson.Act.DRAW, null)) act(g.drawStock(0, -1)); return;
            case DISCARD: if (may(Lesson.Act.TAKE, null)) act(g.takeDiscard(0, -1)); return;
            case RACK: {
                Tile t = dragTile;
                long now = SystemClock.uptimeMillis();
                if (t == lastTapTile && now - lastTapTime < 320 && g.jokers.isWild(t)) {
                    lastTapTile = null;
                    selected.remove(t);
                    flipOkey();
                    return;
                }
                if (t == lastTapTile && now - lastTapTime < 320 && myPlay()) {
                    lastTapTile = null;
                    selected.remove(t);
                    tryDiscard(t);
                    return;
                }
                lastTapTile = t;
                lastTapTime = now;
                if (!selected.remove(t)) selected.add(t);
                sounds.tap();
                invalidate();
                return;
            }
            default:
                // a tap on a rival tells what they are like
                for (int p = 1; p < 4; p++)
                    if (lesson == null && Math.hypot(downX - seatX[p], downY - seatY[p]) < seatR * 1.3f) {
                        showBanner(g.players[p].name + ": " + style(p).about, 0xFF2E5F7D, 3000);
                        return;
                    }
                // a tap on a meld with one tile selected adds it there
                if (!g.classic() && myPlay() && selected.size() == 1 && me.opened) {
                    int m = meldAt(downX, downY);
                    if (m >= 0 && may(Lesson.Act.ADD, selected.iterator().next())) act(g.addToMeld(0, selected.iterator().next(), m));
                }
        }
    }

    private void drop(float x, float y) {
        Player me = g.players[0];
        int slot = slotAt(x, y);
        switch (src) {
            case STOCK:
            case DISCARD: {
                if (!may(src == Src.STOCK ? Lesson.Act.DRAW : Lesson.Act.TAKE, null)) return;
                suppressFly = true;
                String e = src == Src.STOCK ? g.drawStock(0, slot) : g.takeDiscard(0, slot);
                suppressFly = false;
                haptic();
                act(e);
                return;
            }
            case RACK: {
                Tile t = dragTile;
                if (myPlay() && padded(piles[0], x, y)) {
                    selected.remove(t);
                    if (!may(Lesson.Act.DISCARD, t)) { settle(t); return; }
                    String pen = g.discardPenalty(0, t);
                    if (pen != null) { settle(t); host.confirm(pen + " Yine de atılsın mı?", "At", () -> doDiscard(t)); return; }
                    suppressFly = true;
                    doDiscard(t);
                    suppressFly = false;
                    haptic();
                    return;
                }
                if (g.classic() && myPlay() && finishZone.contains(x, y)) {
                    suppressFly = true;
                    String e = g.finishClassic(0, t);
                    if (e != null) settle(t);
                    act(e);
                    suppressFly = false;
                    return;
                }
                if (!g.classic() && myPlay()) {
                    int m = meldAt(x, y);
                    if (m >= 0) {
                        haptic();
                        if (!may(Lesson.Act.ADD, t)) { settle(t); return; }
                        String e = g.addToMeld(0, t, m);
                        if (e != null) settle(t);
                        act(e);
                        return;
                    }
                }
                if (slot >= 0) {
                    me.move(dragSlot, slot);
                    slideRack();
                    haptic();
                    sounds.rack(0);
                }
                settle(t);
                return;
            }
            default:
        }
    }
}
