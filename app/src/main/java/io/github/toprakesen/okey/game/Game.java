package io.github.toprakesen.okey.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * One game of classic okey or 101 for four seats. Seat 0 is the human; play goes 0 → 1 → 2 → 3
 * (counter-clockwise: bottom, right, top, left). Every action returns null when it was done, or a
 * message saying why it is not allowed.
 */
public final class Game {
    public enum Mode { CLASSIC, YUZBIR }
    public enum Phase { DRAW, PLAY, HAND_OVER, GAME_OVER }

    public enum EvType { DEAL, DRAW_STOCK, TAKE_DISCARD, RETURN_DISCARD, DISCARD, SHOW, OPEN, MELD, ADD, TAKE_OKEY, PENALTY, HAND_END }

    public static final class Event {
        public final EvType type;
        public final int player;
        public final Tile tile;
        public final String text;
        /** TAKE_OKEY: where on the table the okey was. */
        public int meld = -1, pos = -1;

        Event(EvType type, int player, Tile tile, String text) {
            this.type = type; this.player = player; this.tile = tile; this.text = text;
        }
    }

    public interface Listener { void onEvent(Event e); }

    public static final class HandResult {
        public int winner = -1;
        public String title = "", detail = "";
        public final int[] delta = new int[4];
        public final int[] totals = new int[4];
        public boolean gameOver;
        /** How it was won: with the okey as last tile, with pairs, or opened and finished in one turn (elden). */
        public boolean okey, pairs, inOne;
        public int[] ranking;
        public List<Tile> winningHand = new ArrayList<>();
    }

    public static final int OPEN_MIN = 101, OPEN_PAIRS = 5;

    public final Mode mode;
    /** 101 only: seats 0+2 and 1+3 play as teams (eşli). */
    public final boolean partners;
    /** 101 only: every opening has to beat the earlier ones, points and pairs separately (katlamalı). */
    public final boolean doubling;
    /** 101 only: whoever laid an okey that a rival takes off the table writes 101. */
    public boolean okeyPenalty;
    /** 101 only: the least an opening has to be worth, and the least number of pairs. */
    public int openMin = OPEN_MIN, openPairs = OPEN_PAIRS;
    /** Who laid each okey on the table (tile id to seat). */
    private final java.util.TreeMap<Integer, Integer> okeyBy = new java.util.TreeMap<>();
    public final Player[] players = new Player[4];
    public final ArrayList<Tile> stock = new ArrayList<>();
    @SuppressWarnings("unchecked")
    public final ArrayList<Tile>[] discards = new ArrayList[]{new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>()};
    public final ArrayList<Meld> table = new ArrayList<>();
    public Tile indicator;
    public Jokers jokers;
    public int dealer, turn, turnCount;
    public Phase phase = Phase.HAND_OVER;
    /** 101: the discard just taken, which has to be laid this turn. */
    public Tile mustUse;
    public final int handsTotal, startPoints;
    public int handNo;
    public HandResult last;
    /** The human's turns of this hand, for the summary afterwards. */
    public Review review = new Review();
    private final int[] showDelta = new int[4];
    private final Random rnd;
    private Listener listener;

    public Game(Mode mode, String[] names, int handsTotal, int startPoints, long seed) {
        this(mode, names, handsTotal, startPoints, seed, false, false);
    }

    public Game(Mode mode, String[] names, int handsTotal, int startPoints, long seed, boolean partners, boolean doubling) {
        this.mode = mode;
        this.partners = partners && mode == Mode.YUZBIR;
        this.doubling = doubling && mode == Mode.YUZBIR;
        this.handsTotal = handsTotal;
        this.startPoints = startPoints;
        this.rnd = new Random(seed);
        for (int i = 0; i < 4; i++) {
            players[i] = new Player(i, names[i], i == 0);
            players[i].total = mode == Mode.CLASSIC ? startPoints : 0;
        }
        dealer = rnd.nextInt(4);
    }

    public void setListener(Listener l) { listener = l; }

    // ------------------------------------------------------------------ the hand once more

    /** The table after an event, with everybody's tiles. */
    public static final class Frame {
        /** null: the hand was picked up here (a saved game). */
        public final EvType type;
        public final int player, turn, stock;
        public final Tile tile;
        public final String text;
        public final Tile[][] racks = new Tile[4][];
        public final List<List<Tile>> piles = new ArrayList<>();
        public final List<Meld> table = new ArrayList<>();
        public final boolean[] opened = new boolean[4];

        Frame(Game g, EvType type, int player, Tile tile, String text) {
            this.type = type; this.player = player; this.tile = tile; this.text = text;
            turn = g.turn;
            stock = g.stock.size();
            for (int i = 0; i < 4; i++) {
                racks[i] = g.players[i].hand().toArray(new Tile[0]);
                piles.add(new ArrayList<>(g.discards[i]));
                opened[i] = g.players[i].opened;
            }
            for (Meld m : g.table) table.add(m.copy(g.jokers));
        }
    }

    /** This hand so far, or null: nobody wants to see it again. */
    private ArrayList<Frame> tape;

    public List<Frame> tape() { return tape == null ? Collections.emptyList() : tape; }

    /** Keeps every hand from now on for watching it again. */
    public void startTape() {
        tape = new ArrayList<>();
        if (phase == Phase.DRAW || phase == Phase.PLAY) tape.add(new Frame(this, null, -1, null, null));
    }

    private void emit(EvType t, int p, Tile tile, String text) {
        if (tape != null) {
            if (t == EvType.DEAL) tape.clear();
            tape.add(new Frame(this, t, p, tile, text));
        }
        if (listener != null) listener.onEvent(new Event(t, p, tile, text));
    }

    public boolean classic() { return mode == Mode.CLASSIC; }

    public int starter() { return (dealer + 1) % 4; }

    public static int prev(int p) { return (p + 3) % 4; }

    /** Eşli: the seat across the table. */
    public static int partner(int p) { return (p + 2) % 4; }

    /** Eşli: team 0 (seats 0, 2) or team 1 (seats 1, 3). */
    public static int team(int p) { return p % 2; }

    public int teamTotal(int team) { return players[team].total + players[team + 2].total; }

    /** Points the next opening of this player needs: 101, or more after earlier openings (katlamalı). */
    public int pointsBar(int p) { return bar(p, openMin, false); }

