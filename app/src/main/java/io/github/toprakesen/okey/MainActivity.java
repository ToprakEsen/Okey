package io.github.toprakesen.okey;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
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
import android.text.InputType;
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
import android.widget.SeekBar;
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
import io.github.toprakesen.okey.game.Coach;
import io.github.toprakesen.okey.game.Cup;
import io.github.toprakesen.okey.game.DailyLog;
import io.github.toprakesen.okey.game.Game;
import io.github.toprakesen.okey.game.Jokers;
import io.github.toprakesen.okey.game.League;
import io.github.toprakesen.okey.game.Lesson;
import io.github.toprakesen.okey.game.Puzzle;
import io.github.toprakesen.okey.game.Records;
import io.github.toprakesen.okey.game.Review;
import io.github.toprakesen.okey.game.Rivals;
import io.github.toprakesen.okey.game.Solver;
import io.github.toprakesen.okey.game.Tasks;
import io.github.toprakesen.okey.game.Tile;
import io.github.toprakesen.okey.game.Trip;
import io.github.toprakesen.okey.game.Weeks;

/** Menu, settings and dialogs; hosts the table (GameView) while a game runs. Checks for updates. */
public final class MainActivity extends Activity implements GameView.Host {
    private static final Locale TR = new Locale("tr");
    private static final String[] LOUDNESS = {"Kapalı", "Kısık", "Normal", "Yüksek"};
    private static final String APP_URL = "https://github.com/ToprakEsen/Okey-releases/releases/latest";

    /** What the running game belongs to; each kind has its own place for an unfinished game. */
    private enum Kind { NORMAL, DAILY, CUP, TRIP, LEAGUE, LESSON, PUZZLE }
    private static final long CHECK_EVERY_MS = 15 * 60 * 1000L;

    private Prefs prefs;
    private Sounds sounds;
    private Ambience ambience;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private float dp;

    private Game game;
    private GameView gameView;
    private boolean demo, inSettings, picking;
    private Kind kind = Kind.NORMAL;
    private int level;
    private DailyLog daily;
    /** The day whose hand is being played, and whether its result counts (only the first does). */
    private LocalDate day;
    private boolean counts;
    private Cup cup;
    private Trip trip;
    private League league;
    /** Which of the three behind the cup was looked at last. */
    private int cupPage;
    private Tasks tasks;
    /** Works out the summary of the hand that just ended. */
    private FutureTask<Summary> summary;
    /** The coach was asked before that was done. */
    private boolean waiting;
    private Records records;
    private Weeks weeks;
    /** Earned in the hand that just ended; shown on its result card. */
    private List<Records.Achievement> fresh = new ArrayList<>();
    /** Tasks done with that hand. */
    private List<String> told = new ArrayList<>();
    /** The current page, and above it short messages. */
    private FrameLayout stage, over, notes;
    /** The pause screen while a game is stopped, the result of a hand (or the score table), and the main menu of all themes but Keçe. */
    private SkinView pause, result, menu;
    private KeceMenu keceMenu;
    private KeceSettings keceSettings;
    /** The page on which Keçe's settings open. */
    private int settingsTab;

