package io.github.toprakesen.okey.game;

import java.util.ArrayList;
import java.util.List;

/** A seat at the table. Tiles sit in a two-row rack (ıstaka) the human can rearrange. */
public final class Player {
    public static final int COLS = 15, ROWS = 2, SLOTS = COLS * ROWS;

    public final int seat;
    public final String name;
    public final boolean human;
    public final Tile[] rack = new Tile[SLOTS];

    /** Classic: points left (start 20, 0 = out). 101: penalty total (lowest wins). */
    public int total;

    // per hand
    public boolean opened, pairsOpened;
    public int openTurn = -1;
    /** 101: what the opening was worth (points, or number of pairs); 0 until opened. */
    public int openPoints, openPairs;
    public int handPenalty;
    public boolean showedIndicator;
    public boolean acted; // drew or discarded at least once this hand

    Player(int seat, String name, boolean human) {
        this.seat = seat; this.name = name; this.human = human;
    }

    void resetHand() {
        for (int i = 0; i < SLOTS; i++) rack[i] = null;
        opened = pairsOpened = false;
        openTurn = -1;
        openPoints = openPairs = 0;
        handPenalty = 0;
        showedIndicator = false;
        acted = false;
    }

    public List<Tile> hand() {
        List<Tile> l = new ArrayList<>();
        for (Tile t : rack) if (t != null) l.add(t);
        return l;
    }

    public int count() {
        int n = 0;
        for (Tile t : rack) if (t != null) n++;
        return n;
    }

    public boolean has(Tile t) { return slotOf(t) >= 0; }

    public int slotOf(Tile t) {
        for (int i = 0; i < SLOTS; i++) if (rack[i] == t) return i;
        return -1;
    }

    /** Puts a tile in the first free slot, preferring the given one. */
    public void add(Tile t, int preferredSlot) {
        if (preferredSlot >= 0 && preferredSlot < SLOTS && rack[preferredSlot] == null) { rack[preferredSlot] = t; return; }
        // after the last tile of the hand, so a drawn tile appears at the end
        int last = -1;
        for (int i = 0; i < SLOTS; i++) if (rack[i] != null) last = i;
        for (int i = last + 1; i < SLOTS; i++) if (rack[i] == null) { rack[i] = t; return; }
        for (int i = 0; i < SLOTS; i++) if (rack[i] == null) { rack[i] = t; return; }
        throw new IllegalStateException("rack full");
    }

    void remove(Tile t) {
        int i = slotOf(t);
        if (i < 0) throw new IllegalArgumentException("not in hand: " + t);
        rack[i] = null;
    }

    /**
     * Moves the tile in slot from to slot to. An empty target takes it; an occupied one makes the
     * tiles of that row shift toward the nearest gap, or swap if the row is full.
     */
    public void move(int from, int to) {
        if (from == to || rack[from] == null) return;
        Tile t = rack[from];
        if (rack[to] == null) { rack[to] = t; rack[from] = null; return; }
        rack[from] = null;
        int row = to / COLS, rs = row * COLS, re = rs + COLS - 1;
        int right = -1, left = -1;
        for (int i = to + 1; i <= re; i++) if (rack[i] == null) { right = i; break; }
        for (int i = to - 1; i >= rs; i--) if (rack[i] == null) { left = i; break; }
        if (right >= 0 && (left < 0 || right - to <= to - left)) {
            for (int i = right; i > to; i--) rack[i] = rack[i - 1];
            rack[to] = t;
        } else if (left >= 0) {
            for (int i = left; i < to; i++) rack[i] = rack[i + 1];
            rack[to] = t;
        } else {
            rack[from] = rack[to];
            rack[to] = t;
        }
    }

    /** Lays the groups out left to right with a gap after each, then the rest. */
    public void arrange(List<List<Tile>> groups, List<Tile> rest) {
        // tidiest first: groups never split over the two rows; then just gaps; then packed
        Tile[] out = new Tile[SLOTS];
        if (!place(groups, rest, out, true, true)) {
            out = new Tile[SLOTS];
            if (!place(groups, rest, out, true, false)) {
                out = new Tile[SLOTS];
                place(groups, rest, out, false, false);
            }
        }
        System.arraycopy(out, 0, rack, 0, SLOTS);
    }

    private static boolean place(List<List<Tile>> groups, List<Tile> rest, Tile[] out, boolean gaps, boolean keepRows) {
        int p = 0;
        for (List<Tile> g : groups) {
            int col = p % COLS;
            if (keepRows && col + g.size() > COLS && g.size() <= COLS) p += COLS - col; // next row
            for (Tile t : g) { if (p >= SLOTS) return false; out[p++] = t; }
            if (gaps && p % COLS != 0) p++;
        }
        for (Tile t : rest) { if (p >= SLOTS) return false; out[p++] = t; }
        return true;
    }
}
