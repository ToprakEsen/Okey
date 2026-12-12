package io.github.toprakesen.okey.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/**
 * Splits a hand into sets (same number, different colours, 3-4 tiles) and runs (same colour,
 * consecutive, 3+ tiles), using okey tiles as wild cards. Exhaustive search with memoisation:
 * the hand is a 52-slot count table, and the lowest remaining tile is either left out or put in
 * every set/run it can start.
 * <ul>
 *   <li>COVER: as many tiles in sets/runs as possible (classic finish check, auto arrange)</li>
 *   <li>VALUE: highest total face value (101 opening)</li>
 *   <li>BOT: like COVER, plus credit for two-tile starts (bots' hand evaluation)</li>
 * </ul>
 */
public final class Solver {
    public enum Goal { COVER, VALUE, BOT }

    public static final int SET = 0, RUN = 1, PART = 2;
    static final int BIG = 1_000_000;
    private static final int WILD_FORCED = 52;

    /** A set/run in solver terms: the tile (colour*13 + number-1) each position stands for. */
    public static final class Group {
        public final int kind;
        public final int[] rep;
        public final boolean[] wild;
        public final int value;

        Group(int kind, int[] rep, boolean[] wild, int value) {
            this.kind = kind; this.rep = rep; this.wild = wild; this.value = value;
        }

        public int size() { return rep.length; }
    }

    public static final class Result {
        public final int score;
        public final boolean forcedUsed;
        public final List<Group> groups;

        Result(int score, boolean forcedUsed, List<Group> groups) {
            this.score = score; this.forcedUsed = forcedUsed; this.groups = groups;
        }

        /** Tiles in sets/runs (PART groups not counted). */
        public int covered() {
            int n = 0;
            for (Group g : groups) if (g.kind != PART) n += g.size();
            return n;
        }

        public int value() {
            int v = 0;
            for (Group g : groups) if (g.kind != PART) v += g.value;
            return v;
        }
    }

    private static final class Node {
        int score;
        Group group;
        Node next;
        boolean usedForced;
    }

    private static final Node EMPTY = new Node();

    private final boolean highOne;
    private final Goal goal;
    private final int[] cnt = new int[52];
    private int wilds;
    private int forced = -1;
    private final HashMap<String, Node> memo = new HashMap<>();

    // scratch for the run/set being built
    private final int[] posRep = new int[16];
    private final boolean[] posWild = new boolean[16];

    private Solver(boolean highOne, Goal goal) { this.highOne = highOne; this.goal = goal; }

    /**
     * @param highOne  classic okey: 12-13-1 is a run (101: it is not)
     * @param forcedTile  a tile that must end up in a set/run if at all possible (101: the
     *                    discard just taken); null for none
     */
    public static Result solve(List<Tile> tiles, Jokers j, boolean highOne, Goal goal, Tile forcedTile) {
        Solver s = new Solver(highOne, goal);
        for (Tile t : tiles) {
            if (j.isWild(t)) s.wilds++;
            else s.cnt[j.idx(t)]++;
        }
        if (forcedTile != null) s.forced = j.isWild(forcedTile) ? WILD_FORCED : j.idx(forcedTile);
        Node n = s.run(forcedTile != null);
        List<Group> groups = new ArrayList<>();
        boolean used = false;
        int score = n.score;
        for (Node x = n; x != null && x != EMPTY; x = x.next) {
            if (x.group != null) groups.add(x.group);
            if (x.usedForced) used = true;
        }
        if (used) score -= BIG;
        return new Result(score, used, groups);
    }

    private Node run(boolean pending) {
        int i = 0;
        while (i < 52 && cnt[i] == 0) i++;
        if (i == 52) return EMPTY;

        char[] k = new char[54];
        for (int x = 0; x < 52; x++) k[x] = (char) ('0' + cnt[x]);
        k[52] = (char) ('0' + wilds);
        k[53] = pending ? '1' : '0';
        String key = new String(k);
        Node cached = memo.get(key);
        if (cached != null) return cached;

        // leave the tile out
        cnt[i]--;
        Node rest = run(pending);
        cnt[i]++;
        Node best = new Node();
        best.score = rest.score;
        best.next = rest;
        bestRef = best;
        curPending = pending;

        int c0 = i / 13, n0 = i % 13 + 1;
        enumerateSets(i, c0, n0);
        enumerateRuns(i, c0, n0);

        memo.put(key, bestRef);
        return bestRef;
    }

    // state of the group search for the current node (restored around recursive calls)
    private Node bestRef;
    private boolean curPending;

