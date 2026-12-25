package io.github.toprakesen.okey;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.Typeface;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import io.github.toprakesen.okey.game.Game;
import io.github.toprakesen.okey.game.Jokers;
import io.github.toprakesen.okey.game.Records;
import io.github.toprakesen.okey.game.Solver;
import io.github.toprakesen.okey.game.Tile;

/** Menu, settings and dialogs; hosts the table (GameView) while a game runs. Checks for updates. */
public final class MainActivity extends Activity implements GameView.Host {
    private static final String[] BOT_NAMES = {"Ayşe", "Mehmet", "Zeynep", "Hasan", "Elif", "Murat", "Fatma", "Emre", "Selin", "Kemal", "Derya", "Burak"};
    private static final long CHECK_EVERY_MS = 3 * 60 * 60 * 1000L;

    private Prefs prefs;
    private Sounds sounds;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private float dp;

    private Game game;
    private GameView gameView;
    private boolean demo, inSettings;
    private Records records;
    private Dialog handDialog;
    /** Earned in the hand that just ended; shown on its result card. */
    private List<Records.Achievement> fresh = new ArrayList<>();
    /** The current page, and above it short messages. */
    private FrameLayout stage, notes;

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
        String demo = getIntent().getStringExtra("demo");
        // test runs keep their own counters and do not touch the real ones
        if (demo != null) records = new Records(demoStore(demo.equals("stats")));
        else records = new Records(new Records.Store() {
            @Override public int get(String key) { return prefs.stat(key); }
            @Override public void set(String key, int value) { prefs.stat(key, value); }
        });
        sounds = new Sounds(this);
        sounds.enabled = prefs.sound();
        FrameLayout all = new FrameLayout(this);
        stage = new FrameLayout(this);
        notes = new FrameLayout(this);
        all.addView(stage, match());
        all.addView(notes, match());
        setContentView(all);
        showMenu();
        immersive(getWindow()); // needs the decor view, which setContentView creates
        if ("stats".equals(demo)) showStats();
        else if (demo != null && demo.endsWith("win")) { this.demo = true; showWonGame(demo.startsWith("101") ? Game.Mode.YUZBIR : Game.Mode.CLASSIC, demo.contains("esli")); }
        else if (demo != null) {
            this.demo = true;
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
            io.github.toprakesen.okey.game.Bot[] b = new io.github.toprakesen.okey.game.Bot[4];
            for (int i = 0; i < 4; i++) b[i] = new io.github.toprakesen.okey.game.Bot(2, n * 4L + i);
            g.startHand();
            for (int i = 0; i < 2000 && g.phase != Game.Phase.GAME_OVER; i++) {
                if (g.phase == Game.Phase.HAND_OVER) g.nextHand();
                else if (g.phase == Game.Phase.DRAW) b[g.turn].draw(g, g.turn);
                else b[g.turn].play(g, g.turn);
            }
            if (g.phase != Game.Phase.GAME_OVER || !g.humanWon() || g.last.winner != 0) continue;
            play(g);
            onHandOver(g.last);
            ui.postDelayed(() -> onHandEnd(g.last), 600);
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
        super.onPause();
    }

    /** Keeps the running game so the menu can offer "Devam Et" (also after Android closed the app). */
    private void saveGame() {
        if (game == null || demo) return;
        if (game.phase == Game.Phase.GAME_OVER) { prefs.clearSave(); return; }
        String summary;
        if (game.classic()) summary = "Klasik · " + game.players[0].total + " puan";
        else summary = (game.partners ? "Eşli 101" : "101") + (game.doubling ? " katlamalı" : "") + " · El " + Math.max(1, game.handNo) + "/" + game.handsTotal;
        prefs.saveGame(game.save(), summary);
    }

