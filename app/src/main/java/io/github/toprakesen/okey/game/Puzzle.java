package io.github.toprakesen.okey.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One moment of a real game (played by bots, see tools/puzzles) with a question: OPEN - put melds worth 101 together by hand;
 * WAIT - classic: discard the tile that leaves the most tiles to finish with; FINISH - 101: end the hand in this turn.
 */
public final class Puzzle {
    public enum Kind {
        OPEN("Elini aç", "Taşları yan yana diz, perlerin toplamını 101'e ulaştır"),
        WAIT("Tek taşa kal", "Öyle bir taş at ki seni en çok taş bitirsin"),
        FINISH("Bu turda bitir", "İşle, per aç, okeyi al: elinde tek taş bırak ve onu at");

        public final String title, task;
        Kind(String title, String task) { this.title = title; this.task = task; }
    }

    public static final int PLACES = 100;

    public final Kind kind;
    /** Where its stars are kept (every kind has a hundred places, so that new puzzles move nothing), and its place among its kind. */
    public final int index, number;
    private final String save;
    /** WAIT: for each tile of the hand (its id), how many unseen tiles finish the hand once it is gone. */
    public final Map<Integer, Integer> waits = new HashMap<>();

    private Puzzle(Kind kind, int index, int number, String head, String save) {
        this.kind = kind; this.index = index; this.number = number; this.save = save;
        String[] f = head.split(" ");
        if (f.length > 1) for (String x : f[1].split(",")) {
            String[] v = x.split(":");
            waits.put(Integer.parseInt(v[0]), Integer.parseInt(v[1]));
        }
    }

    /** Every puzzle starts with a line "=KIND ..."; what follows is Game.save. */
    public static List<Puzzle> read(String text) {
        List<Puzzle> out = new ArrayList<>();
        int[] n = new int[Kind.values().length];
        for (String part : ("\n" + text.replace("\r", "")).split("\n=")) {
            if (part.trim().isEmpty()) continue;
            int nl = part.indexOf('\n');
            String head = part.substring(0, nl);
            Kind k = Kind.valueOf(head.split(" ")[0]);
            int no = ++n[k.ordinal()];
            out.add(new Puzzle(k, k.ordinal() * PLACES + no - 1, no, head, part.substring(nl + 1)));
        }
        return out;
    }

    public Game game(String me) {
        String name;
        try { name = java.net.URLEncoder.encode(me, "UTF-8"); } catch (java.io.UnsupportedEncodingException e) { throw new IllegalStateException(e); }
        return Game.load(save.replaceFirst("(?m)^p0=[^|]*", java.util.regex.Matcher.quoteReplacement("p0=" + name)), 1);
    }

    /** WAIT: the most tiles any discard leaves. */
    public int best() {
        int b = 0;
        for (int v : waits.values()) b = Math.max(b, v);
        return b;
    }

    // ------------------------------------------------------------------ OPEN

    /** The melds the human has put side by side on the rack: those worth the most in every row of tiles without a gap. */
    public static List<List<Tile>> arranged(Player p, Jokers j) {
        List<List<Tile>> out = new ArrayList<>();
        for (int row = 0; row < Player.ROWS; row++)
            for (int c = 0; c < Player.COLS; ) {
                if (p.rack[row * Player.COLS + c] == null) { c++; continue; }
                List<Tile> line = new ArrayList<>();
                while (c < Player.COLS && p.rack[row * Player.COLS + c] != null) line.add(p.rack[row * Player.COLS + c++]);
                split(line, j, out);
            }
        return out;
    }

    private static void split(List<Tile> line, Jokers j, List<List<Tile>> out) {
        int n = line.size();
        int[] best = new int[n + 1], from = new int[n + 1];
        for (int i = 1; i <= n; i++) {
            best[i] = best[i - 1];
            from[i] = -1;
            for (int k = Math.max(0, i - 13); k <= i - 3; k++) {
                Meld m = Meld.build(line.subList(k, i), j, false, 0, false);
                if (m != null && best[k] + m.value() > best[i]) { best[i] = best[k] + m.value(); from[i] = k; }
            }
        }
        List<List<Tile>> found = new ArrayList<>();
        for (int i = n; i > 0; ) if (from[i] < 0) i--; else { found.add(0, new ArrayList<>(line.subList(from[i], i))); i = from[i]; }
        out.addAll(found);
    }

    /** All tiles in a row, by colour or by number: what the sorting keys do here, without giving the melds away. */
    public static void plain(Player p, Jokers j, boolean byNumber) {
        List<Tile> h = p.hand();
        Solver.sortPlain(h, j);
        if (byNumber) h.sort(java.util.Comparator.comparingInt(t -> j.isWild(t) ? 99 : j.n(t)));
        p.arrange(new ArrayList<>(), h);
    }

    public static int value(List<List<Tile>> groups, Jokers j) {
        int v = 0;
        for (List<Tile> g : groups) v += Meld.build(g, j, false, 0, false).value();
        return v;
    }

    // ------------------------------------------------------------------ WAIT

    /** For each different tile of these 15: how many tiles nobody has shown yet finish the hand once it is discarded. */
    static Map<Integer, Integer> waits(Game g) {
        List<Tile> h = g.players[0].hand();
        int[][] seen = g.seen();
        Map<Integer, Tile> unseen = new HashMap<>(); // face -> one of them
        for (Tile t : Tile.fullSet()) unseen.putIfAbsent(face(t), t);
        Map<Integer, Integer> out = new HashMap<>(), known = new HashMap<>();
        for (Tile d : h) {
            if (known.containsKey(face(d))) { out.put(d.id, known.get(face(d))); continue; }
            List<Tile> rest = new ArrayList<>(h);
            rest.remove(d);
            int n = 0;
            if (near(rest, g.jokers)) for (Map.Entry<Integer, Tile> e : unseen.entrySet()) {
                int left = 2 - seen[0][e.getKey()] - seen[1][e.getKey()];
                if (left <= 0) continue;
                rest.add(e.getValue());
                if (finishes(rest, g.jokers)) n += left;
                rest.remove(rest.size() - 1);
            }
            known.put(face(d), n);
            out.put(d.id, n);
        }
        return out;
    }

