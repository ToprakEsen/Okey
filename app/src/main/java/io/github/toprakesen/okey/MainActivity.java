package io.github.toprakesen.okey;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.inputmethod.EditorInfo;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.FutureTask;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import io.github.toprakesen.okey.game.Bot;
import io.github.toprakesen.okey.game.Cup;
import io.github.toprakesen.okey.game.DailyLog;
import io.github.toprakesen.okey.game.Game;
import io.github.toprakesen.okey.game.Jokers;
import io.github.toprakesen.okey.game.Lesson;
import io.github.toprakesen.okey.game.Records;
import io.github.toprakesen.okey.game.Review;
import io.github.toprakesen.okey.game.Rivals;
import io.github.toprakesen.okey.game.Solver;
import io.github.toprakesen.okey.game.Tile;

/** Menu, settings and dialogs; hosts the table (GameView) while a game runs. Checks for updates. */
public final class MainActivity extends Activity implements GameView.Host {
    private static final Locale TR = new Locale("tr");
    private static final String[] LOUDNESS = {"Kapalı", "Kısık", "Normal", "Yüksek"};
    private static final String APP_URL = "https://github.com/ToprakEsen/Okey-releases/releases/latest";

    /** What the running game belongs to; each kind has its own place for an unfinished game. */
    private enum Kind { NORMAL, DAILY, CUP, LESSON }
    private static final long CHECK_EVERY_MS = 3 * 60 * 60 * 1000L;

    private Prefs prefs;
    private Sounds sounds;
    private Ambience ambience;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private float dp;

    private Game game;
    private GameView gameView;
    private boolean demo, inSettings;
    private Kind kind = Kind.NORMAL;
    private int level;
    private DailyLog daily;
    /** The day whose hand is being played, and whether its result counts (only the first does). */
    private LocalDate day;
    private boolean counts;
    private Cup cup;
    /** Works out the summary of the hand that just ended. */
    private FutureTask<Summary> summary;
    private Records records;
    private Dialog handDialog;
    /** Earned in the hand that just ended; shown on its result card. */
    private List<Records.Achievement> fresh = new ArrayList<>();
    /** The current page, and above it short messages. */
    private FrameLayout stage, over, notes;
    /** The pause screen while a game is stopped; the main menu when it is Karma's. */
    private Slant pause;
    private KarmaMenu karmaMenu;