    private void enumerateSets(int i, int c0, int n0) {
        int[] others = new int[3];
        int no = 0;
        for (int c = c0 + 1; c < 4; c++) if (cnt[c * 13 + n0 - 1] > 0) others[no++] = c;
        for (int mask = 0; mask < (1 << no); mask++) {
            int k = Integer.bitCount(mask);
            for (int w = 0; w <= wilds; w++) {
                int size = 1 + k + w;
                boolean part = goal == Goal.BOT && size == 2 && w == 0;
                if (!part && (size < 3 || size > 4)) continue;
                int[] rep = new int[size];
                boolean[] wild = new boolean[size];
                boolean[] usedColor = new boolean[4];
                int p = 0;
                rep[p++] = i; usedColor[c0] = true;
                for (int b = 0; b < no; b++)
                    if ((mask & (1 << b)) != 0) { rep[p++] = others[b] * 13 + n0 - 1; usedColor[others[b]] = true; }
                for (int x = 0; x < w; x++) {
                    int c = 0;
                    while (usedColor[c]) c++;
                    usedColor[c] = true;
                    rep[p] = c * 13 + n0 - 1; wild[p] = true; p++;
                }
                // apply
                for (int x = 0; x < size; x++) if (!wild[x]) cnt[rep[x]]--;
                wilds -= w;
                consider(part ? PART : SET, rep, wild, n0 * size, w);
                wilds += w;
                for (int x = 0; x < size; x++) if (!wild[x]) cnt[rep[x]]++;
            }
        }
    }

    private void enumerateRuns(int i, int c0, int n0) {
        int base = c0 * 13;
        // the tile as the first real tile, possibly after some okeys standing for lower numbers
        for (int lead = 0; lead <= wilds && lead < n0; lead++) {
            int s = n0 - lead;
            for (int x = 0; x < lead; x++) { posRep[x] = base + s + x - 1; posWild[x] = true; }
            posRep[lead] = i; posWild[lead] = false;
            cnt[i]--; wilds -= lead;
            extendUp(base, s, n0 + 1, lead + 1);
            cnt[i]++; wilds += lead;
        }
        // bots: two-tile starts (5-6, 5-7)
        if (goal == Goal.BOT) {
            for (int gap = 1; gap <= 2; gap++) {
                int n2 = n0 + gap;
                if (n2 > 13 || cnt[base + n2 - 1] == 0) continue;
                cnt[i]--; cnt[base + n2 - 1]--;
                consider(PART, new int[]{i, base + n2 - 1}, new boolean[2], n0 + n2, 0);
                cnt[i]++; cnt[base + n2 - 1]++;
            }
        }
        // classic: the 1 above the 13 (12-13-1)
        if (highOne && n0 == 1) {
            cnt[i]--;
            extendDown(base, 13, 1, i);
            cnt[i]++;
        }
    }

    /** Run from s, positions [s, p) chosen; try to stop here and to add position p. */
    private void extendUp(int base, int s, int p, int len) {
        if (len >= 3) {
            int[] rep = new int[len];
            boolean[] wild = new boolean[len];
            int value = 0, w = 0;
            for (int x = 0; x < len; x++) {
                rep[x] = posRep[x]; wild[x] = posWild[x];
                int num = s + x;
                value += num == 14 ? 1 : num;
                if (wild[x]) w++;
            }
            consider(RUN, rep, wild, value, w);
        }
        int max = highOne && s > 1 ? 14 : 13;
        if (p > max) return;
        int idx = p == 14 ? base : base + p - 1;
        if (cnt[idx] > 0) {
            cnt[idx]--;
            posRep[len] = idx; posWild[len] = false;
            extendUp(base, s, p + 1, len + 1);
            cnt[idx]++;
        }
        if (wilds > 0) {
            wilds--;
            posRep[len] = idx; posWild[len] = true;
            extendUp(base, s, p + 1, len + 1);
            wilds++;
        }
    }

    /** Run ending with the 1 used as 14; positions (p, 13] chosen downward, stored reversed. */
    private void extendDown(int base, int p, int len, int oneIdx) {
        if (len >= 3) {
            int[] rep = new int[len];
            boolean[] wild = new boolean[len];
            int value = 0, w = 0;
            // ascending: positions p+1 .. 13, then the 1
            int below = len - 1;
            for (int x = 0; x < below; x++) {
                rep[x] = posRep[below - 1 - x]; wild[x] = posWild[below - 1 - x];
                value += p + 1 + x;
                if (wild[x]) w++;
            }
            rep[below] = oneIdx; wild[below] = false; value += 1;
            consider(RUN, rep, wild, value, w);
        }
        if (p < 2) return; // the 1 cannot be both ends
        int idx = base + p - 1;
        int slot = len - 1;
        if (cnt[idx] > 0) {
            cnt[idx]--;
            posRep[slot] = idx; posWild[slot] = false;
            extendDown(base, p - 1, len + 1, oneIdx);
            cnt[idx]++;
        }
        if (wilds > 0) {
            wilds--;
            posRep[slot] = idx; posWild[slot] = true;
            extendDown(base, p - 1, len + 1, oneIdx);
            wilds++;
        }
    }

