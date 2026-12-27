package io.github.toprakesen.okey;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows one of a theme's screens. The theme draws and names its keys while it draws; for screen readers
 * and keyboards every key is also an invisible child view.
 */
class SkinView extends ViewGroup {
    enum Show { MENU, SETTINGS, PAUSE, END }

    final Skin skin;
    final Sounds sounds;
    private final Show show;
    private long last;
    private double first;
    private boolean begun, open = true;
    /** Seconds to wait before things come in: the first menu lets Android's opening picture go first. */
    double wait;
    /** Called when it is gone. */
    Runnable onClosed;

    /** behind: the table, shown blurred; null = none. */
    SkinView(Context c, Skin skin, Show show, Sounds sounds, View behind) {
        super(c);
        this.skin = skin;
        this.show = show;
        this.sounds = sounds;
        skin.blur = behind == null || behind.getWidth() == 0 ? null : soft(behind);
        setWillNotDraw(false);
        setClickable(true);
    }

    /** A small, soft copy of a view. */
    static Bitmap soft(View v) {
        int w = Math.max(16, v.getWidth() / 4), h = Math.max(8, v.getHeight() / 4);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.scale(w / (float) v.getWidth(), h / (float) v.getHeight());
        v.draw(c);
        return soften(b, 4);
    }

    /** Smaller and back: k times as coarse. */
    static Bitmap soften(Bitmap b, int k) {
        int w = b.getWidth(), h = b.getHeight();
        Bitmap a = b;
        for (int i = 2; i <= k; i *= 2) a = scale(a, Math.max(2, w / i), Math.max(2, h / i));
        return scale(a, Math.max(2, w / Math.max(1, k / 2)), Math.max(2, h / Math.max(1, k / 2)));
    }

    static Bitmap scale(Bitmap b, int w, int h) {
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        new Canvas(out).drawBitmap(b, null, new Rect(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG));
        return out;
    }

    boolean isOpen() { return open; }

    void close() {
        if (!open) return;
        open = false;
        animate().alpha(0f).setDuration(skin.still ? 0 : 170).withEndAction(() -> { if (onClosed != null) onClosed.run(); });
    }

    @Override protected void onDraw(Canvas c) {
        long ms = SystemClock.uptimeMillis();
        double now = ms / 1000.0, dt = last == 0 ? 0 : Math.min(.05, (ms - last) / 1000.0);
        last = ms;
        skin.now = now;
        skin.glide = 1 - Math.exp(-dt * 13);
        if (!begun) {
            if (first == 0) first = now;
            skin.since = now + wait;
            if (hasWindowFocus() || wait == 0 || now - first > 1.2) begun = true;
        }
        List<Skin.Spot> before = new ArrayList<>(skin.spots);
        skin.spots.clear();
        c.save();
        skin.begin(c, getWidth(), getHeight());
        frame(now - skin.since);
        c.restore();
        if (changed(before)) post(this::rekey);
        if (!skin.still) postInvalidateOnAnimation();
    }

    void frame(double t) {
        switch (show) {
            case MENU: skin.menu(t); break;
            case SETTINGS: skin.settings(t); break;
            case PAUSE: skin.pause(t); break;
            default: skin.end(t);
        }
    }

    // ------------------------------------------------------------------ keys for screen readers

    private boolean changed(List<Skin.Spot> a) {
        List<Skin.Spot> b = skin.spots;
        if (a.size() != b.size() || getChildCount() != b.size()) return true;
        for (int i = 0; i < a.size(); i++) if (!a.get(i).name.equals(b.get(i).name) || Math.abs(a.get(i).x - b.get(i).x) > 1 || Math.abs(a.get(i).y - b.get(i).y) > 1) return true;
        return false;
    }

    private void rekey() {
        while (getChildCount() > skin.spots.size()) removeViewAt(getChildCount() - 1);
        while (getChildCount() < skin.spots.size()) {
            View v = new View(getContext());
            final int k = getChildCount();
            v.setFocusable(true);
            v.setOnClickListener(x -> { if (k < skin.spots.size()) act(skin.spots.get(k)); });
            v.setDefaultFocusHighlightEnabled(true);
            addView(v);
        }
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).setContentDescription(skin.spots.get(i).name);
        requestLayout();
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (int i = 0; i < getChildCount() && i < skin.spots.size(); i++) {
            Skin.Spot s = skin.spots.get(i);
            getChildAt(i).layout(Math.round((float) (s.x - skin.x0) * skin.S), Math.round((float) (s.y - skin.y0) * skin.S),
                    Math.round((float) (s.x + s.w - skin.x0) * skin.S), Math.round((float) (s.y + s.h - skin.y0) * skin.S));
        }
    }

    // ------------------------------------------------------------------ touch

    double ux(MotionEvent e) { return e.getX() / skin.S + skin.x0; }
    double uy(MotionEvent e) { return e.getY() / skin.S + skin.y0; }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) { return true; }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (!open) return true;
        double x = ux(e), y = uy(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                skin.hot = null;
                for (Skin.Spot s : skin.spots) if (s.at(x, y)) { skin.hot = s; break; }
                break;
            case MotionEvent.ACTION_UP: {
                Skin.Spot s = skin.hot;
                skin.hot = null;
                if (s != null && s.at(x, y)) act(s);
                performClick();
                break;
            }
            case MotionEvent.ACTION_CANCEL:
                skin.hot = null;
                break;
            default:
                return true;
        }
        invalidate();
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }

    private void act(Skin.Spot s) {
        if (s.act == null) return;
        if (s.name.contains(": ") && !s.name.startsWith("Sürüm")) sounds.select(); else sounds.click();
        s.act.run();
        invalidate();
    }
}
