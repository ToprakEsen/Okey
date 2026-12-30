package io.github.toprakesen.okey;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.toprakesen.okey.game.Game;
import io.github.toprakesen.okey.game.Jokers;
import io.github.toprakesen.okey.game.Meld;
import io.github.toprakesen.okey.game.Solver;
import io.github.toprakesen.okey.game.Tile;

/** One moment of a finished hand: everybody's tiles lie open on the left, the table on the right. */
final class ReplayView extends View {
    private static final int GOLD = 0xFFF4C872;
    private final List<Game.Frame> tape;
    private final String[] name;
    private final int avatar;
    private final Jokers j;
    private final Tile indicator;
    private final boolean classic;
    private final AvatarArt faces = new AvatarArt();
    private final TileArt art = new TileArt();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private int at;
    /** What the coach points at in this moment: the wrong tile and the better one, or null. */
    private Tile bad, good;
    /** The hands of the frame shown, sorted into melds (null = a gap). */
    private final List<List<Tile>> hands = new ArrayList<>();

    ReplayView(Context c, Game g, List<Game.Frame> tape, int avatar) {
        super(c);
        this.tape = tape;
        this.avatar = avatar;
        name = new String[4];
        for (int i = 0; i < 4; i++) name[i] = g.players[i].name;
        j = g.jokers;
        indicator = g.indicator;
        classic = g.classic();
        text.setTypeface(Ink.MED);
        show(0);
    }

    int at() { return at; }

    void point(Tile bad, Tile good) { this.bad = bad; this.good = good; invalidate(); }

    void show(int i) {
        Game.Frame old = hands.isEmpty() ? null : tape.get(at), f = tape.get(i);
        at = i;
        for (int p = 0; p < 4; p++) {
            if (old != null && java.util.Arrays.equals(old.racks[p], f.racks[p])) continue;
            List<Tile> s = sorted(f.racks[p]);
            if (hands.size() > p) hands.set(p, s); else hands.add(s);
        }
        setContentDescription(caption());
        invalidate();
    }

    private List<Tile> sorted(Tile[] rack) {
        List<Tile> rest = new ArrayList<>(java.util.Arrays.asList(rack)), out = new ArrayList<>();
        for (List<Tile> m : Solver.realize(Solver.solve(rest, j, classic, classic ? Solver.Goal.COVER : Solver.Goal.VALUE, null).groups, rest, j, null)) {
            out.addAll(m);
            out.add(null);
            rest.removeAll(m);
        }
        Solver.sortPlain(rest, j);
        out.addAll(rest);
        return out;
    }

    /** What happened in this moment. */
    String caption() {
        Game.Frame f = tape.get(at);
        if (f.type == null) return "El buradan sürdü";
        if (f.type == Game.EvType.DEAL) return "Taşlar dağıtıldı";
        if (f.text != null && !f.text.isEmpty()) return f.text;
        if (f.player < 0) return "El bitti";
        boolean me = f.player == 0;
        String who = me ? "Sen" : name[f.player], t = tile(f.tile);
        switch (f.type) {
            case DRAW_STOCK: return who + " desteden " + t + (me ? " çektin" : " çekti");
            case TAKE_DISCARD: return who + " soldan " + t + (me ? " aldın" : " aldı");
            case RETURN_DISCARD: return who + " " + t + (me ? " taşını geri bıraktın" : " taşını geri bıraktı");
            case DISCARD: return who + " " + t + (me ? " attın" : " attı");
            case MELD: return who + (me ? " yeni per koydun" : " yeni per koydu");
            case ADD: return who + " " + t + (me ? " işledin" : " işledi");
            default: return "El bitti";
        }
    }

    private String tile(Tile t) {
        if (t == null) return "";
        if (j.isWild(t)) return "okey";
        return t.fake ? "sahte okey" : Tile.COLOR_NAMES[t.color].toLowerCase(new java.util.Locale("tr")) + " " + t.num;
    }

