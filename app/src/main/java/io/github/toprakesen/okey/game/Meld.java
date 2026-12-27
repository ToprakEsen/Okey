package io.github.toprakesen.okey.game;

import java.util.ArrayList;
import java.util.List;

/** A set, run or pair laid on the table (101). Tiles are kept in display order. */
public final class Meld {
    public static final int SET = 0, RUN = 1, PAIR = 2;

    public final int kind;
    public final int owner;
    public final ArrayList<Tile> tiles = new ArrayList<>();
    /** Run: colour and the first/last number it covers. Set: the number. */
    public int color, start, end, num;
    /** Set: the colours its real tiles have. */
    private final boolean[] setColors = new boolean[4];

    private Meld(int kind, int owner) { this.kind = kind; this.owner = owner; }

    /** Face value as counted for the 101 opening (an okey counts as the tile it stands for). */
    public int value() {
        switch (kind) {
            case SET: return num * tiles.size();
            case RUN: {
                int v = 0;
                for (int n = start; n <= end; n++) v += n;
                return v;
            }
            default: return 0;
        }
    }

    /**
     * Builds a meld from exactly these tiles, or returns null when they do not form one.
     * @param highOne classic rules (12-13-1 allowed); false for 101
     */
    public static Meld build(List<Tile> tiles, Jokers j, boolean highOne, int owner, boolean allowPair) {
        if (allowPair && tiles.size() == 2) return pair(tiles, j, owner);
        if (tiles.size() < 3) return null;
        Meld m = set(tiles, j, owner);
        if (m != null) return m;
        return run(tiles, j, highOne, owner);
    }

    private static Meld pair(List<Tile> tiles, Jokers j, int owner) {
        Tile a = tiles.get(0), b = tiles.get(1);
        boolean wa = j.isWild(a), wb = j.isWild(b);
        if (!wa && !wb && j.idx(a) != j.idx(b)) return null;
        Meld m = new Meld(PAIR, owner);
        m.tiles.add(a); m.tiles.add(b);
        Tile real = wa ? b : a;
        m.color = j.c(real); m.num = j.n(real);
        return m;
    }

    private static Meld set(List<Tile> tiles, Jokers j, int owner) {
        if (tiles.size() > 4) return null;
        int num = -1;
        boolean[] colors = new boolean[4];
        List<Tile> wild = new ArrayList<>(), real = new ArrayList<>();
        for (Tile t : tiles) {
            if (j.isWild(t)) { wild.add(t); continue; }
            if (num == -1) num = j.n(t);
            else if (j.n(t) != num) return null;
            if (colors[j.c(t)]) return null;
            colors[j.c(t)] = true;
            real.add(t);
        }
        if (num == -1) return null;
        Meld m = new Meld(SET, owner);
        m.num = num;
        System.arraycopy(colors, 0, m.setColors, 0, 4);
        m.tiles.addAll(real);
        m.tiles.addAll(wild);
        m.sortSet(j);
        return m;
    }

    /** A set always shows its colours in the same order, okeys last. */
    private void sortSet(Jokers j) { tiles.sort(java.util.Comparator.comparingInt(t -> j.isWild(t) ? 9 : j.c(t))); }

    private static Meld run(List<Tile> tiles, Jokers j, boolean highOne, int owner) {
        int color = -1;
        List<Tile> real = new ArrayList<>(), wild = new ArrayList<>();
        for (Tile t : tiles) {
            if (j.isWild(t)) { wild.add(t); continue; }
            if (color == -1) color = j.c(t);
            else if (j.c(t) != color) return null;
            real.add(t);
        }
        if (color == -1) return null;
        Meld m = runWith(real, wild, j, color, false, owner);
        if (m == null && highOne) m = runWith(real, wild, j, color, true, owner);
        return m;
    }

