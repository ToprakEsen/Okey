package io.github.toprakesen.okey.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Computer players. A turn is two steps so the screen can show them apart: {@link #draw} (take the
 * discard or draw from the pile) and {@link #play} (show / lay tiles / discard or finish).
 * Difficulty 0-2 changes how often they make a sloppy choice and how keen they are on discards.
 */
public final class Bot {
    private final Random rnd;
    private final int level;

    public Bot(int level, long seed) { this.level = level; this.rnd = new Random(seed); }

    // ------------------------------------------------------------------ step 1

    public void draw(Game g, int p) {
        if (g.turn != p || g.phase != Game.Phase.DRAW) return;
        Player pl = g.players[p];
        if (g.canShow(p)) g.showIndicator(p);
        Tile d = g.takeable(p);
        if (d != null && wantsDiscard(g, pl, d) && g.takeDiscard(p, -1) == null) return;
        g.drawStock(p, -1);
    }

    private boolean wantsDiscard(Game g, Player pl, Tile d) {
        Jokers j = g.jokers;
        if (g.classic()) {
            if (j.isWild(d)) return true;
            List<Tile> h = pl.hand();
            int now = eval(g, h);
            List<Tile> with = new ArrayList<>(h);
            with.add(d);
            int after = Integer.MIN_VALUE;
            for (Tile t : distinct(with, j)) {
                if (t == d) continue;
                List<Tile> rest = new ArrayList<>(with);
                rest.remove(t);
                after = Math.max(after, eval(g, rest));
            }
            int need = level == 0 ? 140 : level == 1 ? 90 : 60;
            return after - now >= need;
        }
        if (g.discardUseError(pl.seat, d) != null) return false;
        if (!pl.opened && level == 0 && rnd.nextInt(3) == 0) return false;
        return true;
    }

    // ------------------------------------------------------------------ step 2

    public void play(Game g, int p) {
        if (g.turn != p || g.phase != Game.Phase.PLAY) return;
        if (g.canShow(p)) g.showIndicator(p);
        if (g.classic()) playClassic(g, p);
        else playYuzbir(g, p);
    }

    private void playClassic(Game g, int p) {
        Tile fin = g.finishingTile(p);
        if (fin != null && (level > 0 || rnd.nextInt(4) != 0) && g.finishClassic(p, fin) == null) return;
        g.discard(p, chooseDiscard(g, g.players[p].hand(), false));
    }

    private void playYuzbir(Game g, int p) {
        Player pl = g.players[p];
        if (!pl.opened) {
            List<List<Tile>> open = g.bestOpening(p);
            List<List<Tile>> pairs = g.bestPairs(p);
            boolean pairsFirst = pairs != null && (open == null) && (pairs.size() >= g.pairsBar(p) + 1 || g.stock.size() < 14 || g.mustUse != null);
            if (open != null && g.open(p, open) == null) { /* opened */ }
            else if (pairsFirst) g.openPairs(p, pairs);
            if (g.mustUse != null) {
                // could not use the taken tile after all: give it back and draw instead
                if (g.returnDiscard(p) == null) { g.drawStock(p, -1); playYuzbir(g, p); return; }
            }
        }
        if (pl.opened) {
            for (int guard = 0; guard < 30; guard++) {
                boolean did = false;
                for (List<Tile> m : g.moreMelds(p))
                    if (g.layMeld(p, m) == null) did = true;
                for (Tile t : pl.hand()) {
                    boolean swap = g.takesOkey(t); // an okey for a plain tile: always worth it
                    if (!swap && pl.count() <= 1) break;
                    for (int i = 0; i < g.table.size(); i++)
                        if ((swap ? g.table.get(i).okeyFor(t, g.jokers) >= 0 : g.table.get(i).canAdd(t, g.jokers) != 0) && g.addToMeld(p, t, i) == null) { did = true; break; }
                }
                if (!did) break;
            }
        }
        if (g.mustUse != null && g.returnDiscard(p) == null) { g.drawStock(p, -1); playYuzbir(g, p); return; }
        List<Tile> h = pl.hand();
        if (h.size() == 1) { g.discard(p, h.get(0)); return; }
        g.discard(p, chooseDiscard(g, h, true));
    }

    // ------------------------------------------------------------------ hints for the human

    /** Would this bot take the discard now (instead of drawing from the pile)? */
    public boolean suggestTake(Game g, int p) {
        Tile d = g.takeable(p);
        return g.turn == p && g.phase == Game.Phase.DRAW && d != null && wantsDiscard(g, g.players[p], d);
    }

    /** The tile this bot would discard from this player's hand now. */
    public Tile suggestDiscard(Game g, int p) {
        List<Tile> h = g.players[p].hand();
        if (h.isEmpty()) return null;
        if (h.size() == 1) return h.get(0);
        return chooseDiscard(g, h, !g.classic());
    }

    // ------------------------------------------------------------------ evaluation

    private Tile chooseDiscard(Game g, List<Tile> h, boolean yuzbir) {
        Jokers j = g.jokers;
        Player pl = g.players[g.turn];
        Tile best = null;
        double bestScore = -1e18;
        for (Tile t : distinct(h, j)) {
            if (j.isWild(t)) continue;
            List<Tile> rest = new ArrayList<>(h);
            rest.remove(t);
            double s = eval(g, rest);
            if (yuzbir) {
                if (g.fitsTable(t)) s -= 100000; // 101 penalty
                // opened: shed big numbers; not opened yet: keep them for the 101
                s += pl.opened ? j.n(t) * 6 : -j.n(t) * 2;
            }
            if (level < 2) s += rnd.nextGaussian() * (level == 0 ? 60 : 20);
            if (s > bestScore) { bestScore = s; best = t; }
        }
        if (best == null) best = h.get(0); // only okeys left
        return best;
    }

    private final Map<String, Integer> cache = new HashMap<>();

    /** How promising a hand is: tiles in sets/runs, two-tile starts, and the pairs route. */
    private int eval(Game g, List<Tile> h) {
        Jokers j = g.jokers;
        StringBuilder k = new StringBuilder(g.classic() ? "c" : g.players[g.turn].opened ? "o" : "y").append(j.color).append(j.num).append(':');
        int[] cnt = new int[53];
        for (Tile t : h) cnt[j.isWild(t) ? 52 : j.idx(t)]++;
        for (int c : cnt) k.append((char) ('0' + c));
        String key = k.toString();
        Integer hit = cache.get(key);
        if (hit != null) return hit;
        int s = Solver.solve(h, j, g.classic(), Solver.Goal.BOT, null).score;
        int pairs = Solver.pairCount(h, j);
        if (g.classic()) {
            if (pairs >= 4) s = Math.max(s, pairs * 190 - (h.size() - pairs * 2) * 20);
        } else if (!g.players[g.turn].opened) {
            // before opening what counts is getting the sets/runs to 101
            int v = Solver.solve(h, j, false, Solver.Goal.VALUE, null).score;
            s += v * 6;
            if (pairs >= 5) s = Math.max(s, pairs * 260);
        }
        if (cache.size() > 20000) cache.clear();
        cache.put(key, s);
        return s;
    }

    private static List<Tile> distinct(List<Tile> h, Jokers j) {
        List<Tile> out = new ArrayList<>();
        boolean[] seen = new boolean[53];
        for (Tile t : h) {
            int i = j.isWild(t) ? 52 : j.idx(t);
            if (seen[i]) continue;
            seen[i] = true;
            out.add(t);
        }
        return out;
    }
}