    @Override protected void onResume() {
        super.onResume();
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

    private void showMenu() {
        saveGame();
        if (gameView != null) { gameView.stop(); gameView = null; }
        game = null;
        inSettings = false;
        setBackHandler(false);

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
        main.addView(cards, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.65f));

        LinearLayout small = new LinearLayout(this);
        small.setGravity(Gravity.CENTER);
        small.addView(chip("Ayarlar", v -> showSettings()), smallLp());
        small.addView(chip("Kurallar", v -> showRules()), smallLp());
        small.addView(chip("İstatistik", v -> showStats()), smallLp());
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

    private static FrameLayout.LayoutParams match() {
        return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(202), 1);
        lp.setMargins(px(6), px(6), px(6), px(10));
        return lp;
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
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    /** Rounded background with a ripple; stroke 0 = no border. */
    private RippleDrawable surface(int top, int bottom, float radius, int stroke) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        g.setCornerRadius(px(radius));
        if (stroke != 0) g.setStroke(px(1), stroke);
        return new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), g, null);
    }

    private void onTap(View v, View.OnClickListener l) {
        v.setOnClickListener(x -> { sounds.clack(); l.onClick(x); });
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
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER);
        b.setBackground(surface(0xFFF6CF7C, 0xFFD99A33, 29, 0x66FFFFFF));
        b.setElevation(px(5));
        b.addView(title("Devam Et", 18, 0xFF1C1408));
        b.addView(label(prefs.savedSummary(), 12, 0xB31C1408));
        onTap(b, v -> resumeGame());
        return b;
    }

    private View chip(String name, View.OnClickListener l) {
        TextView t = title(name, 15, 0xFFFFFFFF);
        t.setBackground(surface(0x33FFFFFF, 0x1FFFFFFF, 21, 0x40FFFFFF));
        onTap(t, l);
        return t;
    }
    // ------------------------------------------------------------------ game

    /** A new game from the menu; asks first when it would throw away the saved one. */
    private void askNewGame(Game.Mode mode, boolean partners) {
        if (prefs.savedGame() == null) { startGame(mode, partners); return; }
        confirm("Yarım kalan oyun (" + prefs.savedSummary() + ") silinip yeni oyun başlasın mı?", "Yeni oyun", () -> startGame(mode, partners));
    }

    private void startGame(Game.Mode mode, boolean partners) {
        if (!demo) prefs.clearSave();
        List<String> pool = new ArrayList<>(Arrays.asList(BOT_NAMES));
        Collections.shuffle(pool);
        String[] names = {prefs.name(), pool.get(0), pool.get(1), pool.get(2)};
        Game g = new Game(mode, names, prefs.hands101(), prefs.startPoints(), System.nanoTime(), partners, prefs.doubling());
        g.okeyPenalty = prefs.okeyPenalty();
        play(g);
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
        play(g);
    }

    private void play(Game g) {
        game = g;
        sounds.enabled = prefs.sound();
        gameView = new GameView(this, game, prefs.level(), this, prefs, sounds);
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
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF2B3536, 0xFF1D2526});
            g.setCornerRadius(px(20));
            g.setStroke(px(1), 0x26FFFFFF);
            d.getWindow().setBackgroundDrawable(new InsetDrawable(g, px(16)));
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
        String[] items = {"Devam et", "Puan tablosu", "Kurallar", "Yeni oyun", "Ana menüye dön (oyun kaydedilir)"};
        showDialog(dialog().setTitle("Oyun durdu").setItems(items, (d, which) -> {
            switch (which) {
                case 1: onHandEnd(null); break;
                case 2: showRules(); break;
                case 3: confirm("Bu oyun bırakılıp yenisi başlasın mı?", "Yeni oyun", () -> startGame(game.mode, game.partners)); break;
                case 4: showMenu(); break;
                default: break;
            }
        }));
    }

    @Override public void confirm(String message, String yes, Runnable onYes) {
        showDialog(dialog().setMessage(message).setPositiveButton(yes, (d, w) -> onYes.run()).setNegativeButton("Vazgeç", null));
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
        if (handDialog != null && handDialog.isShowing()) handDialog.dismiss();
        final Dialog d = new Dialog(this, R.style.Theme_Okey_Overlay);
        handDialog = d;
        boolean classic = game.classic(), over = r != null && r.gameOver;
        boolean tie = over && game.partners && game.teamTotal(0) == game.teamTotal(1);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        card.setPadding(px(22), px(16), px(22), px(14));
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF2E3A3B, 0xFF1A2122});
        g.setCornerRadius(px(24));
        g.setStroke(px(1), 0x40F4C872);
        card.setBackground(g);
        card.setElevation(px(12));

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
            TextView h = title(head, 20, mine ? 0xFFF4C872 : 0xFFFFFFFF);
            h.setPadding(0, px(6), 0, 0);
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
            TextView t = title("Puan tablosu", 20, 0xFFFFFFFF);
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
        if (!over) box.addView(foot);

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
            if (over) keys.addView(key("Yeni oyun", true, d, () -> startGame(game.mode, game.partners)), keyLp());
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
        if (over && game.humanWon()) sounds.chime();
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
        TextView t = title(name, 15, primary ? 0xFF1C1408 : 0xFFFFFFFF);
        t.setBackground(primary ? surface(0xFFF6CF7C, 0xFFD99A33, 21, 0x66FFFFFF) : surface(0x33FFFFFF, 0x1FFFFFFF, 21, 0x40FFFFFF));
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
        row.setBackground(g);
        if (seat >= 0) {
            String[] names = new String[4];
            for (int i = 0; i < 4; i++) names[i] = game.players[i].name;
            row.addView(new Fx.Portrait(this, names, prefs.avatar(), false, false, seat), new LinearLayout.LayoutParams(px(32), px(game.partners ? 25 : 32)));
        } else row.addView(new View(this), new LinearLayout.LayoutParams(px(4), px(25)));
        TextView n = title(name, 15, me ? 0xFFF4C872 : 0xFFFFFFFF);
        n.setGravity(Gravity.START);
        n.setSingleLine(true);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        n.setPadding(px(10), 0, px(6), 0);
        row.addView(n, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (delta != null) {
            boolean good = game.classic() ? delta > 0 : delta < 0;
            TextView c = title((delta > 0 ? "+" : "") + delta, 13, delta == 0 ? 0x99FFFFFF : good ? 0xFF8FE3B0 : 0xFFFFA598);
            GradientDrawable b = new GradientDrawable();
            b.setColor(delta == 0 ? 0x1AFFFFFF : good ? 0x333FB27F : 0x33D0514A);
            b.setCornerRadius(px(10));
            c.setBackground(b);
            c.setPadding(px(9), px(2), px(9), px(2));
            row.addView(c);
        }
        TextView t = title(Integer.toString(total), 17, me ? 0xFFF4C872 : 0xFFFFFFFF);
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
        if (r.gameOver && !demo) prefs.clearSave();
        fresh = records.record(game, r, prefs.level());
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
                onTap(faces[i], v -> {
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
        more.addView(toggle("Ses", null, prefs.sound(), on -> { prefs.sound(on); sounds.enabled = on; }));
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
        TextView arrow = title("‹  Geri", 15, 0xFFFFFFFF);
        arrow.setBackground(surface(0x33FFFFFF, 0x1FFFFFFF, 20, 0x40FFFFFF));
        onTap(arrow, v -> showMenu());
        head.addView(arrow, new LinearLayout.LayoutParams(px(96), px(40)));
        TextView t = title(name, 22, 0xFFFFFFFF);
        t.setPadding(px(18), 0, 0, 0);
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
        TextView t = title(name, 12, 0xFFE8B04B);
        t.setGravity(Gravity.START);
        t.setLetterSpacing(0.12f);
        c.addView(t);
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
        row.setPadding(px(3), px(3), px(3), px(3));
        row.setBackground(surface(0x4D000000, 0x4D000000, 13, 0x1FFFFFFF));
        TextView[] all = new TextView[names.length];
        for (int i = 0; i < names.length; i++) {
            TextView t = title(names[i], 14, 0);
            all[i] = t;
            row.addView(t, new LinearLayout.LayoutParams(0, px(40), 1));
            final int k = i;
            onTap(t, v -> { pick(all, k); onPick.accept(k); });
        }
        pick(all, sel);
        return row;
    }

    private void pick(TextView[] all, int sel) {
        for (int i = 0; i < all.length; i++) {
            boolean on = i == sel;
            all[i].setSelected(on);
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
        s.setOnCheckedChangeListener((CompoundButton b, boolean c) -> { onChange.accept(c); sounds.clack(); });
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
        if (footer != null) footer.setText("Sürüm " + Updater.current(this) + " · " + s);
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
