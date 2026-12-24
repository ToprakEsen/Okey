package io.github.toprakesen.okey;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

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
    private boolean demo;
    private Records records;
    private AlertDialog handDialog;

    private TextView footer;
    private boolean updating, checkedThisRun, autoInstallTried;
    private File downloadedUpdate;
    private String downloadedVersion;
    private Object backCallback;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        dp = getResources().getDisplayMetrics().density;
        prefs = new Prefs(this);
        records = new Records(new Records.Store() {
            @Override public int get(String key) { return prefs.stat(key); }
            @Override public void set(String key, int value) { prefs.stat(key, value); }
        });
        sounds = new Sounds(this);
        sounds.enabled = prefs.sound();
        showMenu();
        immersive(); // needs the decor view, which setContentView creates
        String demo = getIntent().getStringExtra("demo");
        if (demo != null) {
            this.demo = true;
            startGame(demo.startsWith("101") ? Game.Mode.YUZBIR : Game.Mode.CLASSIC, demo.contains("esli"));
            gameView.setAutoplay(true, demo.endsWith("el"));
        }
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
        immersive();
        if (game == null) maybeCheckUpdate(false);
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) immersive();
    }

    @Override protected void onDestroy() {
        if (gameView != null) gameView.stop();
        sounds.release();
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    private void immersive() {
        Window w = getWindow();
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
        setBackHandler(false);

        FrameLayout root = new FrameLayout(this);
        GradientDrawable felt = new GradientDrawable();
        felt.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        felt.setColors(Themes.felt(prefs.theme()));
        felt.setGradientRadius(Math.max(getResources().getDisplayMetrics().widthPixels, getResources().getDisplayMetrics().heightPixels) * 0.7f);
        root.setBackground(felt);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);

        LogoView logo = new LogoView(this);
        col.addView(logo, new LinearLayout.LayoutParams(px(300), px(96)));

        TextView sub = new TextView(this);
        sub.setText("Klasik okey ve 101 · üç rakibe karşı, internetsiz");
        sub.setTextColor(0xB3FFFFFF);
        sub.setTextSize(14);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = px(6);
        slp.bottomMargin = px(18);
        col.addView(sub, slp);

        String saved = prefs.savedGame();
        int nBig = saved != null ? 4 : 3;
        float screenDp = getResources().getDisplayMetrics().widthPixels / dp;
        int bigW = (int) Math.min(230, (screenDp - 32) / nBig - 12);
        LinearLayout big = new LinearLayout(this);
        big.setGravity(Gravity.CENTER);
        if (saved != null) big.addView(button("Devam Et", prefs.savedSummary(), true, v -> resumeGame()), bigLp(bigW));
        big.addView(button("Klasik Okey", "14 taş · gösterge", true, v -> askNewGame(Game.Mode.CLASSIC, false)), bigLp(bigW));
        big.addView(button("101 Okey", "21 taş · 101 ile aç", true, v -> askNewGame(Game.Mode.YUZBIR, false)), bigLp(bigW));
        big.addView(button("Eşli 101", "karşındaki bot eşin", true, v -> askNewGame(Game.Mode.YUZBIR, true)), bigLp(bigW));
        col.addView(big);

        LinearLayout small = new LinearLayout(this);
        small.setGravity(Gravity.CENTER);
        small.addView(button("Ayarlar", null, false, v -> showSettings()), smallLp());
        small.addView(button("Kurallar", null, false, v -> showRules()), smallLp());
        small.addView(button("İstatistik", null, false, v -> showStats()), smallLp());
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sl.topMargin = px(12);
        col.addView(small, sl);

        footer = new TextView(this);
        footer.setTextColor(0x99FFFFFF);
        footer.setTextSize(12);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(px(12), px(10), px(12), px(4));
        footer.setOnClickListener(v -> maybeCheckUpdate(true));
        setFooter(downloadedVersion != null ? "Yeni sürüm " + downloadedVersion + " hazır · kurmak için dokun" : "Güncellemeleri denetlemek için dokun");
        if (downloadedUpdate != null) footer.setOnClickListener(v -> installUpdate());
        col.addView(footer);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        FrameLayout inner = new FrameLayout(this);
        inner.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        sv.addView(inner, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(sv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        installUpdateIfReady();
    }

    private LinearLayout.LayoutParams bigLp(int widthDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px(widthDp), px(72));
        lp.setMargins(px(6), 0, px(6), 0);
        return lp;
    }

    private LinearLayout.LayoutParams smallLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px(140), px(46));
        lp.setMargins(px(6), 0, px(6), 0);
        return lp;
    }

    private View button(String title, String subtitle, boolean primary, View.OnClickListener l) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER);
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(px(primary ? 18 : 23));
        if (primary) {
            shape.setColors(new int[]{0xFFF0C063, 0xFFD99A33});
            shape.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
        } else {
            shape.setColor(0x2EFFFFFF);
            shape.setStroke(px(1), 0x40FFFFFF);
        }
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(primary ? 0x40FFFFFF : 0x33FFFFFF), shape, null));
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(primary ? 20 : 15);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setTextColor(primary ? 0xFF1C1408 : 0xFFFFFFFF);
        t.setGravity(Gravity.CENTER);
        b.addView(t);
        if (subtitle != null) {
            TextView s = new TextView(this);
            s.setGravity(Gravity.CENTER);
            s.setText(subtitle);
            s.setTextSize(12);
            s.setTextColor(primary ? 0xB31C1408 : 0x99FFFFFF);
            b.addView(s);
        }
        b.setOnClickListener(v -> { sounds.clack(); l.onClick(v); });
        return b;
    }

    /** Four tiles spelling OKEY. */
    private static final class LogoView extends View {
        private final TileArt art = new TileArt();
        private final RectF r = new RectF();

        LogoView(Context c) { super(c); }

        @Override protected void onDraw(Canvas c) {
            float h = getHeight() * 0.92f, w = h / 1.36f, gap = w * 0.16f;
            float total = w * 4 + gap * 3, x = (getWidth() - total) / 2;
            String[] letters = {"O", "K", "E", "Y"};
            float[] tilt = {-6, 3, -3, 6};
            for (int i = 0; i < 4; i++) {
                c.save();
                c.rotate(tilt[i], x + w / 2, h / 2);
                r.set(x, getHeight() * 0.02f, x + w, getHeight() * 0.02f + h);
                art.faceText(c, r, i, letters[i]);
                c.restore();
                x += w + gap;
            }
        }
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
        play(new Game(mode, names, prefs.hands101(), prefs.startPoints(), System.nanoTime(), partners, prefs.doubling()));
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
        setContentView(gameView);
        setBackHandler(true);
        final GameView v = gameView;
        v.post(v::start);
    }

    private void setBackHandler(boolean inGame) {
        if (Build.VERSION.SDK_INT < 33) return;
        OnBackInvokedDispatcher d = getOnBackInvokedDispatcher();
        if (backCallback != null) { d.unregisterOnBackInvokedCallback((OnBackInvokedCallback) backCallback); backCallback = null; }
        if (inGame) {
            OnBackInvokedCallback cb = this::onMenu;
            d.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb);
            backCallback = cb;
        }
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() {
        if (game != null) onMenu();
        else super.onBackPressed();
    }

    private AlertDialog.Builder dialog() { return new AlertDialog.Builder(this, R.style.Theme_Okey_Dialog); }

    private AlertDialog showDialog(AlertDialog.Builder b) {
        AlertDialog d = b.create();
        d.setOnShowListener(x -> {
            if (d.getWindow() != null) {
                d.getWindow().getDecorView().setSystemUiVisibility(getWindow().getDecorView().getSystemUiVisibility());
            }
        });
        d.show();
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

    @Override public void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    /** Hand result (r != null) or the score table (r == null). */
    @Override public void onHandEnd(Game.HandResult r) {
        if (game == null || isFinishing()) return;
        if (handDialog != null && handDialog.isShowing()) handDialog.dismiss();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(px(22), px(8), px(22), px(4));
        boolean classic = game.classic();

        if (r != null && !r.detail.isEmpty()) {
            TextView d = new TextView(this);
            d.setText(r.detail);
            d.setTextColor(0xCCFFFFFF);
            d.setTextSize(14);
            box.addView(d);
        }
        if (r != null && !r.winningHand.isEmpty()) {
            HandStrip hs = new HandStrip(this, grouped(r.winningHand, game.jokers), game.jokers);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(52));
            lp.topMargin = px(10);
            box.addView(hs, lp);
        }

        TableLayout t = new TableLayout(this);
        t.setStretchAllColumns(true);
        t.setPadding(0, px(12), 0, 0);
        t.addView(row(new String[]{"Oyuncu", r != null ? "Bu el" : "", classic ? "Puan" : "Toplam ceza"}, true, false));
        int[] rank = game.ranking();
        for (int i = 0; i < 4; i++) {
            int s = rank[i];
            String delta = r == null ? "" : (r.delta[s] > 0 ? "+" : "") + r.delta[s];
            if (r != null && r.delta[s] == 0) delta = "0";
            String name = game.players[s].name + (game.partners && s == 2 ? " (eşin)" : "");
            t.addView(row(new String[]{(game.partners ? "" : (i + 1) + ". ") + name, delta, Integer.toString(game.players[s].total)}, false, s == 0));
        }
        if (game.partners) {
            // team lines: the sum of both seats
            for (int team = 0; team < 2; team++) {
                String d = "";
                if (r != null) { int x = r.delta[team] + r.delta[team + 2]; d = (x > 0 ? "+" : "") + x; }
                String label = team == 0 ? "Takımın (" + game.players[0].name + " + " + game.players[2].name + ")"
                        : "Rakip (" + game.players[1].name + " + " + game.players[3].name + ")";
                t.addView(row(new String[]{label, d, Integer.toString(game.teamTotal(team))}, false, team == 0));
            }
        }
        box.addView(t);

        TextView foot = new TextView(this);
        foot.setTextColor(0x99FFFFFF);
        foot.setTextSize(12);
        foot.setPadding(0, px(10), 0, 0);
        foot.setText(classic ? "Herkes " + game.startPoints + " puanla başlar; puanı 0'a inen olunca oyun biter. En çok puan kalan kazanır."
                : game.handsTotal + " elin toplamında en az cezası olan " + (game.partners ? "takım " : "") + "kazanır. El " + game.handNo + "/" + game.handsTotal + "."
                + (game.doubling ? " Katlamalı: her açış öncekini geçmeli." : ""));
        box.addView(foot);

        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        AlertDialog.Builder b = dialog().setView(sv).setCancelable(r == null);
        if (r == null) {
            b.setTitle("Puan tablosu").setPositiveButton("Kapat", null);
        } else if (r.gameOver) {
            String winner = game.players[r.ranking[0]].name;
            if (game.partners) winner += " ve " + game.players[Game.partner(r.ranking[0])].name;
            String title = game.humanWon() ? (game.partners ? "Tebrikler, kazandınız!" : "Tebrikler, kazandın!")
                    : game.partners && game.teamTotal(0) == game.teamTotal(1) ? "Oyun bitti · berabere" : "Oyun bitti · kazanan " + winner;
            b.setTitle(title)
                    .setPositiveButton("Yeni oyun", (d, w) -> startGame(game.mode, game.partners))
                    .setNegativeButton("Ana menü", (d, w) -> showMenu());
        } else {
            b.setTitle(r.title)
                    .setPositiveButton("Sonraki el", (d, w) -> { if (gameView != null) gameView.nextHand(); })
                    .setNegativeButton("Ana menü", (d, w) -> showMenu());
        }
        handDialog = showDialog(b);
        if (r != null && r.gameOver && game.humanWon()) sounds.chime();
    }

    @Override public void onHandOver(Game.HandResult r) {
        if (demo || game == null) return;
        if (r.gameOver) prefs.clearSave();
        for (Records.Achievement a : records.record(game, r, prefs.level()))
            Toast.makeText(this, "🏆 Başarım: " + a.title + " · " + a.detail, Toast.LENGTH_LONG).show();
    }

    private TableRow row(String[] cells, boolean header, boolean me) {
        TableRow tr = new TableRow(this);
        for (int i = 0; i < cells.length; i++) {
            TextView v = new TextView(this);
            v.setText(cells[i]);
            v.setTextSize(header ? 12 : 15);
            v.setTextColor(header ? 0x99FFFFFF : me ? 0xFFE8B04B : 0xFFFFFFFF);
            v.setPadding(0, px(4), 0, px(4));
            v.setGravity(i == 0 ? Gravity.START : Gravity.END);
            if (!header && i == 0) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            tr.addView(v);
        }
        return tr;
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

    private void showSettings() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(px(22), px(8), px(22), px(8));

        box.addView(caption("Adın"));
        EditText name = new EditText(this);
        name.setText(prefs.name());
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setTextColor(Color.WHITE);
        name.setSingleLine(true);
        box.addView(name);

        box.addView(caption("Rakiplerin seviyesi"));
        RadioGroup level = radios(new String[]{"Kolay", "Orta", "Zor"}, prefs.level());
        box.addView(level);

        box.addView(caption("101: oyun kaç el sürsün"));
        int[] handsOpts = {1, 3, 5, 7, 9};
        RadioGroup hands = radios(new String[]{"1", "3", "5", "7", "9"}, indexOf(handsOpts, prefs.hands101()));
        box.addView(hands);

        box.addView(caption("Klasik: başlangıç puanı"));
        int[] ptsOpts = {10, 20, 30};
        RadioGroup pts = radios(new String[]{"10", "20", "30"}, indexOf(ptsOpts, prefs.startPoints()));
        box.addView(pts);

        Switch doubling = toggle("101: katlamalı (her açış öncekini geçmeli)", prefs.doubling());
        box.addView(doubling);

        box.addView(caption("Hamle süresi"));
        int[] secOpts = {0, 15, 30, 60};
        RadioGroup secs = radios(new String[]{"Sınırsız", "15 sn", "30 sn", "60 sn"}, indexOf(secOpts, prefs.turnSeconds()));
        box.addView(secs);

        box.addView(caption("Masa rengi"));
        RadioGroup theme = radios(Themes.NAMES, prefs.theme());
        box.addView(theme);
        Switch big = toggle("Büyük rakamlı taşlar", prefs.bigTiles());
        box.addView(big);
        Switch chatter = toggle("Rakipler konuşsun", prefs.chatter());
        box.addView(chatter);

        Switch sound = toggle("Ses", prefs.sound());
        Switch vib = toggle("Titreşim", prefs.haptics());
        Switch upd = toggle("Güncellemeleri otomatik indir ve kur", prefs.autoUpdate());
        box.addView(sound);
        box.addView(vib);
        box.addView(upd);

        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        showDialog(dialog().setTitle("Ayarlar").setView(sv).setNegativeButton("Vazgeç", null)
                .setPositiveButton("Kaydet", (d, w) -> {
                    prefs.name(name.getText().toString());
                    prefs.level(checked(level));
                    prefs.hands101(handsOpts[Math.max(0, checked(hands))]);
                    prefs.startPoints(ptsOpts[Math.max(0, checked(pts))]);
                    prefs.doubling(doubling.isChecked());
                    prefs.turnSeconds(secOpts[Math.max(0, checked(secs))]);
                    prefs.theme(checked(theme));
                    prefs.bigTiles(big.isChecked());
                    prefs.chatter(chatter.isChecked());
                    prefs.sound(sound.isChecked());
                    prefs.haptics(vib.isChecked());
                    prefs.autoUpdate(upd.isChecked());
                    sounds.enabled = sound.isChecked();
                    if (game == null) showMenu(); // the new table colour
                }));
    }

    private static int indexOf(int[] a, int v) {
        for (int i = 0; i < a.length; i++) if (a[i] == v) return i;
        return 0;
    }

    private TextView caption(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(0x99FFFFFF);
        t.setTextSize(12);
        t.setPadding(0, px(14), 0, px(2));
        return t;
    }

    private RadioGroup radios(String[] labels, int sel) {
        RadioGroup g = new RadioGroup(this);
        g.setOrientation(RadioGroup.HORIZONTAL);
        for (int i = 0; i < labels.length; i++) {
            RadioButton b = new RadioButton(this);
            b.setText(labels[i]);
            b.setId(View.generateViewId());
            b.setTag(i);
            b.setTextColor(Color.WHITE);
            b.setPadding(0, 0, px(12), 0);
            g.addView(b);
            if (i == sel) b.setChecked(true);
        }
        return g;
    }

    private static int checked(RadioGroup g) {
        View v = g.findViewById(g.getCheckedRadioButtonId());
        return v == null ? 0 : (Integer) v.getTag();
    }

    private Switch toggle(String label, boolean on) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setChecked(on);
        s.setTextColor(Color.WHITE);
        s.setPadding(0, px(10), 0, px(4));
        s.setOnCheckedChangeListener((CompoundButton b, boolean c) -> sounds.clack());
        return s;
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
            + "• Bir taşa iki kez dokunmak onu atar. Desteye ya da soldaki taşa dokunmak çeker.\n"
            + "• Ayarlardan hamle süresi seçersen, süre dolunca taş senin yerine çekilip atılır (yalnız masa ekrandayken sayar).\n"
            + "• İpucu ne yapman gerektiğini söyler; atılacak taşı da seçer.\n"
            + "• Oyundan çıkınca oyun kaydedilir; menüde Devam Et ile kaldığın yerden sürer.";

    private void showStats() {
        int cp = prefs.stat("classic_played"), cw = prefs.stat("classic_won");
        int yp = prefs.stat("yuzbir_played"), yw = prefs.stat("yuzbir_won");
        int ep = prefs.stat("esli_played"), ew = prefs.stat("esli_won");
        String s = "Klasik okey: " + cp + " oyun, " + cw + " birincilik" + pct(cw, cp) + "\n\n"
                + "101 okey: " + yp + " oyun, " + yw + " birincilik" + pct(yw, yp) + "\n\n"
                + "Eşli 101: " + ep + " oyun, " + ew + " galibiyet" + pct(ew, ep) + "\n\n"
                + "Oynanan el: " + prefs.stat("hands") + ", bitirdiğin: " + prefs.stat("hands_won") + "\n"
                + "Okey atarak: " + prefs.stat("okey_finish") + " · çiftten: " + prefs.stat("pairs_finish") + " · elden: " + prefs.stat("in_one") + "\n"
                + "En yüksek açılış: " + (prefs.stat("best_open") == 0 ? "-" : prefs.stat("best_open")) + "\n"
                + "Galibiyet serisi: " + prefs.stat("streak") + " (en uzun " + prefs.stat("best_streak") + ")";
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(px(22), px(8), px(22), px(8));
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(0xE6FFFFFF);
        t.setTextSize(15);
        box.addView(t);
        List<Records.Achievement> all = records.achievements();
        int done = 0;
        for (Records.Achievement a : all) if (a.done()) done++;
        box.addView(caption("Başarımlar · " + done + "/" + all.size()));
        for (Records.Achievement a : all) {
            TextView v = new TextView(this);
            v.setText((a.done() ? "🏆 " : "○ ") + a.title + " · " + a.detail
                    + (a.done() || a.need == 1 ? "" : " (" + a.have + "/" + a.need + ")"));
            v.setTextColor(a.done() ? 0xFFE8B04B : 0x99FFFFFF);
            v.setTextSize(14);
            v.setPadding(0, px(4), 0, px(4));
            box.addView(v);
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        showDialog(dialog().setTitle("İstatistik ve başarımlar").setView(sv).setPositiveButton("Tamam", null));
    }

    private static String pct(int a, int b) { return b == 0 ? "" : " (%" + Math.round(100.0 * a / b) + ")"; }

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