    /** Pairs the next pairs opening of this player needs: 5, or more after earlier ones (katlamalı). */
    public int pairsBar(int p) { return bar(p, openPairs, true); }

    private int bar(int p, int base, boolean pairs) {
        if (!doubling) return base;
        // eşli: a team clears the bar once; the partner of an opener only needs the base
        if (partners && players[partner(p)].opened) return base;
        int bar = base;
        for (int q = 0; q < 4; q++) {
            if (q == p || (partners && q == partner(p))) continue;
            int v = pairs ? players[q].openPairs : players[q].openPoints;
            if (v > 0) bar = Math.max(bar, v + 1);
        }
        return bar;
    }

    /** Did the human (and partner) win the game? */
    public boolean humanWon() {
        if (phase != Phase.GAME_OVER) return false;
        if (partners) return classic() ? teamTotal(0) > teamTotal(1) : teamTotal(0) < teamTotal(1);
        return ranking()[0] == 0;
    }

    /** The discard this player may take: the top of the previous player's pile. */
    public Tile takeable(int p) {
        ArrayList<Tile> pile = discards[prev(p)];
        return pile.isEmpty() ? null : pile.get(pile.size() - 1);
    }

    // ------------------------------------------------------------------ taking a move back

    /** Everything a move of the human can change. */
    private final class Mark {
        final Tile[][] rack = new Tile[4][];
        final int[][] num = new int[4][];
        final boolean[][] flag = new boolean[4][];
        final List<List<Tile>> piles = new ArrayList<>();
        final List<Meld> melds = new ArrayList<>();
        final java.util.TreeMap<Integer, Integer> by = new java.util.TreeMap<>(okeyBy);
        final Tile must = mustUse;
        final int turn = Game.this.turn, count = turnCount;
        final Phase phase = Game.this.phase;
        final Review review = Game.this.review.copy();
        final int taped = tape == null ? 0 : tape.size();

        Mark() {
            for (int i = 0; i < 4; i++) {
                Player p = players[i];
                rack[i] = p.rack.clone();
                num[i] = new int[]{p.openTurn, p.openPoints, p.openPairs, p.handPenalty};
                flag[i] = new boolean[]{p.opened, p.pairsOpened, p.acted};
                piles.add(new ArrayList<>(discards[i]));
            }
            for (Meld m : table) melds.add(m.copy(jokers));
        }

        void back() {
            for (int i = 0; i < 4; i++) {
                Player p = players[i];
                System.arraycopy(rack[i], 0, p.rack, 0, Player.SLOTS);
                p.openTurn = num[i][0]; p.openPoints = num[i][1]; p.openPairs = num[i][2]; p.handPenalty = num[i][3];
                p.opened = flag[i][0]; p.pairsOpened = flag[i][1]; p.acted = flag[i][2];
                discards[i].clear();
                discards[i].addAll(piles.get(i));
            }
            table.clear();
            table.addAll(melds);
            okeyBy.clear();
            okeyBy.putAll(by);
            mustUse = must;
            Game.this.turn = turn;
            turnCount = count;
            Game.this.phase = phase;
            Game.this.review = review;
            while (tape != null && tape.size() > taped) tape.remove(tape.size() - 1);
        }
    }

    /** The human's moves that can still be taken back, last one last. */
    private final java.util.ArrayDeque<Mark> marks = new java.util.ArrayDeque<>();
    /** Several moves that are one for the human. */
    private boolean oneMove;

    private Mark mark(int p) { return p == 0 && !oneMove ? new Mark() : null; }

    private void done(Mark m) { if (m != null) marks.addLast(m); }

    /**
     * How many moves the human can take back. A tile drawn from the pile has been seen, so nothing before it can
     * be; a discard can be until the next player draws.
     */
    public int undoable() { return phase == Phase.DRAW || phase == Phase.PLAY ? marks.size() : 0; }

    /** Takes the human's last move back; false when there is none. */
    public boolean undo() {
        if (undoable() == 0) return false;
        marks.removeLast().back();
        return true;
    }

    /** Which tiles have come out, by colour * 13 + number - 1, the false okeys last: {out (discarded, laid, the indicator), in the human's hand}. */
    public int[][] seen() {
        int[][] n = new int[2][53];
        if (indicator != null) n[0][face(indicator)]++;
        for (List<Tile> pile : discards) for (Tile t : pile) n[0][face(t)]++;
        for (Meld m : table) for (Tile t : m.tiles) n[0][face(t)]++;
        for (Tile t : players[0].hand()) n[1][face(t)]++;
        return n;
    }

    private static int face(Tile t) { return t.fake ? 52 : t.color * 13 + t.num - 1; }

    // ------------------------------------------------------------------ hand flow

    public void startHand() {
        handNo++;
        table.clear();
        okeyBy.clear();
        marks.clear();
        mustUse = null;
        Arrays.fill(showDelta, 0);
        for (ArrayList<Tile> d : discards) d.clear();
        for (Player p : players) p.resetHand();
        stock.clear();

        List<Tile> all = Tile.fullSet();
        Collections.shuffle(all, rnd);
        for (int i = all.size() - 1; i >= 0; i--)
            if (!all.get(i).fake) { indicator = all.remove(i); break; }
        jokers = new Jokers(indicator);

        int base = classic() ? 14 : 21;
        int s = starter();
        for (int k = 0; k < 4; k++) {
            Player p = players[(s + k) % 4];
            int n = base + (k == 0 ? 1 : 0);
            List<Tile> got = new ArrayList<>();
            for (int x = 0; x < n; x++) got.add(all.remove(all.size() - 1));
            Solver.sortPlain(got, jokers);
            p.arrange(Collections.emptyList(), got);
        }
        stock.addAll(all);
        turn = s;
        turnCount = 0;
        phase = Phase.PLAY; // the starter has one tile more and only discards
        review = new Review();
        review.begin(this);
        emit(EvType.DEAL, s, null, null);
    }

    public void nextHand() {
        if (phase != Phase.HAND_OVER) return;
        dealer = (dealer + 1) % 4;
        startHand();
    }

    private void endTurn(int p) {
        turnCount++;
        turn = (p + 1) % 4;
        phase = Phase.DRAW;
        if (stock.isEmpty()) stockOut();
    }