    private static int face(Tile t) { return t.fake ? 52 : t.color * 13 + t.num - 1; }

    /** Can one more tile finish these 14? */
    private static boolean near(List<Tile> h, Jokers j) {
        return Solver.solve(h, j, true, Solver.Goal.COVER, null).score >= 10 || Solver.pairCount(h, j) >= 6;
    }

    static boolean finishes(List<Tile> h15, Jokers j) {
        if (Solver.solve(h15, j, true, Solver.Goal.COVER, null).score < 14 && Solver.pairCount(h15, j) < 7) return false;
        Set<Integer> tried = new HashSet<>();
        for (Tile t : h15) {
            if (!tried.add(face(t))) continue;
            List<Tile> rest = new ArrayList<>(h15);
            rest.remove(t);
            if (Solver.classicWin(rest, j)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ FINISH

    /** One step to the end of the hand: a tile onto a meld (or in the place of its okey), or a new meld. */
    public static final class Step {
        /** On the table; -1 = a new meld. */
        public final int meld;
        public final boolean swap;
        public final List<Tile> tiles;
        Step(int meld, boolean swap, List<Tile> tiles) { this.meld = meld; this.swap = swap; this.tiles = tiles; }
    }

    /** The steps that leave one tile in the human's hand, or null when there is no way (or the search takes too long). */
    public static List<Step> finish(Game g) {
        List<Meld> table = new ArrayList<>();
        for (Meld m : g.table) table.add(m.copy(g.jokers));
        Search s = new Search(g.jokers);
        return s.go(g.players[0].hand(), table) ? s.path : null;
    }

    private static final class Search {
        private final Jokers j;
        private final Set<String> dead = new HashSet<>();
        final List<Step> path = new ArrayList<>();
        private int nodes;

        Search(Jokers j) { this.j = j; }

        private static String key(List<Tile> hand, List<Meld> table) {
            int[] ids = new int[hand.size()];
            for (int i = 0; i < ids.length; i++) ids[i] = hand.get(i).id;
            java.util.Arrays.sort(ids);
            StringBuilder b = new StringBuilder();
            for (int i : ids) b.append((char) (i + 33));
            for (Meld m : table) { b.append('|'); for (Tile t : m.tiles) b.append((char) (t.id + 33)); }
            return b.toString();
        }

        boolean go(List<Tile> hand, List<Meld> table) {
            if (hand.size() == 1) return true;
            if (++nodes > 60000 || !dead.add(key(hand, table))) return false;
            // okeys first, then tiles that go somewhere, then new melds
            for (int pass = 0; pass < 2; pass++)
                for (Tile t : hand) for (int i = 0; i < table.size(); i++) {
                    Meld m = table.get(i);
                    if (pass == 0 ? m.okeyFor(t, j) < 0 : m.okeyFor(t, j) >= 0 || m.canAdd(t, j) == 0) continue;
                    List<Tile> h = new ArrayList<>(hand);
                    List<Meld> tb = new ArrayList<>(table);
                    Meld c = m.copy(j);
                    tb.set(i, c);
                    h.remove(t);
                    if (pass == 0) h.add(c.takeOkey(t, j)); else c.add(t, j);
                    if (step(new Step(i, pass == 0, List.of(t)), h, tb)) return true;
                }
            int n = hand.size();
            for (int mask = 1; mask < 1 << n; mask++) {
                int k = Integer.bitCount(mask);
                if (k < 3 || k >= n || k > 5) continue; // longer runs: three first, the others are added
                List<Tile> lay = new ArrayList<>(), h = new ArrayList<>();
                for (int i = 0; i < n; i++) (((mask >> i) & 1) == 1 ? lay : h).add(hand.get(i));
                Meld m = Meld.build(lay, j, false, 0, false);
                if (m == null) continue;
                List<Meld> tb = new ArrayList<>(table);
                tb.add(m);
                if (step(new Step(-1, false, lay), h, tb)) return true;
            }
            return false;
        }

        private boolean step(Step s, List<Tile> h, List<Meld> tb) {
            path.add(s);
            if (go(h, tb)) return true;
            path.remove(path.size() - 1);
            return false;
        }
    }

    // ------------------------------------------------------------------ what was solved

    /** Stars of every puzzle as digits; what is missing or strange counts as unsolved. */
    public static int stars(String done, int i) {
        char c = done == null || i >= done.length() ? '0' : done.charAt(i);
        return c >= '0' && c <= '3' ? c - '0' : 0;
    }

    /** With this result; a better one is never lost. */
    public static String with(String done, int i, int stars) {
        StringBuilder b = new StringBuilder();
        for (int k = 0; k < Kind.values().length * PLACES; k++) b.append(k == i ? Math.max(stars, stars(done, k)) : stars(done, k));
        return b.toString();
    }

    /** Playable: solved ones and the next three of its kind. */
    public static boolean open(List<Puzzle> all, String done, Puzzle p) {
        int ahead = 0;
        for (Puzzle q : all) if (q.kind == p.kind && q.number < p.number && stars(done, q.index) == 0) ahead++;
        return ahead < 3;
    }
}