    private boolean updating, checkedThisRun, autoInstallTried;
    private File downloadedUpdate;
    private String downloadedVersion;
    private Object backCallback;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        dp = getResources().getDisplayMetrics().density;
        prefs = new Prefs(this);
        Ink.fonts(this);
        Art.load(this);
        AvatarArt.choose(prefs.avatar(), prefs.face());
        TileArt.style = prefs.tiles();
        boolean before = prefs.played();
        prefs.skin(prefs.skin()); // from now on it stays, whatever else is stored later
        Look.use(getIntent().getIntExtra("look", prefs.skinNow()));
        String demo = getIntent().getStringExtra("demo");
        this.demo = demo != null;
        daily = new DailyLog(demo == null ? prefs.daily() : demo.equals("daily") ? demoDays() : null);
        cup = demo == null ? Cup.load(prefs.cup()) : null;
        trip = Trip.load(demo == null ? prefs.trip() : demo.startsWith("tripback") || getIntent().getIntExtra("tab", 0) >= Trip.ROAD ? "7,5,3,1,7,3,1,7,1,3,1,5,7,3,1,5,1,1,3,1,1,1,1,0,;22;0,0,0,0,0,0" : "7,5,3,1,7,3,1,0,0,0,0,0,;6;0,0,0,0,0,0");
        league = new League(demo == null ? prefs.league() : null, demo != null && demo.startsWith("league") ? LocalDate.now().minusWeeks(1) : LocalDate.now(), demo == null ? System.nanoTime() : 11);
        cupPage = demo == null ? prefs.cupPage() : -1;
        tasks = new Tasks(demo == null ? prefs.tasks() : LocalDate.now().toEpochDay() + ";1,1,0;760");
        weeks = new Weeks(demo == null ? prefs.weeks() : demoWeeks());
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
        voices();
        FrameLayout all = new FrameLayout(this);
        stage = new FrameLayout(this);
        notes = new FrameLayout(this);
        over = new FrameLayout(this);
        all.addView(stage, match());
        all.addView(over, match());
        all.addView(notes, match());
        setContentView(all);
        if (demo == null && !prefs.themesShown()) showMeet(before); else showMenu();
        immersive(getWindow()); // needs the decor view, which setContentView creates
        if (demo == null) { if (prefs.themesShown()) offerLesson(); if (!tellNews(before)) tellWeek(); }
        else if (demo.equals("news")) showNews(News.since(null, Updater.current(this)));
        else if (demo.equals("menu")) { }
        else if (demo.equals("week")) showWeek(getIntent().getIntExtra("tab", 0) == 1);
        else if (demo.equals("weekcard")) showWeekCard(weeks.last(LocalDate.now()));
        else if (demo.startsWith("meet")) showMeet(demo.equals("meetold"));
        else if (demo.equals("welcome")) offerLessonCard();
        else if (demo.equals("stats")) showStats();
        else if (demo.equals("settings")) { settingsTab = getIntent().getIntExtra("tab", 0); showSettings(); }
        else if (demo.equals("rules")) showRules();
        else if (demo.equals("pause")) {
            startGame(Game.Mode.YUZBIR, false);
            gameView.setAutoplay(true, false);
            ui.postDelayed(this::onMenu, 4000);
        }
        else if (demo.equals("lesson")) startLesson();
        else if (demo.equals("daily")) showDaily();
        else if (demo.equals("tasks")) showTasks();
        else if (demo.equals("puzzles")) { for (int i : new int[]{0, 1, 2, 100, 101, 200}) demoStars = Puzzle.with(demoStars, i, 3 - i % 3); showPuzzles(); }
        else if (demo.equals("puzzle")) playPuzzle(puzzles().get(getIntent().getIntExtra("tab", 0)));
        else if (demo.startsWith("replay")) showDemoReplay(demo.endsWith("classic") ? Game.Mode.CLASSIC : Game.Mode.YUZBIR);
        else if (demo.equals("trip")) showTrip();
        else if (demo.equals("tripback")) showTrip();
        else if (demo.equals("tripaway")) showTrip(1);
        else if (demo.startsWith("league")) showDemoLeague(demo.substring(6));
        else if (demo.equals("tripplay")) playTrip(getIntent().getIntExtra("tab", 0));
        else if (demo.equals("tripwin")) showDemoTrip();
        else if (demo.equals("cupplay")) {
            cup = Cup.start(Game.Mode.YUZBIR, new Random());
            playCup();
            gameView.setAutoplay(true, false);
        } else if (demo.startsWith("cup")) showDemoCup(demo.equals("cupwon") ? 3 : 1);
        else if (demo.startsWith("summary") || demo.startsWith("coach")) showDemoSummary(demo.startsWith("coach"), demo.endsWith("classic") ? Game.Mode.CLASSIC : Game.Mode.YUZBIR);
        else if (demo.endsWith("win")) { showWonGame(demo.startsWith("101") ? Game.Mode.YUZBIR : Game.Mode.CLASSIC, demo.contains("esli")); }
        else {
            startGame(demo.startsWith("101") ? Game.Mode.YUZBIR : Game.Mode.CLASSIC, demo.contains("esli"));
            if (demo.endsWith("finale")) gameView.showFinale(getIntent().getIntExtra("tab", 420));
            else if (demo.endsWith("talk")) gameView.showTalk();
            else if (demo.endsWith("okey")) gameView.skipToOkey();
            else gameView.setAutoplay(true, demo.endsWith("el"));
        }
    }

    private static String demoWeeks() {
        long m = Weeks.monday(LocalDate.now()).toEpochDay();
        return m + ";34;11;9;4;138;" + ((1 << LocalDate.now().getDayOfWeek().getValue()) - 1 & 95) + ";Elif:5:4,Kemal:4:1,Derya:6:3,Cem:3:2|" + (m - 7) + ";28;12;8;3;121;91;Fatma:4:3,Hasan:5:1";
    }

    private static Records.Store demoStore(boolean filled) {
        java.util.Map<String, Integer> m = new java.util.HashMap<>();
        if (filled) {
            String[] k = {"classic_played", "classic_won", "yuzbir_played", "yuzbir_won", "hands", "hands_won", "okey_finish", "best_open", "streak", "best_streak"};
            int[] v = {14, 6, 9, 5, 61, 19, 2, 142, 2, 4};
            for (int i = 0; i < k.length; i++) m.put(k[i], v[i]);
            int q = 0;
            for (String n : Rivals.names()) if (q++ < 8) { m.put("vs_" + n, 14 - q); m.put("beat_" + n, q * 5 % 11 % (15 - q)); }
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

    /** what: "" a league in the middle of the week, "new" before the first game, "done" after the last one, "play" at the table, "win" after a game, "card" on Monday. */
    private void showDemoLeague(String what) {
        int games = what.equals("new") ? 0 : what.equals("done") ? League.ROUNDS : 3;
        int[][] r = {{0, 1, 2, 3}, {2, 0, 1, 3}, {0, 3, 1, 2}};
        for (int i = 0; i < League.ROUNDS; i++) league.finish(r[i % 3]);
        league.roll(LocalDate.now()); // there was a week before
        for (int i = 0; i < games; i++) league.finish(r[i % 3]);
        if (what.equals("card")) {
            showWeekCard(weeks.last(LocalDate.now()));
        } else if (what.equals("play")) playLeague();
        else if (what.equals("win")) {
            Game g = league.game(Game.Mode.YUZBIR, prefs.name(), 5);
            playOut(g, 1, 5);
            play(g, Kind.LEAGUE, 0, 1, league.name());
            onHandOver(g.last);
            ui.postDelayed(() -> onHandEnd(g.last), 600);
        } else showLeague();
    }

    /** The end of a game on the road that earned a star. */
    private void showDemoTrip() {
        for (int n = 0; n < 60; n++) {
            Trip t = Trip.load("0,0,0,0,0,0,0,0,0,0,0,0,;0;0,0,0,0,0,0");
            Game g = t.start(0, prefs.name(), n);
            playOut(g, 1, n);
            if (g.phase != Game.Phase.GAME_OVER || !g.players[0].opened) continue;
            trip = t;
            play(g, Kind.TRIP, 0, 1, Trip.STOPS[0].town);
            onHandOver(g.last);
            ui.postDelayed(() -> onHandEnd(g.last), 600);
            return;
        }
    }

    private void showDemoReplay(Game.Mode mode) {
        Game g = new Game(mode, new String[]{prefs.name(), "Elif", "Kemal", "Derya"}, 1, 2, 11);
        g.startTape();
        playOut(g, 2, 11);
        play(g, Kind.NORMAL, prefs.level(), 1, null);
        onHandOver(g.last);
        ui.postDelayed(() -> onHandEnd(g.last), 300);
        ui.postDelayed(this::showReplay, 700);
    }

    /** A hand of somebody careless with different mistakes; replay: at the first of them. */
    private void showDemoSummary(boolean replay, Game.Mode mode) {
        for (int n = mode == Game.Mode.CLASSIC ? 70 : 51; n < 400; n++) {
            Game g = new Game(mode, new String[]{prefs.name(), "Elif", "Kemal", "Derya"}, 1, mode == Game.Mode.CLASSIC ? 2 : 20, n);
            g.startTape();
            g.startHand();
            Random careless = new Random(n);
            Bot[] b = {new Bot(0, n), new Bot(1, n + 1), new Bot(1, n + 2), new Bot(1, n + 3)};
            while (g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY) {
                if (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn);
                else {
                    List<Tile> h = g.players[0].hand();
                    if (g.turn != 0 || careless.nextInt(3) > 0 || h.size() < 4 || g.discard(0, h.get(careless.nextInt(h.size()))) != null) b[g.turn].play(g, g.turn);
                }
            }
            Coach k = new Coach(g.review);
            java.util.Set<String> kinds = new java.util.HashSet<>();
            for (Coach.Mistake m : k.mistakes) kinds.add(m.title);
            if (kinds.size() < 3 && n < 399) continue;
            play(g, Kind.NORMAL, prefs.level(), 1, null);
            onHandOver(g.last);
            ui.postDelayed(() -> { if (replay) { Summary s = new Summary(g.review); showReplay(s, s.coach.mistakes.get(0)); } else showSummary(); }, 600);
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

    /** Each theme has its sounds: Otağ those of the steppe, Tuhaf, Maske and Robot their own, the others those of the coffeehouse. */
    private void voices() {
        sounds.stopTune();
        sounds.voices(Look.skin);
        ambience.voices(Look.skin);
    }

    /** Keeps the running game so the menu can offer "Devam Et" (also after Android closed the app). */
    private void saveGame() {
        if (game == null || demo || kind == Kind.LESSON || kind == Kind.PUZZLE) return;
        if (kind != Kind.NORMAL) {
            String s = game.phase == Game.Phase.GAME_OVER ? null : game.save();
            if (kind == Kind.CUP) prefs.cupSave(s);
            else if (kind == Kind.TRIP) prefs.trip(trip.save(), s);
            else if (kind == Kind.LEAGUE) prefs.league(league.save(), s);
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
        if (game == null && !inSettings && !demo && prefs.daySkin() && prefs.themesShown() && Look.skin != prefs.skinNow()) showMenu(); // a new day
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
        dropResult(false);
        saveGame();
        if (gameView != null) { gameView.stop(); gameView = null; }
        game = null;
    }

    private void showMenu() {
        sounds.stopTune();
        leaveGame();
        rollLeague();
        if (!demo && prefs.daySkin() && Look.skin != prefs.skinNow()) { Look.use(prefs.skinNow()); voices(); }
        picking = false;
        inSettings = false;
        setBackHandler(false);
        keceMenu = null;
        keceSettings = null;
        settingsTab = 0;
        menu = null;
        if (Look.skin != Skin.KECE) { showSkinMenu(); return; }

        LocalDate today = LocalDate.now();
        boolean saved = prefs.savedGame() != null;
        List<KeceMenu.Item> games = new ArrayList<>(), extras = new ArrayList<>(), small = new ArrayList<>();
        games.add(new KeceMenu.Item("Klasik Okey", "14 taş · gösterge", () -> askNewGame(Game.Mode.CLASSIC, false)));
        games.add(new KeceMenu.Item("101 Okey", "101 ile aç · işle", () -> askNewGame(Game.Mode.YUZBIR, false)));
        games.add(new KeceMenu.Item("Eşli 101", "karşındaki bot eşin", () -> askNewGame(Game.Mode.YUZBIR, true)));
        extras.add(new KeceMenu.Item("Günün Eli", dailyLine(), this::showDailyOrTasks));
        extras.add(new KeceMenu.Item("Turnuva", cupLine(), this::showCupOrTrip));
        small.add(new KeceMenu.Item("Ayarlar", null, this::showSettings));
        small.add(new KeceMenu.Item("Kurallar", null, this::showRules));
        small.add(new KeceMenu.Item("Öğretici", null, this::startLesson));
        small.add(new KeceMenu.Item("İstatistik", null, this::showStats));
        keceMenu = new KeceMenu(this, sounds, prefs.theme(), prefs.rack(), today.getDayOfMonth(),
                saved ? new KeceMenu.Item("Devam Et", prefs.savedSummary(), this::resumeGame) : null, games, extras, small, !saved);
        setFooter(downloadedVersion != null ? "Yeni sürüm " + downloadedVersion + " hazır · kurmak için dokun" : "Güncellemeleri denetlemek için dokun");
        go(keceMenu);
        installUpdateIfReady();
        if (checkedThisRun && !demo) maybeCheckUpdate(false);
    }

    private Skin skin() { return Skin.of(Look.skin, this, prefs); }

    /** The menu's key for the hand of the day and the tasks: what is left of them. */
    private String dailyLine() {
        LocalDate today = LocalDate.now();
        int left = tasks.left(today), streak = daily.streak(today);
        if (daily.get(today) == null) return streak > 0 ? streak + " günlük serin var" : "el ve " + (left == 0 ? "görevler" : left + " görev");
        return left > 0 ? left + " görev kaldı" : "bugün tamam";
    }

    private void showDailyOrTasks() {
        LocalDate today = LocalDate.now();
        if (daily.get(today) != null && tasks.left(today) > 0) showTasks(); else showDaily();
    }

    /** The menu's key for the tournament and Sefer: what waits there. */
    private String cupLine() {
        switch (cupPage()) {
            case 1: return league.left() == 0 ? "Lig: " + league.place() + ". bitirdin" : league.played() == 0 ? "Yeni lig haftası" : "Lig: " + league.place() + ". sıradasın";
            case 2: return "Sefer: " + Trip.STOPS[nextStop()].town;
            default: return cup != null && cup.running() ? Cup.ROUNDS[cup.round] + " seni bekliyor" : "kupa, lig, Sefer";
        }
    }

    private boolean onTheRoad() { return trip.done() > 0 || !demo && prefs.tripSave() != null; }

    /** 0 tournament, 1 league, 2 Sefer: the one looked at last. */
    private int cupPage() { return cupPage >= 0 ? cupPage : (cup == null || !cup.running()) && onTheRoad() ? 2 : 0; }

    private void showCupOrTrip() {
        int p = cupPage();
        if (p == 1) showLeague(); else if (p == 2) showTrip(); else showCup();
    }

    /** The first start: the themes introduce themselves. Who played before keeps the own one unless another is chosen. */
    private void showMeet(boolean known) { showThemes(known, false); }

    /** The themes in a row; pick: from the settings, and back to them. */
    private void showThemes(boolean known, boolean pick) {
        keceSettings = null;
        picking = pick;
        final Game sample = sampleGame();
        go(new MeetView(this, prefs, sounds, known ? Look.skin : Skin.KAHVE, known, (v, what, c, w, h, soft) -> {
            Skin s = Skin.of(v, this, prefs);
            s.still = true;
            s.now = 100;
            if (what == 0) {
                GameView table = new GameView(this, sample, 1, 1, this, prefs, sounds, s);
                table.layout(0, 0, w, h);
                table.draw(c);
                table.stop();
                return;
            }
            c.save();
            s.begin(c, w, h);
            if (what == 1) { fillMenu(s); s.menu(9); }
            else {
                String[] n = {"Devam et", "Puan tablosu", "Kurallar", "Yeni oyun", "Ana menüye dön"}, icon = {"play", "bars", "book", "again", "home"};
                int[] col = {3, 0, 2, 1, 3};
                for (int i = 0; i < 5; i++) s.items.add(new Skin.Item(n[i], null, icon[i], col[i], null));
                s.title = "Oyun durdu";
                s.about = "101, el 1/3";
                s.accent = "Sıra sende";
                s.audio.addAll(soundRows(v));
                s.blur = soft;
                s.pause(9);
            }
            c.restore();
        }, i -> {
            if (pick) {
                if (i == Look.skin && !prefs.daySkin()) showSettings(); else changeSkin(i);
                return;
            }
            if (!demo) { prefs.skin(i); prefs.daySkin(false); prefs.themesShown(true); }
            Look.use(i);
            voices();
            showMenu();
            if (!demo) offerLesson();
        }, pick ? this::showSettings : null));
    }

    /** A hand in full swing, the human to play, for the pictures of the tables. */
    private Game sampleGame() {
        Game best = null;
        for (int n = 0; n < 30; n++) {
            Game g = new Game(Game.Mode.YUZBIR, new String[]{prefs.name(), "Elif", "Kemal", "Derya"}, 3, 20, n);
            Bot[] b = new Bot[4];
            for (int i = 0; i < 4; i++) b[i] = new Bot(1, n * 4 + i, Rivals.styleOf(g.players[i].name));
            g.startHand();
            for (int i = 0; i < 400 && (g.phase == Game.Phase.DRAW || g.phase == Game.Phase.PLAY); i++) {
                if (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn);
                else if (g.turn == 0 && g.table.size() >= 6 && g.table.size() <= 11 && !g.players[0].opened) return g;
                else b[g.turn].play(g, g.turn);
                if (best == null && g.turn == 0 && g.phase == Game.Phase.PLAY) best = g;
            }
        }
        return best;
    }

    private void showSkinMenu() {
        Skin s = skin();
        fillMenu(s);
        menu = new SkinView(this, s, SkinView.Show.MENU, sounds, null);
        if (stage.getChildCount() == 0) menu.wait = .35; // Android still shows its opening picture
        setFooter(downloadedVersion != null ? "Yeni sürüm " + downloadedVersion + " hazır · kurmak için dokun" : "Güncellemeleri denetlemek için dokun");
        go(menu);
        installUpdateIfReady();
        if (checkedThisRun && !demo) maybeCheckUpdate(false);
    }

    private void fillMenu(Skin s) {
        if (prefs.savedGame() != null) s.resume = new Skin.Item("Devam et", prefs.savedSummary(), "play", 2, this::resumeGame);
        s.quick = new Skin.Item("Hemen oyna", "101 Okey · yeni oyun", "play", 2, () -> askNewGame(Game.Mode.YUZBIR, false));
        s.games = new Skin.Item[]{new Skin.Item("Klasik Okey", "14 taş, gösterge", "14", 2, () -> askNewGame(Game.Mode.CLASSIC, false)),
                new Skin.Item("101 Okey", "101 ile aç, işle", "101", 0, () -> askNewGame(Game.Mode.YUZBIR, false)),
                new Skin.Item("Eşli 101", "karşındaki eşin", "2", 1, () -> askNewGame(Game.Mode.YUZBIR, true))};
        s.daily = new Skin.Item("Günün Eli", dailyLine(), null, 0, this::showDailyOrTasks);
        s.cup = new Skin.Item("Turnuva", cupLine(), "cup", 1, this::showCupOrTrip);
        s.small = new Skin.Item[]{new Skin.Item("Ayarlar", null, "gear", 3, this::showSettings), new Skin.Item("Kurallar", null, "book", 2, this::showRules),
                new Skin.Item("Öğretici", null, "q", 3, this::startLesson), new Skin.Item("İstatistik", null, "bars", 0, this::showStats)};
    }

    private static FrameLayout.LayoutParams match() {
        return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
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
        t.setTypeface(Look.slanted ? Look.HEAD : Look.MEDIUM);
        if (Look.slanted) t.setTextSize(size * 1.1f);
        return t;
    }

    /** The look of a key: the main one is gold. */
    private void dress(TextView t, boolean primary) {
        if (!Look.slanted) {
            t.setBackground(primary ? surface(Look.key()[0], Look.key()[1], 21, 0x66FFFFFF) : surface(0x33FFFFFF, 0x1FFFFFFF, 21, 0x40FFFFFF));
            return;
        }
        Drawable d = primary ? new Look.Slab(Look.key()[0], Look.key()[1], px(11), Look.key()[3], px(4), 0, 0) : new Look.Slab(Look.ink(0xCC), Look.ink(0xCC), px(11), 0, 0, 0x33FFFFFF, dp);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x59FFFFFF), d, null));
        t.setPadding(0, 0, primary ? px(4) : 0, primary ? px(4) : 0);
    }

    /** The look of a card that lies over the table. */
    private void sheet(LinearLayout card) {
        card.setBackground(new Look.Sheet(prefs.theme(), dp));
        if (Look.slanted) card.setPadding(px(38), px(16), px(28), px(16));
        else card.setPadding(px(24), px(18), px(24), px(16));
    }

    /** Background with a ripple, rounded or (Karma) slanted; stroke 0 = no border. */
    private Drawable surface(int top, int bottom, float radius, int stroke) {
        if (Look.slanted) return new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), new Look.Slab(top, bottom, px(7), 0, 0, stroke, dp), null);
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
        dropResult(false);
        if (gameView != null) gameView.stop();
        game = g;
        this.kind = kind;
        this.level = level;
        inSettings = false;
        summary = null;
        sounds.enabled = prefs.sound();
        sounds.stopTune();
        gameView = new GameView(this, game, level, seed, this, prefs, sounds, skin());
        gameView.tag = tag;
        if (lesson != null) gameView.teach(lesson);
        else if (kind == Kind.PUZZLE) gameView.pose(puzzle);
        else if (g.phase != Game.Phase.GAME_OVER) g.startTape();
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
        if (replay != null) { sounds.click(); boolean back = coached; dropReplay(); if (back) showSummary(); }
        else if (keceSettings != null) { sounds.click(); keceSettings.close(); }
        else if (picking) { sounds.click(); showSettings(); }
        else if (inSettings) showMenu();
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
        if (result != null) { if (result.skin.res.table) dropResult(true); return; } // the back key
        if (pause != null) { if (pause.isOpen()) { gameView.setVisibility(View.VISIBLE); pause.close(); } return; }
        if (gameView == null || gameView.getWidth() == 0) return;
        Skin s = skin();
        s.items.add(new Skin.Item("Devam et", null, "play", 3, () -> { if (pause != null) { gameView.setVisibility(View.VISIBLE); pause.close(); } }));
        if (kind == Kind.PUZZLE) s.items.add(new Skin.Item("Bulmacalar", null, "bars", 0, this::showPuzzles));
        else if (kind != Kind.LESSON) s.items.add(new Skin.Item("Puan tablosu", null, "bars", 0, () -> onHandEnd(null)));
        s.items.add(new Skin.Item("Kurallar", null, "book", 2, this::showRules));
        if (kind == Kind.NORMAL) s.items.add(new Skin.Item("Yeni oyun", null, "again", 1,
                () -> confirm("Bu oyun bırakılıp yenisi başlasın mı?", "Yeni oyun", () -> startGame(game.mode, game.partners))));
        s.items.add(new Skin.Item(kind == Kind.LESSON ? "Dersi bırak" : "Ana menüye dön", null, "home", 3, this::showMenu));
        s.title = kind == Kind.PUZZLE ? "Bulmaca durdu" : kind == Kind.LESSON ? "Ders durdu" : "Oyun durdu";
        s.about = kind == Kind.PUZZLE ? puzzle.kind.task : kind == Kind.LESSON ? "101 öğreniyorsun" : where();
        if (game.phase == Game.Phase.DRAW || game.phase == Game.Phase.PLAY) s.accent = game.turn == 0 ? "Sıra sende" : "Sıra: " + game.players[game.turn].name;
        s.audio.addAll(soundRows(Look.skin));
        final GameView table = gameView;
        final SkinView p = new SkinView(this, s, SkinView.Show.PAUSE, sounds, table);
        table.pause(true);
        p.onClosed = () -> { if (pause == p) dropPause(); };
        pause = p;
        over.addView(p, match());
        fadeIn(p);
        ui.postDelayed(() -> { if (pause == p && p.isOpen()) table.setVisibility(View.INVISIBLE); }, 400); // hidden by the blurred copy: need not be drawn
    }

    private void fadeIn(View v) {
        v.setAlpha(0f);
        v.animate().alpha(1f).setDuration(180);
    }

    /** "101, el 1/3" */
    private String where() {
        String s = game.classic() ? "Klasik, " + game.players[0].total + " puan" : (game.partners ? "Eşli 101" : "101") + (game.doubling ? " katlamalı" : "") + ", el " + Math.max(1, game.handNo) + "/" + game.handsTotal;
        return gameView != null && gameView.tag != null ? gameView.tag + ", " + (game.classic() ? "klasik" : "101") : s;
    }

    private Skin.Row toggleRow(String name, String about, java.util.function.BooleanSupplier get, Consumer<Boolean> set) {
        return new Skin.Row(Skin.Row.TOGGLE, name, about, null, () -> get.getAsBoolean() ? 1 : 0, v -> set.accept(v == 1));
    }

    private Skin.Row levelRow(String name, String[] opts, java.util.function.IntSupplier get, IntConsumer set) {
        return new Skin.Row(Skin.Row.LEVELS, name, null, opts, get, set);
    }

    /** Sound on or off, and how loud the coffeehouse and the music are. */
    private List<Skin.Row> soundRows(int skin) {
        List<Skin.Row> l = new ArrayList<>();
        l.add(toggleRow("Ses", null, prefs::sound, this::soundOn));
        l.add(levelRow(skin == Skin.OTAG ? "Bozkır yeli" : skin == Skin.TUHAF ? "Sokak sesi" : skin == Skin.MASKE ? "Yağmur sesi" : skin == Skin.ROBOT ? "Kulüp sesi" : "Uğultu", LOUDNESS, prefs::murmur, i -> { prefs.murmur(i); ambient(); }));
        l.add(levelRow("Müzik", LOUDNESS, prefs::music, i -> { prefs.music(i); ambient(); }));
        for (int i = 1; i < 3; i++) l.get(i).faint = () -> !prefs.sound();
        return l;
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
        if (Look.slanted) {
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
        if (game == null || gameView == null || isFinishing()) return;
        if (r != null) dropPause(); // the hand ended while the pause screen came in
        if (kind == Kind.LESSON) { if (r != null) showLessonDone(); return; }
        if (kind == Kind.PUZZLE) return;
        dropResult(false);
        boolean over = r != null && r.gameOver, tie = over && game.partners && game.teamTotal(0) == game.teamTotal(1);
        Skin s = skin();
        Skin.Result e = s.res = new Skin.Result();
        for (int i = 0; i < 4; i++) {
            s.name[i] = game.players[i].name;
            e.total[i] = Integer.toString(game.players[i].total);
            e.delta[i] = r == null ? "" : (game.classic() && r.delta[i] > 0 ? "+" : "") + r.delta[i];
        }
        e.table = r == null;
        e.order = game.ranking();
        e.sub = where();
        e.unit = game.classic() ? "puan" : "ceza";
        if (game.partners) e.teams = "Biz " + game.teamTotal(0) + " · Onlar " + game.teamTotal(1);
        e.head = "Puan tablosu";
        e.next = new Skin.Item("Kapat", null, "back", 3, () -> dropResult(true));
        if (r != null) {
            e.winner = tie ? -1 : over ? r.ranking[0] : r.winner;
            e.mine = !tie && (over ? game.humanWon() : r.winner == 0 || game.partners && r.winner == 2);
            e.head = r.title;
            e.detail = over ? (r.title + " " + r.detail).trim() : r.detail.trim();
            if (over) {
                String who = s.name[r.ranking[0]] + (game.partners ? " ve " + s.name[Game.partner(r.ranking[0])] : "");
                e.head = tie ? "Oyun berabere bitti" : e.mine ? (game.partners ? "Oyunu kazandınız!" : "Oyunu kazandın!") : "Oyunu " + who + " kazandı";
            }
            if (over && kind == Kind.DAILY) e.head = "Günün elinde " + place(r) + (place(r) == 1 ? ". oldun!" : ". oldun");
            if (over && kind == Kind.CUP && cup != null)
                e.head = cup.won ? "Kupa senin!" : cup.out ? "Turnuva burada bitti" : (place(r) == 1 ? "Masayı kazandın: " : "İkinci oldun: ") + Cup.ROUNDS[cup.round].toLowerCase(TR) + " seni bekliyor!";
            if (over && kind == Kind.TRIP) {
                Trip.Stop at = Trip.STOPS[trip.at];
                boolean last = trip.at == Trip.STOPS.length - 1, half = trip.at == Trip.ROAD - 1;
                e.head = (trip.fresh & 1) != 0 ? (last ? "Sefer tamam!" : half ? "Dönüş yolu açıldı!" : at.town + " geçildi!") : trip.fresh != 0 ? at.town + ": yeni yıldız!" : trip.passed(trip.at) ? at.town + " bitti" : at.town + " bu kez olmadı";
                StringBuilder b = new StringBuilder();
                for (int i = 0; i < 3; i++) b.append(i == 0 ? "" : " · ").append(trip.has(trip.at, i) ? "★ " : "☆ ").append(at.goals[i].text(at));
                e.detail = b.toString();
                if ((trip.fresh & 1) != 0) e.mine = true; // on to the next town, whoever won
            }
            if (over && kind == Kind.LEAGUE) {
                int p = place(r), move = league.move(league.place());
                e.head = p == 1 ? "Lig masasını kazandın!" : "Lig masasında " + p + ". oldun";
                e.detail = "+" + League.points(p) + " puan · " + league.name() + "'nde " + league.place() + ". sıradasın · "
                        + (league.left() > 0 ? league.left() + " maçın kaldı" : move > 0 ? "yükseliyorsun!" : move < 0 ? "düşüyorsun" : "haftan tamam");
            }
            if (!r.winningHand.isEmpty()) { e.hand = grouped(r.winningHand, game.jokers); e.jokers = game.jokers; }
            for (Records.Achievement a : fresh) e.fresh.add("Yeni başarım: " + a.title + " · " + a.detail);
            e.fresh.addAll(told);
            e.share = new Skin.Item("Resmi paylaş", null, "share", 0, () -> sharePicture(s));
            if (summary != null) e.more = new Skin.Item("Koç", null, "bars", 0, this::showSummary);
            e.home = new Skin.Item("Ana menü", null, "home", 3, this::showMenu);
            e.next = over && kind == Kind.DAILY ? new Skin.Item("Günün eli", null, "play", 3, this::showDaily)
                    : over && kind == Kind.CUP ? new Skin.Item("Turnuva", null, "cup", 3, this::showCup)
                    : over && kind == Kind.LEAGUE ? new Skin.Item("Lig", null, "cup", 3, this::showLeague)
                    : over && kind == Kind.TRIP ? new Skin.Item("Sefer", null, "cup", 3, this::showTrip)
                    : over ? new Skin.Item("Yeni oyun", null, "again", 3, () -> startGame(game.mode, game.partners))
                    : new Skin.Item("Sonraki el", null, "play", 3, () -> { dropResult(true); if (gameView != null) gameView.nextHand(); });
        }
        if (gameView.getVisibility() != View.VISIBLE && pause != null) { // from the pause screen: its picture of the table serves again
            result = new SkinView(this, s, SkinView.Show.END, sounds, null);
            s.blur = pause.skin.blur;
        } else result = new SkinView(this, s, SkinView.Show.END, sounds, gameView);
        this.over.addView(result, match());
        fadeIn(result);
        if (over && !tie) {
            if (kind == Kind.CUP && cup != null && !cup.won && !cup.out) sounds.hand(true, 200); // on to the next round
            else if (kind == Kind.TRIP && (trip.fresh & 1) != 0 && !game.humanWon()) sounds.hand(true, 200);
            else sounds.game(kind == Kind.CUP && cup != null ? cup.won : game.humanWon(), 200);
        }
    }

    /** Sends the end screen as a picture, without its keys. */
    private void sharePicture(Skin from) {
        final Skin.Result e = from.res;
        Skin s = skin();
        System.arraycopy(from.name, 0, s.name, 0, 4);
        Skin.Result r = s.res = new Skin.Result();
        r.head = e.head; r.sub = e.sub; r.detail = e.detail; r.unit = e.unit; r.mine = e.mine; r.winner = e.winner; r.order = e.order; r.teams = e.teams;
        System.arraycopy(e.delta, 0, r.delta, 0, 4);
        System.arraycopy(e.total, 0, r.total, 0, 4);
        r.next = e.next; r.home = e.home; r.more = e.more; r.hand = e.hand; r.jokers = e.jokers;
        s.blur = from.blur;
        s.still = s.bare = true;
        s.now = 100;
        Bitmap b = Bitmap.createBitmap(1600, 720, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        s.begin(c, 1600, 720);
        s.end(9);
        s.txt("Okey", 1184, 527, 17, 0xCCFFFFFF, Ink.RIGHT, Ink.MED);
        String text = kind == Kind.DAILY && counts && daily.get(day) != null ? dailyText(day) : "Okey · " + e.sub + "\n" + e.head + "\n" + APP_URL;
        send(b, text, "Sonucu paylaş");
    }

    /** Hands a picture to another app. */
    private void send(Bitmap b, String text, String title) {
        final java.io.File f = ShareProvider.file(this);
        new Thread(() -> {
            boolean ok = false;
            try {
                java.io.File dir = f.getParentFile();
                if (dir.isDirectory() || dir.mkdirs()) try (java.io.OutputStream o = new java.io.FileOutputStream(f)) { ok = b.compress(Bitmap.CompressFormat.PNG, 100, o); }
            } catch (java.io.IOException x) { /* told below */ }
            final boolean done = ok;
            ui.post(() -> {
                if (isFinishing()) return;
                if (!done) { toast("Resim hazırlanamadı."); return; }
                android.net.Uri u = ShareProvider.uri(this);
                Intent i = new Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u).putExtra(Intent.EXTRA_TEXT, text).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                i.setClipData(android.content.ClipData.newRawUri("Okey", u)); // so that the window of choices can show it too
                startActivity(Intent.createChooser(i, title));
            });
        }, "share").start();
    }

    private void dropResult(boolean fade) {
        dropReplay();
        final SkinView v = result;
        result = null;
        if (v == null) return;
        if (!fade) { over.removeView(v); return; }
        v.onClosed = () -> over.removeView(v);
        v.close();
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
        TextView t = title(Look.key(name), 15, primary ? Look.key()[2] : 0xFFFFFFFF);
        dress(t, primary);
        onTap(t, v -> { d.dismiss(); act.run(); });
        return t;
    }

    @Override public void onHandOver(Game.HandResult r) {
        if (game == null) return;
        fresh = new ArrayList<>();
        told = new ArrayList<>();
        if (kind == Kind.LESSON || kind == Kind.PUZZLE) return;
        final Review rv = game.review;
        summary = rv.isEmpty() ? null : new FutureTask<>(() -> new Summary(rv));
        if (summary != null) new Thread(summary, "summary").start();
        if (r.gameOver && !demo && kind == Kind.NORMAL) prefs.clearSave();
        if (kind == Kind.DAILY && !counts) return; // practice
        fresh = records.record(game, r, level);
        weeks.hand(LocalDate.now(), game, r);
        if (!demo) prefs.weeks(weeks.save());
        told = tasks.hand(LocalDate.now(), game, r, kind == Kind.DAILY ? Tasks.Place.DAILY : kind == Kind.CUP ? Tasks.Place.CUP : kind == Kind.TRIP ? Tasks.Place.TRIP : kind == Kind.LEAGUE ? Tasks.Place.LEAGUE : Tasks.Place.TABLE, level);
        if (!demo) prefs.tasks(tasks.save());
        fresh.addAll(records.reach("task_level", tasks.level()));
        if (kind == Kind.TRIP) { // the road and the game are kept together, so that no hand counts twice
            trip.hand(game, r);
            if (!demo) prefs.trip(trip.save(), r.gameOver ? null : game.save());
            if (r.gameOver) {
                fresh.addAll(records.reach("trip_done", trip.done(0)));
                fresh.addAll(records.reach("trip_back", trip.done(1)));
                fresh.addAll(records.reach("trip_stars", trip.stars()));
            }
        }
        if (!r.gameOver) return;
        if (kind == Kind.DAILY) {
            daily.add(day, game.players[0].total, place(r));
            if (!demo) { prefs.daily(daily.save()); prefs.dailySave("", null); }
            if (place(r) == 1) fresh.addAll(records.reach("daily_first", 1));
            fresh.addAll(records.reach("daily_streak", daily.streak(day)));
        }
        if (kind == Kind.LEAGUE) {
            league.finish(r.ranking);
            if (!demo) prefs.league(league.save(), null);
            if (league.left() == 0 && league.place() == 1) fresh.addAll(records.reach("league_first", 1));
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
        final Coach coach;
        final List<Review.Step> steps;

        Summary(Review r) { review = r; coach = new Coach(r); steps = r.progress(); }
    }

    /** Above the result card: how the hand grew, and what could have gone better. */
    private void showSummary() {
        final FutureTask<Summary> job = summary;
        if (job == null) return;
        if (!job.isDone()) { // still working it out: open it when it is ready, the screen must not wait
            if (waiting) return;
            waiting = true;
            toast("Koç eline bakıyor…");
            ui.postDelayed(new Runnable() {
                @Override public void run() {
                    if (summary != job || isFinishing()) { waiting = false; return; }
                    if (!job.isDone()) { ui.postDelayed(this, 100); return; }
                    waiting = false;
                    showSummary();
                }
            }, 100);
            return;
        }
        Summary s;
        try {
            s = summary.get();
        } catch (Exception e) {
            toast("Koç bu eli çözemedi.");
            return;
        }
        boolean classic = s.review.classic();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        Coach k = s.coach;
        final Dialog[] card = {null};
        box.addView(Look.slanted ? heading("Koç") : title("Koç", 20, 0xFFFFFFFF));
        String most = k.mistakes.size() == 1 ? "Bu elde bir hata göze battı." : "En önemli " + k.mistakes.size() + " hatan, önem sırasıyla.";
        TextView lead = label((k.mistakes.isEmpty() ? "Büyük bir hatan yok, eline sağlık!" : most)
                + (k.judged > 0 ? "  " + k.judged + " atışının " + k.right + " tanesi koçun da seçimiydi." : ""), 14, 0xE6FFFFFF);
        lead.setPadding(0, px(2), 0, px(4));
        if (Look.slanted) lead.setGravity(Gravity.START);
        box.addView(lead);
        for (int i = 0; i < k.mistakes.size(); i++) box.addView(mistake(i + 1, k.mistakes.get(i), s, card), rowLp());
        if (!s.steps.isEmpty()) {
            box.addView(label(classic ? "Her turda perdeki taşların (çizgi: bitirmek için 14)" : "Her turda perlerinin puanı (çizgi: açmak için gereken)", 12, 0x99FFFFFF));
            box.addView(new Fx.Progress(this, s.steps), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(118)));
        }
        for (Review.Insight i : k.remarks) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(px(12), px(6), px(12), px(6));
            row.setMinimumHeight(px(42));
            row.setBackground(surface(i.good ? 0x333FB27F : 0x1FFFFFFF, i.good ? 0x333FB27F : 0x1FFFFFFF, 12, 0));
            TextView mark = title(i.good ? "✓" : "•", 16, i.good ? 0xFF8FE3B0 : 0xB3FFFFFF);
            row.addView(mark, new LinearLayout.LayoutParams(px(20), ViewGroup.LayoutParams.WRAP_CONTENT));
            TextView t = label(i.text, 14, 0xFFFFFFFF);
            t.setGravity(Gravity.START);
            t.setPadding(px(8), 0, px(8), 0);
            row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            int n = Math.min(8, i.tiles.size());
            if (n > 0) row.addView(new HandStrip(this, i.tiles.subList(0, n), s.review.jokers()), new LinearLayout.LayoutParams(px(26 * n + 14), px(36)));
            box.addView(row, rowLp());
        }
        TextView foot = label("Koç yalnız o an görebildiğin taşlara bakar; sonradan gelen taşlar yüzünden seni suçlamaz.", 12, 0x80FFFFFF);
        foot.setPadding(0, px(8), 0, 0);
        box.addView(foot);
        if (game != null && game.tape().size() > 2) card[0] = overlay(box, 660, "Eli izle", () -> showReplay(s, null), "Kapat", () -> { }, true);
        else overlay(box, 660, "Kapat", () -> { }, null, null);
    }

    /** One mistake: when, what and why, the tile thrown and the better one, and a key to that moment. */
    private View mistake(int n, Coach.Mistake m, Summary s, Dialog[] card) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(px(12), px(8), px(10), px(8));
        row.setBackground(surface(0x40D9534A, 0x40D9534A, 12, 0));
        TextView no = title(Integer.toString(n), 22, 0xFFFFA59E);
        row.addView(no, new LinearLayout.LayoutParams(px(24), ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout say = new LinearLayout(this);
        say.setOrientation(LinearLayout.VERTICAL);
        say.setPadding(px(8), 0, px(8), 0);
        TextView head = title(m.round + ". tur · " + m.title + (m.cost == null ? "" : " · " + m.cost), 15, 0xFFFFFFFF), why = label(m.why, 13, 0xD9FFFFFF);
        head.setGravity(Gravity.START);
        why.setGravity(Gravity.START);
        say.addView(head);
        say.addView(why);
        row.addView(say, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (m.did != null) row.addView(tileWith(m.did, "attın", 0xFFFFA59E, s));
        if (m.better != null) row.addView(tileWith(m.better, m.advice, 0xFF8FE3B0, s));
        if (game != null && m.frame >= 0 && m.frame < game.tape().size()) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px(84), px(38));
            lp.setMargins(px(8), 0, 0, 0);
            row.addView(press("Göster", false, () -> { if (card[0] != null) card[0].dismiss(); showReplay(s, m); }), lp);
        }
        return row;
    }

    private View tileWith(Tile t, String under, int color, Summary s) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        List<Tile> one = new ArrayList<>();
        one.add(t);
        l.addView(new HandStrip(this, one, s.review.jokers()), new LinearLayout.LayoutParams(px(42), px(40)));
        TextView u = label(under, 11, color);
        u.setSingleLine(true);
        l.addView(u, new LinearLayout.LayoutParams(px(52), ViewGroup.LayoutParams.WRAP_CONTENT));
        return l;
    }

    /** A card over everything with one or two keys. */
    private void overlay(View content, int width, String yes, Runnable onYes, String no, Runnable onNo) { overlay(content, width, yes, onYes, no, onNo, no == null && "Kapat".equals(yes)); }

    private Dialog overlay(View content, int width, String yes, Runnable onYes, String no, Runnable onNo, boolean cancelable) {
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
        return d;
    }

    // ------------------------------------------------------------------ news

    /** After an update: what is new, once. before: the app was used here already. */
    private boolean tellNews(boolean before) {
        String now = Updater.current(this), seen = prefs.seenVersion();
        if (now.equals(seen)) return false;
        prefs.seenVersion(now);
        if (!before || !prefs.themesShown()) return false; // everything is new
        List<String> l = News.since(seen, now);
        if (!l.isEmpty()) ui.postDelayed(() -> { if (!isFinishing() && game == null) showNews(l); }, 900);
        return !l.isEmpty();
    }

    // ------------------------------------------------------------------ the week

    /** When a new week has begun: how the last one went, once. */
    private void tellWeek() {
        Weeks.Week l = weeks.last(LocalDate.now());
        if (l == null || l.monday.toEpochDay() <= prefs.weekTold() || !prefs.themesShown()) return;
        ui.postDelayed(() -> {
            if (isFinishing() || game != null || inSettings) return; // next time
            prefs.weekTold(l.monday.toEpochDay());
            showWeekCard(l);
        }, 900);
    }

    private void showWeekCard(Weeks.Week l) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(Look.slanted ? heading("Haftanın özeti") : title("Haftanın özeti", 22, 0xFFF4C872));
        TextView v = label(WeekView.span(l.monday), 13, 0x99FFFFFF), t = label(l.hands + " el oynadın, " + l.finished + " tanesini sen bitirdin." + (l.beaten() == null ? "" : " En çok geçtiğin rakip: " + l.beaten() + "."), 16, 0xF2FFFFFF);
        if (Look.slanted) { v.setGravity(Gravity.START); t.setGravity(Gravity.START); }
        t.setPadding(0, px(10), 0, 0);
        box.addView(v);
        box.addView(t);
        League.Past p = league.last();
        if (p != null && p.monday.equals(l.monday)) {
            TextView g = title(p.text(), 16, p.move > 0 ? 0xFF8FE3B0 : p.move < 0 ? 0xFFFFA59E : 0xFFF4C872);
            if (Look.slanted) g.setGravity(Gravity.START);
            g.setPadding(0, px(10), 0, 0);
            box.addView(g);
        }
        overlay(box, 460, "Özete bak", () -> showWeek(true), "Kapat", () -> { }, true);
    }

    /** This week, or the last one that was played. */
    private void showWeek(boolean past) {
        leaveGame();
        LocalDate today = LocalDate.now();
        Weeks.Week now = weeks.now(today), last = weeks.last(today), w = past && last != null ? last : now;
        Skin s = skin();
        s.name[0] = prefs.name();
        WeekView v = new WeekView(this, s, w, w == now ? last : null, today);
        LinearLayout all = new LinearLayout(this);
        all.setOrientation(LinearLayout.VERTICAL);
        all.setGravity(Gravity.CENTER_HORIZONTAL);
        all.setPadding(0, px(8), 0, px(12));
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setMinimumHeight(px(36));
        TextView span = title(WeekView.span(w.monday), 17, 0xFFF4C872);
        span.setGravity(Gravity.START);
        top.addView(span, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        all.addView(top, fill());
        LinearLayout.LayoutParams vp = fill();
        vp.topMargin = px(6);
        all.addView(v, vp);
        if (w.hands > 0) {
            top.addView(press("Resmi paylaş", true, () -> {
                Skin x = skin();
                x.name[0] = prefs.name();
                WeekView big = new WeekView(this, x, w, w == now ? last : null, today);
                send(big.picture(), "Okey · Haftanın özeti\n" + big.text() + "\n" + APP_URL, "Haftanın özetini paylaş");
            }), new LinearLayout.LayoutParams(px(170), px(36)));
        }
        openPage("Haftanın özeti", new MenuArt.Backdrop(this, prefs.theme()), all,
                last == null ? null : segments(new String[]{"Bu hafta", "Önceki"}, w == now ? 0 : 1, i -> { if ((i == 1) != (w != now)) showWeek(i == 1); }));
    }

    private void showNews(List<String> lines) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(Look.slanted ? heading("Yenilikler") : title("Yenilikler", 22, 0xFFF4C872));
        TextView v = label("Sürüm " + Updater.current(this), 13, 0x99FFFFFF);
        if (Look.slanted) v.setGravity(Gravity.START);
        box.addView(v);
        for (String s : lines) {
            LinearLayout row = new LinearLayout(this);
            row.setPadding(0, px(6), 0, 0);
            row.addView(new Fx.Star(this, true), new LinearLayout.LayoutParams(px(19), px(19)));
            TextView t = label(s, 15, 0xF2FFFFFF);
            t.setGravity(Gravity.START);
            t.setPadding(px(10), 0, 0, 0);
            row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            box.addView(row, rowLp());
        }
        overlay(box, 560, "Tamam", () -> { }, null, null, true);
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
        box.addView(Look.slanted ? heading("Hoş geldin!") : title("Hoş geldin!", 22, 0xFFF4C872));
        TextView t = label("Okeyi hiç bilmiyorsan ya da 101'i merak ediyorsan kısa bir dersle başla: taş dizmeyi, el açmayı, işlemeyi ve okeyi almayı oynayarak öğrenirsin.", 15, 0xE6FFFFFF);
        if (Look.slanted) t.setGravity(Gravity.START);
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
        box.addView(Look.slanted ? heading("İlk elini bitirdin!") : title("Tebrikler, ilk elini bitirdin!", 22, 0xFFF4C872));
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
        openPage("Günün Eli", new MenuArt.Backdrop(this, prefs.theme()), cols, dailyOrTasks(0));
    }

    private View dailyOrTasks(int now) {
        return segments(new String[]{"Günün eli", "Görevler", "Bulmaca"}, now, i -> { if (i != now) { if (i == 0) showDaily(); else if (i == 1) showTasks(); else showPuzzles(); } });
    }

    /** The three tasks of today and the level. */
    private void showTasks() {
        leaveGame();
        final LocalDate today = LocalDate.now();
        LinearLayout cols = new LinearLayout(this);
        cols.setPadding(0, px(6), 0, px(20));
        LinearLayout first = column(cols), second = column(cols);
        ((LinearLayout.LayoutParams) first.getLayoutParams()).weight = 1.5f;
        LinearLayout a = section(first, "BUGÜNÜN GÖREVLERİ");
        for (int i = 0; i < 3; i++) {
            Tasks.Kind k = Tasks.of(today, i);
            boolean done = tasks.done(today, i);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(px(12), px(9), px(12), px(9));
            row.setBackground(surface(done ? 0x333FB27F : 0x14FFFFFF, done ? 0x333FB27F : 0x14FFFFFF, 12, 0));
            row.addView(new Fx.Star(this, done), new LinearLayout.LayoutParams(px(26), px(26)));
            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.setPadding(px(12), 0, px(12), 0);
            TextView t = label(k.text, 15, 0xFFFFFFFF);
            t.setGravity(Gravity.START);
            mid.addView(t);
            if (k.need > 1 && !done) {
                LinearLayout prog = new LinearLayout(this);
                prog.setGravity(Gravity.CENTER_VERTICAL);
                prog.addView(new Fx.Bar(this, tasks.have(today, i) / (float) k.need, 0xFFE8B04B), new LinearLayout.LayoutParams(0, px(5), 1));
                TextView n = label(tasks.have(today, i) + "/" + k.need, 12, 0x99FFFFFF);
                n.setPadding(px(8), 0, 0, 0);
                prog.addView(n);
                mid.addView(prog, rowLp());
            }
            row.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            row.addView(title(done ? "tamam" : "+" + Tasks.POINTS[i], 15, done ? 0xFF8FE3B0 : 0xFFF4C872));
            LinearLayout.LayoutParams lp = rowLp();
            lp.topMargin = px(8);
            a.addView(row, lp);
        }
        TextView foot = label(tasks.left(today) == 0 ? "Hepsi tamam. Yarın üç yeni görev var." : "Üçünü de bitirince +" + Tasks.ALL + " puan daha. Her gün yenilenir.", 13, 0xB3FFFFFF);
        foot.setGravity(Gravity.START);
        foot.setPadding(0, px(10), 0, 0);
        a.addView(foot);

        int l = tasks.level(), from = Tasks.from(l), to = Tasks.from(l + 1);
        LinearLayout b = section(second, "SEVİYEN");
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(new Fx.Badge(this, Integer.toString(l), true), new LinearLayout.LayoutParams(px(72), px(78)));
        TextView t = title(Tasks.title(l) + "\n" + l + ". seviye", 18, 0xFFFFFFFF);
        t.setGravity(Gravity.START);
        t.setPadding(px(14), 0, 0, 0);
        if (getResources().getConfiguration().screenWidthDp < 700) { // no room beside the medal
            row.setOrientation(LinearLayout.VERTICAL);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, 0, 0, 0);
            row.addView(t, fill());
        } else row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        b.addView(row, rowLp());
        LinearLayout.LayoutParams bar = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(8));
        bar.topMargin = px(12);
        b.addView(new Fx.Bar(this, (tasks.points() - from) / (float) (to - from), 0xFFE8B04B), bar);
        TextView p = label(tasks.points() + " puan · sonraki seviyeye " + (to - tasks.points()), 13, 0xE6FFFFFF);
        p.setPadding(0, px(6), 0, 0);
        b.addView(p);
        TextView how = label("Oynadığın her el " + Tasks.HAND + ", kazandığın her oyun " + Tasks.GAME + " puan getirir.", 13, 0x99FFFFFF);
        how.setPadding(0, px(10), 0, 0);
        b.addView(how);
        openPage("Görevler", new MenuArt.Backdrop(this, prefs.theme()), cols, dailyOrTasks(1));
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
        TextView t = title(Look.key(name), 15, primary ? Look.key()[2] : 0xFFFFFFFF);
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
        if (daily.get(d) == null) return;
        startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, dailyText(d)), "Sonucu paylaş"));
    }

    private String dailyText(LocalDate d) {
        int[] r = daily.get(d);
        int streak = daily.streak(d);
        return "Okey · Günün Eli · " + dayName(d) + "\n" + (r[1] == 1 ? "1. oldum, " : r[1] + ". oldum, ") + points(r[0])
                + (streak > 1 ? "\n" + streak + " gündür üst üste oynuyorum" : "") + "\nAynı taşlarla sen kaç yaparsın?\n" + APP_URL;
    }

    // ------------------------------------------------------------------ puzzles

    private List<Puzzle> puzzles;
    private Puzzle puzzle;
    /** Stars earned in a test run. */
    private String demoStars = "";

    private List<Puzzle> puzzles() {
        if (puzzles == null) try (java.io.InputStream in = getResources().openRawResource(R.raw.puzzles)) {
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            byte[] part = new byte[8192];
            for (int n; (n = in.read(part)) > 0; ) b.write(part, 0, n);
            puzzles = Puzzle.read(b.toString("UTF-8"));
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        return puzzles;
    }

    private String puzzleStars() { return demo ? demoStars : prefs.puzzles(); }

    private void showPuzzles() {
        leaveGame();
        String done = puzzleStars();
        LinearLayout cols = new LinearLayout(this);
        cols.setPadding(0, px(6), 0, px(20));
        int stars = 0;
        for (Puzzle.Kind k : Puzzle.Kind.values()) {
            LinearLayout s = section(column(cols), k.title.toUpperCase(TR));
            TextView about = label(k.task, 13, 0xCCFFFFFF);
            about.setGravity(Gravity.START);
            about.setMinLines(3);
            about.setPadding(0, px(8), 0, px(4));
            s.addView(about);
            LinearLayout line = null;
            int n = 0;
            for (Puzzle p : puzzles()) {
                if (p.kind != k) continue;
                if (n++ % 4 == 0) { line = new LinearLayout(this); s.addView(line, rowLp()); }
                int got = Puzzle.stars(done, p.index);
                stars += got;
                boolean open = Puzzle.open(puzzles(), done, p);
                LinearLayout c = new LinearLayout(this);
                c.setOrientation(LinearLayout.VERTICAL);
                c.setGravity(Gravity.CENTER);
                int bg = got > 0 ? 0x4D3FB27F : open ? 0x33FFFFFF : 0x14FFFFFF;
                c.setBackground(surface(bg, bg, 10, 0));
                c.addView(title(Integer.toString(p.number), 17, open ? 0xFFFFFFFF : 0x59FFFFFF), fill());
                c.addView(Fx.Star.three(this, got, px(getResources().getConfiguration().screenWidthDp < 700 ? 8 : 12)), fill());
                c.setContentDescription(k.title + " " + p.number + (open ? ", " + got + " yıldız" : ", kapalı"));
                if (open) onTap(c, v -> playPuzzle(p)); else onTap(c, v -> toast("Önce öncekilerden birini çöz."));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(50), 1);
                lp.setMargins(px(2), px(2), px(2), px(2));
                line.addView(c, lp);
            }
        }
        cols.setPadding(0, 0, 0, px(4));
        LinearLayout all = new LinearLayout(this);
        all.setOrientation(LinearLayout.VERTICAL);
        all.addView(cols);
        TextView sum = label(stars + " / " + puzzles().size() * 3 + " yıldız · ipucu ve yanlış deneme birer yıldız götürür", 13, 0xB3FFFFFF);
        sum.setPadding(0, px(6), 0, px(12));
        all.addView(sum, fill());
        openPage("Bulmacalar", new MenuArt.Backdrop(this, prefs.theme()), all, dailyOrTasks(2));
    }

    private void playPuzzle(Puzzle p) {
        puzzle = p;
        play(p.game(prefs.name()), Kind.PUZZLE, 1, 1, p.kind.title + " " + p.number);
    }

    @Override public void onSolved(int slips, String why) {
        if (game == null || kind != Kind.PUZZLE) return;
        dropPause();
        int stars = Math.max(1, 3 - slips), before = Puzzle.stars(puzzleStars(), puzzle.index);
        String now = Puzzle.with(puzzleStars(), puzzle.index, stars);
        if (demo) demoStars = now; else prefs.puzzles(now);
        int all = 0, clean = 0;
        Puzzle next = null;
        for (Puzzle p : puzzles()) {
            int s = Puzzle.stars(now, p.index);
            if (s > 0) all++;
            if (s == 3) clean++;
            if (next == null && p.kind == puzzle.kind && p.number > puzzle.number && s == 0) next = p;
        }
        fresh = new ArrayList<>(records.reach("puzzles", all));
        fresh.addAll(records.reach("puzzles_clean", clean));
        sounds.hand(true, 0);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(Look.slanted ? heading("Çözdün!") : title("Çözdün!", 22, 0xFFF4C872));
        box.addView(Fx.Star.three(this, stars, px(46)), rowLp());
        TextView t = label(why + (stars < 3 ? "\nİpucu almadan ve yanılmadan çözersen üç yıldız." : before == 3 ? "" : "\nİpucusuz, ilk denemede!"), 15, 0xE6FFFFFF);
        t.setPadding(0, px(8), 0, 0);
        box.addView(t);
        for (Records.Achievement a : fresh) box.addView(label("Yeni başarım: " + a.title + " · " + a.detail, 14, 0xFFF4C872), rowLp());
        final Puzzle to = next;
        if (to != null) overlay(box, 480, "Sıradaki", () -> playPuzzle(to), "Bulmacalar", this::showPuzzles);
        else overlay(box, 480, "Bulmacalar", this::showPuzzles, "Yeniden", () -> playPuzzle(puzzle), false);
    }

    // ------------------------------------------------------------------ the hand once more

    private FrameLayout replay;
    private Runnable replayTick;
    /** The replay was opened by the coach: back goes to it. */
    private boolean coached;

    /** The finished hand from the first tile to the last, all four hands open; with the coach's mistakes, from one of them on. */
    private void showReplay() { showReplay(null, null); }

    private void showReplay(Summary coached, Coach.Mistake from) {
        if (game == null || game.tape().size() < 2) return;
        dropReplay();
        final List<Game.Frame> tape = new ArrayList<>(game.tape());
        final FrameLayout root = new FrameLayout(this);
        root.setClickable(true);
        root.addView(new MenuArt.Backdrop(this, prefs.theme()), match());
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(px(24), px(10), px(24), px(10));
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        final List<Coach.Mistake> told = new ArrayList<>();
        if (coached != null) for (Coach.Mistake m : coached.coach.mistakes) if (m.frame >= 0 && m.frame < tape.size()) told.add(m);
        head.addView(press("‹  Geri", false, () -> { dropReplay(); if (coached != null) showSummary(); }), new LinearLayout.LayoutParams(px(96), px(38)));
        final TextView say = title("", 17, 0xFFFFFFFF);
        head.addView(say, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        final TextView count = label("", 13, 0xB3FFFFFF);
        head.addView(count, new LinearLayout.LayoutParams(px(96), ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(head);
        final TextView tip = label("", 13, 0xFFFFFFFF);
        final List<TextView> marks = new ArrayList<>();
        final IntConsumer[] jump = {null};
        if (!told.isEmpty()) {
            LinearLayout strip = new LinearLayout(this);
            strip.setGravity(Gravity.CENTER_VERTICAL);
            strip.setPadding(0, px(6), 0, 0);
            for (int i = 0; i < told.size(); i++) {
                final int frame = told.get(i).frame;
                TextView b = title(Integer.toString(i + 1), 15, 0xFFFFFFFF);
                b.setContentDescription((i + 1) + ". hata");
                b.setOnClickListener(x -> { sounds.click(); jump[0].accept(frame); });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px(40), px(36));
                lp.setMargins(0, 0, px(6), 0);
                strip.addView(b, lp);
                marks.add(b);
            }
            tip.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            tip.setPadding(px(8), 0, 0, 0);
            tip.setMaxLines(2);
            strip.addView(tip, new LinearLayout.LayoutParams(0, px(36), 1));
            page.addView(strip);
        }
        final ReplayView v = new ReplayView(this, game, tape, prefs.avatar());
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
        vp.setMargins(0, px(8), 0, px(8));
        page.addView(v, vp);
        LinearLayout foot = new LinearLayout(this);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        final SeekBar bar = new SeekBar(this);
        final TextView[] run = {null};
        final IntConsumer go = i -> {
            int k = Math.max(0, Math.min(tape.size() - 1, i));
            v.show(k);
            bar.setProgress(k);
            say.setText(v.caption());
            count.setText((k + 1) + " / " + tape.size());
            Coach.Mistake here = null;
            for (int m = 0; m < told.size(); m++) {
                boolean on = told.get(m).frame == k && here == null;
                if (on) here = told.get(m);
                marks.get(m).setBackground(surface(on ? 0xFFD9534A : 0x40D9534A, on ? 0xFFD9534A : 0x40D9534A, 10, 0));
            }
            tip.setText(here == null ? "Koçun söylediği anlar" : here.title + ": " + here.why);
            tip.setTextColor(here == null ? 0x80FFFFFF : 0xFFFFFFFF);
            v.point(here == null ? null : here.did, here == null ? null : here.better);
        };
        final Runnable stop = () -> { if (replayTick != null) ui.removeCallbacks(replayTick); replayTick = null; run[0].setText(Look.key("Oynat")); };
        final Runnable start = () -> {
            if (v.at() == tape.size() - 1) go.accept(0);
            run[0].setText(Look.key("Durdur"));
            replayTick = new Runnable() {
                @Override public void run() {
                    if (replay != root || replayTick != this) return;
                    go.accept(v.at() + 1);
                    boolean read = false;
                    for (Coach.Mistake m : told) if (m.frame == v.at()) read = true;
                    if (v.at() >= tape.size() - 1) stop.run(); else ui.postDelayed(this, read ? 4000 : 1000);
                }
            };
            ui.postDelayed(replayTick, 700);
        };
        LinearLayout.LayoutParams small = new LinearLayout.LayoutParams(px(52), px(40)), big = new LinearLayout.LayoutParams(px(104), px(40));
        big.setMargins(px(6), 0, px(6), 0);
        View back = press("‹", false, () -> { stop.run(); go.accept(v.at() - 1); }), fwd = press("›", false, () -> { stop.run(); go.accept(v.at() + 1); });
        back.setContentDescription("Önceki hamle");
        fwd.setContentDescription("Sonraki hamle");
        run[0] = (TextView) press("Oynat", true, () -> { if (replayTick != null) stop.run(); else start.run(); });
        foot.addView(back, small);
        foot.addView(run[0], big);
        foot.addView(fwd, small);
        bar.setMax(tape.size() - 1);
        bar.setContentDescription("Hamleler");
        bar.setProgressTintList(ColorStateList.valueOf(0xFFF4C872));
        bar.setThumbTintList(ColorStateList.valueOf(0xFFF4C872));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int i, boolean user) { if (user) go.accept(i); }
            @Override public void onStartTrackingTouch(SeekBar s) { stop.run(); }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        foot.addView(bar, new LinearLayout.LayoutParams(0, px(40), 1));
        page.addView(foot);
        root.addView(page, match());
        replay = root;
        this.coached = coached != null;
        over.addView(root, match());
        fadeIn(root);
        jump[0] = i -> { stop.run(); go.accept(i); };
        go.accept(from == null ? 0 : from.frame);
        if (from == null) start.run();
    }

    private void dropReplay() {
        coached = false;
        if (replayTick != null) ui.removeCallbacks(replayTick);
        replayTick = null;
        if (replay != null) over.removeView(replay);
        replay = null;
    }

    // ------------------------------------------------------------------ tournament

    private void showCup() {
        leaveGame();
        look(0);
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
        openPage("Turnuva", back, all, cupPages(0));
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

    /** All three live behind one key of the menu, which opens the one looked at last. */
    private View cupPages(int now) {
        return segments(new String[]{"Turnuva", "Lig", "Sefer"}, now, i -> { if (i != now) { if (i == 0) showCup(); else if (i == 1) showLeague(); else showTrip(); } });
    }

    private void look(int page) {
        if (cupPage == page) return;
        cupPage = page;
        if (!demo) prefs.cupPage(page);
    }

    // ------------------------------------------------------------------ league

    /** On a new Monday the old league is over; a game left unfinished went with it. */
    private void rollLeague() {
        if (demo || !league.roll(LocalDate.now())) return;
        prefs.league(league.save(), null);
        League.Past p = league.last();
        if (p != null && p.place == 1) records.reach("league_first", 1);
        records.reach("league_tier", league.tier());
    }

    private void showLeague() {
        leaveGame();
        rollLeague();
        look(1);
        if (!demo && prefs.league() == null) prefs.league(league.save(), null); // the same rivals the next time
        boolean narrow = getResources().getConfiguration().screenWidthDp < 760;
        LinearLayout cols = new LinearLayout(this);
        cols.setPadding(0, px(12), 0, px(14));
        LinearLayout left = column(cols), right = column(cols);
        ((LinearLayout.LayoutParams) left.getLayoutParams()).weight = narrow ? 1.1f : 1.3f;
        left.addView(new Fx.Standings(this, league, prefs.name(), prefs.avatar()), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(308)));
        boolean up = league.tier() < League.NAMES.length - 1, down = league.tier() > 0;
        TextView foot = label((up ? "İlk " + League.MOVE + " yükselir" : "") + (up && down ? " · " : "") + (down ? "son " + League.MOVE + " düşer" : ""), 13, 0xB3FFFFFF);
        foot.setPadding(0, px(4), 0, 0);
        left.addView(foot, fill());

        LinearLayout c = section(right, league.name().toUpperCase(TR));
        ((LinearLayout.LayoutParams) c.getLayoutParams()).topMargin = 0;
        int days = (int) (league.monday().toEpochDay() + 7 - LocalDate.now().toEpochDay()), place = league.place(), move = league.move(place);
        String until = days <= 1 ? "Lig bu gece bitiyor" : "Pazar gecesine " + (days - 1) + " gün var";
        if (league.left() == 0) {
            TextView t = title(place + ". bitirdin" + (move > 0 ? ", yükseliyorsun!" : move < 0 ? ", düşüyorsun" : ""), 19, move > 0 ? 0xFF8FE3B0 : move < 0 ? 0xFFFFA59E : 0xFFF4C872);
            t.setGravity(Gravity.START);
            t.setPadding(0, px(8), 0, px(4));
            c.addView(t);
            line(c, "Haftanın " + League.ROUNDS + " maçını da oynadın. Pazartesi " + (move > 0 ? League.NAMES[league.tier() + 1] + "'nde" : move < 0 ? League.NAMES[league.tier() - 1] + "'nde" : "aynı ligde") + " yeni rakiplerle başlarsın.", 14, 0xE6FFFFFF);
        } else {
            boolean going = !demo && prefs.leagueSave() != null;
            TextView t = title((league.played() + 1) + ". maç / " + League.ROUNDS, 19, 0xFFF4C872);
            t.setGravity(Gravity.START);
            t.setPadding(0, px(8), 0, 0);
            c.addView(t);
            line(c, until, 13, 0xCCFFFFFF);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(narrow ? 46 : 34));
            lp.setMargins(0, px(9), 0, px(9));
            c.addView(new Fx.Faces(this, league.rivals(), false), lp);
            String hard = new String[]{"Kolay", "Orta", "Zor"}[league.level()];
            if (!going) {
                TextView rules = label("", 13, 0xFFF4C872);
                IntConsumer say = i -> rules.setText(i == 0 ? "101 · " + (league.doubling() ? "katlamalı · " : "") + League.HANDS + " el · " + hard : "Klasik · " + League.START + " puan · " + hard);
                c.addView(segments(new String[]{"101", "Klasik"}, prefs.leagueClassic() ? 1 : 0, i -> { prefs.leagueClassic(i == 1); say.accept(i); }));
                say.accept(prefs.leagueClassic() ? 1 : 0);
                rules.setGravity(Gravity.START);
                rules.setPadding(0, px(6), 0, 0);
                c.addView(rules);
            }
            LinearLayout keys = new LinearLayout(this);
            keys.setPadding(0, px(10), 0, 0);
            keys.addView(press(going ? "Maça devam et" : "Masaya otur", true, this::playLeague), growLp());
            c.addView(keys);
        }
        if (league.last() != null) {
            LinearLayout p = section(right, "GEÇEN LİG");
            line(p, league.last().text(), 14, 0xE6FFFFFF);
        }
        TextView how = label("Masadaki yerine göre 5, 3, 1 ya da 0 puan. Öbür masalar da aynı anda oynanır. Oynamadığın maçlar puan getirmez; hiç oynamadığın hafta ligin değişmez.", 12, 0x99FFFFFF);
        how.setGravity(Gravity.START);
        how.setPadding(px(6), px(8), px(6), 0);
        right.addView(how, fill());
        openPage("Lig", new MenuArt.Backdrop(this, prefs.theme()), cols, cupPages(1));
        if (league.left() == 0 && place == 1) ((FrameLayout) stage.getChildAt(stage.getChildCount() - 1)).addView(new Fx.Confetti(this, 150), match());
    }

    /** A line of text at the left edge. */
    private void line(LinearLayout parent, String s, float size, int color) {
        TextView t = label(s, size, color);
        t.setGravity(Gravity.START);
        t.setPadding(0, px(4), 0, 0);
        parent.addView(t);
    }

    private void playLeague() {
        long seed = System.nanoTime();
        Game g = null;
        String saved = demo ? null : prefs.leagueSave();
        if (saved != null) try { g = Game.load(saved, seed); } catch (IllegalArgumentException e) { /* the table starts again */ }
        if (g == null) g = league.game(prefs.leagueClassic() ? Game.Mode.CLASSIC : Game.Mode.YUZBIR, prefs.name(), seed);
        play(g, Kind.LEAGUE, league.level(), seed, league.name());
        gameView.goal = league.name() + " · " + (league.played() + 1) + ". maç / " + League.ROUNDS;
    }

    // ------------------------------------------------------------------ Sefer

    /** Where to go on: the unfinished game, else the first town not passed yet, else the last one played. */
    private int nextStop() {
        if (!demo && prefs.tripSave() != null) return trip.at;
        return trip.done() == Trip.STOPS.length ? trip.at : trip.open() - 1;
    }

    private void showTrip() { showTrip(nextStop() / Trip.ROAD); }

    /** road: 0 to Kars, 1 the way back. */
    private void showTrip(int road) {
        leaveGame();
        look(2);
        boolean narrow = getResources().getConfiguration().screenWidthDp < 760;
        LinearLayout cols = new LinearLayout(this);
        cols.setPadding(0, 0, 0, px(12));
        LinearLayout left = column(cols), right = column(cols);
        ((LinearLayout.LayoutParams) left.getLayoutParams()).weight = narrow ? 1.4f : 1.72f;
        int first = nextStop() / Trip.ROAD == road ? nextStop() : road * Trip.ROAD;
        left.addView(new Fx.Road(this, trip, road, first, i -> { sounds.select(); showStop(right, i); }), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(286)));
        LinearLayout under = new LinearLayout(this);
        under.setGravity(Gravity.CENTER_VERTICAL);
        under.addView(segments(new String[]{"Gidiş", "Dönüş"}, road, i -> { if (i != road) showTrip(i); }), new LinearLayout.LayoutParams(px(narrow ? 160 : 200), ViewGroup.LayoutParams.WRAP_CONTENT));
        under.addView(label(trip.stars(road, 7) + " / " + Trip.ROAD * 3 + (narrow ? " yıldız\n" : " yıldız · ") + trip.done(road) + " / " + Trip.ROAD + " durak", 14, 0xE6FFFFFF), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        left.addView(under, fill());
        showStop(right, first);
        openPage("Sefer", new MenuArt.Backdrop(this, prefs.theme()), cols, cupPages(2));
        if (trip.at % Trip.ROAD == Trip.ROAD - 1 && (trip.fresh & 1) != 0) {
            ((FrameLayout) stage.getChildAt(stage.getChildCount() - 1)).addView(new Fx.Confetti(this, 150), match());
            trip.fresh = 0;
        }
    }

    /** The card of a town: rules, who sits there, and what the stars are for. */
    private void showStop(LinearLayout parent, int i) {
        parent.removeAllViews();
        Trip.Stop s = Trip.STOPS[i];
        LinearLayout c = section(parent, (i % Trip.ROAD + 1) + ". " + s.town.toUpperCase(TR));
        TextView about = label(s.about, 14, 0xFFFFFFFF), rules = label(s.rules(), 13, 0xFFF4C872);
        about.setGravity(Gravity.START);
        about.setPadding(0, px(6), 0, px(3));
        rules.setGravity(Gravity.START);
        c.addView(about);
        c.addView(rules);
        if (s.twist() != null) line(c, s.twist(), 13, 0xFFFFB38A);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(getResources().getConfiguration().screenWidthDp < 760 ? 46 : 34));
        lp.setMargins(0, px(9), 0, px(5));
        c.addView(new Fx.Faces(this, s.rivals, s.partners), lp);
        for (int k = 0; k < 3; k++) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(new Fx.Star(this, trip.has(i, k)), new LinearLayout.LayoutParams(px(19), px(19)));
            TextView t = label(s.goals[k].text(s) + (k == 0 && !trip.passed(i) ? " (yolu açar)" : ""), 14, 0xF2FFFFFF);
            t.setGravity(Gravity.START);
            t.setPadding(px(9), px(2), 0, px(2));
            row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            c.addView(row, fill());
        }
        LinearLayout keys = new LinearLayout(this);
        keys.setPadding(0, px(10), 0, 0);
        boolean going = !demo && prefs.tripSave() != null;
        if (i >= trip.open()) keys.addView(label(i >= Trip.ROAD && !trip.passed(Trip.ROAD - 1) ? "Dönüş yolu Kars'ı geçince açılır" : "Buraya gelmek için önceki durağı geç", 13, 0xB3FFFFFF), growLp());
        else if (going && trip.at == i) keys.addView(press("Maça devam et", true, () -> playTrip(i)), growLp());
        else keys.addView(press(trip.passed(i) ? "Yeniden oyna" : "Masaya otur", true, () -> {
            if (going) confirm(Trip.STOPS[trip.at].town + " durağındaki yarım maç silinsin mi?", "Masaya otur", () -> { prefs.trip(trip.save(), null); playTrip(i); });
            else playTrip(i);
        }), growLp());
        c.addView(keys);
    }

    private void playTrip(int i) {
        long seed = System.nanoTime();
        Game g = null;
        String saved = demo ? null : prefs.tripSave();
        if (saved != null) try { g = Game.load(saved, seed); } catch (IllegalArgumentException e) { /* the table starts again */ }
        if (g == null) g = trip.start(i, prefs.name(), seed);
        Trip.Stop s = Trip.STOPS[trip.at];
        play(g, Kind.TRIP, s.level, seed, s.town);
        gameView.at(s);
        gameView.goal = s.town + " · yolu açan hedef: " + s.goals[0].text(s);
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

    /** Keçe's settings: a slanted panel over the player's own table. */
    private void showKeceSettings() {
        KeceSettings s = new KeceSettings(this, sounds, prefs.theme(), prefs.rack(), prefs.name(), prefs.avatar(), prefs.bigTiles(), prefs.okeyDown(), this::showMenu);

        KeceSettings.Page you = s.page("Oyuncu", Marks.PERSON, null, Look.RED);
        you.name(n -> { prefs.name(n); s.name(prefs.name()); });
        you.faces(prefs::avatar);
        you.levels("Rakiplerin seviyesi", new String[]{"Kolay", "Orta", "Zor"}, prefs.level(), prefs::level);

        KeceSettings.Page play = s.page("Oyun", 0, "101", 0xFF1C5DB3);
        play.levels("101 kaç el sürsün", new String[]{"1", "3", "5", "7", "9"}, indexOf(HANDS, prefs.hands101()), i -> prefs.hands101(HANDS[i]));
        play.levels("Klasik başlangıç puanı", new String[]{"10", "20", "30"}, indexOf(POINTS, prefs.startPoints()), i -> prefs.startPoints(POINTS[i]));
        play.levels("Hamle süresi", new String[]{"Sınırsız", "15 sn", "30 sn", "60 sn"}, indexOf(SECONDS, prefs.turnSeconds()), i -> prefs.turnSeconds(SECONDS[i]));
        play.levels("Oyun hızı", SPEEDS, prefs.speed(), prefs::speed);
        play.toggle("Katlamalı 101", "Her açış bir öncekini geçmeli", prefs.doubling(), prefs::doubling);
        play.toggle("Okeyi kaptırana ceza", "Koyduğun okeyi rakip alırsa 101 yazar\nYeni oyunda geçerli", prefs.okeyPenalty(), prefs::okeyPenalty);

        KeceSettings.Page look = s.page("Görünüm", Marks.BRUSH, null, 0xFFD98200);
        Runnable tiles = () -> s.tiles(prefs.tiles(), prefs.bigTiles(), prefs.okeyDown());
        look.open("Tema", themeKey(), this::pickTheme);
        look.toggle("Her gün başka tema", "Kendiliğinden değişir", prefs.daySkin(), this::everyDay);
        look.levels("Masa rengi", Themes.NAMES, prefs.theme(), i -> { prefs.theme(i); s.theme(i); });
        look.levels("Istaka", Themes.RACKS, prefs.rack(), i -> { prefs.rack(i); s.rack(i); });
        look.levels("Taşlar", Themes.TILES, prefs.tiles(), i -> { prefs.tiles(i); TileArt.style = i; tiles.run(); });
        look.toggle("Büyük rakamlar", "Uzaktan daha kolay okunur", prefs.bigTiles(), on -> { prefs.bigTiles(on); tiles.run(); });
        look.toggle("Okeyi ters tut", "Istakandaki okey yüzü kapalı durur", prefs.okeyDown(), on -> { prefs.okeyDown(on); tiles.run(); });

        KeceSettings.Page more = s.page("Ses", Marks.NOTE, null, 0xFF1F7A45);
        List<KeceSettings.Levels> loud = new ArrayList<>();
        Runnable faint = () -> { for (KeceSettings.Levels l : loud) l.faint(!prefs.sound()); };
        more.toggle("Ses", null, prefs.sound(), on -> { soundOn(on); faint.run(); });
        loud.add(more.levels("Kahvehane uğultusu", LOUDNESS, prefs.murmur(), i -> { prefs.murmur(i); ambient(); }));
        loud.add(more.levels("Müzik", LOUDNESS, prefs.music(), i -> { prefs.music(i); ambient(); }));
        loud.add(more.levels("Oyunu kazanınca", Sounds.tunes(), prefs.winTune(), i -> {
            prefs.winTune(i);
            sounds.tune = i;
            sounds.game(true, 0);
        }));
        more.pair("Titreşim", prefs.haptics(), prefs::haptics, "Rakipler konuşsun", prefs.chatter(), prefs::chatter);
        more.toggle("Otomatik güncelleme", "Yeni sürümü kendisi indirir ve kurar", prefs.autoUpdate(), prefs::autoUpdate);
        faint.run();

        s.start(settingsTab);
        inSettings = true;
        setBackHandler(true);
        go(s);
        keceSettings = s;
    }

    private static final int[] HANDS = {1, 3, 5, 7, 9}, POINTS = {10, 20, 30}, SECONDS = {0, 15, 30, 60};

    private static String themeKey() { return Skin.ABOUT[Look.skin][0] + " · Tema seç"; }

    private void pickTheme() {
        settingsTab = 2;
        showThemes(true, true);
    }

    private void changeSkin(int i) {
        prefs.daySkin(false);
        prefs.skin(i);
        newSkin();
    }

    /** Another theme every day; without it the chosen one comes back. */
    private void everyDay(boolean on) {
        prefs.daySkin(on);
        if (Look.skin != prefs.skinNow()) newSkin();
    }

    private void newSkin() {
        Look.use(prefs.skinNow());
        voices();
        settingsTab = 2;
        showSettings();
    }

    private static final String[] SPEEDS = {"Yavaş", "Normal", "Hızlı"};

    /** A page of its own; every change is kept at once. */
    private void showSettings() {
        keceSettings = null;
        picking = false;
        if (Look.skin == Skin.KECE) { showKeceSettings(); return; }
        final Skin s = skin();
        Skin.Tab you = new Skin.Tab("Oyuncu", "person"), play = new Skin.Tab("Oyun", "cards"), look = new Skin.Tab("Görünüm", "brush"), more = new Skin.Tab("Ses", "note");
        you.rows.add(new Skin.Row(Skin.Row.NAME, "Adın", null, null, () -> 0, v -> askName(s)));
        you.rows.add(levelRow("Simge", AvatarArt.GROUPS, () -> s.group, i -> s.group = i));
        you.rows.add(new Skin.Row(Skin.Row.FACE, "Avatarın", null, null, prefs::avatar, v -> { prefs.avatar(v); s.avatar = v; }));
        you.rows.add(levelRow("Rakiplerin seviyesi", new String[]{"Kolay", "Orta", "Zor"}, prefs::level, prefs::level));
        you.rows.add(toggleRow("Rakipler konuşsun", "Arada laf atarlar", prefs::chatter, prefs::chatter));

        play.rows.add(levelRow("101 kaç el sürsün", new String[]{"1", "3", "5", "7", "9"}, () -> indexOf(HANDS, prefs.hands101()), i -> prefs.hands101(HANDS[i])));
        play.rows.add(levelRow("Klasik başlangıç puanı", new String[]{"10", "20", "30"}, () -> indexOf(POINTS, prefs.startPoints()), i -> prefs.startPoints(POINTS[i])));
        play.rows.add(levelRow("Hamle süresi", new String[]{"Sınırsız", "15 sn", "30 sn", "60 sn"}, () -> indexOf(SECONDS, prefs.turnSeconds()), i -> prefs.turnSeconds(SECONDS[i])));
        play.rows.add(levelRow("Oyun hızı", SPEEDS, prefs::speed, prefs::speed));
        play.rows.add(toggleRow("Katlamalı 101", "Her açış bir öncekini geçmeli", prefs::doubling, prefs::doubling));
        play.rows.add(toggleRow("Okeyi kaptırana ceza", "Rakip okeyini alırsa 101 yazar", prefs::okeyPenalty, prefs::okeyPenalty));

        look.rows.add(new Skin.Row(Skin.Row.NAME, "Tema", themeKey(), null, () -> 0, v -> pickTheme()));
        look.rows.add(toggleRow("Her gün başka tema", "Kendiliğinden değişir", prefs::daySkin, this::everyDay));
        if (Look.skin == Skin.KAHVE) {
            look.rows.add(levelRow("Masa rengi", Themes.NAMES, prefs::theme, prefs::theme));
            look.rows.add(levelRow("Istaka", Themes.RACKS, prefs::rack, prefs::rack));
        }
        look.rows.add(levelRow("Taşlar", Themes.TILES, prefs::tiles, i -> { prefs.tiles(i); TileArt.style = i; s.drop(); }));
        look.rows.add(toggleRow("Büyük rakamlar", "Uzaktan kolay okunur", prefs::bigTiles, on -> { prefs.bigTiles(on); s.art.big = on; s.drop(); }));
        look.rows.add(toggleRow("Okeyi ters tut", "Istakada yüzü kapalı durur", prefs::okeyDown, prefs::okeyDown));

        more.rows.addAll(soundRows(Look.skin));
        Skin.Row tune = levelRow("Oyunu kazanınca", Sounds.tunes(), prefs::winTune, i -> { prefs.winTune(i); sounds.tune = i; sounds.game(true, 0); });
        tune.faint = () -> !prefs.sound();
        more.rows.add(tune);
        more.rows.add(toggleRow("Titreşim", null, prefs::haptics, prefs::haptics));
        more.rows.add(toggleRow("Otomatik güncelleme", "Yenisini kendisi kurar", prefs::autoUpdate, prefs::autoUpdate));

        s.tabs = java.util.Arrays.asList(you, play, look, more);
        s.tab = settingsTab;
        s.onBack = this::showMenu;
        inSettings = true;
        setBackHandler(true);
        go(new SkinView(this, s, SkinView.Show.SETTINGS, sounds, null));
    }

    private void askName(Skin s) {
        EditText name = new EditText(this);
        name.setText(prefs.name());
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(16)});
        name.setTextColor(Color.WHITE);
        name.setTextSize(18);
        name.setSingleLine(true);
        name.setSelectAllOnFocus(true);
        name.setContentDescription("Adın");
        name.setPadding(px(14), px(9), px(14), px(9));
        name.setBackground(surface(0x33000000, 0x33000000, 12, 0x40FFFFFF));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(caption("Adın"));
        box.addView(name, fill());
        overlay(box, 420, "Tamam", () -> { prefs.name(name.getText().toString()); s.name[0] = prefs.name(); }, "Vazgeç", () -> { }, true);
        name.requestFocus();
    }

    /** A page over the felt with a way back to the menu. */
    private void openPage(String name, MenuArt.Backdrop back, View content) { openPage(name, back, content, null); }

    /** extra: stands at the right end of the headline. */
    private void openPage(String name, MenuArt.Backdrop back, View content, View extra) {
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
        TextView t = Look.slanted ? heading(name) : title(name, 22, 0xFFFFFFFF);
        if (Look.slanted) t.setTextSize(31);
        t.setPadding(px(18), 0, px(8), 0);
        head.addView(t);
        if (extra != null) {
            boolean wide = extra instanceof ViewGroup && ((ViewGroup) extra).getChildCount() > 2;
            if (wide && getResources().getConfiguration().screenWidthDp < 700) head.addView(extra, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            else {
                head.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
                head.addView(extra, new LinearLayout.LayoutParams(px(wide ? 350 : 250), ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        }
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
        if (Look.slanted) {
            c.setBackground(new Look.Slab(Look.ink(0xE0), Look.ink(0xF0), px(14), 0, 0, 0, 0));
            c.setPadding(px(26), px(14), px(26), px(18));
        }
        TextView t = title(name, 12, Look.slanted ? Look.key()[2] : 0xFFE8B04B);
        t.setGravity(Gravity.START);
        t.setLetterSpacing(Look.slanted ? 0.03f : 0.12f);
        if (Look.slanted) { // a gold label stuck on at an angle
            t.setTextSize(15);
            t.setBackground(new Look.Slab(Look.key()[0], Look.key()[1], px(6), Look.key()[3], px(3), 0, 0));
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
        if (!Look.slanted) {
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
            if (Look.slanted) {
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
        if (Look.slanted) {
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
            + "• Sefer (Turnuva sayfasında): Edirne'den Kars'a 12 durak. Her durağın kuralı, rakipleri ve üç yıldızı başka; ilk yıldızın hedefini tutturunca yol açılır. Kaçırdığın yıldızlar için durağı yeniden oynayabilirsin. Kars'ı geçince Çanakkale'ye 12 duraklık dönüş yolu açılır: kimi masada en az 121 ile açılır, kimi masada süre işler, kimi masada ipucu yoktur.\n"
                + "• Lig (Turnuva sayfasında): her hafta 12 oyuncu, 7 maç. Maçlarını pazar gecesine kadar istediğin zaman oynarsın; masada birinci 5, ikinci 3, üçüncü 1 puan alır. Pazartesi ilk 3 bir üst lige çıkar, son 3 düşer. Dört lig var: Mahalle, İlçe, Türkiye, Ustalar.\n"
            + "• Görevler (Günün Eli sayfasında): her gün üç küçük görev. Puanlar seviyeni yükseltir; oynadığın her el de biraz puan getirir.\n"
            + "• Yedek (İstatistik sayfasının altında): bütün ilerlemeni bir dosyaya kaydeder ya da dosyadan geri yükler.\n"
            + "• Rakiplerin huyu isimlerine bağlıdır ve hiç değişmez: kimi çifte gider, kimi okeyini saklar, kimi açmak için acele etmez. Oyunda bir rakibe dokununca huyu yazar.\n"
            + "• Koç: el bitince en önemli üç hatanı, doğrusuyla birlikte gösterir. Göster tuşu seni o ana götürür.\n\n"
            + "KISAYOLLAR\n"
            + "• Seri Diz perleri, Çift Diz çiftleri yan yana dizer. Taşları ıstakada sürükleyerek de dizebilirsin.\n"
            + "• Okeye iki kez dokunmak ya da Okeyi Çevir düğmesi onu ters çevirir; okey sürükleyerek atılır.\n"
            + "• Yeşil çerçeveli, oklu taşlar işlektir: yerdeki bir pere eklenebilir. Altın çerçeveli taşla yerdeki okey alınır.\n"
            + "• Bir taşa iki kez dokunmak onu atar. Desteye ya da soldaki taşa dokunmak çeker.\n"
            + "• Ayarlardan hamle süresi seçersen, süre dolunca taş senin yerine çekilip atılır (yalnız masa ekrandayken sayar).\n"
            + "• Geri Al son hamleni geri alır: açtığın, işlediğin ya da attığın taş yerine döner. Attığın taşı sıradaki oyuncu taş çekene kadar alabilirsin. Desteden çektiğin taş geri konmaz.\n"
            + "• Göstergeye ya da okeye dokununca çıkan taşların tablosu açılır: her taştan kaç tane göründüğünü ve kaçının sende olduğunu gösterir.\n"
            + "• Rakiplerin hızı ayarlardaki Oyun hızı ile değişir: yavaş, normal, hızlı.\n"
            + "• İpucu ne yapman gerektiğini söyler; atılacak taşı da seçer.\n"
            + "• Oyundan çıkınca oyun kaydedilir; menüde Devam Et ile kaldığın yerden sürer.";

    private void showStats() {
        LinearLayout all = new LinearLayout(this);
        all.setOrientation(LinearLayout.VERTICAL);
        all.setPadding(0, 0, 0, px(20));

        boolean narrow = getResources().getConfiguration().screenWidthDp < 700;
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
            if (narrow) { // no room beside the ring
                row.setOrientation(LinearLayout.VERTICAL);
                t.setGravity(Gravity.CENTER);
                t.setPadding(0, px(6), 0, 0);
                row.addView(t, fill());
            } else {
                t.setPadding(px(12), 0, 0, 0);
                row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            }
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

        List<String> met = new ArrayList<>(Rivals.names());
        met.removeIf(n -> records.get("vs_" + n) == 0);
        met.sort((x, y) -> records.get("vs_" + y) - records.get("vs_" + x));
        if (!met.isEmpty()) {
            LinearLayout r = section(all, "RAKİPLERİN");
            for (int i = 0; i < met.size() || i % 3 != 0; i++) {
                if (i % 3 == 0) { line = new LinearLayout(this); r.addView(line, rowLp()); }
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
                if (i >= met.size()) { line.addView(new View(this), lp); continue; }
                String n = met.get(i);
                int played = records.get("vs_" + n), beat = records.get("beat_" + n);
                LinearLayout c = new LinearLayout(this);
                c.setGravity(Gravity.CENTER_VERTICAL);
                c.setPadding(0, px(5), px(12), px(5));
                c.addView(new Fx.Rival(this, n), new LinearLayout.LayoutParams(px(48), px(48)));
                LinearLayout texts = new LinearLayout(this);
                texts.setOrientation(LinearLayout.VERTICAL);
                texts.setPadding(px(8), 0, 0, 0);
                TextView who = title(n + "  " + beat + " – " + (played - beat), 15, beat * 2 > played ? 0xFF8FE3B0 : 0xFFFFFFFF);
                who.setGravity(Gravity.START);
                who.setContentDescription(n + ": " + played + " oyunun " + beat + " tanesinde önündesin");
                texts.addView(who);
                TextView how = label(Rivals.styleOf(n).about, 12, 0x99FFFFFF);
                how.setGravity(Gravity.START);
                texts.addView(how);
                texts.addView(new Fx.Bar(this, beat / (float) played, 0xFF3FB27F), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(5)));
                c.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
                line.addView(c, lp);
            }
            TextView foot = label("Oyunu rakibinin önünde bitirdiklerin – arkasında bitirdiklerin", 12, 0x80FFFFFF);
            foot.setPadding(0, px(8), 0, 0);
            r.addView(foot);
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
        LinearLayout safe = section(all, "YEDEK");
        TextView about = label("Ayarların, istatistiklerin, başarımların, ligin, Sefer yıldızların ve yarım oyunların tek bir dosyada. Telefon değiştirince ya da uygulamayı silince geri yükleyebilirsin.", 13, 0xCCFFFFFF);
        about.setGravity(Gravity.START);
        about.setPadding(0, px(8), 0, px(12));
        safe.addView(about);
        LinearLayout keys = new LinearLayout(this);
        keys.addView(press("Yedekten yükle", false, () -> pickFile(LOAD)), growLp());
        keys.addView(press("Dosyaya kaydet", true, () -> pickFile(STORE)), growLp());
        safe.addView(keys);
        View week = press("Haftanın özeti", true, () -> showWeek(false));
        week.setMinimumHeight(px(40));
        openPage(narrow ? "İstatistik" : "İstatistik ve başarımlar", new MenuArt.Backdrop(this, prefs.theme()), all, week);
    }

    // ------------------------------------------------------------------ backup

    private static final int STORE = 1, LOAD = 2;

    /** Android's own file window: the app needs no permission for it. */
    @SuppressWarnings("deprecation")
    private void pickFile(int what) {
        Intent i = new Intent(what == STORE ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE);
        if (what == STORE) i.setType("text/plain").putExtra(Intent.EXTRA_TITLE, "okey-yedek-" + LocalDate.now() + ".txt");
        else i.setType("*/*"); // some file managers forget the kind of a file
        try {
            startActivityForResult(i, what);
        } catch (android.content.ActivityNotFoundException e) {
            toast("Bu telefonda dosya seçici bulunamadı.");
        }
    }

    @SuppressWarnings("deprecation")
    @Override protected void onActivityResult(int what, int result, Intent data) {
        super.onActivityResult(what, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        if (what == STORE) {
            try (java.io.OutputStream o = getContentResolver().openOutputStream(data.getData(), "wt")) {
                o.write(prefs.backup().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                o.flush();
            } catch (Exception e) {
                toast("Yedek yazılamadı. Başka bir yer dene.");
                return;
            }
            toast("Yedek kaydedildi.");
        } else if (what == LOAD) {
            java.util.Map<String, Object> m;
            try (java.io.InputStream in = getContentResolver().openInputStream(data.getData())) {
                java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
                byte[] part = new byte[8192];
                for (int n; (n = in.read(part)) > 0; ) {
                    b.write(part, 0, n);
                    if (b.size() > 4_000_000) throw new IllegalArgumentException("too big");
                }
                m = io.github.toprakesen.okey.game.Backup.read(new String(b.toByteArray(), java.nio.charset.StandardCharsets.UTF_8));
            } catch (Exception e) {
                toast("Bu dosya okey yedeği değil ya da bozulmuş.");
                return;
            }
            Object hands = m.get("stat_hands"), road = m.get("trip");
            int stars = Trip.load(road instanceof String ? (String) road : null).stars();
            confirm("Yedekte " + (hands == null ? 0 : hands) + " oynanmış el ve " + stars + " Sefer yıldızı var. Şu anki her şeyin (" + records.get("hands") + " el, " + trip.stars() + " yıldız) yerine geçsin mi?", "Yükle", () -> {
                if (prefs.restore(m)) recreate(); else toast("Yedek yüklenemedi.");
            });
        }
    }

    // ------------------------------------------------------------------ updates

    private void setFooter(String s) {
        String all = "Sürüm " + Updater.current(this) + " · " + s;
        Runnable tap = () -> { if (downloadedUpdate != null) installUpdate(); else maybeCheckUpdate(true); };
        if (keceMenu != null) keceMenu.foot(all, tap);
        if (menu != null) { menu.skin.foot = all; menu.skin.onFoot = tap; menu.invalidate(); }
    }

    /** Checks GitHub Releases at start, and when the menu is seen again after a while, or when asked; downloads by itself. */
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