    private String checkTurn(int p, Phase need) {
        if (phase == Phase.HAND_OVER || phase == Phase.GAME_OVER) return "El bitti.";
        if (turn != p) return "Sıra sende değil.";
        if (phase != need) return need == Phase.DRAW ? "Önce taş at." : "Önce taş çek.";
        return null;
    }

    // ------------------------------------------------------------------ drawing

    public String drawStock(int p, int slot) {
        String e = checkTurn(p, Phase.DRAW);
        if (e != null) return e;
        if (stock.isEmpty()) return "Yerde taş kalmadı.";
        Tile t = stock.remove(stock.size() - 1);
        marks.clear();
        players[p].add(t, slot);
        players[p].acted = true;
        phase = Phase.PLAY;
        if (p == 0) review.step(this, takeable(0), t);
        emit(EvType.DRAW_STOCK, p, t, null);
        return null;
    }

    public String takeDiscard(int p, int slot) {
        String e = checkTurn(p, Phase.DRAW);
        if (e != null) return e;
        Tile t = takeable(p);
        if (t == null) return "Alınacak taş yok.";
        if (!classic()) {
            e = discardUseError(p, t);
            if (e != null) return e;
        }
        marks.clear();
        done(mark(p));
        ArrayList<Tile> pile = discards[prev(p)];
        pile.remove(pile.size() - 1);
        players[p].add(t, slot);
        players[p].acted = true;
        if (!classic()) mustUse = t;
        phase = Phase.PLAY;
        if (p == 0) review.step(this, null, null);
        emit(EvType.TAKE_DISCARD, p, t, null);
        return null;
    }

    /** 101: puts the taken discard back (it could not be used after all). */
    public String returnDiscard(int p) {
        if (classic() || mustUse == null || turn != p || phase != Phase.PLAY) return "Geri bırakılacak taş yok.";
        Tile t = mustUse;
        if (!players[p].has(t)) return "Taş artık elinde değil.";
        marks.clear();
        players[p].remove(t);
        discards[prev(p)].add(t);
        mustUse = null;
        phase = Phase.DRAW;
        if (p == 0) review.undo();
        emit(EvType.RETURN_DISCARD, p, t, null);
        return null;
    }

    /** 101: can this player take this discard (and lay it this turn)? */
    public String discardUseError(int p, Tile t) {
        Player pl = players[p];
        List<Tile> h = pl.hand();
        h.add(t);
        if (!pl.opened) {
            Solver.Result r = Solver.solve(h, jokers, false, Solver.Goal.VALUE, t);
            if (r.forcedUsed && r.value() >= pointsBar(p)) return null;
            if (inAPair(h, t) && Solver.pairCount(h, jokers) >= pairsBar(p)) return null;
            return "Bu taşı almak için onunla birlikte hemen açman gerekir (" + pointsBar(p) + " ya da " + pairsBar(p) + " çift); elin yetmiyor.";
        }
        if (fitsTable(t)) return null;
        if (pl.pairsOpened) {
            if (inAPair(h, t)) return null;
        } else {
            if (Solver.solve(h, jokers, false, Solver.Goal.COVER, t).forcedUsed) return null;
            // a pair needs a third tile to discard
            if (pairsAllowed(p) && h.size() > 2 && mate(h, t) != null) return null;
        }
        return "Bu taşı bu el yere koyamazsın, alamazsın.";
    }

    /**
     * 101: may this player lay pairs now? Who opened with pairs always may; who opened with sets/runs
     * may as soon as somebody else at the table has opened with pairs.
     */
    public boolean pairsAllowed(int p) {
        if (classic() || !players[p].opened) return false;
        for (Player q : players) if (q.pairsOpened) return true;
        return false;
    }

    /** 101: this discard could only be laid as a pair with an okey (so taking it costs the okey). */
    boolean pairsOnlyWithOkey(int p, Tile t) {
        Player pl = players[p];
        if (!pl.opened || pl.pairsOpened || fitsTable(t)) return false;
        List<Tile> h = pl.hand();
        h.add(t);
        if (Solver.solve(h, jokers, false, Solver.Goal.COVER, t).forcedUsed) return false;
        Tile m = mate(h, t);
        return m != null && (jokers.isWild(m) || jokers.isWild(t));
    }

    /** What this tile makes a pair with: its twin, else an okey (an okey: the highest other tile); or null. */
    private Tile mate(List<Tile> h, Tile t) {
        Tile best = null;
        for (Tile x : h) {
            if (x == t) continue;
            if (jokers.isWild(t)) {
                if (!jokers.isWild(x) && (best == null || jokers.n(x) > jokers.n(best))) best = x;
            } else if (jokers.isWild(x)) {
                if (best == null) best = x;
            } else if (jokers.idx(x) == jokers.idx(t)) return x;
        }
        return best;
    }

    private boolean inAPair(List<Tile> h, Tile t) {
        for (List<Tile> g : Solver.pairGroups(h, jokers)) if (g.contains(t)) return true;
        return false;
    }

    public boolean fitsTable(Tile t) {
        for (Meld m : table) if (m.canAdd(t, jokers) != 0) return true;
        return takesOkey(t);
    }

    /** 101: does an okey on the table stand for this tile, so that the tile can be swapped for it? */
    public boolean takesOkey(Tile t) {
        for (Meld m : table) if (m.okeyFor(t, jokers) >= 0) return true;
        return false;
    }

    /** 101: a tile in this hand that can be swapped for an okey on the table, or null. */
    public Tile okeyTaker(int p) {
        if (!classic()) for (Tile t : players[p].hand()) if (takesOkey(t)) return t;
        return null;
    }

    // ------------------------------------------------------------------ discarding / finishing

    public String discard(int p, Tile t) {
        String e = checkTurn(p, Phase.PLAY);
        if (e != null) return e;
        Player pl = players[p];
        if (!pl.has(t)) return "Bu taş elinde değil.";
        if (mustUse != null) return "Aldığın taşı önce yere koymalısın (ya da geri bırak).";
        done(mark(p));
        if (p == 0) review.discarded(this, t);

        if (classic()) {
            pl.remove(t);
            discards[p].add(t);
            pl.acted = true;
            emit(EvType.DISCARD, p, t, null);
            endTurn(p);
            return null;
        }

        boolean finishing = pl.count() == 1;
        if (!finishing) {
            if (jokers.isWild(t)) penalty(p, "okey attı", t);
            else if (fitsTable(t)) penalty(p, "işlek taş attı", t);
        }
        pl.remove(t);
        discards[p].add(t);
        pl.acted = true;
        emit(EvType.DISCARD, p, t, null);
        if (finishing) winYuzbir(p, t);
        else endTurn(p);
        return null;
    }