    /** The current counts already have the group removed. */
    private void consider(int kind, int[] rep, boolean[] wild, int value, int wildsUsed) {
        boolean pending = curPending;
        boolean usesForced = false;
        if (pending) {
            if (forced == WILD_FORCED) usesForced = wildsUsed > 0;
            else for (int x = 0; x < rep.length; x++) if (!wild[x] && rep[x] == forced) { usesForced = true; break; }
        }
        Node saveBest = bestRef;
        // the nested search builds its own runs in the same scratch arrays
        int[] saveRep = posRep.clone();
        boolean[] saveWild = posWild.clone();
        Node sub = run(pending && !usesForced);
        System.arraycopy(saveRep, 0, posRep, 0, saveRep.length);
        System.arraycopy(saveWild, 0, posWild, 0, saveWild.length);
        bestRef = saveBest;
        curPending = pending;

        int gs;
        switch (goal) {
            case COVER: gs = kind == PART ? 0 : rep.length; break;
            case VALUE: gs = kind == PART ? 0 : value; break;
            default: gs = kind == PART ? 70 : rep.length * 100; break;
        }
        int score = gs + sub.score + (usesForced ? BIG : 0);
        if (score > bestRef.score) {
            Node n = new Node();
            n.score = score;
            n.group = new Group(kind, rep.clone(), wild.clone(), value);
            n.next = sub;
            n.usedForced = usesForced;
            bestRef = n;
        }
    }

    // ------------------------------------------------------------------ helpers on real tiles

    /** Turns solver groups back into the actual tiles of the hand (sets/runs only, PART skipped). */
    public static List<List<Tile>> realize(List<Group> groups, List<Tile> hand, Jokers j, Tile prefer) {
        List<Tile> pool = new ArrayList<>(hand);
        if (prefer != null && pool.remove(prefer)) pool.add(0, prefer);
        List<List<Tile>> out = new ArrayList<>();
        for (Group g : groups) {
            if (g.kind == PART) continue;
            List<Tile> l = new ArrayList<>();
            for (int x = 0; x < g.size(); x++) {
                Tile pick = null;
                for (Tile t : pool) {
                    if (g.wild[x] ? j.isWild(t) : (!j.isWild(t) && j.idx(t) == g.rep[x])) { pick = t; break; }
                }
                if (pick == null) throw new IllegalStateException("realize: missing tile");
                pool.remove(pick);
                l.add(pick);
            }
            out.add(l);
        }
        return out;
    }

    /** Best number of pairs (two identical tiles; an okey pairs with anything). */
    public static int pairCount(List<Tile> tiles, Jokers j) {
        return pairGroups(tiles, j).size();
    }

    public static List<List<Tile>> pairGroups(List<Tile> tiles, Jokers j) {
        List<List<Tile>> out = new ArrayList<>();
        List<Tile> wild = new ArrayList<>();
        List<Tile>[] by = bucket(tiles, j, wild);
        List<Tile> singles = new ArrayList<>();
        for (List<Tile> b : by) {
            if (b == null) continue;
            int x = 0;
            for (; x + 1 < b.size(); x += 2) out.add(new ArrayList<>(List.of(b.get(x), b.get(x + 1))));
            if (x < b.size()) singles.add(b.get(x));
        }
        // okeys pair with the highest singles first (101: those cost most)
        singles.sort((a, b) -> j.n(b) - j.n(a));
        int w = 0;
        for (Tile s : singles) {
            if (w >= wild.size()) break;
            out.add(new ArrayList<>(List.of(s, wild.get(w++))));
        }
        if (wild.size() - w >= 2) out.add(new ArrayList<>(List.of(wild.get(w), wild.get(w + 1))));
        return out;
    }

    @SuppressWarnings("unchecked")
    private static List<Tile>[] bucket(List<Tile> tiles, Jokers j, List<Tile> wildOut) {
        List<Tile>[] by = new List[52];
        for (Tile t : tiles) {
            if (j.isWild(t)) { wildOut.add(t); continue; }
            int i = j.idx(t);
            if (by[i] == null) by[i] = new ArrayList<>();
            by[i].add(t);
        }
        return by;
    }

    /** Classic: do these 14 tiles finish (all in sets/runs, or seven pairs)? */
    public static boolean classicWin(List<Tile> tiles, Jokers j) {
        if (tiles.size() % 2 == 0 && pairCount(tiles, j) * 2 == tiles.size()) return true;
        return solve(tiles, j, true, Goal.COVER, null).score == tiles.size();
    }

    public static boolean classicPairsWin(List<Tile> tiles, Jokers j) {
        return tiles.size() % 2 == 0 && pairCount(tiles, j) * 2 == tiles.size();
    }

    /** Sorts tiles by colour then number (okeys last). */
    public static void sortPlain(List<Tile> l, Jokers j) {
        Collections.sort(l, (a, b) -> {
            boolean wa = j.isWild(a), wb = j.isWild(b);
            if (wa != wb) return wa ? 1 : -1;
            if (j.c(a) != j.c(b)) return j.c(a) - j.c(b);
            return j.n(a) - j.n(b);
        });
    }
}
