package io.github.toprakesen.okey;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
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
import io.github.toprakesen.okey.game.Puzzle;
import io.github.toprakesen.okey.game.Rivals;
import io.github.toprakesen.okey.game.Solver;
import io.github.toprakesen.okey.game.Talk;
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
        /** The puzzle is solved: hints and wrong tries on the way, and what to say about it. */
        void onSolved(int slips, String why);
    }

    private final Game g;
    private final Bot[] bots = new Bot[4];
    private final Bot hintBot = new Bot(2, 4242);
    private final Host host;
    /** Shown in the corner instead of the kind of game ("Günün eli", "Yarı final"). */
    String tag;
    /** The first lesson: says what to do next and lets nothing else happen. */
    private Lesson lesson;
    /** A puzzle instead of a game: nobody else plays, and the hand ends when it is solved. */
    private Puzzle puzzle;
    private boolean solved;
    private int slips, asked;
    /** The meld on the table a hint speaks of, until then. */
    private int hintMeld = -1;
    private long hintUntil;
    /** Said once when the first hand is dealt: what this game is about. */
    String goal;
    private final Prefs prefs;
    private final Sounds sounds;
    private final TileArt art;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final float dp;

    // layout: everything lies on the theme's stage of 1200 by 540 units; S and ox, oy bring it to the screen
    final Skin skin;
    private float S, ox, oy;
    private float W, H, tw, th, ptw, pth, btnH;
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
    private String sceneKey;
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
    private final RectF runBtn = new RectF(), pairBtn = new RectF();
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

    // what the human can say
    private boolean talkOpen;
    /** Under the finger: 0… = a line, -2 = the sign beside the face. */
    private int talkHit = -1;
    private final RectF talkBox = new RectF(), faceBox = new RectF();
    /** The rival who opened or took an okey last; 0 = nobody yet. */
    private int praised;

    /** The last tile of the hand on its way, and when it left. */
    private Finale finale;
    private long finaleAt;
    /** Test mode: stands still at this second. */
    private double frozen = -1;

    // turn limit: counts only while the table has the focus (not under a dialog or in the background)
    private long turnLimit;
    /** No hints, and nothing can be taken back. */
    private boolean alone;
    private long turnLeft, lastTick;
    private int timedTurn = -1;

    private final List<RectF> meldBoxes = new ArrayList<>();
    private final List<List<RectF>> meldTiles = new ArrayList<>();

    GameView(Context c, Game game, int level, long seed, Host host, Prefs prefs, Sounds sounds, Skin skin) {
        super(c);
        this.g = game;
        this.host = host;
        this.prefs = prefs;
        this.sounds = sounds;
        this.skin = skin;
        pace = new double[]{1.6, 1, .5}[Math.max(0, Math.min(2, prefs.speed()))];
        art = skin.art;
        dp = 1.3f; // units
        turnLimit = prefs.turnSeconds() * 1000L;
        turnLeft = turnLimit;
        for (int i = 1; i < 4; i++) bots[i] = new Bot(level, seed + i, Rivals.styleOf(g.players[i].name));
        for (int i = 0; i < Player.SLOTS; i++) slots[i] = new RectF();
        for (int i = 0; i < 4; i++) piles[i] = new RectF();
        text.setTypeface(skin.signFace());
        stroke.setStyle(Paint.Style.STROKE);
        g.setListener(this);
        seeTable();
        setHapticFeedbackEnabled(true);
    }

    /** Sefer: what is special at this table. */
    void at(io.github.toprakesen.okey.game.Trip.Stop s) {
        alone = s.alone;
        if (s.seconds > 0 && (turnLimit == 0 || turnLimit > s.seconds * 1000L)) turnLeft = turnLimit = s.seconds * 1000L;
    }

    /** A new game deals the first hand; a saved one carries on where it was left. */
    void start() {
        if (W == 0) { handler.postDelayed(this::start, 16); return; } // a slow start: no size yet, so no place for the tiles
        if (lesson != null) dealShown();
        else if (g.handNo == 0) g.startHand();
        else if (g.phase == Game.Phase.HAND_OVER) g.nextHand();
        refresh();
        if (turnLimit > 0) { lastTick = SystemClock.uptimeMillis(); handler.post(clock); }
    }

    void teach(Lesson l) { lesson = l; }

    // ------------------------------------------------------------------ puzzles

    void pose(Puzzle p) { puzzle = p; }

    private boolean laying() { return puzzle != null && puzzle.kind == Puzzle.Kind.OPEN; }

    private void puzzleButtons() {
        if (solved) return;
        int n = g.players[0].count();
        if (laying()) buttons.add(new Btn("Aç", laid() >= g.pointsBar(0), this::openLaid));
        else if (selected.size() == 1) buttons.add(new Btn("At", puzzle.kind == Puzzle.Kind.WAIT || n == 1, () -> tryDiscard(selected.iterator().next())));
        if (puzzle.kind == Puzzle.Kind.FINISH && selected.size() >= 3) buttons.add(new Btn("Seçileni Aç", true, this::layMelds));
        if (canUndo()) {
            buttons.add(new Btn("Geri Al", false, this::undo));
            buttons.add(new Btn("Baştan", false, () -> { while (g.undoable() > 1 && g.undo()) { } undo(); }));
        }
        buttons.add(new Btn("İpucu", false, this::puzzleHint));
    }

    /** What the melds put together on the rack are worth. */
    private int laid() { return Puzzle.value(Puzzle.arranged(g.players[0], g.jokers), g.jokers); }

    private String puzzleStatus() {
        if (solved) return "Çözdün!";
        if (laying()) return "Dizdiğin perler " + laid() + " ediyor, " + g.pointsBar(0) + " gerek";
        if (puzzle.kind == Puzzle.Kind.WAIT) return "Bir taş at: geriye en çok bitiren taş kalsın";
        int n = g.players[0].count();
        return n == 1 ? "Son taşını at!" : "Elinde " + n + " taş var, teke indir";
    }

    private void openLaid() {
        int v = laid();
        if (v < g.pointsBar(0)) { note("Yan yana dizdiğin perler " + v + " ediyor, en az " + g.pointsBar(0) + " olmalı."); return; }
        String e = g.open(0, Puzzle.arranged(g.players[0], g.jokers));
        if (e != null) { note(e); return; }
        solved(v + " ile açtın.");
    }

    /** A discard answers the other two kinds; a wrong one stays in the hand. */
    private void answer(Tile t) {
        if (solved) return;
        if (laying()) { note("Burada taş atılmaz: 101'i tamamlayıp Aç'a bas."); return; }
        if (puzzle.kind == Puzzle.Kind.FINISH) {
            int n = g.players[0].count();
            if (n > 1) { note("Elinde " + n + " taş var: bitirmek için teke indirmelisin."); return; }
            String e = g.discard(0, t);
            if (e != null) note(e); else solved("Bütün taşlar yerini buldu.");
            return;
        }
        int w = puzzle.waits.get(t.id), best = puzzle.best();
        if (w < best) {
            slips++;
            selected.clear();
            note(cap(tileName(t)) + " atarsan " + (w == 0 ? "tek taşla bitemezsin." : "seni " + w + " taş bitirir. Daha iyisi var."));
            return;
        }
        String e = g.discard(0, t);
        if (e != null) { note(e); return; }
        solved(cap(tileName(t)) + " atınca elini " + best + " taş bitiriyor.");
    }

    private static String cap(String s) { return s.substring(0, 1).toUpperCase(TR) + s.substring(1); }

    private void solved(String why) {
        solved = true;
        selected.clear();
        refresh();
        handler.postDelayed(() -> host.onSolved(slips, why), 1300);
    }

    private void puzzleHint() {
        sounds.click();
        String s;
        List<Tile> show = new ArrayList<>();
        if (laying()) {
            List<List<Tile>> o = g.bestOpening(0);
            if (o == null) return;
            show.addAll(o.get(asked++ % o.size()));
            s = "bu taşlar bir per (seçtim)";
        } else if (puzzle.kind == Puzzle.Kind.WAIT) {
            if (asked++ == 0) s = "doğru taşı atınca seni " + puzzle.best() + " taş bitirecek";
            else {
                for (Tile t : g.players[0].hand()) if (show.isEmpty() && puzzle.waits.get(t.id) == puzzle.best()) show.add(t);
                s = tileName(show.get(0)) + " taşını at";
            }
        } else if (g.players[0].count() == 1) { showBanner("İpucu: kalan taşını at, el bitsin", 0xFF2E5F7D, 3500); return; }
        else {
            List<Puzzle.Step> way = Puzzle.finish(g);
            if (way == null) { showBanner("İpucu: buradan bitmiyor, Geri Al", 0xFF2E5F7D, 3500); return; } // costs nothing
            Puzzle.Step st = way.get(0);
            show.addAll(st.tiles);
            hintMeld = st.meld;
            hintUntil = SystemClock.uptimeMillis() + 5000;
            s = st.meld < 0 ? "seçtiğim taşlarla yeni per aç" : tileName(show.get(0)) + (st.swap ? " taşını perdeki okeyin yerine koy" : " taşını yerdeki pere işle");
        }
        slips++;
        selected.clear();
        selected.addAll(show);
        showBanner("İpucu: " + s, 0xFF2E5F7D, 3500);
    }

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

    /** The ground of signs: round, or a leaning plate in the slanted themes. */
    private void plate(Canvas c, RectF r, float rad, Paint p) {
        if (!Look.slanted) { c.drawRoundRect(r, rad, rad, p); return; }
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
        W = Ink.W; H = Ink.H;
        S = Math.min(w / W, h / H);
        ox = (w - W * S) / 2;
        oy = (h - H * S) / 2;
        tw = (float) skin.tw;
        th = tw * 1.36f;
        ptw = 46;
        pth = ptw * 1.36f;
        btnH = (float) skin.btnH;
        area(rack, skin.rack);
        for (int i = 0; i < Player.SLOTS; i++) {
            float x = (float) (skin.hx + i % Player.COLS * skin.dx), y = (float) (skin.hy + i / Player.COLS * skin.dy);
            slots[i].set(x - tw / 2, y - th / 2, x + tw / 2, y + th / 2);
        }
        mid(piles[0], skin.at);
        mid(piles[1], skin.pile[1]);
        mid(piles[2], skin.pile[2]);
        mid(piles[3], skin.al);
        mid(stockRect, skin.stock);
        mid(indRect, skin.ind);
        mid(okeyRect, skin.okey);
        for (int i = 0; i < 4; i++) { seatX[i] = (float) skin.seat[i].x; seatY[i] = (float) skin.seat[i].y; }
        area(runBtn, skin.sort[0]);
        area(pairBtn, skin.sort[1]);
        area(menuBtn, skin.menu);
        area(scoreBtn, skin.score);
        area(meldArea, skin.meld);
        statusY = rack.top - btnH - 34;
        float fw = 66, fh = fw * 1.36f;
        finishZone.set(meldArea.centerX() - fw / 2, meldArea.centerY() - fh / 2, meldArea.centerX() + fw / 2, meldArea.centerY() + fh / 2);
        scene = Bitmap.createBitmap(Math.max(1, w), Math.max(1, h), Bitmap.Config.ARGB_8888);
        sceneKey = null;
    }

    private static void area(RectF r, Skin.At a) { r.set((float) a.x, (float) a.y, (float) (a.x + a.w), (float) (a.y + a.h)); }

    private static void mid(RectF r, Skin.At a) { r.set((float) (a.x - a.w / 2), (float) (a.y - a.h / 2), (float) (a.x + a.w / 2), (float) (a.y + a.h / 2)); }

    private long turnSeen = -1, turnStart, turnTakes = 1350;

    /** Everything the player only watches takes this many times as long. */
    private final double pace;

    private long paced(double ms) { return Math.round(lesson != null ? ms : ms * pace); }

    /** How long a rival thinks. While the human's discard can still be taken back the next one waits a little. */
    private long think(boolean draw) {
        if (lesson != null) return draw ? 600 : 750;
        if (draw && g.undoable() > 0) return pace < 1 ? 900 : paced(1300);
        return paced(draw ? 600 : g.turn == 1 ? 600 : 750);
    }

    /** Tells the theme what is going on. */
    private void feed(long now) {
        boolean live = (g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY) && now >= dealUntil;
        long id = live ? g.handNo * 100000L + g.turnCount * 4L + g.turn : -1;
        if (id != turnSeen) { turnSeen = id; turnStart = now; if (live && g.turn != 0) turnTakes = think(false) + (g.phase == Game.Phase.DRAW ? think(true) : 0); }
        skin.now = now / 1000.0;
        skin.turn = live ? g.turn : -1;
        skin.drawing = g.phase == Game.Phase.DRAW;
        skin.turnAt = turnStart / 1000.0;
        skin.classic = g.classic();
        skin.partners = g.partners;
        for (int i = 0; i < 4; i++) {
            Player p = g.players[i];
            skin.name[i] = p.name;
            skin.count[i] = p.count();
            skin.total[i] = p.total;
            skin.opened[i] = !g.classic() && p.opened;
            skin.left[i] = !live || g.turn != i ? 0 : i > 0 ? 1 - Math.min(1, (now - turnStart) / (double) turnTakes) : timing() ? Math.max(0, turnLeft / (double) turnLimit) : 1;
        }
        skin.kind = tag != null ? tag : g.classic() ? "Klasik okey" : g.doubling ? (g.partners ? "Eşli katlamalı" : "101 katlamalı") : g.partners ? "Eşli 101" : "101 okey";
        skin.lap = g.classic() ? "" : "El " + Math.max(1, g.handNo) + "/" + g.handsTotal;
        skin.pen = g.classic() ? g.players[0].total + " puan" : g.partners ? "Biz " + g.teamTotal(0) + " · Onlar " + g.teamTotal(1) : g.players[0].total + " ceza";
        skin.gauge = gaugeShown() ? worth() : -1;
        skin.bar = g.pointsBar(0);
        String key = skin.kind + skin.lap + skin.pen + java.util.Arrays.toString(skin.name) + java.util.Arrays.toString(skin.total);
        if (scene != null && !key.equals(sceneKey)) {
            sceneKey = key;
            scene.eraseColor(0xFF000000);
            Canvas sc = new Canvas(scene);
            skin.begin(sc, scene.getWidth(), scene.getHeight());
            skin.bg();
        }
    }

    // ------------------------------------------------------------------ drawing

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float pulse = (float) (0.5 + 0.5 * Math.sin(now / 260.0));
        feed(now);
        if (scene != null) c.drawBitmap(scene, 0, 0, copy);
        c.save();
        double fin = finale == null ? -1 : frozen >= 0 ? frozen : (now - finaleAt) / 1000.0;
        if (finale != null) c.translate(0, (float) finale.shake(fin) * S);
        skin.begin(c, getWidth(), getHeight());
        skin.under();
        layoutButtons();
        if (skin.lanes) seats();
        if (!g.classic()) drawMelds(c);
        else drawFinishZone(c);
        if (!skin.lanes) seats();
        drawStock(c, pulse);
        for (int p = 0; p < 4; p++) drawPile(c, p, pulse);
        if (now < hintUntil && hintMeld >= 0 && hintMeld < meldBoxes.size()) glow(c, meldBoxes.get(hintMeld), pulse);
        drawStatus(c, now);
        if (canTalk()) skin.talkKey(talkHit == -2);
        if (seenOpen) drawSeen(c);
        for (Btn b : buttons) drawButton(b);
        drawRack(c, pulse);
        art.moving = true; drawFlies(c, now); art.moving = false;
        if (now < shuffleEnd) drawShuffle(c, now);
        skin.front();
        if (finale != null) {
            if (fin < Finale.LONG) finale.draw(fin);
            else { hidden.remove(finale.tile.id); finale = null; invalidate(); } // the pile was drawn without it
        }
        if (dragging && dragTile != null) drawHeld(c, now);
        drawSparks(c, now);
        if (lesson != null) drawGuide(c, now);
        for (int s = 1; s < 4; s++) if (says[s] != null && now < saysUntil[s])
            skin.talk(says[s], s, Math.min(Math.min(1.0, (saysUntil[s] - now) / 260.0), (now - saysUntil[s] + SAY_MS) / 160.0));
        if (talkOpen) drawTalk(c);
        if (says[0] != null && now < saysUntil[0]) skin.talk(says[0], Math.min(Math.min(1.0, (saysUntil[0] - now) / 260.0), (now - saysUntil[0] + SAY_MS) / 160.0));
        drawBanner(c, now);
        c.restore();
        // keep the turn pulse and animations moving
        if (!flies.isEmpty() || finale != null || dragging || !sparks.isEmpty() || now < dealUntil || now < noteStart + 400 || skin.now - skin.noteAt < 1.7 || now - turnStart < 700) postInvalidateOnAnimation();
        else if (g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY || now < bannerUntil || now < noteUntil
                || now < Math.max(Math.max(saysUntil[0], saysUntil[1]), Math.max(saysUntil[2], saysUntil[3]))) postInvalidateDelayed(33);
    }

    private void seats() {
        for (int s = 3; s > 0; s--) skin.seat(s);
        skin.me();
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


    /** Sets the text size to at most max, smaller if the text would be wider than width. */
    private void fitText(String s, float width, float max) {
        text.setTextSize(max);
        float w = text.measureText(s);
        if (w > width) text.setTextSize(max * width / w);
    }


    private void say(int seat, String... lines) {
        if (seat == 0 || !prefs.chatter()) return;
        says[seat] = lines[rnd.nextInt(lines.length)];
        saysUntil[seat] = SystemClock.uptimeMillis() + SAY_MS;
    }


    private static final long SAY_MS = 2600;

    // ------------------------------------------------------------------ talking

    private boolean canTalk() { return prefs.chatter() && lesson == null && puzzle == null && !dealing() && (g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY); }

    private void openTalk(boolean on) {
        talkOpen = on;
        if (on) seenOpen = false;
        sounds.click();
        invalidate();
    }

    /** The place of a line in the box. */
    private RectF talkCell(int i, RectF r) {
        float w = (talkBox.width() - 24 - 3 * 10) / 4, h = 54, x = talkBox.left + 12 + i % 4 * (w + 10), y = talkBox.top + 12 + i / 4 * (h + 10);
        r.set(x, y, x + w, y + h);
        return r;
    }

    private void drawTalk(Canvas c) {
        if (!canTalk()) { talkOpen = false; return; }
        float bottom = (float) skin.btnY - 8;
        talkBox.set(150, bottom - 142, 1030, bottom);
        tmp.set(talkBox);
        tmp.offset(0, 4);
        fill.setColor(0x50000000);
        plate(c, tmp, 14, fill);
        fill.setColor(0xF21A2025);
        plate(c, talkBox, 14, fill);
        stroke.setColor(TileArt.withAlpha(seenGold(), 0.7f));
        stroke.setStrokeWidth(1.6f);
        if (Look.slanted) c.drawPath(platePath, stroke); else c.drawRoundRect(talkBox, 14, 14, stroke);
        Talk.Line[] l = Talk.Line.values();
        for (int i = 0; i < l.length; i++) {
            talkCell(i, tmp);
            fill.setColor(talkHit == i ? skin.bubble : 0x24FFFFFF);
            plate(c, tmp, 12, fill);
            skin.txt(l[i].text, tmp.centerX(), tmp.centerY() + 6.5, 19, talkHit == i ? skin.bubbleInk : 0xFFFFFFFF, Ink.MID, Ink.MED, tmp.width() - 16);
        }
    }

    /** The human says something; a rival (now and then two) answers. Whoever is urged on plays at once. */
    private void speak(Talk.Line l) {
        talkOpen = false;
        haptic();
        sounds.tap();
        says[0] = l.text;
        saysUntil[0] = SystemClock.uptimeMillis() + SAY_MS;
        int p = Talk.who(l, g, praised, rnd);
        answer(l, p, 900);
        if (l == Talk.Line.NUDGE && g.turn != 0 && !autoplay && !paused) {
            handler.removeCallbacks(botStep);
            handler.postDelayed(botStep, 500);
        } else if (rnd.nextInt(10) < 3) answer(l, p % 3 + 1, 2100);
        invalidate();
    }

    private void answer(Talk.Line l, int p, long delay) {
        handler.postDelayed(() -> { say(p, Talk.answer(l, Rivals.styleOf(g.players[p].name), g.partners && p == Game.partner(0), rnd)); invalidate(); }, delay);
    }

    /** Test mode (--es demo finale): the last tile at this moment. */
    void showFinale(int ms) {
        handler.postDelayed(() -> {
            Tile t = g.players[0].rack[0];
            if (t == null) return;
            hidden.add(t.id);
            finale = new Finale(skin, t, g.jokers, slots[0].centerX(), slots[0].centerY(), tw, piles[0].centerX(), piles[0].centerY(), piles[0].width());
            frozen = ms / 1000.0;
            invalidate();
        }, 3200);
    }

    void showTalk() { handler.postDelayed(() -> { openTalk(true); says[0] = Talk.Line.TEA.text; saysUntil[0] = SystemClock.uptimeMillis() + 60_000; }, 3200); }
    private boolean myDraw() { return g.turn == 0 && g.phase == Game.Phase.DRAW; }
    private boolean myPlay() { return g.turn == 0 && g.phase == Game.Phase.PLAY; }

    private void drawStock(Canvas c, float pulse) {
        long now = SystemClock.uptimeMillis();
        int n = g.stock.size();
        if (now < shuffleEnd) return; // still being stirred
        if (n > 0) {
            for (int i = Math.min(4, 1 + n / 8); i >= 0; i--) {
                tmp.set(stockRect);
                tmp.offset(i * 1.6f, i * 1.6f - 3);
                art.back(c, tmp, 1f);
            }
            if (myDraw() && now >= dealUntil && (lesson == null || lesson.step != Lesson.Step.SORT)) glow(c, stockRect, pulse);
        } else {
            dash.setColor(0x44FFFFFF);
            dash.setStrokeWidth(dp * 1.5f);
            dash.setPathEffect(new DashPathEffect(new float[]{dp * 5, dp * 4}, 0));
            c.drawRoundRect(stockRect, ptw * 0.13f, ptw * 0.13f, dash);
        }
        skin.txt(n + " taş", stockRect.centerX(), stockRect.bottom + (skin.lanes ? 24 : 16), skin.lanes ? 16 : 14, TileArt.withAlpha(skin.ink, 0.92f), Ink.MID, Ink.MED);
        if (g.indicator != null) {
            // the indicator is turned over once the tiles are on the pile
            float k = Math.min(1f, (now - shuffleEnd) / 380f);
            c.save();
            c.scale(Math.max(0.04f, (float) Math.abs(Math.cos(Math.PI * k))), 1f, indRect.centerX(), indRect.centerY());
            if (k < 0.5f) art.back(c, indRect, 1f); else art.face(c, indRect, g.indicator, g.jokers, false, false, 1f);
            c.restore();
            if (k < 1f) return;
            art.faceOf(c, okeyRect, g.jokers.color, g.jokers.num, true, false, 1f);
            if (lesson == null) { // the way to the table of the tiles that are out
                float x = okeyRect.right - 1, y = okeyRect.top + 1;
                fill.setColor(0x55000000);
                c.drawCircle(x + 1, y + 2, 11, fill);
                fill.setColor(seenOpen ? seenGold() : 0xFF20262B);
                c.drawCircle(x, y, 11, fill);
                stroke.setColor(seenOpen ? 0xFF20262B : seenGold());
                stroke.setStrokeWidth(1.4f);
                c.drawCircle(x, y, 10.3f, stroke);
                fill.setColor(seenOpen ? 0xFF20262B : 0xFFFFFFFF);
                for (int i = 0; i < 9; i++) c.drawCircle(x + (i % 3 - 1) * 4.6f, y + (i / 3 - 1) * 4.6f, 1.5f, fill);
            }
        }
    }

    // ------------------------------------------------------------------ the tiles that are out

    private boolean seenOpen;
    private final RectF seenBox = new RectF();

    /** The theme's bright colour; a dark one (on light cloth) would not show on the panel. */
    private int seenGold() { return android.graphics.Color.luminance(skin.glow) > 0.3f ? skin.glow : 0xFFFFC94D; }

    private void showSeen(boolean on) {
        if (seenOpen == on) return;
        seenOpen = on;
        sounds.click();
        invalidate();
    }

    /** Every kind of tile with two dots: out on the table, in the own hand, or not seen yet. */
    private void drawSeen(Canvas c) {
        if (g.indicator == null || dealing() || g.phase != Game.Phase.DRAW && g.phase != Game.Phase.PLAY) { seenOpen = false; return; }
        float left = Math.max(150, okeyRect.right + 16), right = Math.min(1030, meldArea.right + 10), bottom = (float) skin.btnY - 8, top = bottom - 206;
        seenBox.set(left, top, right, bottom);
        final int out = 0xFFFFC94D, mine = 0xFF6FD0A8, ground = 0xF21A2025;
        tmp.set(left, top + 4, right, bottom + 5);
        fill.setColor(0x50000000);
        plate(c, tmp, 14, fill);
        fill.setColor(ground);
        plate(c, seenBox, 14, fill);
        stroke.setColor(TileArt.withAlpha(seenGold(), 0.7f));
        stroke.setStrokeWidth(1.6f);
        if (Look.slanted) c.drawPath(platePath, stroke); else c.drawRoundRect(seenBox, 14, 14, stroke);
        skin.txt("Çıkan taşlar", left + 22, top + 25, 18, 0xFFFFFFFF, Ink.LEFT, Ink.MED);
        String[] what = {"çıktı", "elinde", "görünmedi"};
        float x = right - 344;
        for (int i = 0; i < 3; i++) {
            dot(c, x, top + 19, i == 0 ? out : i == 1 ? mine : 0);
            skin.txt(what[i], x + 10, top + 24, 15, 0xE6FFFFFF, Ink.LEFT, Ink.SANS);
            x += i == 0 ? 72 : 80;
        }
        skin.txt("Kapat", right - 22, top + 24, 15, seenGold(), Ink.RIGHT, Ink.MED);
        int[][] n = g.seen();
        float cw = (right - left - 24) / 14, w = Math.min(25, cw - 16), h = w * 1.36f;
        for (int i = 0; i < 53; i++) {
            int col = i < 52 ? i % 13 : 13, row = i < 52 ? i / 13 : 0;
            float cx = left + 12 + (col + 0.5f) * cw, cy = top + 57 + row * 42;
            int o = n[0][i], m = n[1][i];
            tmp.set(cx - (w + 11) / 2, cy - h / 2, cx - (w + 11) / 2 + w, cy + h / 2);
            boolean okey = i < 52 && i == g.jokers.color * 13 + g.jokers.num - 1;
            float alpha = o >= 2 ? 0.28f : 1f; // both are gone
            if (i < 52) art.faceOf(c, tmp, i / 13, i % 13 + 1, false, false, alpha);
            else art.face(c, tmp, FALSE_OKEY, g.jokers, false, false, alpha);
            if (okey) {
                stroke.setColor(seenGold());
                stroke.setStrokeWidth(2);
                tmp2.set(tmp.left - 2, tmp.top - 2, tmp.right + 2, tmp.bottom + 2);
                c.drawRoundRect(tmp2, 5, 5, stroke);
            }
            for (int k = 0; k < 2; k++) dot(c, tmp.right + 8, cy - 7 + k * 14, k < o ? out : k < o + m ? mine : 0);
        }
        float x0 = left + 12 + 13.5f * cw;
        skin.txt("sahte", x0, top + 57 + 34, 12, 0xB3FFFFFF, Ink.MID, Ink.SANS);
        skin.txt("okey", x0, top + 57 + 47, 12, 0xB3FFFFFF, Ink.MID, Ink.SANS);
    }

    private static final Tile FALSE_OKEY = Tile.fullSet().get(105);

    private void dot(Canvas c, float x, float y, int color) {
        if (color != 0) { fill.setColor(color); c.drawCircle(x, y, 4.6f, fill); return; }
        stroke.setColor(0x73FFFFFF);
        stroke.setStrokeWidth(1.3f);
        c.drawCircle(x, y, 3.9f, stroke);
    }

    // ------------------------------------------------------------------ taking a move back

    /** Where every tile the human can see lies now. */
    private java.util.Map<Tile, RectF> places() {
        java.util.Map<Tile, RectF> at = new java.util.HashMap<>();
        if (!g.classic()) layoutMelds();
        for (Meld m : g.table) for (Tile t : m.tiles) if (tableRects.containsKey(t.id)) at.put(t, tableRects.get(t.id));
        for (int p = 0; p < 4; p++) for (Tile t : g.discards[p]) at.put(t, piles[p]);
        for (int i = 0; i < Player.SLOTS; i++) if (g.players[0].rack[i] != null) at.put(g.players[0].rack[i], slots[i]);
        return at;
    }

    /** Can the key be offered? The taking of the neighbour's tile has its own ("Geri Bırak"). */
    private boolean canUndo() { return !alone && lesson == null && !solved && !autoplay && g.undoable() > (g.mustUse != null ? 1 : 0); }

    private void undo() {
        java.util.Map<Tile, RectF> was = places();
        if (!canUndo() || !g.undo()) { note("Geri alınamaz: sıradaki oyuncu taşını çekti."); return; }
        selected.clear();
        flies.clear();
        hidden.clear();
        sparks.clear();
        seeTable();
        for (java.util.Map.Entry<Tile, RectF> e : places().entrySet()) {
            Tile t = e.getKey();
            RectF from = was.get(t), to = e.getValue();
            if (from == null || from.equals(to)) continue;
            boolean closed = okeyDown() && g.jokers.isWild(t) && g.players[0].has(t);
            fly(t, !closed, from.centerX(), from.centerY(), from.width(), to.centerX(), to.centerY(), to.width(), 0, 300);
            if (to == tableRects.get(t.id)) flies.get(flies.size() - 1).toTable = true;
        }
        for (int i = 0; i < 4; i++) says[i] = null;
        skin.deed = "";
        banner = null;
        sounds.rack(240);
        refresh();
    }

    private void glow(Canvas c, RectF r, float pulse) {
        stroke.setColor(TileArt.withAlpha(skin.glow, 0.45f + 0.5f * pulse));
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
        if (top != null) {
            if (pile.size() > 1 && r.width() > 40) {
                Tile under = pile.get(pile.size() - 2);
                if (!hidden.contains(under.id) && under != top) {
                    tmp.set(r);
                    tmp.offset(-3, -3);
                    art.face(c, tmp, under, g.jokers, false, false, 0.7f);
                }
            }
            art.face(c, r, top, g.jokers, g.jokers.isWild(top), false, 1f);
            if (p == 3 && skin.pile[3] != null) { // also beside the name of who threw it
                mid(tmp, skin.pile[3]);
                art.face(c, tmp, top, g.jokers, g.jokers.isWild(top), false, 1f);
            }
            if (p == 0 && skin.pile[0] != null) {
                mid(tmp, skin.pile[0]);
                art.face(c, tmp, top, g.jokers, g.jokers.isWild(top), false, 1f);
            }
        }
        if (p == 3 && myDraw() && g.takeable(0) != null) glow(c, r, pulse);
        if (p == 0 && myPlay() && !dealing() && (dragging || !selected.isEmpty())) glow(c, r, pulse);
    }

    private void drawFinishZone(Canvas c) {
        if (!myPlay() || dealing() || puzzle != null) return;
        boolean hot = dragging && src == Src.RACK && finishZone.contains(curX, curY);
        skin.pocket(finishZone.centerX(), finishZone.centerY(), 58, "");
        if (hot) glow(c, finishZone, 1);
        skin.txt("Bitir", finishZone.centerX(), finishZone.centerY() + 6, 18, hot || finishTile != null ? skin.glow : skin.ink, Ink.MID, Ink.MED);
        skin.txt("Elin bitince son taşı buraya bırak", finishZone.centerX(), finishZone.bottom + 32, 16, TileArt.withAlpha(skin.ink, 0.75f));
    }

    /** Where each tile on the table is drawn (tile id), and the melds in the order they lie there. */
    private final java.util.Map<Integer, RectF> tableRects = new java.util.HashMap<>();
    private final List<Integer> meldOrder = new ArrayList<>();
    private int meldHash;

    /** Melds grouped by player, runs before sets before pairs, as large as they fit; or every player's in an own column. */
    private void layoutMelds() {
        int hash = skin.id;
        for (Meld m : g.table) { hash = hash * 31 + m.owner; for (Tile t : m.tiles) hash = hash * 31 + t.id + 1; }
        if (hash == meldHash && meldBoxes.size() == g.table.size()) return;
        meldHash = hash;
        meldBoxes.clear();
        meldTiles.clear();
        meldOrder.clear();
        tableRects.clear();
        for (int i = 0; i < g.table.size(); i++) {
            meldOrder.add(i);
            meldBoxes.add(new RectF());
            meldTiles.add(new ArrayList<>());
        }
        meldOrder.sort((a, b) -> {
            Meld x = g.table.get(a), y = g.table.get(b);
            if (x.owner != y.owner) return y.owner - x.owner;
            int kx = x.kind == Meld.RUN ? 0 : x.kind == Meld.SET ? 1 : 2, ky = y.kind == Meld.RUN ? 0 : y.kind == Meld.SET ? 1 : 2;
            if (kx != ky) return kx - ky;
            if (kx == 0) return x.color != y.color ? x.color - y.color : x.start - y.start;
            return x.num != y.num ? x.num - y.num : x.color - y.color;
        });
        if (!skin.lanes) { flow(meldOrder, skin.meld, false); return; }
        for (int p = 0; p < 4; p++) {
            List<Integer> own = new ArrayList<>();
            for (int i : meldOrder) if (g.table.get(i).owner == p) own.add(i);
            Skin.At l = skin.lane(p);
            flow(own, Skin.at(l.x + 12, l.y + 68, l.w - 20, l.h - 74), true);
        }
    }

    /** Rows of melds, centred in the area or (column) from its upper left corner. */
    private void flow(List<Integer> list, Skin.At a, boolean column) {
        if (list.isEmpty()) return;
        double gapX = skin.gapX, gapY = skin.gapY;
        for (double w = skin.mw; w >= 9; w -= w > 20 ? 1 : .5) {
            double x = 0, h = w * 1.36;
            int row = 0;
            boolean fits = true;
            List<Double> width = new ArrayList<>();
            double[] xs = new double[list.size()];
            int[] rows = new int[list.size()];
            for (int k = 0; k < list.size(); k++) {
                double n = g.table.get(list.get(k)).tiles.size() * (w + 1.5);
                if (n > a.w) { fits = false; break; }
                if (x > 0 && x + n > a.w) { row++; x = 0; }
                xs[k] = x;
                rows[k] = row;
                x += n + gapX;
                if (width.size() <= row) width.add(0.0);
                width.set(row, x - gapX);
            }
            double all = (row + 1) * h + row * gapY;
            if ((!fits || all > a.h) && w > 9.5) continue;
            double y0 = column ? a.y : a.y + (a.h - all) / 2;
            for (int k = 0; k < list.size(); k++) {
                int i = list.get(k);
                List<Tile> ts = g.table.get(i).tiles;
                double left = a.x + (column || rows[k] >= width.size() ? 0 : (a.w - width.get(rows[k])) / 2) + xs[k], top = y0 + rows[k] * (h + gapY);
                for (int j = 0; j < ts.size(); j++) {
                    float tx = (float) (left + j * (w + 1.5));
                    RectF t = new RectF(tx, (float) top, (float) (tx + w), (float) (top + h));
                    meldTiles.get(i).add(t);
                    tableRects.put(ts.get(j).id, t);
                }
                meldBoxes.get(i).set((float) (left - gapX / 2), (float) (top - gapY / 2), (float) (left + ts.size() * (w + 1.5) + gapX / 2), (float) (top + h + gapY / 2));
            }
            return;
        }
    }

    private void drawMelds(Canvas c) {
        layoutMelds();
        int hot = dragging && src == Src.RACK ? meldAt(curX, curY) : -1;
        for (int i : meldOrder) {
            Meld m = g.table.get(i);
            List<RectF> rs = meldTiles.get(i);
            if (rs.isEmpty()) continue;
            RectF a = rs.get(0), z = rs.get(rs.size() - 1);
            skin.mark(m.owner, a.left, a.top, z.right - a.left + 1.5, a.height());
            if (i == hot) {
                RectF box = meldBoxes.get(i);
                fill.setColor(TileArt.withAlpha(skin.glow, 0.5f));
                c.drawRoundRect(box, 8, 8, fill);
            }
            for (int k = 0; k < rs.size(); k++) {
                Tile t = m.tiles.get(k);
                if (hidden.contains(t.id)) continue;
                art.face(c, rs.get(k), t, g.jokers, g.jokers.isWild(t), false, 1f);
            }
        }
        if (g.table.isEmpty() && !dealing() && !skin.lanes) {
            skin.txt("Açılan perler burada görünür", meldArea.centerX(), meldArea.centerY() - 6, 17, TileArt.withAlpha(skin.ink, 0.55f));
            skin.txt("Açmak için en az 101 ya da 5 çift", meldArea.centerX(), meldArea.centerY() + 17, 15, TileArt.withAlpha(skin.ink, 0.45f));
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
        for (int i : meldOrder) for (Tile t : g.table.get(i).tiles) {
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
        if (puzzle != null) return puzzleStatus();
        if (now < dealUntil) return "Taşlar dağıtılıyor…";
        if (g.phase == Game.Phase.HAND_OVER || g.phase == Game.Phase.GAME_OVER) return "El bitti";
        if (g.turn != 0) return g.players[g.turn].name + " oynuyor…";
        if (g.phase == Game.Phase.DRAW) return g.takeable(0) != null ? "Desteden çek ya da soldaki taşı al" : "Desteden taş çek";
        if (g.classic()) return finishTile != null ? "Elin bitiyor! Taşı ortadaki Bitir alanına sürükle" : "Bir taş at: iki kez dokun ya da sağa sürükle";
        Player me = g.players[0];
        if (g.mustUse != null) return "Aldığın taşı bu el yere koymalısın";
        if (!me.opened) return openValue >= g.pointsBar(0) ? "Elini açabilirsin ya da bir taş at" : "Bir taş at: iki kez dokun ya da sağa sürükle";
        if (g.okeyTaker(0) != null) return "Altın işaretli taşla yerdeki okeyi alabilirsin";
        return g.fittingTiles(0).isEmpty() ? (me.pairsOpened ? "Çift koy" : g.pairsAllowed(0) ? "Per ya da çift koy" : "Per aç") + " ya da bir taş at" : "Yeşil taşlar işlenebilir, sonra bir taş at";
    }

    // ------------------------------------------------------------------ what the hand is worth

    private Set<Tile> gaugeHand;
    private int gaugeValue;

    /** 101, until the hand is opened: points of the melds in hand, always in the same place, whoever plays. */
    private boolean gaugeShown() {
        return !g.classic() && lesson == null && puzzle == null && !dealing() && !g.players[0].opened && (g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY);
    }

    private int worth() {
        Set<Tile> hand = new HashSet<>(g.players[0].hand());
        if (!hand.equals(gaugeHand)) { // only when the tiles changed: the search is not free
            gaugeHand = hand;
            gaugeValue = Math.max(0, g.bestOpeningValue(0));
        }
        return gaugeValue;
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
        skin.status(s);
    }

    private void drawRack(Canvas c, float pulse) {
        float rad = th * 0.16f;
        if (timing()) {
            // time left, along the top edge of the rack
            float x0 = rack.left + rad, full = rack.width() - rad * 2, k = Math.max(0f, turnLeft / (float) turnLimit);
            fill.setColor(turnLeft <= 5000 ? 0xFFE5533D : skin.glow);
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
        double a = Math.min(1f, (bannerUntil - now) / 300f), size = 19, w = Math.min(980, skin.wid(banner, size, skin.signFace()) + 52), y = Math.max(76, meldArea.top - 6);
        skin.sign(600 - w / 2, y, w, 38, bannerColor, .96 * a);
        skin.txt(banner, 600, y + 25.5, size, TileArt.withAlpha(0xFFFFFFFF, (float) a), Ink.MID, skin.signFace(), w - 40);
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
        if (puzzle != null) puzzleButtons();
        else {
        if (g.canShow(0)) buttons.add(new Btn("Göster", true, () -> act(g.showIndicator(0))));
        if (myPlay()) {
            if (g.classic()) {
                if (finishTile != null || selected.size() == 1) buttons.add(new Btn("Bitir", finishTile != null, this::finishClassic));
            } else {
                if (!me.opened) {
                    buttons.add(new Btn(openValue >= 0 ? "Aç (" + openValue + ")" : "Aç", openValue >= g.pointsBar(0), this::openRuns));
                    buttons.add(new Btn("Çift Aç", pairsReady, this::openPairs));
                } else {
                    int fit = me.count() > 1 ? g.fittingTiles(0).size() : g.okeyTaker(0) != null ? 1 : 0;
                    if (fit > 0) buttons.add(new Btn("Hızlı İşle (" + fit + ")", true, this::quickAdd));
                    buttons.add(new Btn(selected.size() >= 2 ? "Seçileni Aç" : layLabel(), false, this::layMelds));
                }
                if (g.mustUse != null) buttons.add(new Btn("Geri Bırak", false, () -> act(g.returnDiscard(0))));
            }
            if (selected.size() == 1) buttons.add(new Btn("At", false, () -> tryDiscard(selected.iterator().next())));
        }
        if (canUndo()) buttons.add(new Btn("Geri Al", g.turn != 0, this::undo));
        if (!alone && (myDraw() || myPlay())) buttons.add(new Btn("İpucu", false, this::hint));
        }
        if (puzzle == null && hasOkey()) buttons.add(new Btn("Okeyi Çevir", false, this::flipOkey));
        double gap = skin.btnGap, total = -gap;
        double[] ws = new double[buttons.size()];
        for (int i = 0; i < buttons.size(); i++) { ws[i] = skin.btnW(buttons.get(i).label, buttons.get(i).primary); total += ws[i] + gap; }
        double k = Math.min(1, 690 / total), x = skin.btnX - total * k; // many keys: narrower, so that the status line keeps some room
        skin.room = x - 172;
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).r.set((float) x, (float) skin.btnY, (float) (x + ws[i] * k), (float) (skin.btnY + skin.btnH));
            x += (ws[i] + gap) * k;
        }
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
        float w = b == null ? 0 : (float) skin.btnW(b.label, true) + 14, gap = b == null ? 0 : 14, cw = 640;
        float x = 600 - (cw + gap + w) / 2, bottom = rack.top - 6;
        coach.set(x, bottom - 84, x + cw, bottom);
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


    private boolean hasOkey() { return okeys() > 0; }

    private int okeys() {
        int n = 0;
        for (Tile t : g.players[0].rack) if (t != null && g.jokers.isWild(t)) n++;
        return n;
    }

    /** The lesson and the puzzles always show the okey. */
    private boolean okeyDown() { return lesson == null && puzzle == null && prefs.okeyDown(); }

    /** Turns the okey on the rack over, like players do at a real table. */
    private void flipOkey() {
        if (lesson != null || puzzle != null) return;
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

    private void drawButton(Btn b) {
        boolean down = pressed != null && pressed.label.equals(b.label), runs = b.label.equals(RUNS);
        if (runs || b.label.equals(PAIRS)) skin.sortKey(runs ? 0 : 1, down);
        else skin.btn(b.label, b.r.left, b.r.top, b.r.width(), b.r.height(), b.primary, down);
    }

    // ------------------------------------------------------------------ actions

    private void act(String err) {
        if (err != null) note(err);
        else selected.clear(); // the sound comes with the game event
        refresh();
    }

    private void sortRuns() {
        if (!may(Lesson.Act.SORT, null)) return;
        if (laying()) { plain(false); return; }
        arrangeRuns();
        if (lesson != null) lesson.sorted();
    }

    /** The melds are what is asked for here: only by colour or by number. */
    private void plain(boolean byNumber) {
        Puzzle.plain(g.players[0], g.jokers, byNumber);
        slideRack();
        sounds.sort();
        invalidate();
    }

    private void sortPairs() { if (laying()) plain(true); else if (may(Lesson.Act.OTHER, null)) arrangePairs(); }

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
        act(g.layMelds(0, more));
    }

    private void tryDiscard(Tile t) {
        if (!may(Lesson.Act.DISCARD, t)) return;
        if (puzzle != null) { answer(t); return; }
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
        hintUntil = 0;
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

    private boolean timing() { return turnLimit > 0 && lesson == null && puzzle == null && !autoplay && !dealing() && (myDraw() || myPlay()); }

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
        if (!paused && puzzle == null && (g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY) && (g.turn != 0 || autoplay))
            handler.postDelayed(botStep, Math.max(0, dealUntil - SystemClock.uptimeMillis()) + (autoplay ? 120 : think(g.phase == Game.Phase.DRAW)));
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
        seenOpen = talkOpen = false;
        praised = 0;
        finale = null;
        shuffleEnd = autoplay ? shuffleStart : shuffleStart + paced(SHUFFLE);
        final double each = paced(280) / 10.0; // between two tiles
        if (!autoplay) sounds.shuffle();
        long t0 = shuffleEnd + 60;
        int k = 0;
        for (int i = 0; i < Player.SLOTS; i++) {
            Tile t = g.players[0].rack[i];
            if (t == null) continue;
            fly(t, true, stockRect.centerX(), stockRect.centerY(), ptw, slots[i].centerX(), slots[i].centerY(), tw, t0 + (long) (k * each), 320);
            // everybody gets tiles in turn
            for (int p = 1; p < 4 && k < 14; p++) {
                Tile o = g.players[p].hand().get(k);
                fly(o, false, stockRect.centerX(), stockRect.centerY(), ptw, seatX[p], seatY[p], ptw * 0.5f, t0 + (long) (k * each + p * each / 4), 300);
            }
            k++;
        }
        dealUntil = autoplay ? shuffleStart : t0 + (long) (k * each) + 320;
        if (!autoplay) sounds.deal(k / 2, t0 + 290 - shuffleStart, Math.round(each * 2));
        if (!autoplay && g.handNo == 1) sounds.start(dealUntil - shuffleStart + 80);
        for (int i = 0; i < Player.SLOTS && !autoplay; i++) {
            Tile t = g.players[0].rack[i];
            if (t != null && g.jokers.isWild(t)) burst(slots[i].centerX(), slots[i].centerY(), dealUntil - shuffleStart);
        }
        if (g.handNo == 1 && !autoplay && goal != null)
            handler.postDelayed(() -> showBanner(goal, 0xFF2E7D6A, 4200), dealUntil - shuffleStart + 200);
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
        if (e.player == 0) {
            String deed = e.type == Game.EvType.OPEN ? "ac" : e.type == Game.EvType.ADD ? "ek" : e.type == Game.EvType.DISCARD ? "at" : null;
            double at = SystemClock.uptimeMillis() / 1000.0;
            // a tile thrown right afterwards does not cut the bigger scenes short
            boolean busy = deed != null && (deed.equals("ek") && skin.deed.equals("ek") && at - skin.noteAt < .4 || deed.equals("at") && !skin.deed.equals("at") && at - skin.noteAt < 1.5);
            if (deed != null && !busy) { skin.deed = deed; skin.noteAt = at; }
        }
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
                } else fly(e.tile, !stock, from.centerX(), from.centerY(), ptw, seatX[e.player], seatY[e.player], ptw * 0.6f, 0, paced(380));
                if (e.player == 0) sounds.rack(suppressFly ? 0 : 270); else sounds.take(paced(330), pan(e.player));
                break;
            }
            case DISCARD: {
                RectF to = piles[e.player];
                if (e.player != 0) fly(e.tile, true, seatX[e.player], seatY[e.player], ptw * 0.6f, to.centerX(), to.centerY(), ptw, 0, paced(380));
                else if (suppressFly) fly(e.tile, true, heldX(), heldY(), tw * 1.1f, to.centerX(), to.centerY(), ptw, 0, 150);
                else {
                    Integer s = slotSeen.get(e.tile.id);
                    fly(e.tile, true, s == null ? rack.centerX() : slots[s].centerX(), s == null ? rack.top : slots[s].centerY(), tw, to.centerX(), to.centerY(), ptw, 0, 260);
                }
                // heard when the tile lands
                sounds.table(e.player != 0 ? paced(340) : suppressFly ? 110 : 220, e.player == 0 ? 0.3f : pan(e.player));
                break;
            }
            case SHOW:
                showBanner(e.text, 0xFF2E7D6A);
                sounds.slam(0);
                break;
            case OPEN:
                if (e.player > 0) praised = e.player;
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
                    praised = e.player;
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
                if (puzzle != null) { sounds.slam(300); break; }
                if (e.player >= 0) lastTile(e.player);
                final Game.HandResult r = g.last;
                // the last hand is followed by the sound of the whole game, on the result card
                if (!r.gameOver && r.winner >= 0) sounds.hand(r.winner == 0 || g.partners && r.winner == 2, 480);
                if (r.winner > 0) say(r.winner, r.okey ? "Okeyle bitirdim!" : "Bitti!", r.okey ? "Okey de benden!" : "Bu el benim!");
                else if (r.winner == 0) {
                    if (g.partners) say(2, "İşte bu ortak!", "Harikasın!");
                    else say(1 + rnd.nextInt(3), "Helal olsun!", "Şanslısın!", "Tebrikler");
                }
                host.onHandOver(r);
                handler.postDelayed(() -> host.onHandEnd(r), Math.max(r.winner >= 0 ? 1450 : 700, paced(r.winner >= 0 && prefs.chatter() ? 1900 : 1100)));
                break;
            }
            default:
                break;
        }
        invalidate();
    }

    /** The tile that ended the hand does not just fly to its pile. */
    private void lastTile(int p) {
        List<Tile> pile = g.discards[p];
        sounds.slam(Math.round(Finale.HIT * 1000));
        if (W == 0 || pile.isEmpty()) return;
        Tile t = pile.get(pile.size() - 1);
        float x = seatX[p], y = seatY[p], w = ptw * 0.6f;
        for (Fly f : flies) if (f.t == t) { x = f.x0; y = f.y0; w = f.w0; }
        dropFly(t);
        hidden.add(t.id);
        if (skin.deed.equals("at")) skin.deed = "";
        finale = new Finale(skin, t, g.jokers, x, y, w, piles[p].centerX(), piles[p].centerY(), piles[p].width());
        finaleAt = SystemClock.uptimeMillis();
    }

    private void fly(Tile t, boolean face, float x0, float y0, float w0, float x1, float y1, float w1, long start, long dur) {
        if (W == 0) return;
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
        int col = (int) Math.floor((x - rack.left - (skin.hx - skin.dx / 2 - rack.left)) / skin.dx);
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
        float x = (ev.getX() - ox) / S, y = (ev.getY() - oy) / S;
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                downX = curX = x; downY = curY = y;
                dragging = false;
                src = Src.NONE;
                pressed = null;
                for (Btn b : buttons) if (b.r.contains(x, y)) { pressed = b; invalidate(); return true; }
                talkHit = -1;
                if (talkOpen) {
                    if (talkBox.contains(x, y)) {
                        for (int i = 0; i < Talk.Line.values().length; i++) if (talkCell(i, tmp).contains(x, y)) talkHit = i;
                        invalidate();
                        return true;
                    }
                    if (!onFace(x, y)) { talkOpen = false; invalidate(); }
                }
                if (canTalk() && onFace(x, y)) { talkHit = -2; invalidate(); return true; }
                if (menuBtn.contains(x, y) || scoreBtn.contains(x, y)) return true;
                if (seenOpen && seenBox.contains(x, y)) return true;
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
                if (dragging && y < rack.top - 24) seenOpen = false; // the tile goes to the table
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
                if (talkHit != -1) {
                    int hit = talkHit;
                    talkHit = -1;
                    if (hit == -2) { if (onFace(x, y)) { haptic(); openTalk(!talkOpen); } }
                    else if (talkOpen && talkCell(hit, tmp).contains(x, y)) speak(Talk.Line.values()[hit]);
                    invalidate();
                    return true;
                }
                if (menuBtn.contains(x, y) && menuBtn.contains(downX, downY)) { sounds.click(); host.onMenu(); return true; }
                if (scoreBtn.contains(x, y) && scoreBtn.contains(downX, downY)) { sounds.click(); host.onHandEnd(null); return true; }
                if (seenOpen && seenBox.contains(downX, downY)) { showSeen(false); return true; }
                if (src == Src.NONE && lesson == null && !dealing() && g.indicator != null && (tmp2Contains(indRect, downX, downY, 5) || tmp2Contains(okeyRect, downX, downY, 12))) { showSeen(!seenOpen); return true; }
                if (dragging) drop(x, y);
                else tap();
                dragging = false;
                src = Src.NONE;
                dragTile = null;
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                dragging = false; src = Src.NONE; dragTile = null; pressed = null; talkHit = -1;
                invalidate();
                return true;
        }
        return super.onTouchEvent(ev);
    }

    /** The human's face and the sign beside it. */
    private boolean onFace(float x, float y) {
        float fx = (float) skin.faceX(), fy = (float) skin.faceY();
        faceBox.set(-60, fy - 54, Math.min(rack.left - 4, fx + 62), fy + 40);
        return faceBox.contains(x, y);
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
                    if (lesson == null && Math.hypot(downX - seatX[p], downY - seatY[p]) < 34) {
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
                    if (puzzle != null) { suppressFly = true; answer(t); suppressFly = false; if (g.players[0].has(t)) settle(t); return; }
                    String pen = g.discardPenalty(0, t);
                    if (pen != null) { settle(t); host.confirm(pen + " Yine de atılsın mı?", "At", () -> doDiscard(t)); return; }
                    suppressFly = true;
                    doDiscard(t);
                    suppressFly = false;
                    haptic();
                    return;
                }
                if (puzzle == null && g.classic() && myPlay() && finishZone.contains(x, y)) {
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