    private void penalty(int p, String why, Tile t) {
        if (p == 0) {
            review.penalty(t);
            if (t == null) review.lostAt = tape().size() - 1;
        }
        players[p].handPenalty += 101;
        emit(EvType.PENALTY, p, null, told(p, why) + ": +101 ceza");
    }

    /** A sentence about what a player did ("okey attı"); the human is spoken to: "Okey attın". */
    private String told(int p, String did) {
        if (p != 0) return players[p].name + " " + did;
        return did.substring(0, 1).toUpperCase(new java.util.Locale("tr")) + did.substring(1) + "n";
    }

    /** 101: would discarding this tile cost a penalty? */
    public String discardPenalty(int p, Tile t) {
        if (classic() || players[p].count() == 1) return null;
        if (jokers.isWild(t)) return "Okeyi atmak 101 ceza puanı.";
        if (takesOkey(t)) return "Bu taşla yerdeki okey alınabilir; atmak 101 ceza puanı.";
        if (fitsTable(t)) return "Bu taş yerdeki bir pere işlenebilir; atmak 101 ceza puanı.";
        return null;
    }

    /** Classic: holding the tile that matches the indicator, before the first draw. */
    public boolean canShow(int p) {
        if (!classic()) return false;
        Player pl = players[p];
        if (pl.acted || pl.showedIndicator || phase == Phase.HAND_OVER || phase == Phase.GAME_OVER) return false;
        for (Tile t : pl.hand()) if (!t.fake && t.color == indicator.color && t.num == indicator.num) return true;
        return false;
    }

    public String showIndicator(int p) {
        if (!canShow(p)) return "Gösterge gösterilemez.";
        players[p].showedIndicator = true;
        for (int q = 0; q < 4; q++)
            if (q != p) { players[q].total -= 1; showDelta[q] -= 1; }
        emit(EvType.SHOW, p, indicator, told(p, "göstergeyi gösterdi"));
        return null;
    }

    /** Classic: discard this tile and show the remaining 14 as a finished hand. */
    public String finishClassic(int p, Tile t) {
        String e = checkTurn(p, Phase.PLAY);
        if (e != null) return e;
        if (!classic()) return "101'de son taşı atınca el biter.";
        Player pl = players[p];
        if (!pl.has(t)) return "Bu taş elinde değil.";
        List<Tile> rest = pl.hand();
        rest.remove(t);
        if (!Solver.classicWin(rest, jokers)) return "Bu taşı atınca el bitmiyor.";
        boolean pairs = Solver.classicPairsWin(rest, jokers) && Solver.solve(rest, jokers, true, Solver.Goal.COVER, null).score != rest.size();
        boolean okey = jokers.isWild(t);
        pl.remove(t);
        discards[p].add(t);
        emit(EvType.DISCARD, p, t, null);

        int pts = 2 * (okey ? 2 : 1) * (pairs ? 2 : 1);
        HandResult r = new HandResult();
        r.winner = p;
        r.winningHand = rest;
        r.okey = okey;
        r.pairs = pairs;
        r.title = told(p, okey && pairs ? "çiftten okey atarak bitti" : okey ? "okey atarak bitti" : pairs ? "çifte bitti" : "eli bitirdi") + "!";
        r.detail = "Diğer oyunculardan " + pts + " puan düştü.";
        for (int q = 0; q < 4; q++) if (q != p) r.delta[q] = -pts;
        finishHand(r);
        return null;
    }

    /** Classic: which tile (if any) finishes the hand when discarded; an okey first (double). */
    public Tile finishingTile(int p) {
        List<Tile> h = players[p].hand();
        Tile found = null;
        Set<Integer> seen = new HashSet<>();
        for (Tile t : h) {
            int key = jokers.isWild(t) ? -1 : jokers.idx(t);
            if (!seen.add(key)) continue;
            List<Tile> rest = new ArrayList<>(h);
            rest.remove(t);
            if (Solver.classicWin(rest, jokers)) {
                if (jokers.isWild(t)) return t;
                if (found == null) found = t;
            }
        }
        return found;
    }

    // ------------------------------------------------------------------ 101: laying tiles

    public String open(int p, List<List<Tile>> groups) {
        String e = layCheck(p, groups);
        if (e != null) return e;
        Player pl = players[p];
        if (pl.opened) return "Zaten açtın.";
        List<Meld> ms = new ArrayList<>();
        int total = 0;
        for (List<Tile> g : groups) {
            Meld m = Meld.build(g, jokers, false, p, false);
            if (m == null) return "Geçersiz per: " + g;
            ms.add(m);
            total += m.value();
        }
        int need = pointsBar(p);
        if (total < need) return "Açmak için en az " + need + " gerekli (şu an " + total + ").";
        done(mark(p));
        place(p, groups, ms);
        pl.opened = true;
        pl.openTurn = turnCount;
        pl.openPoints = total;
        if (p == 0) review.opened(total, false);
        emit(EvType.OPEN, p, null, told(p, total + " ile açtı"));
        return null;
    }

    public String openPairs(int p, List<List<Tile>> groups) {
        String e = layCheck(p, groups);
        if (e != null) return e;
        Player pl = players[p];
        if (pl.opened) return "Zaten açtın.";
        int need = pairsBar(p);
        if (groups.size() < need) return "Çiftten açmak için en az " + need + " çift gerekli (" + groups.size() + " var).";
        List<Meld> ms = new ArrayList<>();
        for (List<Tile> g : groups) {
            Meld m = Meld.build(g, jokers, false, p, true);
            if (m == null || m.kind != Meld.PAIR) return "Geçersiz çift: " + g;
            ms.add(m);
        }
        done(mark(p));
        place(p, groups, ms);
        pl.opened = pl.pairsOpened = true;
        pl.openTurn = turnCount;
        pl.openPairs = groups.size();
        if (p == 0) review.opened(groups.size(), true);
        emit(EvType.OPEN, p, null, told(p, groups.size() + " çiftle açtı"));
        return null;
    }