    private TextView footer;
    private boolean updating, checkedThisRun, autoInstallTried;
    private File downloadedUpdate;
    private String downloadedVersion;
    private Object backCallback;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        dp = getResources().getDisplayMetrics().density;
        prefs = new Prefs(this);
        TileArt.style = prefs.tiles();
        Look.karma = getIntent().getIntExtra("look", prefs.look()) == 1;
        String demo = getIntent().getStringExtra("demo");
        this.demo = demo != null;
        daily = new DailyLog(demo == null ? prefs.daily() : demo.equals("daily") ? demoDays() : null);
        cup = demo == null ? Cup.load(prefs.cup()) : null;
        // test runs keep their own counters and do not touch the real ones
        if (demo != null) records = new Records(demoStore(demo.equals("stats")));
        else records = new Records(new Records.Store() {
            @Override public int get(String key) { return prefs.stat(key); }
            @Override public void set(String key, int value) { prefs.stat(key, value); }
        });
        ambience = new Ambience(this);
        ambient();
        sounds = new Sounds(this, ambience);
        sounds.enabled = prefs.sound();
        sounds.tune = prefs.winTune();
        FrameLayout all = new FrameLayout(this);
        stage = new FrameLayout(this);
        notes = new FrameLayout(this);
        over = new FrameLayout(this);
        all.addView(stage, match());
        all.addView(over, match());
        all.addView(notes, match());
        setContentView(all);
        showMenu();
        immersive(getWindow()); // needs the decor view, which setContentView creates
        if (demo == null) offerLesson();
        else if (demo.equals("menu")) offerLessonCard();
        else if (demo.equals("stats")) showStats();
        else if (demo.equals("settings")) showSettings();
        else if (demo.equals("rules")) showRules();
        else if (demo.equals("pause")) {
            startGame(Game.Mode.YUZBIR, false);
            gameView.setAutoplay(true, false);
            ui.postDelayed(this::onMenu, 4000);
        }
        else if (demo.equals("lesson")) startLesson();
        else if (demo.equals("daily")) showDaily();
        else if (demo.equals("cupplay")) {
            cup = Cup.start(Game.Mode.YUZBIR, new Random());
            playCup();
            gameView.setAutoplay(true, false);
        } else if (demo.startsWith("cup")) showDemoCup(demo.equals("cupwon") ? 3 : 1);
        else if (demo.equals("summary")) showDemoSummary();
        else if (demo.endsWith("win")) { showWonGame(demo.startsWith("101") ? Game.Mode.YUZBIR : Game.Mode.CLASSIC, demo.contains("esli")); }
        else {
            startGame(demo.startsWith("101") ? Game.Mode.YUZBIR : Game.Mode.CLASSIC, demo.contains("esli"));
            if (demo.endsWith("okey")) gameView.skipToOkey();
            else gameView.setAutoplay(true, demo.endsWith("el"));
        }
    }

    private static Records.Store demoStore(boolean filled) {
        java.util.Map<String, Integer> m = new java.util.HashMap<>();
        if (filled) {
            String[] k = {"classic_played", "classic_won", "yuzbir_played", "yuzbir_won", "hands", "hands_won", "okey_finish", "best_open", "streak", "best_streak"};
            int[] v = {14, 6, 9, 5, 61, 19, 2, 142, 2, 4};
            for (int i = 0; i < k.length; i++) m.put(k[i], v[i]);
        }
        return new Records.Store() {
            @Override public int get(String key) { return m.getOrDefault(key, 0); }
            @Override public void set(String key, int value) { m.put(key, value); }
        };
    }

    /** Test mode (--es demo classicwin|101win|101esliwin): plays unseen until the human has won a game, then shows its end. */
    private void showWonGame(Game.Mode mode, boolean partners) {
        String[] names = {prefs.name(), "Elif", "Kemal", "Derya"};
        for (int n = 0; n < 60; n++) {
            Game g = new Game(mode, names, 1, 2, n, partners, false);
            playOut(g, 2, n);
            if (g.phase != Game.Phase.GAME_OVER || !g.humanWon() || g.last.winner != 0) continue;
            play(g, Kind.NORMAL, prefs.level(), 1, null);
            onHandOver(g.last);
            ui.postDelayed(() -> onHandEnd(g.last), 600);
            return;
        }
    }

    /** Test modes: bots play all four seats, unseen, to the end of the game. */
    private static void playOut(Game g, int level, long seed) {
        Bot[] b = new Bot[4];
        for (int i = 0; i < 4; i++) b[i] = new Bot(level, seed * 4 + i, Rivals.styleOf(g.players[i].name));
        if (g.handNo == 0) g.startHand();
        for (int i = 0; i < 3000 && g.phase != Game.Phase.GAME_OVER; i++) {
            if (g.phase == Game.Phase.HAND_OVER) g.nextHand();
            else if (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn);
            else b[g.turn].play(g, g.turn);
        }
    }

    private static String demoDays() {
        DailyLog l = new DailyLog(null);
        int[][] r = {{0, 47, 2}, {1, -101, 1}, {2, 202, 4}, {3, 63, 3}, {5, 18, 1}, {6, 90, 3}};
        for (int[] x : r) l.add(LocalDate.now().minusDays(x[0]), x[1], x[2]);
        return l.save();
    }

    private void showDemoCup(int rounds) {
        Random rnd = new Random(4);
        cup = Cup.start(Game.Mode.YUZBIR, rnd);
        for (int i = 0; i < rounds; i++) cup.finish(new int[]{0, 2, 1, 3}, rnd);
        showCup();
    }

    /** A hand whose summary names a missed chance. */
    private void showDemoSummary() {
        for (int n = 0; n < 200; n++) {
            Game g = new Game(Game.Mode.YUZBIR, new String[]{prefs.name(), "Elif", "Kemal", "Derya"}, 1, 20, n);
            playOut(g, 0, n);
            boolean good = false;
            for (Review.Insight i : g.review.insights()) if (i.text.contains("tutsaydın")) good = true;
            if (!good || g.review.progress().size() < 4) continue;
            play(g, Kind.NORMAL, prefs.level(), 1, null);
            onHandOver(g.last);
            ui.postDelayed(this::showSummary, 600);
            return;
        }
    }

    /** Shows a page: it fades in over the old one. */
    private void go(View next) {
        while (stage.getChildCount() > 1) stage.removeViewAt(0);
        final View old = stage.getChildCount() > 0 ? stage.getChildAt(0) : null;
        next.setClickable(true); // touches must not reach the page below
        stage.addView(next, match());
        if (old == null) return;
        old.animate().cancel();
        next.setAlpha(0f);
        next.setScaleX(1.04f);
        next.setScaleY(1.04f);
        next.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260).withLayer().withEndAction(() -> stage.removeView(old));
    }

    @Override protected void onPause() {
        saveGame();
        sounds.hush();
        ambience.pause();
        super.onPause();
    }

    /** Hands the settings for what is heard behind the game over to its player. */
    private void ambient() {
        ambience.murmur(prefs.sound() ? prefs.murmur() : 0);
        ambience.music(prefs.sound() ? prefs.music() : 0);
    }

    /** Keeps the running game so the menu can offer "Devam Et" (also after Android closed the app). */
    private void saveGame() {
        if (game == null || demo || kind == Kind.LESSON) return;
        if (kind != Kind.NORMAL) {
            String s = game.phase == Game.Phase.GAME_OVER ? null : game.save();
            if (kind == Kind.CUP) prefs.cupSave(s);
            else if (counts) prefs.dailySave(day.toString(), s);
            return;
        }
        if (game.phase == Game.Phase.GAME_OVER) { prefs.clearSave(); return; }
        String summary;
        if (game.classic()) summary = "Klasik · " + game.players[0].total + " puan";
        else summary = (game.partners ? "Eşli 101" : "101") + (game.doubling ? " katlamalı" : "") + " · El " + Math.max(1, game.handNo) + "/" + game.handsTotal;
        prefs.saveGame(game.save(), summary);
    }

    @Override protected void onResume() {
        super.onResume();
        ambience.start();
        immersive(getWindow());
        if (game == null) maybeCheckUpdate(false);
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) immersive(getWindow());
    }

    @Override protected void onDestroy() {
        if (gameView != null) gameView.stop();
        sounds.release();
        ambience.release();
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    private static void immersive(Window w) {
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
            WindowInsetsController c = w.getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }
    }

    private int px(float v) { return Math.round(v * dp); }

    // ------------------------------------------------------------------ menu

    /** The table is left: the game is kept, its view stops. */
    private void leaveGame() {
        dropPause();
        saveGame();
        if (gameView != null) { gameView.stop(); gameView = null; }
        game = null;
    }

    private void showMenu() {
        sounds.stopTune();
        leaveGame();
        inSettings = false;
        setBackHandler(false);
        footer = null;
        karmaMenu = null;
        if (Look.karma) { showKarmaMenu(); return; }

        FrameLayout root = new FrameLayout(this);
        root.addView(new MenuArt.Backdrop(this, prefs.theme()), match());

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(px(28), px(14), px(28), px(6));

        LinearLayout main = new LinearLayout(this);
        main.setGravity(Gravity.CENTER_VERTICAL);
        page.addView(main, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // left: logo, and the unfinished game if there is one
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setGravity(Gravity.CENTER_HORIZONTAL);
        String saved = prefs.savedGame();
        left.addView(new MenuArt.LogoView(this), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(saved != null ? 118 : 140)));
        TextView sub = label("Üç rakibe karşı, internetsiz ve reklamsız", 13, 0xB3FFFFFF);
        sub.setPadding(0, px(10), 0, 0);
        left.addView(sub);
        if (saved != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(58));
            lp.setMargins(px(12), px(14), px(12), 0);
            left.addView(resumeButton(), lp);
        }
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        llp.rightMargin = px(18);
        main.addView(left, llp);

        // right: one card per game
        LinearLayout cards = new LinearLayout(this);
        cards.addView(card(0, "Klasik Okey", "14 taş · gösterge", 0xFFB9792A, 0xFF7A4413, v -> askNewGame(Game.Mode.CLASSIC, false)), cardLp());
        cards.addView(card(1, "101 Okey", "101 ile aç · işle", 0xFF2C7F96, 0xFF134558, v -> askNewGame(Game.Mode.YUZBIR, false)), cardLp());
        cards.addView(card(2, "Eşli 101", "karşındaki bot eşin", 0xFF8A5AA8, 0xFF4A2A66, v -> askNewGame(Game.Mode.YUZBIR, true)), cardLp());
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.addView(cards);
        LinearLayout solo = new LinearLayout(this);
        LocalDate today = LocalDate.now();
        int[] mine = daily.get(today);
        int streak = daily.streak(today);
        solo.addView(wide(0, "Günün Eli", mine != null ? "bugün " + mine[1] + ". oldun" : streak > 0 ? streak + " günlük serin var" : "herkese aynı taşlar", v -> showDaily()), wideLp());
        solo.addView(wide(1, "Turnuva", cup != null && cup.running() ? Cup.ROUNDS[cup.round] + " seni bekliyor" : "16 oyuncu, tek kupa", v -> showCup()), wideLp());
        right.addView(solo);
        main.addView(right, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.65f));

        LinearLayout small = new LinearLayout(this);
        small.setGravity(Gravity.CENTER);
        small.addView(chip("Ayarlar", Marks.GEAR, null, 0xFF24282B, v -> showSettings()), smallLp());
        small.addView(chip("Kurallar", Marks.BOOK, null, 0xFF1C5DB3, v -> showRules()), smallLp());
        small.addView(chip("Öğretici", 0, "?", 0xFF1F7A45, v -> startLesson()), smallLp());
        small.addView(chip("İstatistik", Marks.BARS, null, 0xFFC62A22, v -> showStats()), smallLp());
        page.addView(small);

        footer = label("", 12, 0x99FFFFFF);
        footer.setPadding(px(12), px(8), px(12), px(6));
        footer.setOnClickListener(v -> maybeCheckUpdate(true));
        setFooter(downloadedVersion != null ? "Yeni sürüm " + downloadedVersion + " hazır · kurmak için dokun" : "Güncellemeleri denetlemek için dokun");
        if (downloadedUpdate != null) footer.setOnClickListener(v -> installUpdate());
        page.addView(footer);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(page, match());
        root.addView(sv, match());
        go(root);
        installUpdateIfReady();
    }

    /** Karma's menu: every game a leaning row, the logo beside it. */
    private void showKarmaMenu() {
        List<Slant.Item> rows = new ArrayList<>(), small = new ArrayList<>();
        LocalDate today = LocalDate.now();
        int[] mine = daily.get(today);
        int streak = daily.streak(today);
        if (prefs.savedGame() != null) rows.add(new Slant.Item("Devam et", prefs.savedSummary(), Marks.PLAY, null, 0xFF1F7A45, this::resumeGame));
        rows.add(new Slant.Item("101 Okey", "101 ile aç, işle", 0, "101", 0xFFC62A22, () -> askNewGame(Game.Mode.YUZBIR, false)));
        rows.add(new Slant.Item("Klasik Okey", "14 taş, gösterge", 0, "14", 0xFF1C5DB3, () -> askNewGame(Game.Mode.CLASSIC, false)));
        rows.add(new Slant.Item("Eşli 101", "karşındaki bot eşin", 0, "2", 0xFFD98200, () -> askNewGame(Game.Mode.YUZBIR, true)));
        rows.add(new Slant.Item("Günün eli", mine != null ? "bugün " + mine[1] + ". oldun" : streak > 0 ? streak + " günlük serin var" : "herkese aynı taşlar",
                0, Integer.toString(today.getDayOfMonth()), 0xFF24282B, this::showDaily));
        rows.add(new Slant.Item("Turnuva", cup != null && cup.running() ? Cup.ROUNDS[cup.round] + " seni bekliyor" : "16 oyuncu, tek kupa", Marks.CUP, null, 0xFFD98200, this::showCup));
        small.add(new Slant.Item("Ayarlar", null, Marks.GEAR, null, 0, this::showSettings));
        small.add(new Slant.Item("Kurallar", null, Marks.BOOK, null, 0, this::showRules));
        small.add(new Slant.Item("Öğretici", null, 0, "?", 0, this::startLesson));
        small.add(new Slant.Item("İstatistik", null, Marks.BARS, null, 0, this::showStats));
        karmaMenu = new KarmaMenu(this, sounds, prefs.theme(), "Ne oynuyoruz?", "Üç rakibe karşı,", "internetsiz ve reklamsız", rows, small);
        setFooter(downloadedVersion != null ? "Yeni sürüm " + downloadedVersion + " hazır · kurmak için dokun" : "Güncellemeleri denetlemek için dokun");
        go(karmaMenu);
        installUpdateIfReady();
    }

    private static FrameLayout.LayoutParams match() {
        return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(168), 1);
        lp.setMargins(px(6), px(4), px(6), px(6));
        return lp;
    }

    private LinearLayout.LayoutParams wideLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(56), 1);
        lp.setMargins(px(6), px(4), px(6), px(8));
        return lp;
    }

    /** A flat key with a picture, a name and one line that changes. */
    private View wide(int icon, String name, String about, View.OnClickListener l) {
        LinearLayout b = new LinearLayout(this);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setBackground(surface(0x40000000, 0x59000000, 18, 0x80F4C872));
        b.setPadding(px(14), 0, px(12), 0);
        b.addView(new Fx.Icon(this, icon, Integer.toString(LocalDate.now().getDayOfMonth())), new LinearLayout.LayoutParams(px(38), px(40)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(px(12), 0, 0, 0);
        TextView n = title(name, 16, 0xFFFFFFFF), a = label(about, 12, 0xFFF4C872);
        n.setGravity(Gravity.START);
        a.setGravity(Gravity.START);
        a.setSingleLine(true);
        texts.addView(n);
        texts.addView(a);
        b.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        onTap(b, l);
        return b;
    }

    private LinearLayout.LayoutParams smallLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px(132), px(42));
        lp.setMargins(px(6), 0, px(6), 0);
        return lp;
    }

    private TextView label(String s, float size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private TextView title(String s, float size, int color) {
        TextView t = label(s, size, color);
        t.setTypeface(Look.karma ? Look.HEAD : Look.MEDIUM);
        if (Look.karma) t.setTextSize(size * 1.1f);
        return t;
    }

    /** The look of a key: the main one is gold. */
    private void dress(TextView t, boolean primary) {
        if (!Look.karma) {
            t.setBackground(primary ? surface(0xFFF6CF7C, 0xFFD99A33, 21, 0x66FFFFFF) : surface(0x33FFFFFF, 0x1FFFFFFF, 21, 0x40FFFFFF));
            return;
        }
        Drawable d = primary ? new Look.Slab(Look.GOLD_TOP, Look.GOLD_LOW, px(11), Look.RED, px(4), 0, 0) : new Look.Slab(0xCC04110F, 0xCC04110F, px(11), 0, 0, 0x33FFFFFF, dp);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x59FFFFFF), d, null));
        t.setPadding(0, 0, primary ? px(4) : 0, primary ? px(4) : 0);
    }

    /** The look of a card that lies over the table. */
    private void sheet(LinearLayout card) {
        card.setBackground(new Look.Sheet(prefs.theme(), dp));
        if (Look.karma) card.setPadding(px(38), px(16), px(28), px(16));
        else card.setPadding(px(24), px(18), px(24), px(16));
    }

    /** Background with a ripple, rounded or (Karma) slanted; stroke 0 = no border. */
    private Drawable surface(int top, int bottom, float radius, int stroke) {
        if (Look.karma) return new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), new Look.Slab(top, bottom, px(7), 0, 0, stroke, dp), null);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        g.setCornerRadius(px(radius));
        if (stroke != 0) g.setStroke(px(1), stroke);
        return new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), g, null);
    }

    private void onTap(View v, View.OnClickListener l) {
        v.setOnClickListener(x -> { sounds.click(); l.onClick(x); });
    }

    /** One of several choices. */
    private void onPick(View v, View.OnClickListener l) {
        v.setOnClickListener(x -> { sounds.select(); l.onClick(x); });
    }

    /** A game mode: picture, name, one line about it. */
    private View card(int art, String name, String about, int top, int bottom, View.OnClickListener l) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setBackground(surface(top, bottom, 20, 0x40FFFFFF));
        b.setElevation(px(6));
        b.setPadding(px(8), px(6), px(8), px(16));
        b.addView(new MenuArt.CardArt(this, art), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        b.addView(title(name, 18, 0xFFFFFFFF), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        b.addView(label(about, 12, 0xCCFFFFFF), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        onTap(b, l);
        return b;
    }

    private View resumeButton() {
        FrameLayout f = new FrameLayout(this);
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER);
        f.setBackground(surface(0xFFF6CF7C, 0xFFD99A33, 29, 0x66FFFFFF));
        f.setElevation(px(5));
        b.addView(title("Devam Et", 18, 0xFF1C1408));
        b.addView(label(prefs.savedSummary(), 12, 0xB31C1408));
        f.addView(b, match());
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(px(34), px(42), Gravity.CENTER_VERTICAL);
        lp.leftMargin = px(20);
        f.addView(new Marks.Tile(this, Marks.PLAY, null, 0xFF1F7A45), lp);
        onTap(f, v -> resumeGame());
        return f;
    }

    private View chip(String name, int icon, String mark, int color, View.OnClickListener l) {
        LinearLayout b = new LinearLayout(this);
        b.setGravity(Gravity.CENTER);
        b.setBackground(surface(0x33FFFFFF, 0x1FFFFFFF, 21, 0x40FFFFFF));
        b.addView(new Marks.Tile(this, icon, mark, color), new LinearLayout.LayoutParams(px(24), px(30)));
        TextView t = title(name, 15, 0xFFFFFFFF);
        t.setPadding(px(9), 0, px(4), 0);
        b.addView(t);
        onTap(b, l);
        return b;
    }

    // ------------------------------------------------------------------ game

    /** A new game from the menu; asks first when it would throw away the saved one. */
    private void askNewGame(Game.Mode mode, boolean partners) {
        if (prefs.savedGame() == null) { startGame(mode, partners); return; }
        confirm("Yarım kalan oyun (" + prefs.savedSummary() + ") silinip yeni oyun başlasın mı?", "Yeni oyun", () -> startGame(mode, partners));
    }

    private void startGame(Game.Mode mode, boolean partners) {
        if (!demo) prefs.clearSave();
        Game g = new Game(mode, Rivals.table(prefs.name(), new Random()), prefs.hands101(), prefs.startPoints(), System.nanoTime(), partners, prefs.doubling());
        g.okeyPenalty = prefs.okeyPenalty();
        play(g, Kind.NORMAL, prefs.level(), System.nanoTime(), null);
    }

    private void resumeGame() {
        String s = prefs.savedGame();
        if (s == null) return;
        Game g;
        try {
            g = Game.load(s, System.nanoTime());
        } catch (IllegalArgumentException e) {
            prefs.clearSave();
            toast("Kayıtlı oyun açılamadı.");
            showMenu();
            return;
        }
        play(g, Kind.NORMAL, prefs.level(), System.nanoTime(), null);
    }

    private void play(Game g, Kind kind, int level, long seed, String tag) { play(g, kind, level, seed, tag, null); }

    private void play(Game g, Kind kind, int level, long seed, String tag, Lesson lesson) {
        dropPause();
        if (gameView != null) gameView.stop();
        game = g;
        this.kind = kind;
        this.level = level;
        inSettings = false;
        summary = null;
        sounds.enabled = prefs.sound();
        sounds.stopTune();
        gameView = new GameView(this, game, level, seed, this, prefs, sounds);
        gameView.tag = tag;
        if (lesson != null) gameView.teach(lesson);
        go(gameView);
        setBackHandler(true);
        final GameView v = gameView;
        v.post(v::start);
    }

    private void setBackHandler(boolean inGame) {
        if (Build.VERSION.SDK_INT < 33) return;
        OnBackInvokedDispatcher d = getOnBackInvokedDispatcher();
        if (backCallback != null) { d.unregisterOnBackInvokedCallback((OnBackInvokedCallback) backCallback); backCallback = null; }
        if (inGame) {
            OnBackInvokedCallback cb = this::goBack;
            d.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb);
            backCallback = cb;
        }
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() {
        if (game != null || inSettings) goBack();
        else super.onBackPressed();
    }

    private void goBack() {
        if (inSettings) showMenu();
        else onMenu();
    }

    private AlertDialog.Builder dialog() { return new AlertDialog.Builder(this, R.style.Theme_Okey_Dialog); }

    private AlertDialog showDialog(AlertDialog.Builder b) {
        AlertDialog d = b.create();
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(new InsetDrawable(new Look.Sheet(prefs.theme(), dp), px(16)));
        }
        d.setOnShowListener(x -> {
            if (d.getWindow() != null) {
                d.getWindow().getDecorView().setSystemUiVisibility(getWindow().getDecorView().getSystemUiVisibility());
            }
        });
        d.show();
        // capitals would turn "Sonraki" into "SONRAKI" on phones that are not in Turkish
        for (int w : new int[]{AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL})
            if (d.getButton(w) != null) d.getButton(w).setAllCaps(false);
        return d;
    }

    @Override public void onMenu() {
        if (game == null) return;
        if (pause != null) { // the back key: out of the pause, or into it again while it still closes
            if (pause.isOpen()) pause.close(); else { pause.reopen(); gameView.pause(true); }
            return;
        }
        if (gameView == null || gameView.getWidth() == 0) return;
        List<Slant.Item> items = new ArrayList<>();
        items.add(new Slant.Item("Devam et", null, Marks.PLAY, null, 0xFF1F7A45, () -> { if (pause != null) pause.close(); }));
        if (kind != Kind.LESSON) items.add(new Slant.Item("Puan tablosu", null, Marks.BARS, null, 0xFFC62A22, () -> onHandEnd(null)));
        items.add(new Slant.Item("Kurallar", null, Marks.BOOK, null, 0xFF1C5DB3, this::showRules));
        if (kind == Kind.NORMAL) items.add(new Slant.Item("Yeni oyun", null, Marks.AGAIN, null, 0xFFD98200,
                () -> confirm("Bu oyun bırakılıp yenisi başlasın mı?", "Yeni oyun", () -> startGame(game.mode, game.partners))));
        items.add(kind == Kind.LESSON ? new Slant.Item("Dersi bırak", null, Marks.HOME, null, 0xFF24282B, this::showMenu)
                : new Slant.Item("Ana menüye dön", kind == Kind.DAILY && !counts ? null : "Oyun kaydedilir", Marks.HOME, null, 0xFF24282B, this::showMenu));

        String name = kind == Kind.LESSON ? "Ders durdu" : "Oyun durdu", accent = null;
        String about = game.classic() ? "Klasik, " + game.players[0].total + " puan." : (game.partners ? "Eşli 101" : "101") + (game.doubling ? " katlamalı" : "") + ", el " + Math.max(1, game.handNo) + "/" + game.handsTotal + ".";
        if (kind == Kind.LESSON) about = "101 öğreniyorsun.";
        else if (gameView.tag != null) about = gameView.tag + ", " + (game.classic() ? "klasik." : "101.");
        if (game.phase == Game.Phase.DRAW || game.phase == Game.Phase.PLAY) accent = game.turn == 0 ? "Sıra sende" : "Sıra: " + game.players[game.turn].name;
        Slant.Audio audio = new Slant.Audio() {
            @Override public boolean sound() { return prefs.sound(); }
            @Override public void sound(boolean on) { soundOn(on); }
            @Override public int level(boolean music) { return music ? prefs.music() : prefs.murmur(); }
            @Override public void level(boolean music, int l) { if (music) prefs.music(l); else prefs.murmur(l); ambient(); }
        };
        final GameView table = gameView;
        final Slant p = Look.karma ? new KarmaMenu(this, sounds, audio, prefs.theme(), table, name, about, accent, items)
                : new KecePause(this, sounds, audio, prefs.theme(), table, name, about, accent, items);
        table.pause(true);
        p.onOpened = () -> { if (pause == p && p.isOpen()) table.setVisibility(View.INVISIBLE); }; // hidden by the blurred copy: need not be drawn
        p.onClosing = () -> table.setVisibility(View.VISIBLE);
        p.onClosed = () -> { if (pause == p && !p.isOpen()) dropPause(); };
        pause = p;
        over.addView(p, match());
    }

    /** Takes the pause screen away at once; the game goes on if it is still there. */
    private void dropPause() {
        if (pause == null) return;
        over.removeView(pause);
        pause = null;
        if (gameView == null) return;
        gameView.setVisibility(View.VISIBLE);
        gameView.pause(false);
    }

    private void soundOn(boolean on) {
        prefs.sound(on);
        sounds.enabled = on;
        if (!on) sounds.stopTune();
        ambient();
    }

    @Override public void confirm(String message, String yes, Runnable onYes) {
        if (Look.karma) {
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.addView(heading("Emin misin?"));
            TextView t = label(message, 16, 0xF2FFFFFF);
            t.setGravity(Gravity.START);
            t.setPadding(0, px(10), 0, px(4));
            box.addView(t);
            overlay(box, 500, yes, onYes, "Vazgeç", () -> { }, true);
            return;
        }
        showDialog(dialog().setMessage(message).setPositiveButton(yes, (d, w) -> { sounds.click(); onYes.run(); }).setNegativeButton("Vazgeç", (d, w) -> sounds.click()));
    }

    /** Karma: a leaning headline with a hard shadow. */
    private TextView heading(String s) {
        TextView t = title(Look.up(s), 25, Look.CREAM);
        t.setGravity(Gravity.START);
        t.setShadowLayer(0.01f, px(2), px(2), Look.dark(prefs.theme()));
        t.setPivotX(0);
        t.setRotation(-1.6f);
        return t;
    }

    /** A short message: on the table in its status line, elsewhere on a small card at the bottom. */
    private void toast(String s) {
        if (gameView != null) { gameView.note(s); return; }
        TextView t = title(s, 15, 0xFF2A1B08);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFFFFF3DC);
        g.setCornerRadius(px(22));
        t.setBackground(g);
        t.setElevation(px(8));
        t.setPadding(px(22), px(11), px(22), px(11));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.setMargins(px(24), 0, px(24), px(40));
        notes.removeAllViews();
        notes.addView(t, lp);
        t.setAlpha(0f);
        t.setTranslationY(px(24));
        t.animate().alpha(1f).translationY(0).setDuration(220).withEndAction(() ->
                t.animate().alpha(0f).setStartDelay(2200).setDuration(260).withEndAction(() -> notes.removeView(t)));
    }

    /** Hand result (r != null) or the score table (r == null). */
    @Override public void onHandEnd(Game.HandResult r) {
        if (game == null || isFinishing()) return;
        if (r != null) dropPause(); // the hand ended while the pause screen came in
        if (kind == Kind.LESSON) { if (r != null) showLessonDone(); return; }
        if (handDialog != null && handDialog.isShowing()) handDialog.dismiss();
        final Dialog d = new Dialog(this, R.style.Theme_Okey_Overlay);
        handDialog = d;
        boolean classic = game.classic(), over = r != null && r.gameOver;
        boolean tie = over && game.partners && game.teamTotal(0) == game.teamTotal(1);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        sheet(card);
        if (!Look.karma) card.setElevation(px(12));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout body = new LinearLayout(this);
        body.setGravity(Gravity.CENTER_VERTICAL);
        box.addView(body);

        if (r != null) {
            // left: who won, large
            int first = over ? r.ranking[0] : r.winner;
            int[] seats = first < 0 || tie ? new int[0] : over && game.partners ? new int[]{first, Game.partner(first)} : new int[]{first};
            String[] names = new String[4];
            for (int i = 0; i < 4; i++) names[i] = game.players[i].name;
            boolean mine = over ? game.humanWon() : r.winner == 0;
            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setGravity(Gravity.CENTER);
            View face = new Fx.Portrait(this, names, prefs.avatar(), mine, over && !tie, seats);
            left.addView(face, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(124)));
            pop(face);
            String head = r.title;
            if (over) {
                String winner = names[first] + (game.partners ? " ve " + names[Game.partner(first)] : "");
                head = tie ? "Oyun berabere bitti" : mine ? (game.partners ? "Tebrikler, kazandınız!" : "Tebrikler, kazandın!") : "Oyunu " + winner + " kazandı";
            }
            if (over && kind == Kind.DAILY) head = "Günün elinde " + place(r) + (place(r) == 1 ? ". oldun!" : ". oldun");
            if (over && kind == Kind.CUP && cup != null)
                head = cup.won ? "Kupa senin!" : cup.out ? "Turnuva burada bitti" : (place(r) == 1 ? "Masayı kazandın: " : "İkinci oldun: ") + Cup.ROUNDS[cup.round].toLowerCase(TR) + " seni bekliyor!";
            TextView h = title(Look.key(head), 20, mine ? 0xFFF4C872 : 0xFFFFFFFF);
            h.setPadding(0, px(6), 0, 0);
            if (Look.karma) { h.setRotation(-3); h.setShadowLayer(0.01f, px(2), px(2), Look.dark(prefs.theme())); }
            left.addView(h);
            String about = over ? r.title + " " + r.detail : r.detail;
            if (!about.trim().isEmpty()) {
                TextView a = label(about.trim(), 12.5f, 0xB3FFFFFF);
                a.setPadding(0, px(4), 0, 0);
                left.addView(a);
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.rightMargin = px(20);
            body.addView(left, lp);
        }

        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        if (r == null) {
            TextView t = Look.karma ? heading("Puan tablosu") : title("Puan tablosu", 20, 0xFFFFFFFF);
            t.setGravity(Gravity.START);
            rows.addView(t);
        }
        TextView unit = label(classic ? "Puan" : "Toplam ceza", 12, 0x99FFFFFF);
        unit.setGravity(Gravity.END);
        unit.setPadding(0, 0, px(12), px(2));
        rows.addView(unit);
        int[] rank = game.ranking();
        for (int i = 0; i < 4; i++) {
            int s = rank[i];
            String name = game.players[s].name + (game.partners && s == 2 ? " (eşin)" : "");
            rows.addView(scoreRow(i, s, name, r == null ? null : r.delta[s], game.players[s].total, s == 0), rowLp());
        }
        if (game.partners)
            for (int team = 0; team < 2; team++)
                rows.addView(scoreRow(4 + team, -1, team == 0 ? "Takımın toplamı" : "Rakiplerin toplamı",
                        r == null ? null : r.delta[team] + r.delta[team + 2], game.teamTotal(team), team == 0), rowLp());
        body.addView(rows, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.25f));

        if (r != null && !r.winningHand.isEmpty()) {
            HandStrip hs = new HandStrip(this, grouped(r.winningHand, game.jokers), game.jokers);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(50));
            lp.topMargin = px(10);
            box.addView(hs, lp);
        }
        if (r != null) for (Records.Achievement a : fresh) box.addView(freshRow(a), rowLp());

        TextView foot = label(classic ? "Herkes " + game.startPoints + " puanla başlar; puanı 0'a inen olunca oyun biter. En çok puan kalan kazanır."
                : "El " + game.handNo + "/" + game.handsTotal + " · Toplamda en az cezası olan " + (game.partners ? "takım " : "") + "kazanır."
                + (game.doubling ? " Katlamalı: her açış öncekini geçmeli." : ""), 12, 0x80FFFFFF);
        foot.setPadding(0, px(10), 0, 0);
        if (kind == Kind.DAILY && over) foot.setText(counts ? "Bu el bugün herkese aynı dağıtılıyor. Yarın yeni bir el var." : "Bu alıştırmaydı: bugünkü ilk sonucun sayılır.");
        if (!over || kind == Kind.DAILY) box.addView(foot);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(box);
        card.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        LinearLayout keys = new LinearLayout(this);
        keys.setGravity(Gravity.CENTER);
        keys.setPadding(0, px(12), 0, 0);
        if (r == null) keys.addView(key("Kapat", true, d, () -> { }), keyLp());
        else {
            keys.addView(key("Ana menü", false, d, this::showMenu), keyLp());
            if (summary != null) {
                TextView t = title(Look.key("El özeti"), 15, 0xFFFFFFFF);
                dress(t, false);
                onTap(t, v -> showSummary());
                keys.addView(t, keyLp());
            }
            if (over && kind == Kind.DAILY) keys.addView(key("Günün eli", true, d, this::showDaily), keyLp());
            else if (over && kind == Kind.CUP) keys.addView(key("Turnuva", true, d, this::showCup), keyLp());
            else if (over) keys.addView(key("Yeni oyun", true, d, () -> startGame(game.mode, game.partners)), keyLp());
            else keys.addView(key("Sonraki el", true, d, () -> { if (gameView != null) gameView.nextHand(); }), keyLp());
        }
        card.addView(keys);

        FrameLayout root = new FrameLayout(this);
        root.setPadding(px(20), px(12), px(20), px(12));
        int screen = getResources().getDisplayMetrics().widthPixels;
        root.addView(card, new FrameLayout.LayoutParams(Math.min(px(r == null ? 440 : 700), screen - px(40)), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        FrameLayout layers = new FrameLayout(this);
        layers.addView(root, match());
        boolean party = over ? game.humanWon() : r != null && r.winner == 0;
        if (party) layers.addView(new Fx.Confetti(this, over ? 150 : 60), match());
        if (r == null) root.setOnClickListener(v -> d.dismiss());
        d.setContentView(layers);
        d.setCancelable(r == null);
        d.show();
        if (d.getWindow() != null) {
            d.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            immersive(d.getWindow());
        }
        card.setAlpha(0f);
        card.setScaleX(0.92f);
        card.setScaleY(0.92f);
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260);
        if (over && !tie) {
            if (kind == Kind.CUP && cup != null && !cup.won && !cup.out) sounds.hand(true, 200); // on to the next round
            else sounds.game(kind == Kind.CUP && cup != null ? cup.won : game.humanWon(), 200);
        }
    }

    private static void pop(View v) {
        v.setScaleX(0.3f);
        v.setScaleY(0.3f);
        v.animate().scaleX(1f).scaleY(1f).setStartDelay(120).setDuration(480).setInterpolator(new android.view.animation.OvershootInterpolator(1.6f));
    }

    private LinearLayout.LayoutParams rowLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = px(4);
        return lp;
    }

    private LinearLayout.LayoutParams keyLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px(156), px(42));
        lp.setMargins(px(8), 0, px(8), 0);
        return lp;
    }

    /** A button of the result card: closes it, then does its job. */
    private View key(String name, boolean primary, Dialog d, Runnable act) {
        TextView t = title(Look.key(name), 15, primary ? 0xFF1C1408 : 0xFFFFFFFF);
        dress(t, primary);
        onTap(t, v -> { d.dismiss(); act.run(); });
        return t;
    }

    /** Face, name, what this hand brought, total (counting up to it). seat < 0: a team. delta null: only the total. */
    private View scoreRow(int index, int seat, String name, Integer delta, int total, boolean me) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(px(8), px(3), px(12), px(3));
        GradientDrawable g = new GradientDrawable();
        g.setColor(me ? 0x33E8B04B : 0x14FFFFFF);
        g.setCornerRadius(px(12));
        row.setBackground(!Look.karma ? g : me ? new Look.Slab(Look.GOLD_TOP, Look.GOLD_LOW, px(9), Look.RED, px(3), 0, 0) : new Look.Slab(0x8C000000, 0x8C000000, px(9), 0, 0, 0, 0));
        final int ink = Look.karma && me ? Look.INK : me ? 0xFFF4C872 : 0xFFFFFFFF;
        if (Look.karma) row.setPadding(px(14), px(3), px(18), px(5));
        if (seat >= 0) {
            String[] names = new String[4];
            for (int i = 0; i < 4; i++) names[i] = game.players[i].name;
            row.addView(new Fx.Portrait(this, names, prefs.avatar(), false, false, seat), new LinearLayout.LayoutParams(px(32), px(game.partners ? 25 : 32)));
        } else row.addView(new View(this), new LinearLayout.LayoutParams(px(4), px(25)));
        TextView n = title(name, 15, ink);
        n.setGravity(Gravity.START);
        n.setSingleLine(true);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        n.setPadding(px(10), 0, px(6), 0);
        row.addView(n, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (delta != null) {
            boolean good = game.classic() ? delta > 0 : delta < 0;
            TextView c = title((delta > 0 ? "+" : "") + delta, 13, delta == 0 ? 0x99FFFFFF : good ? 0xFF8FE3B0 : 0xFFFFA598);
            GradientDrawable b = new GradientDrawable();
            b.setColor(Look.karma && me ? 0xE61C1408 : delta == 0 ? 0x1AFFFFFF : good ? 0x333FB27F : 0x33D0514A);
            b.setCornerRadius(px(Look.karma ? 0 : 10));
            c.setBackground(b);
            c.setPadding(px(9), px(2), px(9), px(2));
            row.addView(c);
        }
        TextView t = title(Integer.toString(total), 17, ink);
        t.setGravity(Gravity.END);
        t.setMinWidth(px(58));
        row.addView(t);
        if (delta != null) {
            row.setAlpha(0f);
            row.setTranslationX(px(28));
            row.animate().alpha(1f).translationX(0).setStartDelay(180 + index * 90L).setDuration(260);
            if (delta != 0) {
                int from = total - delta;
                t.setText(Integer.toString(from));
                ValueAnimator a = ValueAnimator.ofInt(from, total);
                a.setStartDelay(500 + index * 90L);
                a.setDuration(900);
                a.addUpdateListener(x -> t.setText(Integer.toString((Integer) x.getAnimatedValue())));
                a.start();
            }
        }
        return row;
    }

    private View freshRow(Records.Achievement a) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(px(12), px(4), px(12), px(4));
        row.setBackground(surface(0x40F4C872, 0x26F4C872, 14, 0x66F4C872));
        View b = new Fx.Badge(this, a.mark, true);
        row.addView(b, new LinearLayout.LayoutParams(px(38), px(42)));
        pop(b);
        TextView t = title("Yeni başarım: " + a.title + " · " + a.detail, 14, 0xFFFFE3A6);
        t.setGravity(Gravity.START);
        t.setPadding(px(10), 0, 0, 0);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        return row;
    }

    @Override public void onHandOver(Game.HandResult r) {
        if (game == null) return;
        fresh = new ArrayList<>();
        if (kind == Kind.LESSON) return;
        final Review rv = game.review;
        summary = rv.isEmpty() ? null : new FutureTask<>(() -> new Summary(rv));
        if (summary != null) new Thread(summary, "summary").start();
        if (r.gameOver && !demo && kind == Kind.NORMAL) prefs.clearSave();
        if (kind == Kind.DAILY && !counts) return; // practice
        fresh = records.record(game, r, level);
        if (!r.gameOver) return;
        if (kind == Kind.DAILY) {
            daily.add(day, game.players[0].total, place(r));
            if (!demo) { prefs.daily(daily.save()); prefs.dailySave("", null); }
            if (place(r) == 1) fresh.addAll(records.reach("daily_first", 1));
            fresh.addAll(records.reach("daily_streak", daily.streak(day)));
        }
        if (kind == Kind.CUP && cup != null) {
            cup.finish(r.ranking, new Random());
            if (!demo) { prefs.cup(cup.save()); prefs.cupSave(null); }
            if (cup.won) fresh.addAll(records.reach("cups", records.get("cups") + 1));
        }
    }

    private static int place(Game.HandResult r) {
        for (int i = 0; i < 4; i++) if (r.ranking[i] == 0) return i + 1;
        return 4;
    }

    // ------------------------------------------------------------------ hand summary

    private static final class Summary {
        final Review review;
        final List<Review.Insight> insights;
        final List<Review.Step> steps;

        Summary(Review r) { review = r; insights = r.insights(); steps = r.progress(); }
    }

    /** Above the result card: how the hand grew, and what could have gone better. */
    private void showSummary() {
        Summary s;
        try {
            s = summary.get();
        } catch (Exception e) {
            toast("El özeti çıkarılamadı.");
            return;
        }
        boolean classic = s.review.classic();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(Look.karma ? heading("El özeti") : title("El özeti", 20, 0xFFFFFFFF));
        if (!s.steps.isEmpty()) {
            box.addView(label(classic ? "Her turda perdeki taşların (çizgi: bitirmek için 14)" : "Her turda perlerinin puanı (çizgi: açmak için gereken)", 12, 0x99FFFFFF));
            box.addView(new Fx.Progress(this, s.steps), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(118)));
        }
        for (Review.Insight i : s.insights) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(px(12), px(6), px(12), px(6));
            row.setMinimumHeight(px(42));
            row.setBackground(surface(i.good ? 0x333FB27F : 0x33E8B04B, i.good ? 0x333FB27F : 0x33E8B04B, 12, 0));
            TextView mark = title(i.good ? "✓" : "!", 16, i.good ? 0xFF8FE3B0 : 0xFFF4C872);
            row.addView(mark, new LinearLayout.LayoutParams(px(20), ViewGroup.LayoutParams.WRAP_CONTENT));
            TextView t = label(i.text, 14, 0xFFFFFFFF);
            t.setGravity(Gravity.START);
            t.setPadding(px(8), 0, px(8), 0);
            row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            int n = Math.min(8, i.tiles.size());
            if (n > 0) row.addView(new HandStrip(this, i.tiles.subList(0, n), s.review.jokers()), new LinearLayout.LayoutParams(px(26 * n + 14), px(36)));
            box.addView(row, rowLp());
        }
        TextView foot = label("Hesap, desteden gelen taşların ve rakiplerin hamlelerinin aynı kalacağını varsayar.", 12, 0x80FFFFFF);
        foot.setPadding(0, px(8), 0, 0);
        box.addView(foot);
        overlay(box, 600, "Kapat", () -> { }, null, null);
    }

    /** A card over everything with one or two keys. */
    private void overlay(View content, int width, String yes, Runnable onYes, String no, Runnable onNo) { overlay(content, width, yes, onYes, no, onNo, no == null && "Kapat".equals(yes)); }

    private void overlay(View content, int width, String yes, Runnable onYes, String no, Runnable onNo, boolean cancelable) {
        final Dialog d = new Dialog(this, R.style.Theme_Okey_Overlay);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        sheet(card);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(content);
        card.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        LinearLayout keys = new LinearLayout(this);
        keys.setGravity(Gravity.CENTER);
        keys.setPadding(0, px(12), 0, 0);
        if (no != null) keys.addView(key(no, false, d, onNo), keyLp());
        keys.addView(key(yes, true, d, onYes), keyLp());
        card.addView(keys);
        FrameLayout root = new FrameLayout(this);
        root.setPadding(px(20), px(12), px(20), px(12));
        root.addView(card, new FrameLayout.LayoutParams(Math.min(px(width), getResources().getDisplayMetrics().widthPixels - px(40)), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        d.setContentView(root);
        d.setCancelable(cancelable);
        d.show();
        if (d.getWindow() != null) {
            d.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            immersive(d.getWindow());
        }
    }

    // ------------------------------------------------------------------ lesson

    /** Somebody who has never played here is asked once. */
    private void offerLesson() {
        if (prefs.lessonOffered()) return;
        prefs.lessonOffered(true);
        if (records.get("hands") == 0 && prefs.savedGame() == null) offerLessonCard();
    }

    private void offerLessonCard() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(Look.karma ? heading("Hoş geldin!") : title("Hoş geldin!", 22, 0xFFF4C872));
        TextView t = label("Okeyi hiç bilmiyorsan ya da 101'i merak ediyorsan kısa bir dersle başla: taş dizmeyi, el açmayı, işlemeyi ve okeyi almayı oynayarak öğrenirsin.", 15, 0xE6FFFFFF);
        if (Look.karma) t.setGravity(Gravity.START);
        t.setPadding(0, px(8), 0, 0);
        box.addView(t);
        overlay(box, 480, "Derse başla", this::startLesson, "Biliyorum, geç", () -> { });
    }

    private void startLesson() {
        Lesson l = new Lesson(prefs.name());
        play(l.game, Kind.LESSON, 1, 1, "Ders", l);
    }

    private void showLessonDone() {
        sounds.game(true, 0);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(Look.karma ? heading("İlk elini bitirdin!") : title("Tebrikler, ilk elini bitirdin!", 22, 0xFFF4C872));
        TextView t = label("Per dizdin, 101 ile açtın, taş işledin, yerdeki okeyi alıp kullandın.\n\n"
                + "Aklında olsun: işlek bir taşı ya da okeyi atmak 101 ceza yazar; elini hiç açamayan 202 yer. "
                + "Takılırsan oyunda İpucu tuşu ne yapacağını söyler.", 15, 0xE6FFFFFF);
        t.setPadding(0, px(8), 0, 0);
        box.addView(t);
        overlay(box, 520, "101 oyna", () -> { showMenu(); askNewGame(Game.Mode.YUZBIR, false); }, "Ana menü", this::showMenu);
    }

    // ------------------------------------------------------------------ hand of the day

    private static String dayName(LocalDate d) { return d.format(DateTimeFormatter.ofPattern("d MMMM", TR)); }

    private void showDaily() {
        leaveGame();
        final LocalDate today = LocalDate.now();
        int[] mine = daily.get(today);
        String saved = !demo && prefs.dailyDay().equals(today.toString()) ? prefs.dailySave() : null;

        LinearLayout cols = new LinearLayout(this);
        cols.setPadding(0, px(6), 0, px(20));
        LinearLayout a = section(column(cols), dayName(today).toUpperCase(TR));
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(new Fx.Icon(this, 0, Integer.toString(today.getDayOfMonth())), new LinearLayout.LayoutParams(px(64), px(70)));
        TextView t = title(mine == null ? "Bugünün eli seni bekliyor" : mine[1] + ". oldun\n" + points(mine[0]), 19, 0xFFFFFFFF);
        t.setGravity(Gravity.START);
        t.setPadding(px(14), 0, 0, 0);
        head.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        a.addView(head, rowLp());
        TextView about = label("Tek el 101. Taşlar ve rakipler o gün herkes için aynıdır: arkadaşların da aynı eli oynar. İlk sonucun sayılır.", 13, 0xB3FFFFFF);
        about.setGravity(Gravity.START);
        about.setPadding(0, px(8), 0, px(12));
        a.addView(about);
        LinearLayout keys = new LinearLayout(this);
        keys.addView(press(mine != null ? "Alıştırma yap" : saved != null ? "Devam et" : "Oyna", mine == null, () -> playDaily(today)), growLp());
        if (mine != null) keys.addView(press("Sonucu paylaş", true, () -> shareDaily(today)), growLp());
        a.addView(keys);

        LinearLayout b = section(column(cols), "SON 7 GÜN");
        LinearLayout week = new LinearLayout(this);
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            int[] r = daily.get(d);
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setPadding(0, px(8), 0, px(8));
            c.setBackground(surface(r == null ? 0x14FFFFFF : r[1] == 1 ? 0x59E8B04B : 0x333FB27F, r == null ? 0x14FFFFFF : r[1] == 1 ? 0x59E8B04B : 0x333FB27F, 12, i == 0 ? 0x99F4C872 : 0));
            c.addView(label(d.format(DateTimeFormatter.ofPattern("EEE", TR)), 12, 0x99FFFFFF), fill());
            c.addView(title(r == null ? "–" : r[1] + ".", 20, r == null ? 0x66FFFFFF : r[1] == 1 ? 0xFFF4C872 : 0xFFFFFFFF), fill());
            c.addView(label(r == null ? " " : Integer.toString(r[0]), 12, 0xB3FFFFFF), fill());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            lp.setMargins(px(2), 0, px(2), 0);
            week.addView(c, lp);
        }
        b.addView(week, rowLp());
        LinearLayout nums = new LinearLayout(this);
        String[][] cells = {{Integer.toString(daily.streak(today)), "gün üst üste"}, {Integer.toString(daily.played()), "gün oynadın"}, {daily.best() == null ? "–" : Integer.toString(daily.best()), "en iyi sonuç"}};
        for (String[] x : cells) {
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL);
            c.addView(title(x[0], 24, 0xFFFFFFFF), fill());
            c.addView(label(x[1], 12, 0x99FFFFFF), fill());
            nums.addView(c, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
        nums.setPadding(0, px(14), 0, 0);
        b.addView(nums);
        openPage("Günün Eli", new MenuArt.Backdrop(this, prefs.theme()), cols);
    }

    private static LinearLayout.LayoutParams fill() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams growLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(44), 1);
        lp.setMargins(px(4), 0, px(4), 0);
        return lp;
    }

    /** A key on a page. */
    private View press(String name, boolean primary, Runnable act) {
        TextView t = title(Look.key(name), 15, primary ? 0xFF1C1408 : 0xFFFFFFFF);
        dress(t, primary);
        onTap(t, v -> act.run());
        return t;
    }

    /** 101 points as people say them: minus 101 is a bonus, not a penalty. */
    private static String points(int p) { return p < 0 ? p + " puan" : p + " ceza"; }

    private void playDaily(LocalDate d) {
        day = d;
        counts = daily.get(d) == null;
        Game g = null;
        String saved = counts && !demo && prefs.dailyDay().equals(d.toString()) ? prefs.dailySave() : null;
        if (saved != null) try { g = Game.load(saved, DailyLog.seed(d)); } catch (IllegalArgumentException e) { /* starts again */ }
        if (g == null) g = DailyLog.game(d, prefs.name());
        play(g, Kind.DAILY, DailyLog.LEVEL, DailyLog.seed(d), "Günün eli");
    }

    private void shareDaily(LocalDate d) {
        int[] r = daily.get(d);
        if (r == null) return;
        int streak = daily.streak(d);
        String s = "Okey · Günün Eli · " + dayName(d) + "\n" + (r[1] == 1 ? "1. oldum, " : r[1] + ". oldum, ") + points(r[0])
                + (streak > 1 ? "\n" + streak + " gündür üst üste oynuyorum" : "") + "\nAynı taşlarla sen kaç yaparsın?\n" + APP_URL;
        startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, s), "Sonucu paylaş"));
    }

    // ------------------------------------------------------------------ tournament

    private void showCup() {
        leaveGame();
        LinearLayout all = new LinearLayout(this);
        all.setOrientation(LinearLayout.VERTICAL);
        all.setPadding(0, px(10), 0, px(16));
        MenuArt.Backdrop back = new MenuArt.Backdrop(this, prefs.theme());
        if (cup == null) {
            LinearLayout s = section(all, "NASIL OYNANIR");
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(new Fx.Icon(this, 1, ""), new LinearLayout.LayoutParams(px(96), px(110)));
            TextView t = label("16 oyuncu, dörder kişilik masalar. Her masanın ilk ikisi üst tura çıkar; finali kazanan kupayı alır.\n\n"
                    + "Rakipler her turda güçlenir: ilk tur kolay, yarı final orta, final zor. 101'de 1, 2 ve 3 el; klasikte 4, 6 ve 8 puanla oynanır.", 14, 0xE6FFFFFF);
            t.setGravity(Gravity.START);
            t.setPadding(px(16), 0, 0, 0);
            row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            s.addView(row, rowLp());
            s.addView(caption("Oyun"));
            int[] pick = {0};
            s.addView(segments(new String[]{"101 Okey", "Klasik Okey"}, 0, i -> pick[0] = i));
            LinearLayout keys = new LinearLayout(this);
            keys.setPadding(0, px(14), 0, 0);
            keys.addView(press("Turnuvaya başla", true, () -> newCup(pick[0] == 0 ? Game.Mode.YUZBIR : Game.Mode.CLASSIC)), growLp());
            s.addView(keys);
        } else {
            String who = cup.rounds.size() == 4 ? cup.rounds.get(3).get(0) : null;
            String say = cup.won ? "Şampiyon sensin!" : cup.out ? (who != null ? "Finalde kupayı " + who + " aldı." : Cup.ROUNDS[cup.round] + " masasında elendin.")
                    : (cup.mode == Game.Mode.CLASSIC ? "Klasik" : "101") + " · " + Cup.ROUNDS[cup.round] + ": " + (cup.round == 2 ? "kazanan kupayı alır" : "ilk iki üst tura çıkar");
            all.addView(title(say, 16, cup.out ? 0xE6FFFFFF : 0xFFF4C872));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(238));
            lp.topMargin = px(6);
            all.addView(new Fx.Bracket(this, cup, prefs.name(), prefs.avatar()), lp);
            LinearLayout keys = new LinearLayout(this);
            keys.setGravity(Gravity.CENTER);
            keys.setPadding(0, px(10), 0, 0);
            if (cup.running()) {
                keys.addView(press("Turnuvayı bırak", false, () -> confirm("Bu turnuva silinsin mi? Yenisine baştan başlarsın.", "Bırak", () -> { dropCup(); showCup(); })), keyLp());
                keys.addView(press(!demo && prefs.cupSave() != null ? "Maça devam et" : "Masaya otur", true, this::playCup), keyLp());
            } else keys.addView(press("Yeni turnuva", true, () -> { dropCup(); showCup(); }), keyLp());
            all.addView(keys);
        }
        openPage("Turnuva", back, all);
        if (cup != null && cup.won) {
            FrameLayout page = (FrameLayout) stage.getChildAt(stage.getChildCount() - 1);
            page.addView(new Fx.Confetti(this, 150), match());
        }
    }

    private void newCup(Game.Mode mode) {
        cup = Cup.start(mode, new Random());
        if (!demo) { prefs.cup(cup.save()); prefs.cupSave(null); }
        showCup();
    }

    private void dropCup() {
        cup = null;
        if (!demo) { prefs.cup(null); prefs.cupSave(null); }
    }

    private void playCup() {
        long seed = System.nanoTime();
        Game g = null;
        String saved = demo ? null : prefs.cupSave();
        if (saved != null) try { g = Game.load(saved, seed); } catch (IllegalArgumentException e) { /* the table starts again */ }
        if (g == null) g = cup.game(prefs.name(), seed);
        play(g, Kind.CUP, cup.level(), seed, Cup.ROUNDS[cup.round]);
    }

    /** The winning hand split into its sets/runs (or pairs), with null as the gap between them. */
    private static List<Tile> grouped(List<Tile> hand, Jokers j) {
        List<List<Tile>> groups;
        if (Solver.classicPairsWin(hand, j)) groups = Solver.pairGroups(hand, j);
        else groups = Solver.realize(Solver.solve(hand, j, true, Solver.Goal.COVER, null).groups, hand, j, null);
        List<Tile> out = new ArrayList<>();
        int used = 0;
        for (List<Tile> g : groups) {
            if (!out.isEmpty()) out.add(null);
            out.addAll(g);
            used += g.size();
        }
        return used == hand.size() ? out : hand;
    }

    /** The winner's tiles in a row (null = a gap). */
    private static final class HandStrip extends View {
        private final List<Tile> tiles;
        private final Jokers j;
        private final TileArt art = new TileArt();
        private final RectF r = new RectF();

        HandStrip(Context c, List<Tile> tiles, Jokers j) { super(c); this.tiles = tiles; this.j = j; }

        @Override protected void onDraw(Canvas c) {
            float units = 0;
            for (Tile t : tiles) units += t == null ? 0.4f : 1f;
            float h = getHeight() * 0.92f, w = Math.min(h / 1.36f, getWidth() / (units + 0.5f));
            h = w * 1.36f;
            float x = (getWidth() - w * units) / 2;
            for (Tile t : tiles) {
                if (t == null) { x += w * 0.4f; continue; }
                r.set(x + w * 0.04f, 0, x + w * 0.96f, h);
                art.face(c, r, t, j, j.isWild(t), false, 1f);
                x += w;
            }
        }
    }

    // ------------------------------------------------------------------ settings, rules, stats

    /** A page of its own; every change is kept at once. */
    private void showSettings() {
        MenuArt.Backdrop back = new MenuArt.Backdrop(this, prefs.theme());

        LinearLayout cols = new LinearLayout(this);
        cols.setPadding(0, px(6), 0, px(20));
        LinearLayout a = column(cols), b = column(cols);

        LinearLayout you = section(a, "OYUNCU");
        you.addView(caption("Adın"));
        EditText name = new EditText(this);
        name.setText(prefs.name());
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        name.setTextColor(Color.WHITE);
        name.setTextSize(16);
        name.setSingleLine(true);
        name.setPadding(px(14), px(9), px(14), px(9));
        name.setBackground(surface(0x33000000, 0x33000000, 12, 0x26FFFFFF));
        name.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int s, int n, int f) { }
            @Override public void onTextChanged(CharSequence c, int s, int n, int f) { }
            @Override public void afterTextChanged(Editable e) { prefs.name(e.toString()); }
        });
        you.addView(name);
        you.addView(caption("Avatarın"));
        Fx.Face[] faces = new Fx.Face[AvatarArt.COUNT];
        for (int line = 0; line < 2; line++) {
            LinearLayout row = new LinearLayout(this);
            you.addView(row);
            for (int i = line * faces.length / 2; i < (line + 1) * faces.length / 2; i++) {
                final int k = i;
                faces[i] = new Fx.Face(this, i);
                faces[i].setSelected(i == prefs.avatar());
                row.addView(faces[i], new LinearLayout.LayoutParams(0, px(62), 1));
                onPick(faces[i], v -> {
                    prefs.avatar(k);
                    for (int j = 0; j < faces.length; j++) faces[j].setSelected(j == k);
                });
            }
        }
        you.addView(caption("Rakiplerin seviyesi"));
        you.addView(segments(new String[]{"Kolay", "Orta", "Zor"}, prefs.level(), prefs::level));

        LinearLayout play = section(a, "OYUN");
        int[] hands = {1, 3, 5, 7, 9}, pts = {10, 20, 30}, secs = {0, 15, 30, 60};
        play.addView(caption("101 kaç el sürsün"));
        play.addView(segments(new String[]{"1", "3", "5", "7", "9"}, indexOf(hands, prefs.hands101()), i -> prefs.hands101(hands[i])));
        play.addView(caption("Klasikte başlangıç puanı"));
        play.addView(segments(new String[]{"10", "20", "30"}, indexOf(pts, prefs.startPoints()), i -> prefs.startPoints(pts[i])));
        play.addView(caption("Hamle süresi"));
        play.addView(segments(new String[]{"Sınırsız", "15 sn", "30 sn", "60 sn"}, indexOf(secs, prefs.turnSeconds()), i -> prefs.turnSeconds(secs[i])));
        play.addView(toggle("Katlamalı 101", "Her açış bir öncekini geçmeli", prefs.doubling(), prefs::doubling));
        play.addView(toggle("Okeyi kaptırana 101 ceza", "Yere koyduğu okeyi rakibi alan oyuncu yer · yeni oyunda geçerli", prefs.okeyPenalty(), prefs::okeyPenalty));

        LinearLayout look = section(b, "GÖRÜNÜM");
        MenuArt.Preview preview = new MenuArt.Preview(this, prefs.theme(), prefs.rack(), prefs.bigTiles());
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(104));
        plp.topMargin = px(10);
        look.addView(caption("Arayüz"));
        look.addView(segments(Look.NAMES, Look.karma ? 1 : 0, i -> {
            if (Look.karma == (i == 1)) return;
            prefs.look(i);
            Look.karma = i == 1;
            showSettings();
        }));
        look.addView(preview, plp);
        look.addView(caption("Masa rengi"));
        look.addView(segments(Themes.NAMES, prefs.theme(), i -> {
            prefs.theme(i);
            preview.theme = i;
            preview.invalidate();
            back.theme(i);
        }));
        look.addView(caption("Istaka"));
        look.addView(segments(Themes.RACKS, prefs.rack(), i -> {
            prefs.rack(i);
            preview.rack = i;
            preview.invalidate();
        }));
        look.addView(caption("Taşlar (koyu taşta siyahlar açık gri görünür)"));
        look.addView(segments(Themes.TILES, prefs.tiles(), i -> {
            prefs.tiles(i);
            TileArt.style = i;
            preview.invalidate();
            back.invalidate();
        }));
        look.addView(toggle("Büyük rakamlı taşlar", "Uzaktan daha kolay okunur", prefs.bigTiles(), on -> {
            prefs.bigTiles(on);
            preview.art.big = on;
            preview.invalidate();
        }));
        look.addView(toggle("Okeyi ters tut", "Istakandaki okey yüzü kapalı durur", prefs.okeyDown(), prefs::okeyDown));

        LinearLayout more = section(b, "SES VE DİĞER");
        more.addView(toggle("Ses", null, prefs.sound(), this::soundOn));
        more.addView(caption("Kahvehane uğultusu"));
        more.addView(segments(LOUDNESS, prefs.murmur(), i -> { prefs.murmur(i); ambient(); }));
        more.addView(caption("Arka plan müziği"));
        more.addView(segments(LOUDNESS, prefs.music(), i -> { prefs.music(i); ambient(); }));
        more.addView(caption("Oyunu kazanınca (seçince çalar)"));
        more.addView(segments(Sounds.TUNES, prefs.winTune(), i -> {
            prefs.winTune(i);
            sounds.tune = i;
            sounds.game(true, 0);
        }));
        more.addView(toggle("Titreşim", null, prefs.haptics(), prefs::haptics));
        more.addView(toggle("Rakipler konuşsun", null, prefs.chatter(), prefs::chatter));
        more.addView(toggle("Otomatik güncelleme", "Yeni sürümü kendisi indirir ve kurar", prefs.autoUpdate(), prefs::autoUpdate));

        openPage("Ayarlar", back, cols);
    }

    /** A page over the felt with a way back to the menu. */
    private void openPage(String name, MenuArt.Backdrop back, View content) {
        inSettings = true;
        setBackHandler(true);
        FrameLayout root = new FrameLayout(this);
        root.addView(back, match());
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(px(28), px(14), px(28), 0);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView arrow = title(Look.key("‹  Geri"), 15, 0xFFFFFFFF);
        dress(arrow, false);
        onTap(arrow, v -> showMenu());
        head.addView(arrow, new LinearLayout.LayoutParams(px(96), px(40)));
        TextView t = Look.karma ? heading(name) : title(name, 22, 0xFFFFFFFF);
        if (Look.karma) t.setTextSize(31);
        t.setPadding(px(18), 0, px(8), 0);
        head.addView(t);
        page.addView(head);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(content);
        page.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(page, match());
        root.setFocusableInTouchMode(true); // so the name field does not open the keyboard by itself
        go(root);
        root.requestFocus();
    }

    private LinearLayout column(LinearLayout parent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        if (parent.getChildCount() > 0) lp.leftMargin = px(14);
        parent.addView(c, lp);
        return c;
    }

    private LinearLayout section(LinearLayout parent, String name) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(px(18), px(14), px(18), px(16));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x59000000);
        g.setCornerRadius(px(18));
        g.setStroke(px(1), 0x1FFFFFFF);
        c.setBackground(g);
        if (Look.karma) {
            c.setBackground(new Look.Slab(0xF0061512, 0xF004110F, px(14), 0, 0, 0, 0));
            c.setPadding(px(26), px(14), px(26), px(18));
        }
        TextView t = title(name, 12, Look.karma ? Look.INK : 0xFFE8B04B);
        t.setGravity(Gravity.START);
        t.setLetterSpacing(Look.karma ? 0.03f : 0.12f);
        if (Look.karma) { // a gold label stuck on at an angle
            t.setTextSize(15);
            t.setBackground(new Look.Slab(Look.GOLD_TOP, Look.GOLD_LOW, px(6), Look.RED, px(3), 0, 0));
            t.setPadding(px(13), px(2), px(16), px(5));
            t.setRotation(-1.5f);
            c.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            c.addView(t);
            View rule = new View(this);
            rule.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0x8CE8B04B, 0x00E8B04B}));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, px(1)));
            rlp.topMargin = px(6);
            c.addView(rule, rlp);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = px(12);
        parent.addView(c, lp);
        return c;
    }

    private static int indexOf(int[] a, int v) {
        for (int i = 0; i < a.length; i++) if (a[i] == v) return i;
        return 0;
    }

    private TextView caption(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(0xB3FFFFFF);
        t.setTextSize(13);
        t.setPadding(0, px(14), 0, px(6));
        return t;
    }

    /** One choice out of a few, side by side. */
    private View segments(String[] names, int sel, IntConsumer onPick) {
        LinearLayout row = new LinearLayout(this);
        if (!Look.karma) {
            row.setPadding(px(3), px(3), px(3), px(3));
            row.setBackground(surface(0x4D000000, 0x4D000000, 13, 0x1FFFFFFF));
        }
        TextView[] all = new TextView[names.length];
        for (int i = 0; i < names.length; i++) {
            TextView t = title(names[i], 14, 0);
            all[i] = t;
            row.addView(t, new LinearLayout.LayoutParams(0, px(40), 1));
            final int k = i;
            onPick(t, v -> { pick(all, k); onPick.accept(k); });
        }
        pick(all, sel);
        return row;
    }

    private void pick(TextView[] all, int sel) {
        for (int i = 0; i < all.length; i++) {
            boolean on = i == sel;
            all[i].setSelected(on);
            if (Look.karma) {
                all[i].setTextColor(on ? 0xFFF8D68F : 0xCCFFFFFF);
                all[i].setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), new Look.Under(on, dp), null));
                continue;
            }
            all[i].setTextColor(on ? 0xFF1C1408 : 0xCCFFFFFF);
            all[i].setBackground(on ? surface(0xFFF4C872, 0xFFDDA03C, 10, 0) : surface(0, 0, 10, 0));
        }
    }

    private View toggle(String name, String about, boolean on, Consumer<Boolean> onChange) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, px(10), 0, 0);
        row.setMinimumHeight(px(48));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView n = label(name, 15, 0xFFFFFFFF);
        n.setGravity(Gravity.START);
        texts.addView(n);
        if (about != null) {
            TextView d = label(about, 12, 0x99FFFFFF);
            d.setGravity(Gravity.START);
            texts.addView(d);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Switch s = new Switch(this);
        s.setChecked(on);
        s.setContentDescription(name);
        s.setOnCheckedChangeListener((CompoundButton b, boolean c) -> { onChange.accept(c); sounds.select(); });
        row.addView(s);
        row.setOnClickListener(v -> s.toggle());
        return row;
    }
    private void showRules() {
        TextView t = new TextView(this);
        t.setTextColor(0xE6FFFFFF);
        t.setTextSize(14);
        t.setLineSpacing(0, 1.15f);
        t.setPadding(px(22), px(8), px(22), px(8));
        t.setText(RULES);
        if (Look.karma) {
            t.setPadding(0, px(10), px(6), 0);
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.addView(heading("Kurallar"));
            box.addView(t);
            overlay(box, 720, "Kapat", () -> { }, null, null);
            return;
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(t);
        showDialog(dialog().setTitle("Kurallar").setView(sv).setPositiveButton("Tamam", null));
    }

    private static final String RULES =
            "ORTAK\n"
            + "• 106 taş: 1-13 arası dört renk (kırmızı, sarı, mavi, siyah), her taştan iki tane, bir de 2 sahte okey (yıldızlı).\n"
            + "• Gösterge açılır; okey, göstergenin bir üstüdür (aynı renk, 13'ün üstü 1). Okey her taşın yerine geçer. "
            + "Sahte okey yalnızca okey taşının kendisi gibi oynar.\n"
            + "• Per: aynı sayının farklı renkleri (3-4 taş) ya da aynı rengin sıralı sayıları (en az 3 taş).\n"
            + "• Sıra sağa doğru döner. Sıran gelince desteden çekersin ya da soldaki oyuncunun attığı taşı alırsın, sonra bir taş atarsın.\n\n"
            + "KLASİK OKEY\n"
            + "• Başlayan 15, diğerleri 14 taş alır. Yere taş konmaz.\n"
            + "• 14 taşının tamamı per olunca bir taş atıp bitirirsin (taşı ortadaki Bitir alanına sürükle). 12-13-1 geçerli, 13-1-2 değil.\n"
            + "• Yedi çift ile de bitilir (çifte gitme).\n"
            + "• Puanlar: herkes başlangıç puanıyla başlar. Normal bitiş diğerlerinden 2, okey atarak bitiş 4, çifte bitiş 4, "
            + "çiftten okey atarak 8 puan düşürür. Göstergeyi ilk taşını çekmeden gösteren diğerlerinden 1 puan düşürür.\n"
            + "• Biri 0'a inince oyun biter; en çok puanı kalan kazanır.\n\n"
            + "101 OKEY\n"
            + "• Başlayan 22, diğerleri 21 taş alır.\n"
            + "• Elini açmak için yere koyduğun perlerin toplamı en az 101 olmalı (okey yerine geçtiği sayı kadar sayılır) "
            + "ya da en az 5 çift koymalısın. 1-2-3 geçerli, 12-13-1 değil.\n"
            + "• Açtıktan sonra yeni per koyabilir, yerdeki perlere taş işleyebilirsin (taşı pere sürükle).\n"
            + "• Per açtıysan, masada çiftten açan biri olunca elindeki çiftleri de yere koyabilirsin; cezan iki katına çıkmaz. Çiftten açan yalnız çift koyar.\n"
            + "• Soldaki taşı ancak aynı el yere koyacaksan alabilirsin; açmadıysan o taşla birlikte açman gerekir.\n"
            + "• Yerdeki bir perde okey hangi taşın yerine geçiyorsa, açtıktan sonra o taşı koyup okeyi alabilirsin. Okeyi hemen kullanabilir ya da saklayabilirsin. Aynı sayılı perlerde per dört taş olmadan okey alınmaz.\n"
            + "• Ayarlardan açılırsa: yere koyduğun okeyi bir rakip alırsa 101 ceza yersin. Kendi okeyini ya da eşinin okeyini almak cezasızdır.\n"
            + "• İşlenebilecek bir taşı ya da okeyi atmak 101 ceza puanıdır.\n"
            + "• Son taşını atan eli bitirir: -101 yazar. Açanlar elindeki taşların toplamını, açamayanlar 202 ceza yer. "
            + "Okey atarak bitiş ve çiftten açanlar için cezalar iki katına çıkar. Elde kalan okey 101 sayılır.\n"
            + "• Yerde taş biterse açamayanlar 202, açanlar elindekinin toplamını yazar.\n"
            + "• Seçtiğin el sayısı sonunda toplam cezası en az olan kazanır.\n\n"
            + "EŞLİ 101\n"
            + "• Karşında oturan oyuncu eşindir; ikinizin cezası takım toplamı olarak yazılır, toplamı az olan takım kazanır.\n"
            + "• Biri elini bitirince eşi o el ceza yazmaz. Eşinin açması seni korumaz: açamayan yine 202 yer.\n\n"
            + "KATLAMALI 101 (ayarlardan açılır)\n"
            + "• Her açış bir öncekini geçmeli: biri 120 ile açtıysa sonraki en az 121 ile açar. Çiftler ayrı sayılır: "
            + "biri 6 çiftle açtıysa sonraki en az 7 çift ister.\n"
            + "• Eşlide takım bu sınırı bir kez geçer: eşin açtıysa sana 101 (ya da 5 çift) yeter.\n\n"
            + "TEK BAŞINA\n"
            + "• Günün Eli: her gün tek el 101. Taşlar ve rakipler o gün herkese aynıdır; sonucunu paylaşıp arkadaşlarınla karşılaştırabilirsin.\n"
            + "• Turnuva: 16 oyuncu, üç tur. Masanın ilk ikisi üst tura çıkar, finali kazanan kupayı alır. Rakipler her turda güçlenir.\n"
            + "• Rakiplerin huyu isimlerine bağlıdır ve hiç değişmez: kimi çifte gider, kimi okeyini saklar, kimi açmak için acele etmez. Oyunda bir rakibe dokununca huyu yazar.\n"
            + "• El özeti: el bitince hangi hamlenin sana zaman kaybettirdiğini gösterir.\n\n"
            + "KISAYOLLAR\n"
            + "• Seri Diz perleri, Çift Diz çiftleri yan yana dizer. Taşları ıstakada sürükleyerek de dizebilirsin.\n"
            + "• Okeye iki kez dokunmak ya da Okeyi Çevir düğmesi onu ters çevirir; okey sürükleyerek atılır.\n"
            + "• Yeşil çerçeveli, oklu taşlar işlektir: yerdeki bir pere eklenebilir. Altın çerçeveli taşla yerdeki okey alınır.\n"
            + "• Bir taşa iki kez dokunmak onu atar. Desteye ya da soldaki taşa dokunmak çeker.\n"
            + "• Ayarlardan hamle süresi seçersen, süre dolunca taş senin yerine çekilip atılır (yalnız masa ekrandayken sayar).\n"
            + "• İpucu ne yapman gerektiğini söyler; atılacak taşı da seçer.\n"
            + "• Oyundan çıkınca oyun kaydedilir; menüde Devam Et ile kaldığın yerden sürer.";

    private void showStats() {
        LinearLayout all = new LinearLayout(this);
        all.setOrientation(LinearLayout.VERTICAL);
        all.setPadding(0, 0, 0, px(20));

        LinearLayout modes = new LinearLayout(this);
        String[] key = {"classic", "yuzbir", "esli"}, name = {"Klasik Okey", "101 Okey", "Eşli 101"};
        int[] color = {0xFFE8B04B, 0xFF5BC0BE, 0xFFB79CE8};
        for (int i = 0; i < 3; i++) {
            int played = records.get(key[i] + "_played"), won = records.get(key[i] + "_won");
            LinearLayout c = section(column(modes), name[i].toUpperCase(new java.util.Locale("tr")));
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(new Fx.Ring(this, won, played, color[i]), new LinearLayout.LayoutParams(px(78), px(78)));
            TextView t = label(played == 0 ? "Henüz oynamadın" : played + " oyun\n" + won + (i == 2 ? " galibiyet" : " birincilik"), 14, 0xE6FFFFFF);
            t.setGravity(Gravity.START);
            t.setLineSpacing(0, 1.2f);
            t.setPadding(px(12), 0, 0, 0);
            row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            c.addView(row, rowLp());
        }
        all.addView(modes);

        LinearLayout nums = section(all, "ELLER");
        String[][] cells = {
                {"hands", "oynanan el"}, {"hands_won", "bitirdiğin el"}, {"okey_finish", "okey atarak"}, {"pairs_finish", "çiftten"},
                {"in_one", "elden"}, {"best_open", "en yüksek açılış"}, {"streak", "galibiyet serisi"}, {"best_streak", "en uzun seri"}};
        LinearLayout line = null;
        for (int i = 0; i < cells.length; i++) {
            if (i % 4 == 0) { line = new LinearLayout(this); nums.addView(line, rowLp()); }
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setPadding(0, px(6), 0, px(4));
            c.addView(title(Integer.toString(records.get(cells[i][0])), 24, 0xFFFFFFFF), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            c.addView(label(cells[i][1], 12, 0x99FFFFFF), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            line.addView(c, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }

        List<Records.Achievement> list = records.achievements();
        int done = 0;
        for (Records.Achievement a : list) if (a.done()) done++;
        LinearLayout medals = section(all, "BAŞARIMLAR · " + done + "/" + list.size());
        for (int i = 0; i < list.size(); i++) {
            Records.Achievement a = list.get(i);
            if (i % 3 == 0) { line = new LinearLayout(this); medals.addView(line, rowLp()); }
            LinearLayout c = new LinearLayout(this);
            c.setGravity(Gravity.CENTER_VERTICAL);
            c.setPadding(0, px(5), px(12), px(5));
            c.addView(new Fx.Badge(this, a.mark, a.done()), new LinearLayout.LayoutParams(px(50), px(54)));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setPadding(px(8), 0, 0, 0);
            TextView n = title(a.title, 14, a.done() ? 0xFFF4C872 : 0xE6FFFFFF);
            n.setGravity(Gravity.START);
            texts.addView(n);
            TextView about = label(a.detail, 12, 0x99FFFFFF);
            about.setGravity(Gravity.START);
            texts.addView(about);
            if (!a.done() && a.need > 1) {
                LinearLayout prog = new LinearLayout(this);
                prog.setGravity(Gravity.CENTER_VERTICAL);
                prog.addView(new Fx.Bar(this, a.have / (float) a.need, 0xFFE8B04B), new LinearLayout.LayoutParams(0, px(5), 1));
                TextView k = label(a.have + "/" + a.need, 11, 0x99FFFFFF);
                k.setPadding(px(8), 0, 0, 0);
                prog.addView(k);
                texts.addView(prog, rowLp());
            }
            c.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            line.addView(c, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
        openPage("İstatistik ve başarımlar", new MenuArt.Backdrop(this, prefs.theme()), all);
    }

    // ------------------------------------------------------------------ updates

    private void setFooter(String s) {
        String all = "Sürüm " + Updater.current(this) + " · " + s;
        if (footer != null) footer.setText(all);
        if (karmaMenu != null) karmaMenu.foot(all, () -> maybeCheckUpdate(true));
    }

    /** Checks GitHub Releases at start (at most every few hours) or when asked; downloads by itself. */
    private void maybeCheckUpdate(boolean manual) {
        if (updating || downloadedUpdate != null) { if (manual && downloadedUpdate != null) installUpdate(); return; }
        if (!manual) {
            if (!prefs.autoUpdate()) return;
            if (checkedThisRun && System.currentTimeMillis() - prefs.lastUpdateCheck() < CHECK_EVERY_MS) return;
        }
        checkedThisRun = true;
        updating = true;
        setFooter("güncellemeler denetleniyor…");
        new Thread(() -> {
            try {
                Updater.Info u = Updater.check(this);
                prefs.lastUpdateCheck(System.currentTimeMillis());
                if (u == null) {
                    ui.post(() -> { setFooter("en son sürüm"); if (manual) toast("En son sürümü kullanıyorsun."); });
                    return;
                }
                ui.post(() -> setFooter("yeni sürüm " + u.version + " indiriliyor…"));
                File f = Updater.download(this, u, p -> ui.post(() -> setFooter("yeni sürüm " + u.version + " indiriliyor %" + Math.round(p * 100))));
                ui.post(() -> {
                    downloadedUpdate = f;
                    downloadedVersion = u.version;
                    setFooter("yeni sürüm " + u.version + " hazır · kurmak için dokun");
                    if (footer != null) footer.setOnClickListener(v -> installUpdate());
                    installUpdateIfReady();
                });
            } catch (Exception e) {
                ui.post(() -> { setFooter("güncelleme denetlenemedi · tekrar dene"); if (manual) toast("Güncelleme denetlenemedi: " + e.getMessage()); });
            } finally {
                ui.post(() -> updating = false);
            }
        }, "update").start();
    }

    /** Installs a downloaded update by itself, but never in the middle of a game. */
    private void installUpdateIfReady() {
        // once per run; if the user cancels Android's prompt, the footer offers it again
        if (downloadedUpdate != null && game == null && prefs.autoUpdate() && !autoInstallTried) {
            autoInstallTried = true;
            installUpdate();
        }
    }

    private void installUpdate() {
        if (downloadedUpdate == null) return;
        try {
            setFooter("yeni sürüm " + downloadedVersion + " kuruluyor…");
            Updater.install(this, downloadedUpdate);
        } catch (Exception e) {
            toast("Güncelleme kurulamadı: " + e.getMessage());
        }
    }
}
