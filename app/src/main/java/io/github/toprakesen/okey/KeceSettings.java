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
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Keçe's settings, made like its pause screen: a cloth panel with a slanted edge slides in from the left. Its
 * choices are sorted under four tiles. On the right lies the player's own table, which shows every change at once.
 * Laid out on a stage at least 540 units high and 960 wide.
 */
final class KeceSettings extends ViewGroup {
    private static final int SOFT = 0xFFC3D4D0;
    /** Tiles on the rack: colour and number; the last one is the okey. */
    private static final int[][] HAND = {{0, 7}, {1, 8}, {2, 12}, {3, 1}, {2, 5}};

    private final Sounds sounds;
    private final Runnable leave;
    private final boolean calm = !ValueAnimator.areAnimatorsEnabled();
    private final Marks marks = new Marks();
    private final TileArt art = new TileArt();
    private final AvatarArt avatars = new AvatarArt();
    private final MenuArt.Lamp lamp = new MenuArt.Lamp();
    private final Paint fill = marks.fill, copy = new Paint(), light = new Paint();
    private final RectF r = new RectF();
    private final Path path = new Path();
    private final Shader dim = new RadialGradient(0, 0, 640, new int[]{0x00030A09, 0x14030A09, 0x80030A09}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
    private final Shader warm = new RadialGradient(0, 0, 400, new int[]{0x66FFC46E, 0x24F0A046, 0x00F0963C}, new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP);
    private final Shader gold = new LinearGradient(0, 0, 0, 540, new int[]{0xFFFBE3A8, 0xFFE8B04B, 0xFFB97F2A}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
    private final Shader glint = new LinearGradient(0, 0, 0, 120, new int[]{0x00FFFFFF, 0xF2FFF6DF, 0x00FFF6DF}, new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP);

    private final Panel panel;
    private final List<Page> pages = new ArrayList<>();
    private int tab;

    /** Units to pixels; the stage's size; the edge at the top and at the bottom; camera cut-out; first line. */
    private float u = 1, W = 1200, H = 540, xt = 560, xb = 760, in, dy;

    private int theme, rack, avatar;
    private String name;
    private Bitmap scene, before;
    private long t0, wiped, turned, picked, poked;
    /** How the tiles look now and looked before the last change. */
    private int style, oldStyle;
    private boolean big, oldBig, down, oldDown, opened, closing;

    KeceSettings(Context c, Sounds sounds, int theme, int rack, String name, int avatar, boolean big, boolean down, Runnable leave) {
        super(c);
        this.sounds = sounds;
        this.theme = theme;
        this.rack = rack;
        this.name = name;
        this.avatar = avatar;
        this.big = oldBig = big;
        this.down = oldDown = down;
        this.leave = leave;
        style = oldStyle = TileArt.style;
        setWillNotDraw(false);
        setFocusableInTouchMode(true); // so the name field does not open the keyboard by itself
        panel = new Panel(c);
        addView(panel);
    }

    // ------------------------------------------------------------------ what it is made of

    /** Adds a page; its tile shows an icon, or a mark when icon is 0. */
    Page page(String name, int icon, String mark, int color) {
        Page p = new Page(name, icon, mark, color, pages.size());
        pages.add(p);
        panel.addView(p.key);
        return p;
    }

    /** The lines under one of the tiles. */
    final class Page {
        final Tab key;
        final List<Row> rows = new ArrayList<>();

        Page(String name, int icon, String mark, int color, int index) { key = new Tab(name, icon, mark, color, index); }

        private <T extends Row> T add(T row) {
            row.setVisibility(GONE);
            rows.add(row);
            panel.addView(row);
            return row;
        }

        Levels levels(String label, String[] names, int sel, IntConsumer onPick) { return add(new Levels(label, names, sel, onPick)); }

        void toggle(String label, String about, boolean on, Consumer<Boolean> onChange) { add(new Toggle(label, about, on, onChange)); }

        /** Two switches on one line. */
        void pair(String a, boolean onA, Consumer<Boolean> actA, String b, boolean onB, Consumer<Boolean> actB) {
            Toggle first = add(new Toggle(a, null, onA, actA)), second = add(new Toggle(b, null, onB, actB));
            first.half = 1;
            second.half = 2;
        }

        /** A key that leads to another page. */
        void open(String label, String text, Runnable act) { add(new Open(label, text, act)); }

        void name(Consumer<String> onChange) { add(new NameRow(onChange)); }

        void faces(IntConsumer onPick) {
            FaceRow[] row = {null};
            levels("Simge", AvatarArt.GROUPS, avatar / AvatarArt.FACES, i -> row[0].show(i));
            add(row[0] = new FaceRow(onPick));
        }
    }

    /** Opens on the given page. */
    void start(int first) {
        tab = first;
        panel.pos = first;
        for (int i = 0; i < pages.size(); i++) {
            pages.get(i).key.setSelected(i == first);
            for (Row w : pages.get(i).rows) w.setVisibility(i == first ? VISIBLE : GONE);
        }
        requestLayout();
    }

    private void turnTo(int i) {
        if (i == tab) return;
        int way = i > tab ? 1 : -1;
        for (Row w : pages.get(tab).rows) { w.animate().cancel(); w.setVisibility(GONE); }
        pages.get(tab).key.setSelected(false);
        tab = i;
        pages.get(i).key.setSelected(true);
        for (Row w : pages.get(i).rows) w.setVisibility(VISIBLE);
        enter(way * 46, 0);
        hideKeyboard();
        panel.invalidate();
        invalidate();
    }

    /** The lines of the page slide to their places one after the other. */
    private void enter(float from, int wait) {
        int n = 0;
        for (Row w : pages.get(tab).rows) {
            w.setTranslationX(from * u);
            w.setAlpha(0);
            w.animate().translationX(0).alpha(1).setStartDelay(wait + 45L * n++).setDuration(300).setInterpolator(new DecelerateInterpolator(2)).start();
        }
    }

    private void hideKeyboard() {
        requestFocus();
        InputMethodManager m = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (m != null) m.hideSoftInputFromWindow(getWindowToken(), 0);
    }

    /** The panel slides away, then the menu comes. */
    void close() {
        if (closing) return;
        closing = true;
        hideKeyboard();
        if (calm) { leave.run(); return; }
        panel.animate().translationX(away()).setStartDelay(0).setDuration(230).setInterpolator(new android.view.animation.AccelerateInterpolator(1.4f)).withEndAction(leave).start();
        invalidate();
    }

    private float away() { return -(xb + 70) * u; }

    // ------------------------------------------------------------------ changes shown on the table

    void theme(int t) {
        theme = t;
        rebuild();
        panel.shade();
    }

    void rack(int k) { rack = k; rebuild(); }

    private void rebuild() {
        before = calm ? null : scene;
        paintScene();
        wiped = SystemClock.uptimeMillis();
        invalidate();
    }

    void tiles(int style, boolean big, boolean down) {
        oldStyle = this.style;
        oldBig = this.big;
        oldDown = this.down;
        this.style = style;
        this.big = big;
        this.down = down;
        turned = calm ? 0 : SystemClock.uptimeMillis();
        invalidate();
    }

    // ------------------------------------------------------------------ layout

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), MeasureSpec.getSize(h)); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        if (w == 0 || h == 0) return;
        u = Math.min(h / 540f, w / 960f);
        W = w / u;
        H = h / u;
        dy = (H - 540) * 0.35f;
        xt = Math.min(560, W * 0.54f);
        xb = Math.min(760, W * 0.75f);
        before = null;
        paintScene();
        panel.shade();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        post(() -> {
            if (Build.VERSION.SDK_INT < 28) return;
            WindowInsets wi = getRootWindowInsets();
            DisplayCutout cut = wi == null ? null : wi.getDisplayCutout();
            float was = in;
            if (cut != null) in = Math.min(40, Math.max(0, cut.getSafeInsetLeft() / u - 34));
            if (was != in) { requestLayout(); panel.invalidate(); }
        });
    }

    @Override protected void onLayout(boolean changed, int l, int t, int right, int b) {
        panel.layout(0, 0, right - l, b - t);
        panel.arrange();
        if (opened || right == l) return;
        opened = true;
        t0 = SystemClock.uptimeMillis();
        requestFocus();
        if (calm) return;
        panel.setTranslationX(away());
        panel.animate().translationX(0).setDuration(560).setInterpolator(new DecelerateInterpolator(2.2f)).start();
        enter(-40, 260);
    }

    private float edge(float y) { return xt + (xb - xt) * y / H; }

    // ------------------------------------------------------------------ the table on the right

    private float middle() { return (edge(dy + 400) + W) / 2 + 4; }

    private float size() { return Math.min(1.12f, (W - edge(dy + 480) - 36) / 356); }

    private float rackTop() { return dy + 366; }

    private void paintScene() {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        scene = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(scene);
        Textures.table(c, w, h, theme);
        float k = size() * u, x = middle() * u, top = rackTop() * u;
        r.set(x - 178 * k, top, x + 178 * k, top + 122 * k);
        Textures.rack(c, r, 14 * k, rack, 6 * k, top + 98 * k);
    }

    private static float hump(float x) { return x <= 0 || x >= 1 ? 0 : (float) Math.sin(Math.PI * x); }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float t = calm ? 9 : (now - t0) / 1000f;
        float wipe = before == null ? 1 : (now - wiped) / 520f;
        if (wipe < 1) { // the new table spreads from under the lamp
            c.drawBitmap(before, 0, 0, copy);
            path.reset();
            path.addCircle(middle() * u, (dy + 240) * u, Textures.out(wipe) * (float) Math.hypot(getWidth(), getHeight()) * 0.75f, Path.Direction.CW);
            c.save();
            c.clipPath(path);
            c.drawBitmap(scene, 0, 0, copy);
            c.restore();
        } else {
            before = null;
            if (scene != null) c.drawBitmap(scene, 0, 0, copy);
        }
        float x = middle(), kick = poked == 0 ? 9 : (now - poked) / 1000f;
        float a = calm ? 0 : (float) (Math.sin(t * 1.55f) * (0.045f + 0.16f * Math.exp(-t * 0.6f)) + Math.sin(kick * 3.2f) * 0.13f * Math.exp(-kick * 1.1f));
        float lx = x + (float) Math.sin(a) * 122, ly = -62 + (float) Math.cos(a) * 122;
        c.save();
        c.scale(u, u);
        light.setShader(dim);
        c.save();
        c.translate(x + (float) Math.sin(a) * 260, dy + 270);
        c.drawRect(-W * 1.5f, -H * 1.5f, W * 1.5f, H * 1.5f, light);
        c.restore();

        drawMe(c, x, dy + 226, now);
        drawHand(c, x, t, kick, now);

        c.save();
        c.translate(lx, ly + 40);
        light.setShader(warm);
        c.drawCircle(0, 0, 400, light);
        c.restore();
        lamp.draw(c, x, -64, lx, ly, a, 1);
        c.restore();
        if (calm) return;
        if (t < 2 || wipe < 1 || now - turned < 1000 || now - picked < 400 || kick < 2 || closing || t % 7 < 1.1f) postInvalidateOnAnimation();
        else postInvalidateDelayed(24);
    }

    private void drawMe(Canvas c, float x, float y, long now) {
        float pop = calm ? 0 : hump((now - picked) / 360f);
        fill.setShader(null);
        fill.setColor(0x4D000000);
        c.drawCircle(x + 1, y + 6, 53, fill);
        c.save();
        c.scale(1 + 0.12f * pop, 1 + 0.12f * pop, x, y);
        avatars.eyes = !calm && (now - t0) % 3900 < 130 ? 0.15f : 1;
        avatars.portrait(c, x, y, 52, "", avatar, Look.GOLD);
        c.restore();
        marks.text.setTextAlign(Paint.Align.CENTER);
        float w = marks.width(name, 23, Look.MEDIUM);
        marks.write(c, name, x, y + 86, w > 300 ? 23 * 300 / w : 23, Look.MEDIUM, 0xFFFFFFFF);
        marks.text.setTextAlign(Paint.Align.LEFT);
    }

    private void drawHand(Canvas c, float x, float t, float kick, long now) {
        float k = size(), w = 60 * k, h = w * 1.36f, base = rackTop() + 99 * k;
        int keep = TileArt.style;
        for (int i = 0; i < HAND.length; i++) {
            float fall = Textures.back((t - 0.4f - i * 0.09f) / 0.5f, 0.9f);
            if (t < 0.4f + i * 0.09f) continue;
            float hop = 9 * hump((kick - i * 0.07f) / 0.35f) + 6 * hump((t % 7 - 0.1f - i * 0.1f) / 0.4f);
            boolean okey = i == HAND.length - 1, all = style != oldStyle || big != oldBig;
            float p = turned == 0 || !all && !okey ? 1 : Textures.clamp((now - turned - (all ? i * 70 : 0)) / 420f), cos = Math.abs((float) Math.cos(Math.PI * p));
            boolean fresh = p >= 0.5f;
            c.save();
            c.translate(x + (i - 2) * 67 * k, base - h / 2 - (1 - fall) * 300 - hop - 14 * hump(p));
            c.scale(Math.max(0.04f, cos) / u, 1 / u); // the pictures of tiles are kept in pixels
            r.set(-w * u / 2, -h * u / 2, w * u / 2, h * u / 2);
            TileArt.style = fresh ? style : oldStyle;
            art.big = fresh ? big : oldBig;
            if (okey && (fresh ? down : oldDown)) art.back(c, r, 1f);
            else art.faceOf(c, r, HAND[i][0], HAND[i][1], okey, false, 1f);
            c.restore();
        }
        TileArt.style = keep;
    }

    /** Over the panel: three swaying tiles beside the title, and a gleam running down the edge now and then. */
    @Override protected void dispatchDraw(Canvas c) {
        super.dispatchDraw(c);
        float t = calm ? 9 : (SystemClock.uptimeMillis() - t0) / 1000f, k = Textures.out((t - 0.35f) / 0.5f), x = edge(16) - 104;
        c.save();
        c.translate(panel.getTranslationX(), 0);
        c.scale(u, u);
        String[] f = {"7", "8", "*"};
        int[] col = {Look.RED, 0xFF1C5DB3, 0xFF1F7A45}, deg = {-24, 24, 0};
        for (int i = 0; i < 3; i++) {
            c.save();
            c.translate(x, dy * 0.6f + 16);
            c.rotate(deg[i] * k + (calm ? 0 : (float) Math.sin(t * 0.9f + i) * 1.8f), 0, 92);
            c.translate(-19.5f, i == 2 ? -4 : 0);
            marks.drawTile(c, 1);
            marks.drawFace(c, f[i], col[i]);
            c.restore();
        }
        float g = (t - 1) % 7 / 1.1f;
        if (!calm && t > 1 && g < 1) {
            float len = (float) Math.hypot(xb - xt, H), e = g * g * (3 - 2 * g);
            c.translate(xt, 0);
            c.rotate((float) Math.toDegrees(Math.atan2(-(xb - xt), H)));
            c.translate(0, -120 + e * (len + 120));
            fill.setColor(0xFF000000);
            fill.setAlpha(Math.round(255 * Math.min(1, Math.min(g, 1 - g) * 5)));
            fill.setShader(glint);
            c.drawRect(-2.5f, 0, 2.5f, 120, fill);
            fill.setShader(null);
        }
        c.restore();
    }

    /** A tap on the table: the tiles jump and the lamp swings. */
    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN && !calm) {
            hideKeyboard();
            poked = SystemClock.uptimeMillis();
            sounds.select();
            invalidate();
        }
        return true;
    }

    // ------------------------------------------------------------------ the panel

    private final class Panel extends ViewGroup {
        private final Marks m = new Marks();
        private final Path p = new Path();
        private final BitmapShader grain = new BitmapShader(Textures.grain(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        private final Touch back;
        private Shader cloth, shadow;
        /** Where the gold line under the tiles is. */
        float pos;
        private long last;

        Panel(Context c) {
            super(c);
            setWillNotDraw(false);
            Matrix half = new Matrix();
            half.setScale(0.5f, 0.5f);
            grain.setLocalMatrix(half);
            back = new Touch(c, "Geri");
            back.setOnClickListener(v -> { sounds.click(); close(); });
            addView(back);
        }

        void shade() {
            cloth = new LinearGradient(0, 0, 0, H, Look.cloth(theme), null, Shader.TileMode.CLAMP);
            float dx = xb - xt, k = 1 / (float) Math.hypot(dx, H);
            shadow = new LinearGradient(xt, 0, xt + H * k * 52, -dx * k * 52, new int[]{0x8C000000, 0x33000000, 0}, new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP);
            invalidate();
        }

        /** Left ends of the tiles, and where the last one ends: names get the room they need. */
        private float[] tabs = {0, 0};

        private void sizeTabs() {
            int n = pages.size();
            tabs = new float[n + 1];
            float need = 0, room = edge(dy + 96) - 30 - 44 - in;
            for (Page q : pages) need += m.width(q.key.label, 20, Look.MEDIUM);
            tabs[0] = 44 + in;
            float spare = Math.max(58, (room - need) / n), k = Math.min(1, (room - 58 * n) / need);
            for (int i = 0; i < n; i++) tabs[i + 1] = tabs[i] + spare + k * m.width(pages.get(i).key.label, 20, Look.MEDIUM);
        }

        private float tabAt(float p) {
            int i = Math.max(0, Math.min(tabs.length - 2, (int) p));
            return tabs[i] + (tabs[i + 1] - tabs[i]) * (p - i);
        }

        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), MeasureSpec.getSize(h)); }

        @Override protected void onLayout(boolean changed, int l, int t, int right, int b) { }

        private void put(View v, float l, float t, float right, float b) {
            v.measure(MeasureSpec.makeMeasureSpec(Math.round((right - l) * u), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(Math.round((b - t) * u), MeasureSpec.EXACTLY));
            v.layout(Math.round(l * u), Math.round(t * u), Math.round(right * u), Math.round(b * u));
        }

        void arrange() {
            put(back, 30 + in, dy + 14, 100 + in, dy + 82);
            sizeTabs();
            for (int i = 0; i < pages.size(); i++) {
                put(pages.get(i).key, tabs[i], dy + 88, tabs[i + 1], dy + 160);
                float need = 0, y = dy + 176;
                for (Row w : pages.get(i).rows) if (w.half != 2) need += w.tall;
                float k = Math.min(1.16f, 348 / need), top = y;
                for (Row w : pages.get(i).rows) {
                    if (w.half != 2) { top = y; y += w.tall * k; }
                    float end = edge(top) - 34, split = 336 + in;
                    w.left = w.half == 2 ? split : 44 + in;
                    put(w, w.left - 10, top, w.half == 1 ? split - 12 : end, top + w.tall * k);
                }
            }
        }

        @Override protected void onDraw(Canvas c) {
            if (cloth == null) return;
            long now = SystemClock.uptimeMillis(), dt = last == 0 ? 16 : Math.min(34, now - last);
            c.save();
            c.scale(u, u);
            m.fill.setColor(0xFF000000);
            m.fill.setShader(shadow);
            p.reset();
            p.moveTo(edge(-1) - 4, -1);
            p.lineTo(edge(-1) + 62, -1);
            p.lineTo(edge(H + 1) + 62, H + 1);
            p.lineTo(edge(H + 1) - 4, H + 1);
            p.close();
            c.drawPath(p, m.fill);
            p.reset();
            p.moveTo(-2, -2);
            p.lineTo(xt, -2);
            p.lineTo(xb, H + 2);
            p.lineTo(-2, H + 2);
            p.close();
            m.fill.setShader(cloth);
            c.drawPath(p, m.fill);
            m.fill.setShader(grain);
            c.drawPath(p, m.fill);
            m.fill.setShader(null);
            m.line.setStrokeWidth(3);
            m.line.setColor(0xFF000000);
            m.line.setShader(gold);
            c.drawLine(edge(-3), -3, edge(H + 3), H + 3, m.line);
            m.line.setShader(null);
            m.line.setStrokeWidth(1.2f);
            m.line.setColor(0x80E8B04B);
            c.drawLine(edge(-3) - 9, -3, edge(H + 3) - 9, H + 3, m.line);

            // way back, title
            float x = 64 + in, y = dy + 48;
            m.fill.setColor(back.isPressed() ? 0x4DFFFFFF : 0x24FFFFFF);
            c.drawCircle(x, y, 21, m.fill);
            m.line.setColor(0xFFFFFFFF);
            m.line.setStrokeWidth(3);
            c.drawLine(x + 4, y - 8, x - 4, y, m.line);
            c.drawLine(x - 4, y, x + 4, y + 8, m.line);
            m.write(c, "Ayarlar", x + 36, y + 14, 41, Look.MEDIUM, 0xFFFFFFFF);

            // the line under the tiles; the gold part slides to the chosen one
            float d = tab - pos;
            m.fill.setColor(0x26FFFFFF);
            c.drawRect(tabs[0], dy + 158, tabs[tabs.length - 1], dy + 159.5f, m.fill);
            if (Math.abs(d) < 0.004f || calm) pos = tab; else { pos += d * Math.min(1, dt / 70f); postInvalidateOnAnimation(); }
            last = pos == tab ? 0 : now;
            m.fill.setColor(0xFFEDBB5C);
            c.drawRoundRect(tabAt(pos), dy + 157, tabAt(pos + 1) - 14, dy + 161, 2, 2, m.fill);
            c.restore();
        }

        /** Beside the slanted edge lies the table. */
        @Override public boolean onTouchEvent(MotionEvent e) {
            return e.getX() / u < edge(e.getY() / u);
        }
    }

    /** An invisible key; whatever holds it draws it. */
    private static class Touch extends View {
        Touch(Context c, String says) { super(c); setContentDescription(says); }

        @Override public void setPressed(boolean p) {
            boolean was = isPressed();
            super.setPressed(p);
            if (was != p && getParent() != null) ((View) getParent()).invalidate();
        }
    }

    /** A tile with the name of its page; it jumps when chosen. */
    private final class Tab extends View {
        private final Marks m = new Marks();
        private final String label, mark;
        private final int icon, color;
        private long since;

        Tab(String label, int icon, String mark, int color, int index) {
            super(KeceSettings.this.getContext());
            this.label = label;
            this.icon = icon;
            this.mark = mark;
            this.color = color;
            setContentDescription(label);
            setOnClickListener(v -> { sounds.click(); since = SystemClock.uptimeMillis(); turnTo(index); invalidate(); });
        }

        @Override public void setPressed(boolean p) { super.setPressed(p); invalidate(); }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth() / u, k = calm || since == 0 ? 1 : (SystemClock.uptimeMillis() - since) / 420f, hop = hump(k);
            boolean on = isSelected();
            c.scale(u, u);
            c.save();
            c.translate(19, 35 - 9 * hop - (isPressed() ? 3 : 0));
            c.rotate(on ? -5 + 14 * hop : 0);
            c.scale(0.92f, 0.92f);
            c.translate(-19.5f, -24.5f);
            m.drawTile(c, on || isPressed() ? 1 : 0.72f);
            m.drawIcon(c, icon, mark, color);
            c.restore();
            float tw = m.width(label, 20, Look.MEDIUM), room = w - 58;
            m.write(c, label, 45, 42, tw > room ? 20 * room / tw : 20, Look.MEDIUM, on ? 0xFFF8D68F : 0xFFE3ECE9);
            if (k < 1) postInvalidateOnAnimation();
        }
    }

    /** One line: a name on the left, something to choose beside it. */
    private abstract class Row extends ViewGroup {
        final Marks m = new Marks();
        final String label;
        /** Height it would like; the page may squeeze it. */
        float tall = 58;
        /** Where the name begins on the stage; 1 or 2: it shares its line with another. */
        float left;
        int half;
        private long last;

        Row(String label) {
            super(KeceSettings.this.getContext());
            this.label = label;
            setWillNotDraw(false);
        }

        /** Where the choices begin, inside this view. */
        float from() { return 210; }

        float wide() { return getWidth() / u; }

        float high() { return getHeight() / u; }

        void put(View v, float l, float t, float right, float b) {
            v.measure(MeasureSpec.makeMeasureSpec(Math.round((right - l) * u), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(Math.round((b - t) * u), MeasureSpec.EXACTLY));
            v.layout(Math.round(l * u), Math.round(t * u), Math.round(right * u), Math.round(b * u));
        }

        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), MeasureSpec.getSize(h)); }

        @Override protected void onLayout(boolean changed, int l, int t, int right, int b) { }

        void fit(Canvas c, String s, float x, float y, float size, Typeface face, int color, float room) {
            float w = m.width(s, size, face);
            m.write(c, s, x, y, w > room ? size * room / w : size, face, color);
        }

        /** Moves a towards b; asks for another frame until it is there. */
        float slide(float a, float b) {
            long now = SystemClock.uptimeMillis(), dt = last == 0 ? 16 : Math.min(34, now - last);
            if (calm || Math.abs(b - a) < 0.005f) { last = 0; return b; }
            last = now;
            postInvalidateOnAnimation();
            return a + (b - a) * Math.min(1, dt / 60f);
        }
    }

    /** One choice out of a few; the chosen one is gold and underlined, as on the pause screen. */
    final class Levels extends Row {
        private final String[] names;
        private final Touch[] keys;
        private int sel;
        private float pos, faint = 1;

        Levels(String label, String[] names, int sel, IntConsumer onPick) {
            super(label);
            this.names = names;
            this.sel = sel;
            pos = sel;
            keys = new Touch[names.length];
            for (int i = 0; i < names.length; i++) {
                final int k = i;
                keys[i] = new Touch(getContext(), label + ": " + names[i]);
                keys[i].setSelected(i == sel);
                keys[i].setOnClickListener(v -> {
                    sounds.select();
                    keys[this.sel].setSelected(false);
                    this.sel = k;
                    keys[k].setSelected(true);
                    invalidate();
                    onPick.accept(k);
                });
                addView(keys[i]);
            }
        }

        /** Drawn faintly while it has no effect. */
        void faint(boolean on) { faint = on ? 0.4f : 1; invalidate(); }

        @Override float from() { return names.length > 6 ? 86 : 210; }

        @Override protected void onLayout(boolean changed, int l, int t, int right, int b) {
            float w = (wide() - from()) / keys.length;
            for (int i = 0; i < keys.length; i++) put(keys[i], from() + i * w, 0, from() + (i + 1) * w, high());
        }

        @Override protected void onDraw(Canvas c) {
            c.scale(u, u);
            float y = high() / 2, w = (wide() - from()) / names.length;
            fit(c, label, 10, y + 7, 20, Look.MEDIUM, TileArt.withAlpha(0xFFFFFFFF, faint), from() - 22);
            m.fill.setShader(null);
            m.fill.setColor(TileArt.withAlpha(0x26FFFFFF, faint));
            c.drawRect(from(), y + 19, wide(), y + 21, m.fill);
            pos = slide(pos, sel);
            m.fill.setColor(TileArt.withAlpha(0xFFEDBB5C, faint));
            c.drawRoundRect(from() + pos * w, y + 18, from() + (pos + 1) * w, y + 22, 2, 2, m.fill);
            m.text.setTextAlign(Paint.Align.CENTER);
            float size = 19; // the same for all of them
            m.text.setTypeface(Look.MEDIUM);
            m.text.setTextSize(19);
            for (String s : names) size = Math.min(size, 19 * (w - (names.length > 6 ? 5 : 8)) / m.text.measureText(s));
            for (int i = 0; i < names.length; i++) {
                boolean on = i == sel;
                fit(c, names[i], from() + (i + 0.5f) * w, y + 6, size, on ? Look.MEDIUM : Typeface.DEFAULT, TileArt.withAlpha(on ? 0xFFF8D68F : keys[i].isPressed() ? 0xFFFFFFFF : SOFT, faint), w - (names.length > 6 ? 5 : 8));
            }
            m.text.setTextAlign(Paint.Align.LEFT);
        }
    }

    private final class Toggle extends Row {
        private final String[] about;
        private final String says;
        private boolean on;
        private float knob;

        Toggle(String label, String about, boolean on, Consumer<Boolean> onChange) {
            super(label);
            this.about = about == null ? null : about.split("\n");
            this.on = on;
            knob = on ? 1 : 0;
            says = about == null ? label : label + ", " + about.replace("\n", ", ");
            setContentDescription(says);
            setOnClickListener(v -> {
                this.on = !this.on;
                onChange.accept(this.on);
                sounds.select();
                invalidate();
            });
        }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i) {
            super.onInitializeAccessibilityNodeInfo(i);
            i.setClassName("android.widget.Switch");
            i.setCheckable(true);
            i.setChecked(on);
        }

        @Override float from() { return half == 2 ? Math.min(200, wide() - 62) : 210; }

        @Override protected void onDraw(Canvas c) {
            c.scale(u, u);
            float y = high() / 2, x = from();
            fit(c, label, 10, y + 7, 20, Look.MEDIUM, 0xFFFFFFFF, x - 22);
            knob = slide(knob, on ? 1 : 0);
            m.fill.setShader(null);
            m.fill.setColor(Look.mix(Look.mix(Look.dark(theme), 0xFF000000, 0.2f), 0xFFC48B2F, knob));
            c.drawRoundRect(x, y - 16, x + 60, y + 16, 16, 16, m.fill);
            m.fill.setColor(0x60000000);
            c.drawCircle(x + 16 + 28 * knob, y + 2, 13, m.fill);
            m.fill.setColor(0xFFF4F0E4);
            c.drawCircle(x + 16 + 28 * knob, y, 13, m.fill);
            if (half != 0) return;
            float room = wide() - x - 74;
            if (about == null) fit(c, on ? "Açık" : "Kapalı", x + 74, y + 7, 19, Typeface.DEFAULT, SOFT, room);
            else for (int i = 0; i < about.length; i++) fit(c, about[i], x + 74, y + 6 + (i - (about.length - 1) / 2f) * 20, 16.5f, Typeface.DEFAULT, SOFT, room);
        }
    }

    private final class Open extends Row {
        private final String text;

        Open(String label, String text, Runnable act) {
            super(label);
            this.text = text;
            setContentDescription(label + ": " + text);
            setOnClickListener(v -> { sounds.click(); act.run(); });
        }

        @Override protected void drawableStateChanged() { super.drawableStateChanged(); invalidate(); }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i) {
            super.onInitializeAccessibilityNodeInfo(i);
            i.setClassName("android.widget.Button");
        }

        @Override protected void onDraw(Canvas c) {
            c.scale(u, u);
            float y = high() / 2, x = from(), r = Math.min(wide(), x + 290);
            fit(c, label, 10, y + 7, 20, Look.MEDIUM, 0xFFFFFFFF, x - 22);
            m.fill.setShader(null);
            m.fill.setColor(isPressed() ? 0xFFD99A33 : 0xFFEDBB5C);
            c.drawRoundRect(x, y - 20, r, y + 20, 20, 20, m.fill);
            m.text.setTextAlign(Paint.Align.CENTER);
            fit(c, text, (x + r) / 2, y + 7, 19, Look.MEDIUM, Look.INK, r - x - 30);
            m.text.setTextAlign(Paint.Align.LEFT);
        }
    }

    private final class NameRow extends Row {
        private final EditText field;

        NameRow(Consumer<String> onChange) {
            super("Adın");
            field = new EditText(getContext());
            field.setText(name);
            field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
            field.setTextColor(0xFFF8D68F);
            field.setTypeface(Look.MEDIUM);
            field.setSingleLine(true);
            field.setGravity(Gravity.CENTER_VERTICAL);
            field.setBackground(null);
            field.setContentDescription("Adın");
            field.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence c, int s, int n, int f) { }
                @Override public void onTextChanged(CharSequence c, int s, int n, int f) { }
                @Override public void afterTextChanged(Editable e) { onChange.accept(e.toString()); }
            });
            addView(field);
        }

        @Override protected void onLayout(boolean changed, int l, int t, int right, int b) {
            field.setTextSize(TypedValue.COMPLEX_UNIT_PX, 21 * u);
            field.setPadding(Math.round(8 * u), 0, Math.round(8 * u), 0);
            put(field, from(), 0, wide(), high());
        }

        @Override protected void onDraw(Canvas c) {
            c.save(); // the field is drawn after this, in pixels
            c.scale(u, u);
            float y = high() / 2;
            fit(c, label, 10, y + 7, 20, Look.MEDIUM, 0xFFFFFFFF, from() - 22);
            m.fill.setColor(0x80EDBB5C);
            c.drawRect(from(), y + 19, wide(), y + 21, m.fill);
            c.restore();
        }
    }

    /** The name written under the portrait. */
    void name(String s) { name = s; invalidate(); }

    private final class FaceRow extends Row {
        private final Fx.Face[] faces = new Fx.Face[AvatarArt.COUNT];

        FaceRow(IntConsumer onPick) {
            super("Avatarın");
            tall = 158;
            for (int i = 0; i < faces.length; i++) {
                final int k = i;
                faces[i] = new Fx.Face(getContext(), i);
                faces[i].setSelected(i == avatar);
                faces[i].setOnClickListener(v -> {
                    sounds.select();
                    for (int j = 0; j < faces.length; j++) faces[j].setSelected(j == k);
                    avatar = k;
                    picked = SystemClock.uptimeMillis();
                    v.setScaleX(0.8f);
                    v.setScaleY(0.8f);
                    v.animate().scaleX(1).scaleY(1).setDuration(300).setInterpolator(new android.view.animation.OvershootInterpolator(3)).start();
                    KeceSettings.this.invalidate();
                    onPick.accept(k);
                });
                addView(faces[i]);
            }
            show(avatar / AvatarArt.FACES);
        }

        /** The faces, or the icons of the theme. */
        void show(int group) { for (int i = 0; i < faces.length; i++) faces[i].setVisibility(i / AvatarArt.FACES == group ? VISIBLE : INVISIBLE); }

        @Override protected void onLayout(boolean changed, int l, int t, int right, int b) {
            int n = AvatarArt.FACES / 2;
            float w = (wide() - from() + 6) / n, h = high() / 2;
            for (int i = 0; i < faces.length; i++) put(faces[i], from() - 6 + i % n * w, i / n % 2 * h, from() - 6 + (i % n + 1) * w, (i / n % 2 + 1) * h);
        }

        @Override protected void onDraw(Canvas c) {
            c.save();
            c.scale(u, u);
            fit(c, label, 10, high() / 2 + 7, 20, Look.MEDIUM, 0xFFFFFFFF, from() - 22);
            c.restore();
        }
    }
}