    /** After opening: lay one more set/run, or a pair (see {@link #pairsAllowed}; pair openers: only pairs). */
    public String layMeld(int p, List<Tile> tiles) {
        List<List<Tile>> one = new ArrayList<>();
        one.add(tiles);
        String e = layCheck(p, one);
        if (e != null) return e;
        Player pl = players[p];
        if (!pl.opened) return "Önce elini açmalısın.";
        Meld m = Meld.build(tiles, jokers, false, p, true);
        if (m == null) return pl.pairsOpened || tiles.size() == 2 && pairsAllowed(p) ? "Bu taşlar çift değil." : "Bu taşlar geçerli bir per değil.";
        if (m.kind == Meld.PAIR && !pairsAllowed(p)) return "Çift koyabilmen için masada çiftten açan biri olmalı.";
        if (pl.pairsOpened && m.kind != Meld.PAIR) return "Çiftten açtığın için yalnız çift koyabilirsin (perlere işleyebilirsin).";
        List<Meld> ms = new ArrayList<>();
        ms.add(m);
        done(mark(p));
        place(p, one, ms);
        emit(EvType.MELD, p, null, null);
        return null;
    }

    /** Lays several melds as one move; the last thing that went wrong, or null. */
    public String layMelds(int p, List<List<Tile>> groups) {
        Mark m = mark(p);
        String err = null;
        boolean laid = false;
        oneMove = true;
        for (List<Tile> g : groups) {
            String e = layMeld(p, g);
            if (e != null) err = e; else laid = true;
        }
        oneMove = false;
        if (laid) done(m);
        return err;
    }

    /** Adds the tile to a meld; if an okey stands there for this very tile, the player gets the okey instead. */
    public String addToMeld(int p, Tile t, int meldIndex) {
        String e = checkTurn(p, Phase.PLAY);
        if (e != null) return e;
        if (classic()) return "Klasik okeyde yere taş konmaz.";
        Player pl = players[p];
        if (!pl.opened) return "İşlemek için önce elini açmalısın.";
        if (!pl.has(t)) return "Bu taş elinde değil.";
        if (meldIndex < 0 || meldIndex >= table.size()) return "Per yok.";
        Meld m = table.get(meldIndex);
        int pos = m.okeyFor(t, jokers);
        if (pos >= 0) {
            done(mark(p));
            int slot = pl.slotOf(t);
            Tile okey = m.takeOkey(t, jokers);
            pl.remove(t);
            pl.add(okey, slot);
            if (t == mustUse) mustUse = null;
            if (listener != null) {
                Event ev = new Event(EvType.TAKE_OKEY, p, okey, told(p, "yerdeki okeyi aldı"));
                ev.meld = meldIndex;
                ev.pos = pos;
                listener.onEvent(ev);
            }
            if (tape != null) tape.add(new Frame(this, EvType.TAKE_OKEY, p, okey, told(p, "yerdeki okeyi aldı")));
            Integer by = okeyBy.remove(okey.id);
            int from = by != null ? by : m.owner;
            // taking back your own (or, eşli, your partner's) okey costs nobody anything
            if (okeyPenalty && from != p && !(partners && from == partner(p))) penalty(from, "okeyini kaptırdı", null);
            return null;
        }
        if (m.canAdd(t, jokers) == 0) return "Bu taş bu pere işlenemez.";
        if (pl.count() <= 1) return "Son taşını atarak bitirmelisin.";
        done(mark(p));
        m.add(t, jokers);
        if (jokers.isWild(t)) okeyBy.put(t.id, p);
        pl.remove(t);
        if (t == mustUse) mustUse = null;
        emit(EvType.ADD, p, t, null);
        return null;
    }

    /** 101: tiles in this player's hand that could be added to a meld on the table (okeys left out). */
    public List<Tile> fittingTiles(int p) {
        List<Tile> out = new ArrayList<>();
        if (classic() || table.isEmpty()) return out;
        for (Tile t : players[p].hand()) if (!jokers.isWild(t) && fitsTable(t)) out.add(t);
        return out;
    }

    /**
     * 101 "hızlı işle": adds every tile that fits a meld on the table, again and again (an added tile
     * can make room for the next: 6 then 5), keeping one tile to discard. Tiles an okey on the table
     * stands for are swapped for it. Okeys stay in hand.
     * Returns how many tiles were added, or -1 with nothing done when it is not allowed now.
     */
    public int quickAdd(int p) {
        if (classic() || checkTurn(p, Phase.PLAY) != null || !players[p].opened) return -1;
        int added = 0;
        Mark before = mark(p);
        oneMove = true;
        boolean progress = true;
        while (progress) {
            progress = false;
            for (Tile t : players[p].hand()) {
                if (jokers.isWild(t)) continue;
                boolean swap = takesOkey(t);
                if (!swap && players[p].count() <= 1) break;
                for (int i = 0; i < table.size(); i++) {
                    Meld m = table.get(i);
                    if ((swap ? m.okeyFor(t, jokers) >= 0 : m.canAdd(t, jokers) != 0) && addToMeld(p, t, i) == null) {
                        added++;
                        progress = true;
                        break;
                    }
                }
            }
        }
        oneMove = false;
        if (added > 0) done(before);
        return added;
    }

    private String layCheck(int p, List<List<Tile>> groups) {
        String e = checkTurn(p, Phase.PLAY);
        if (e != null) return e;
        if (classic()) return "Klasik okeyde yere per açılmaz.";
        Player pl = players[p];
        Set<Tile> used = new HashSet<>();
        for (List<Tile> g : groups)
            for (Tile t : g) {
                if (!pl.has(t)) return "Bu taş elinde değil.";
                if (!used.add(t)) return "Bir taş iki kez kullanılamaz.";
            }
        if (used.isEmpty()) return "Taş seçilmedi.";
        if (pl.count() - used.size() < 1) return "Elinde atacak bir taş kalmalı.";
        if (mustUse != null && !used.contains(mustUse) && !pl.opened)
            return "Aldığın taş açtığın perlerin içinde olmalı.";
        return null;
    }