    private static Meld runWith(List<Tile> real, List<Tile> wild, Jokers j, int color, boolean oneHigh, int owner) {
        Tile[] at = new Tile[15];
        int lo = 99, hi = -1;
        for (Tile t : real) {
            int p = j.n(t);
            if (oneHigh && p == 1) p = 14;
            if (at[p] != null) return null;
            at[p] = t;
            lo = Math.min(lo, p); hi = Math.max(hi, p);
        }
        int max = oneHigh ? 14 : 13;
        int gaps = (hi - lo + 1) - real.size();
        int spare = wild.size() - gaps;
        if (spare < 0) return null;
        // extra okeys: on the high end first, then below
        int start = lo, end = hi;
        while (spare > 0 && end < max) { end++; spare--; }
        while (spare > 0 && start > (oneHigh ? 2 : 1)) { start--; spare--; }
        if (spare > 0) return null;
        if (oneHigh && start == 1) return null;
        if (end - start + 1 < 3) return null;
        Meld m = new Meld(RUN, owner);
        m.color = color; m.start = start; m.end = end;
        int w = 0;
        for (int p = start; p <= end; p++) m.tiles.add(at[p] != null ? at[p] : wild.get(w++));
        return m;
    }

    /**
     * Where this tile could be added: -1 before the run, +1 after it (or onto a set), 0 not at all.
     * Pairs never grow. 101 runs stop at 13.
     */
    public int canAdd(Tile t, Jokers j) {
        boolean w = j.isWild(t);
        if (kind == SET) {
            if (tiles.size() >= 4) return 0;
            if (w) return 1;
            return j.n(t) == num && !setColors[j.c(t)] ? 1 : 0;
        }
        if (kind == RUN) {
            if (w) return end < 13 ? 1 : (start > 1 ? -1 : 0);
            if (j.c(t) != color) return 0;
            if (j.n(t) == end + 1 && end < 13) return 1;
            if (j.n(t) == start - 1 && start > 1) return -1;
        }
        return 0;
    }

    /**
     * Position of the okey this tile could take the place of, or -1. In a set the okey stands for a known
     * colour only once there are four tiles; with three it could be either missing colour.
     */
    public int okeyFor(Tile t, Jokers j) {
        if (j.isWild(t)) return -1;
        int at = -1;
        if (kind == RUN) {
            at = j.c(t) == color ? j.n(t) - start : -1;
            if (at >= tiles.size()) at = -1;
        } else if (kind == SET ? tiles.size() == 4 && j.n(t) == num && !setColors[j.c(t)] : j.c(t) == color && j.n(t) == num) {
            int wild = 0;
            for (int i = 0; i < tiles.size(); i++) if (j.isWild(tiles.get(i))) { at = i; wild++; }
            if (wild == tiles.size()) at = -1; // two okeys as a pair stand for nothing in particular
        }
        return at >= 0 && j.isWild(tiles.get(at)) ? at : -1;
    }

    /** Puts the tile in the okey's place and returns the okey (okeyFor must not be -1). */
    public Tile takeOkey(Tile t, Jokers j) {
        int at = okeyFor(t, j);
        if (at < 0) throw new IllegalArgumentException("no okey for this tile");
        Tile okey = tiles.set(at, t);
        if (kind == SET) { setColors[j.c(t)] = true; sortSet(j); }
        return okey;
    }

    /** Rebuilds a meld exactly as it was saved (see Game.save). */
    static Meld restore(int kind, int owner, int color, int start, int end, int num, List<Tile> tiles, Jokers j) {
        Meld m = new Meld(kind, owner);
        m.color = color; m.start = start; m.end = end; m.num = num;
        m.tiles.addAll(tiles);
        if (kind == SET) for (Tile t : tiles) if (!j.isWild(t)) m.setColors[j.c(t)] = true;
        return m;
    }

    Meld copy(Jokers j) { return restore(kind, owner, color, start, end, num, tiles, j); }

    /** Adds the tile (canAdd must be non-zero). */
    public void add(Tile t, Jokers j) {
        int side = canAdd(t, j);
        if (side == 0) throw new IllegalArgumentException("tile does not fit");
        if (kind == SET) {
            tiles.add(t);
            if (!j.isWild(t)) setColors[j.c(t)] = true;
            sortSet(j);
        } else if (side > 0) { tiles.add(t); end++; }
        else { tiles.add(0, t); start--; }
    }
}