    @Override protected void onDraw(Canvas c) {
        Game.Frame f = tape.get(at);
        float W = getWidth(), H = getHeight(), gap = H * .02f, left = W * (classic ? .56f : .45f), h = (H - gap * 3) / 4;
        boolean over = f.type == Game.EvType.HAND_END;
        for (int p = 0; p < 4; p++) {
            float y = p * (h + gap);
            boolean on = f.type != null && f.type != Game.EvType.DEAL && f.player == p;
            panel(c, 0, y, left, h, on ? 0x59E8B04B : 0x66000000);
            float rad = h * .27f, x = h * .5f;
            faces.portrait(c, x, y + h * .36f, rad, name[p], p == 0 ? avatar : -1, TileArt.seatColor(p));
            write(c, name[p], x, y + h * .9f, h * .19f, h * .92f, on ? GOLD : 0xFFFFFFFF, Paint.Align.CENTER);
            hand(c, hands.get(p), h * 1.02f, y + h * .07f, left - h * 1.02f - h * .1f, h * .86f, over ? null : f.tile);
        }
        float x = left + gap, w = W - x;
        panel(c, x, 0, w, H, 0x59000000);
        float th = H * .15f, tw = th / 1.36f, pad = tw * .4f, right = x + w - pad;
        // the pile, the indicator and the okey
        r.set(x + pad, pad, x + pad + tw, pad + th);
        if (f.stock > 0) art.back(c, r, 1f);
        write(c, f.stock + " taş", x + pad * 1.6f + tw, pad + th * .62f, th * .25f, w, 0xE6FFFFFF, Paint.Align.LEFT);
        r.set(right - tw, pad, right, pad + th);
        art.faceOf(c, r, j.color, j.num, true, false, 1f);
        r.offset(-tw * 1.12f, 0);
        if (indicator != null) art.face(c, r, indicator, j, false, false, 1f);
        float y = pad * 1.6f + th;
        // what everybody threw last
        float cell = (w - pad * 2) / 4;
        for (int p = 0; p < 4; p++) {
            List<Tile> pile = f.piles.get(p);
            float cx = x + pad + cell * (p + .5f);
            r.set(cx - tw / 2, y, cx + tw / 2, y + th);
            if (!pile.isEmpty()) {
                Tile t = pile.get(pile.size() - 1);
                art.face(c, r, t, j, f.type == Game.EvType.DISCARD && t == f.tile, false, 1f);
                ring(c, t, tw);
            } else { fill.setColor(0x26FFFFFF); c.drawRoundRect(r, tw * .14f, tw * .14f, fill); }
            write(c, name[p], cx, y + th * 1.27f, th * .2f, cell * .94f, 0xB3FFFFFF, Paint.Align.CENTER);
        }
        y += th * 1.5f;
        if (classic) older(c, f, x + pad, y, cell, H - pad - y);
        else melds(c, f, x + pad, y, w - pad * 2, H - pad - y);
    }

    private void ring(Canvas c, Tile t, float tw) {
        if (t != bad && t != good) return;
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(tw * .13f);
        fill.setColor(t == bad ? 0xFFE5484D : 0xFF35B871);
        c.drawRoundRect(r, tw * .14f, tw * .14f, fill);
        fill.setStyle(Paint.Style.FILL);
    }

    private void panel(Canvas c, float x, float y, float w, float h, int color) {
        r.set(x, y, x + w, y + h);
        fill.setColor(color);
        float k = Math.min(getHeight() * .03f, h * .2f);
        c.drawRoundRect(r, k, k, fill);
    }

    private void write(Canvas c, String s, float x, float y, float size, float max, int color, Paint.Align al) {
        text.setTextAlign(al);
        text.setTextSize(size);
        float w = text.measureText(s);
        if (w > max) text.setTextSize(size * max / w);
        text.setColor(color);
        c.drawText(s, x, y, text);
    }

    private static float units(List<Tile> l, int a, int b) {
        float u = 0;
        for (int i = a; i < b; i++) u += l.get(i) == null ? .35f : 1;
        return u;
    }