    private void place(int p, List<List<Tile>> groups, List<Meld> ms) {
        Player pl = players[p];
        for (List<Tile> g : groups) for (Tile t : g) {
            pl.remove(t);
            if (t == mustUse) mustUse = null;
            if (jokers.isWild(t)) okeyBy.put(t.id, p);
        }
        table.addAll(ms);
    }

    // ------------------------------------------------------------------ 101: suggestions

    /** The highest-value opening from this player's hand (taken discard included), or null. */
    public List<List<Tile>> bestOpening(int p) {
        List<Tile> h = players[p].hand();
        Solver.Result r = Solver.solve(h, jokers, false, Solver.Goal.VALUE, mustUse);
        if (mustUse != null && !r.forcedUsed) return null;
        List<List<Tile>> g = Solver.realize(r.groups, h, jokers, mustUse);
        keepOne(g, h.size());
        int v = 0;
        for (List<Tile> x : g) { Meld m = Meld.build(x, jokers, false, p, false); if (m != null) v += m.value(); }
        return v >= pointsBar(p) ? g : null;
    }

    /** Value of the best opening (for the hint text). */
    public int bestOpeningValue(int p) {
        Solver.Result r = Solver.solve(players[p].hand(), jokers, false, Solver.Goal.VALUE, mustUse);
        return r.value();
    }

    public List<List<Tile>> bestPairs(int p) {
        List<Tile> h = players[p].hand();
        List<List<Tile>> g = Solver.pairGroups(h, jokers);
        if (mustUse != null) {
            boolean in = false;
            for (List<Tile> x : g) if (x.contains(mustUse)) in = true;
            if (!in) return null;
        }
        if (g.size() * 2 >= h.size()) {
            // keep a tile to discard: drop a pair without the taken tile
            for (int i = g.size() - 1; i >= 0; i--) if (!g.get(i).contains(mustUse)) { g.remove(i); break; }
        }
        return g.size() >= pairsBar(p) ? g : null;
    }

    /**
     * After opening: sets/runs (pairs) the hand could still lay, leaving a tile to discard. When the
     * table allows both, sets/runs come first unless putting the pairs first lays more tiles.
     */
    public List<List<Tile>> moreMelds(int p) {
        Player pl = players[p];
        List<Tile> h = pl.hand();
        List<List<Tile>> g;
        if (pl.pairsOpened) g = Solver.pairGroups(h, jokers);
        else if (pairsAllowed(p)) return runsAndPairs(h);
        else g = Solver.realize(Solver.solve(h, jokers, false, Solver.Goal.COVER, mustUse).groups, h, jokers, mustUse);
        keepOne(g, h.size());
        return g;
    }

    private List<List<Tile>> runsAndPairs(List<Tile> h) {
        List<List<Tile>> best = runsThenPairs(h, new ArrayList<>());
        List<List<Tile>> other = runsThenPairs(h, plainPairs(h));
        boolean ok = laysTaken(best), otherOk = laysTaken(other);
        if (otherOk && !ok || otherOk == ok && tiles(other) > tiles(best)) best = other;
        if (!ok && !otherOk) {
            // the taken tile has no place yet: a pair of its own, with an okey if need be
            Tile m = mate(h, mustUse);
            if (m != null && h.size() > 2) {
                List<List<Tile>> first = new ArrayList<>();
                first.add(new ArrayList<>(List.of(mustUse, m)));
                best = runsThenPairs(h, first);
            }
        }
        return best;
    }

    /** Is the taken discard laid by these groups, or can it be added to a meld on the table? */
    private boolean laysTaken(List<List<Tile>> groups) {
        if (mustUse == null || fitsTable(mustUse)) return true;
        for (List<Tile> x : groups) if (x.contains(mustUse)) return true;
        return false;
    }

    private static int tiles(List<List<Tile>> groups) {
        int n = 0;
        for (List<Tile> x : groups) n += x.size();
        return n;
    }

    /** Pairs of twins; okeys are left alone. */
    private List<List<Tile>> plainPairs(List<Tile> h) {
        List<Tile> plain = new ArrayList<>(h);
        plain.removeIf(jokers::isWild);
        return Solver.pairGroups(plain, jokers);
    }

    /** These pairs, then sets/runs from the rest, then the twins still left; okeys go into pairs only to finish. */
    private List<List<Tile>> runsThenPairs(List<Tile> h, List<List<Tile>> pairs) {
        List<List<Tile>> out = new ArrayList<>();
        List<Tile> rest = new ArrayList<>(h);
        for (List<Tile> x : pairs) rest.removeAll(x);
        Tile must = rest.contains(mustUse) ? mustUse : null;
        out.addAll(Solver.realize(Solver.solve(rest, jokers, false, Solver.Goal.COVER, must).groups, rest, jokers, must));
        for (List<Tile> x : out) rest.removeAll(x);
        List<List<Tile>> twins = plainPairs(rest);
        for (List<Tile> x : twins) rest.removeAll(x);
        out.addAll(pairs);
        out.addAll(twins);
        // okey + tile pairs when exactly one tile is left after them: that one ends the hand
        List<Tile> wild = new ArrayList<>(), plain = new ArrayList<>();
        for (Tile t : rest) (jokers.isWild(t) ? wild : plain).add(t);
        int k = (rest.size() - 1) / 2;
        if (rest.size() % 2 == 1 && wild.size() >= k && plain.size() >= k) {
            java.util.Comparator<Tile> taken = java.util.Comparator.comparingInt(t -> t == mustUse ? 0 : 1);
            wild.sort(taken);
            plain.sort(taken.thenComparingInt(t -> -jokers.n(t)));
            for (int i = 0; i < k; i++) out.add(new ArrayList<>(List.of(plain.get(i), wild.get(i))));
        }
        keepOne(out, h.size());
        return out;
    }

    /** Makes sure the groups leave at least one tile in hand to discard. */
    private void keepOne(List<List<Tile>> groups, int handSize) {
        int used = 0;
        for (List<Tile> g : groups) used += g.size();
        if (used < handSize || groups.isEmpty()) return;
        // take a tile off the end of a run/set of 4+ if it stays valid
        for (List<Tile> g : groups) {
            if (g.size() < 4) continue;
            for (int k : new int[]{g.size() - 1, 0}) {
                List<Tile> c = new ArrayList<>(g);
                Tile off = c.remove(k);
                if (off == mustUse) continue;
                if (Meld.build(c, jokers, false, 0, false) != null) { g.remove(k); return; }
            }
        }
        // otherwise leave the cheapest group out
        int best = -1, bv = Integer.MAX_VALUE;
        for (int i = 0; i < groups.size(); i++) {
            if (groups.get(i).contains(mustUse)) continue;
            Meld m = Meld.build(groups.get(i), jokers, false, 0, true);
            int v = m == null ? 0 : m.value();
            if (v < bv) { bv = v; best = i; }
        }
        if (best >= 0) groups.remove(best);
    }

    // ------------------------------------------------------------------ scoring

    private void winYuzbir(int p, Tile last) {
        Player w = players[p];
        boolean okey = jokers.isWild(last);
        int mult = (w.pairsOpened ? 2 : 1) * (okey ? 2 : 1);
        boolean others = false;
        for (Player q : players) if (q != w && q.opened) others = true;
        boolean inOne = w.openTurn == turnCount && !others; // elden bitme

        HandResult r = new HandResult();
        r.winner = p;
        for (int q = 0; q < 4; q++) {
            Player pl = players[q];
            int d;
            if (q == p) d = inOne ? (okey ? -404 : -202) : -101 * mult;
            else if (partners && q == partner(p)) d = 0; // eşli: the winner's partner writes nothing
            else if (inOne) d = okey ? 808 : 404;
            else if (!pl.opened) d = Math.min(202 * mult, 404);
            else {
                int rem = 0;
                for (Tile t : pl.hand()) rem += jokers.penaltyValue(t);
                d = rem * mult * (pl.pairsOpened ? 2 : 1);
            }
            r.delta[q] = d + pl.handPenalty;
        }
        r.okey = okey;
        r.pairs = w.pairsOpened;
        r.inOne = inOne;
        String how = inOne ? "elden bitti" : w.pairsOpened ? "çiftten bitti" : "eli bitirdi";
        r.title = told(p, how) + (okey ? ", okey atarak! (x2)" : "!");
        r.detail = (inOne ? "Elden bitti: diğerleri " + (okey ? 808 : 404) + " ceza yer."
                : "Açmayanlar " + Math.min(202 * mult, 404) + " ceza yer; açanlar elindeki taşların toplamını yer.")
                + (!partners ? "" : partner(p) == 0 ? " Eşin bitirdiği için sen ceza yazmazsın." : " " + players[partner(p)].name + (p == 0 ? " (eşin)" : " (eşi)") + " ceza yazmaz.");
        finishHand(r);
    }

    private void stockOut() {
        HandResult r = new HandResult();
        r.title = "Yerde taş kalmadı, el berabere bitti.";
        if (!classic()) {
            // the usual Turkish table rule: nobody won, everybody writes what is left in hand
            r.detail = "Açamayanlar 202 ceza yer; açanlar elindeki taşların toplamını yer (okey 101).";
            for (int q = 0; q < 4; q++) {
                Player pl = players[q];
                int d;
                if (!pl.opened) d = 202;
                else {
                    d = 0;
                    for (Tile t : pl.hand()) d += jokers.penaltyValue(t);
                    if (pl.pairsOpened) d *= 2;
                }
                r.delta[q] = d + pl.handPenalty;
            }
        } else r.detail = "Kimse puan kaybetmedi.";
        finishHand(r);
    }

    private void finishHand(HandResult r) {
        for (int q = 0; q < 4; q++) {
            players[q].total += r.delta[q];
            r.delta[q] += showDelta[q]; // shown indicator points already counted in total
            r.totals[q] = players[q].total;
        }
        boolean over;
        if (classic()) {
            over = false;
            for (Player p : players) if (p.total <= 0) over = true;
        } else over = handNo >= handsTotal;
        r.gameOver = over;
        review.end(this, r.winner);
        r.ranking = ranking();
        last = r;
        phase = over ? Phase.GAME_OVER : Phase.HAND_OVER;
        emit(EvType.HAND_END, r.winner, null, r.title);
    }

    /** Seats from best to worst (classic: most points; 101: fewest; eşli: the better team first). */
    public int[] ranking() {
        Integer[] s = {0, 1, 2, 3};
        Arrays.sort(s, (a, b) -> {
            if (partners && team(a) != team(b)) {
                int d = teamTotal(team(a)) - teamTotal(team(b));
                return d != 0 ? d : team(a) - team(b);
            }
            return classic() ? players[b].total - players[a].total : players[a].total - players[b].total;
        });
        int[] out = new int[4];
        for (int i = 0; i < 4; i++) out[i] = s[i];
        return out;
    }

    // ------------------------------------------------------------------ saving

    private static final String SAVE_VERSION = "okey-save-1";

    /** The whole game as text, so it can be picked up again after the app was closed. */
    public String save() {
        StringBuilder b = new StringBuilder(SAVE_VERSION).append('\n');
        kv(b, "mode", mode.name());
        kv(b, "partners", partners ? "1" : "0");
        kv(b, "doubling", doubling ? "1" : "0");
        kv(b, "okeyPenalty", okeyPenalty ? "1" : "0");
        kv(b, "openMin", openMin + "," + openPairs);
        StringBuilder by = new StringBuilder();
        for (java.util.Map.Entry<Integer, Integer> e : okeyBy.entrySet()) by.append(by.length() > 0 ? "," : "").append(e.getKey()).append('-').append(e.getValue());
        kv(b, "okeyBy", by);
        kv(b, "hands", handsTotal);
        kv(b, "start", startPoints);
        kv(b, "handNo", handNo);
        kv(b, "dealer", dealer);
        kv(b, "turn", turn);
        kv(b, "turnCount", turnCount);
        kv(b, "phase", phase.name());
        kv(b, "mustUse", mustUse == null ? -1 : mustUse.id);
        kv(b, "indicator", indicator == null ? -1 : indicator.id);
        kv(b, "stock", ids(stock));
        for (int i = 0; i < 4; i++) kv(b, "d" + i, ids(discards[i]));
        kv(b, "show", showDelta[0] + "," + showDelta[1] + "," + showDelta[2] + "," + showDelta[3]);
        for (int i = 0; i < 4; i++) {
            Player p = players[i];
            StringBuilder r = new StringBuilder();
            for (int k = 0; k < Player.SLOTS; k++) { if (k > 0) r.append(','); r.append(p.rack[k] == null ? -1 : p.rack[k].id); }
            kv(b, "p" + i, enc(p.name) + "|" + p.total + "|" + (p.opened ? 1 : 0) + "|" + (p.pairsOpened ? 1 : 0) + "|" + p.openTurn
                    + "|" + p.handPenalty + "|" + (p.showedIndicator ? 1 : 0) + "|" + (p.acted ? 1 : 0)
                    + "|" + p.openPoints + "|" + p.openPairs + "|" + r);
        }
        for (Meld m : table)
            kv(b, "m", m.kind + "|" + m.owner + "|" + m.color + "|" + m.start + "|" + m.end + "|" + m.num + "|" + ids(m.tiles));
        return b.toString();
    }