    /** One or two lines, whichever shows the tiles bigger. */
    private void hand(Canvas c, List<Tile> l, float x, float y, float w, float h, Tile hot) {
        if (l.isEmpty()) return;
        int n = l.size(), cut = n;
        float tw = Math.min(w / units(l, 0, n), h / 1.36f), wide = Float.MAX_VALUE;
        for (int i = 1; i < n; i++) {
            float u = Math.max(units(l, 0, i), units(l, i, n)), k = Math.min(w / u, h / 2.8f);
            if (k > tw + .01f || cut < n && k > tw - .01f && u < wide) { tw = k; cut = i; wide = u; } // even lines when it is all the same
        }
        tw = Math.min(tw, h / 1.9f);
        float y0 = y + (h - (cut == n ? 1 : 2.05f) * tw * 1.36f) / 2, cx = x;
        for (int i = 0; i < n; i++) {
            if (i == cut) { cx = x; y0 += tw * 1.36f * 1.05f; }
            Tile t = l.get(i);
            if (t == null) { if (i != cut) cx += tw * .35f; continue; }
            r.set(cx + tw * .03f, y0, cx + tw * .97f, y0 + tw * 1.3f);
            boolean told = bad != null || good != null;
            art.face(c, r, t, j, j.isWild(t), t == hot && !told, 1f);
            ring(c, t, tw);
            cx += tw;
        }
    }

    /** Classic: all the discards below the last one, newest first. */
    private void older(Canvas c, Game.Frame f, float x, float y, float cell, float h) {
        float tw = Math.min(cell / 2.3f, h / 1.36f / 5);
        for (int p = 0; p < 4; p++) {
            List<Tile> pile = f.piles.get(p);
            for (int i = pile.size() - 2, k = 0; i >= 0 && k < 10; i--, k++) {
                float cx = x + cell * (p + .5f) + (k % 2 - 1) * tw, cy = y + k / 2 * tw * 1.36f;
                r.set(cx + tw * .03f, cy, cx + tw * .97f, cy + tw * 1.3f);
                art.face(c, r, pile.get(i), j, false, false, 1f);
            }
        }
    }

    private void melds(Canvas c, Game.Frame f, float x, float y, float w, float h) {
        if (f.table.isEmpty()) { write(c, "Daha kimse açmadı", x + w / 2, y + h * .45f, h * .09f, w, 0x80FFFFFF, Paint.Align.CENTER); return; }
        Set<Tile> fresh = new HashSet<>();
        if (at > 0 && (f.type == Game.EvType.OPEN || f.type == Game.EvType.MELD || f.type == Game.EvType.ADD || f.type == Game.EvType.TAKE_OKEY)) {
            for (Meld m : f.table) fresh.addAll(m.tiles);
            for (Meld m : tape.get(at - 1).table) fresh.removeAll(m.tiles);
        }
        float tw = h / 1.36f / 2;
        while (tw > 4 && flow(null, f, x, y, w, tw, fresh) > h) tw *= .95f;
        flow(c, f, x, y, w, tw, fresh);
    }

    /** Lays the melds out line by line and says how high they are; c = null only measures. */
    private float flow(Canvas c, Game.Frame f, float x, float y, float w, float tw, Set<Tile> fresh) {
        float cx = 0, cy = 0, line = tw * 1.36f * 1.16f;
        for (Meld m : f.table) {
            float mw = m.tiles.size() * tw;
            if (cx > 0 && cx + mw > w) { cx = 0; cy += line; }
            if (mw > w) return Float.MAX_VALUE;
            if (c != null) for (int i = 0; i < m.tiles.size(); i++) {
                Tile t = m.tiles.get(i);
                r.set(x + cx + i * tw + tw * .02f, y + cy, x + cx + (i + 1) * tw - tw * .02f, y + cy + tw * 1.32f);
                art.face(c, r, t, j, fresh.contains(t) || j.isWild(t), false, 1f);
            }
            cx += mw + tw * .4f;
        }
        return cy + line;
    }
}