    /** Reads what {@link #save} wrote; throws IllegalArgumentException when it cannot. */
    public static Game load(String s, long seed) {
        String[] lines = s.split("\n");
        if (lines.length == 0 || !lines[0].equals(SAVE_VERSION)) throw new IllegalArgumentException("unknown save");
        java.util.Map<String, String> v = new java.util.HashMap<>();
        List<String> melds = new ArrayList<>();
        for (int i = 1; i < lines.length; i++) {
            int eq = lines[i].indexOf('=');
            if (eq < 0) continue;
            String k = lines[i].substring(0, eq), val = lines[i].substring(eq + 1);
            if (k.equals("m")) melds.add(val); else v.put(k, val);
        }
        try {
            List<Tile> all = Tile.fullSet(); // index == id
            String[][] ps = new String[4][];
            String[] names = new String[4];
            for (int i = 0; i < 4; i++) {
                ps[i] = v.get("p" + i).split("\\|", -1);
                names[i] = dec(ps[i][0]);
            }
            Game g = new Game(Mode.valueOf(v.get("mode")), names, Integer.parseInt(v.get("hands")), Integer.parseInt(v.get("start")),
                    seed, "1".equals(v.get("partners")), "1".equals(v.get("doubling")));
            // these two are missing in saves from before 1.6
            g.okeyPenalty = "1".equals(v.get("okeyPenalty"));
            String min = v.get("openMin"); // missing before 1.19
            if (min != null) {
                g.openMin = Integer.parseInt(min.substring(0, min.indexOf(',')));
                g.openPairs = Integer.parseInt(min.substring(min.indexOf(',') + 1));
            }
            String by = v.get("okeyBy");
            if (by != null && !by.isEmpty()) for (String x : by.split(",")) {
                String[] kv = x.split("-");
                g.okeyBy.put(Integer.parseInt(kv[0]), Integer.parseInt(kv[1]));
            }
            g.handNo = Integer.parseInt(v.get("handNo"));
            g.dealer = Integer.parseInt(v.get("dealer"));
            g.turn = Integer.parseInt(v.get("turn"));
            g.turnCount = Integer.parseInt(v.get("turnCount"));
            g.phase = Phase.valueOf(v.get("phase"));
            int mu = Integer.parseInt(v.get("mustUse"));
            g.mustUse = mu < 0 ? null : all.get(mu);
            int ind = Integer.parseInt(v.get("indicator"));
            if (ind >= 0) { g.indicator = all.get(ind); g.jokers = new Jokers(g.indicator); }
            g.stock.addAll(tiles(v.get("stock"), all));
            for (int i = 0; i < 4; i++) g.discards[i].addAll(tiles(v.get("d" + i), all));
            String[] sd = v.get("show").split(",");
            for (int i = 0; i < 4; i++) g.showDelta[i] = Integer.parseInt(sd[i]);
            for (int i = 0; i < 4; i++) {
                Player p = g.players[i];
                String[] f = ps[i];
                p.total = Integer.parseInt(f[1]);
                p.opened = f[2].equals("1");
                p.pairsOpened = f[3].equals("1");
                p.openTurn = Integer.parseInt(f[4]);
                p.handPenalty = Integer.parseInt(f[5]);
                p.showedIndicator = f[6].equals("1");
                p.acted = f[7].equals("1");
                p.openPoints = Integer.parseInt(f[8]);
                p.openPairs = Integer.parseInt(f[9]);
                String[] r = f[10].split(",");
                if (r.length != Player.SLOTS) throw new IllegalArgumentException("bad rack");
                for (int k = 0; k < Player.SLOTS; k++) {
                    int id = Integer.parseInt(r[k]);
                    p.rack[k] = id < 0 ? null : all.get(id);
                }
            }
            for (String m : melds) {
                String[] f = m.split("\\|", -1);
                g.table.add(Meld.restore(Integer.parseInt(f[0]), Integer.parseInt(f[1]), Integer.parseInt(f[2]), Integer.parseInt(f[3]),
                        Integer.parseInt(f[4]), Integer.parseInt(f[5]), tiles(f[6], all), g.jokers));
            }
            if ((g.phase == Phase.DRAW || g.phase == Phase.PLAY) && g.jokers == null) throw new IllegalArgumentException("no indicator");
            if (g.jokers != null) g.review.begin(g); // the turns before the break are not known
            return g;
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("bad save: " + e, e);
        }
    }

    private static void kv(StringBuilder b, String k, Object v) { b.append(k).append('=').append(v).append('\n'); }

    private static String ids(List<Tile> l) {
        StringBuilder b = new StringBuilder();
        for (Tile t : l) { if (b.length() > 0) b.append(','); b.append(t.id); }
        return b.toString();
    }

    private static List<Tile> tiles(String s, List<Tile> all) {
        List<Tile> out = new ArrayList<>();
        if (s == null || s.isEmpty()) return out;
        for (String x : s.split(",")) out.add(all.get(Integer.parseInt(x)));
        return out;
    }

    private static String enc(String s) {
        try { return java.net.URLEncoder.encode(s, "UTF-8"); } catch (java.io.UnsupportedEncodingException e) { throw new IllegalStateException(e); }
    }

    private static String dec(String s) {
        try { return java.net.URLDecoder.decode(s, "UTF-8"); } catch (java.io.UnsupportedEncodingException e) { throw new IllegalStateException(e); }
    }
}
