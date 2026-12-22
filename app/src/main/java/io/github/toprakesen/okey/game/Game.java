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

    public enum EvType { DEAL, DRAW_STOCK, TAKE_DISCARD, RETURN_DISCARD, DISCARD, SHOW, OPEN, MELD, ADD, PENALTY, HAND_END }

    public static final class Event {
        public final EvType type;
        public final int player;
        public final Tile tile;
        public final String text;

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
        public int[] ranking;
        public List<Tile> winningHand = new ArrayList<>();
    }

    public static final int OPEN_MIN = 101, OPEN_PAIRS = 5;

    public final Mode mode;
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
    private final int[] showDelta = new int[4];
    private final Random rnd;
    private Listener listener;

    public Game(Mode mode, String[] names, int handsTotal, int startPoints, long seed) {
        this.mode = mode;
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

    private void emit(EvType t, int p, Tile tile, String text) {
        if (listener != null) listener.onEvent(new Event(t, p, tile, text));
    }

    public boolean classic() { return mode == Mode.CLASSIC; }

    public int starter() { return (dealer + 1) % 4; }

    public static int prev(int p) { return (p + 3) % 4; }

    /** The discard this player may take: the top of the previous player's pile. */
    public Tile takeable(int p) {
        ArrayList<Tile> pile = discards[prev(p)];
        return pile.isEmpty() ? null : pile.get(pile.size() - 1);
    }

    // ------------------------------------------------------------------ hand flow

    public void startHand() {
        handNo++;
        table.clear();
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
        players[p].add(t, slot);
        players[p].acted = true;
        phase = Phase.PLAY;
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
        ArrayList<Tile> pile = discards[prev(p)];
        pile.remove(pile.size() - 1);
        players[p].add(t, slot);
        players[p].acted = true;
        if (!classic()) mustUse = t;
        phase = Phase.PLAY;
        emit(EvType.TAKE_DISCARD, p, t, null);
        return null;
    }

    /** 101: puts the taken discard back (it could not be used after all). */
    public String returnDiscard(int p) {
        if (classic() || mustUse == null || turn != p || phase != Phase.PLAY) return "Geri bırakılacak taş yok.";
        Tile t = mustUse;
        if (!players[p].has(t)) return "Taş artık elinde değil.";
        players[p].remove(t);
        discards[prev(p)].add(t);
        mustUse = null;
        phase = Phase.DRAW;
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
            if (r.forcedUsed && r.value() >= OPEN_MIN) return null;
            if (inAPair(h, t) && Solver.pairCount(h, jokers) >= OPEN_PAIRS) return null;
            return "Bu taşı almak için onunla birlikte hemen açman gerekir (101 ya da 5 çift); elin yetmiyor.";
        }
        if (fitsTable(t)) return null;
        if (pl.pairsOpened) {
            if (inAPair(h, t)) return null;
        } else if (Solver.solve(h, jokers, false, Solver.Goal.COVER, t).forcedUsed) return null;
        return "Bu taşı bu el yere koyamazsın, alamazsın.";
    }

    private boolean inAPair(List<Tile> h, Tile t) {
        for (List<Tile> g : Solver.pairGroups(h, jokers)) if (g.contains(t)) return true;
        return false;
    }

    public boolean fitsTable(Tile t) {
        for (Meld m : table) if (m.canAdd(t, jokers) != 0) return true;
        return false;
    }

    // ------------------------------------------------------------------ discarding / finishing

    public String discard(int p, Tile t) {
        String e = checkTurn(p, Phase.PLAY);
        if (e != null) return e;
        Player pl = players[p];
        if (!pl.has(t)) return "Bu taş elinde değil.";
        if (mustUse != null) return "Aldığın taşı önce yere koymalısın (ya da geri bırak).";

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
            if (jokers.isWild(t)) penalty(p, "okey attı");
            else if (fitsTable(t)) penalty(p, "işlek taş attı");
        }
        pl.remove(t);
        discards[p].add(t);
        pl.acted = true;
        emit(EvType.DISCARD, p, t, null);
        if (finishing) winYuzbir(p, t);
        else endTurn(p);
        return null;
    }

    private void penalty(int p, String why) {
        players[p].handPenalty += 101;
        emit(EvType.PENALTY, p, null, players[p].name + " " + why + ": +101 ceza");
    }

    /** 101: would discarding this tile cost a penalty? */
    public String discardPenalty(int p, Tile t) {
        if (classic() || players[p].count() == 1) return null;
        if (jokers.isWild(t)) return "Okeyi atmak 101 ceza puanı.";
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
        emit(EvType.SHOW, p, indicator, players[p].name + " göstergeyi gösterdi");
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
        r.title = pl.name + (okey && pairs ? " çiftten okey atarak bitti!" : okey ? " okey atarak bitti!" : pairs ? " çifte bitti!" : " eli bitirdi!");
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
        if (total < OPEN_MIN) return "Açmak için en az " + OPEN_MIN + " gerekli (şu an " + total + ").";
        place(p, groups, ms);
        pl.opened = true;
        pl.openTurn = turnCount;
        emit(EvType.OPEN, p, null, pl.name + " " + total + " ile açtı");
        return null;
    }

    public String openPairs(int p, List<List<Tile>> groups) {
        String e = layCheck(p, groups);
        if (e != null) return e;
        Player pl = players[p];
        if (pl.opened) return "Zaten açtın.";
        if (groups.size() < OPEN_PAIRS) return "Çiftten açmak için en az " + OPEN_PAIRS + " çift gerekli (" + groups.size() + " var).";
        List<Meld> ms = new ArrayList<>();
        for (List<Tile> g : groups) {
            Meld m = Meld.build(g, jokers, false, p, true);
            if (m == null || m.kind != Meld.PAIR) return "Geçersiz çift: " + g;
            ms.add(m);
        }
        place(p, groups, ms);
        pl.opened = pl.pairsOpened = true;
        pl.openTurn = turnCount;
        emit(EvType.OPEN, p, null, pl.name + " " + groups.size() + " çiftle açtı");
        return null;
    }

    /** After opening: lay one more set/run (pair, for pair openers). */
    public String layMeld(int p, List<Tile> tiles) {
        List<List<Tile>> one = new ArrayList<>();
        one.add(tiles);
        String e = layCheck(p, one);
        if (e != null) return e;
        Player pl = players[p];
        if (!pl.opened) return "Önce elini açmalısın.";
        Meld m = Meld.build(tiles, jokers, false, p, pl.pairsOpened);
        if (m == null) return pl.pairsOpened ? "Bu taşlar çift değil." : "Bu taşlar geçerli bir per değil.";
        if (pl.pairsOpened && m.kind != Meld.PAIR) return "Çiftten açtığın için yalnız çift koyabilirsin (perlere işleyebilirsin).";
        List<Meld> ms = new ArrayList<>();
        ms.add(m);
        place(p, one, ms);
        emit(EvType.MELD, p, null, null);
        return null;
    }

    public String addToMeld(int p, Tile t, int meldIndex) {
        String e = checkTurn(p, Phase.PLAY);
        if (e != null) return e;
        if (classic()) return "Klasik okeyde yere taş konmaz.";
        Player pl = players[p];
        if (!pl.opened) return "İşlemek için önce elini açmalısın.";
        if (!pl.has(t)) return "Bu taş elinde değil.";
        if (meldIndex < 0 || meldIndex >= table.size()) return "Per yok.";
        Meld m = table.get(meldIndex);
        if (m.canAdd(t, jokers) == 0) return "Bu taş bu pere işlenemez.";
        if (pl.count() <= 1) return "Son taşını atarak bitirmelisin.";
        m.add(t, jokers);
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
     * can make room for the next: 6 then 5), keeping one tile to discard. Okeys stay in hand.
     * Returns how many tiles were added, or -1 with nothing done when it is not allowed now.
     */
    public int quickAdd(int p) {
        if (classic() || checkTurn(p, Phase.PLAY) != null || !players[p].opened) return -1;
        int added = 0;
        boolean progress = true;
        while (progress && players[p].count() > 1) {
            progress = false;
            for (Tile t : players[p].hand()) {
                if (players[p].count() <= 1) break;
                if (jokers.isWild(t)) continue;
                for (int i = 0; i < table.size(); i++) {
                    if (table.get(i).canAdd(t, jokers) != 0 && addToMeld(p, t, i) == null) {
                        added++;
                        progress = true;
                        break;
                    }
                }
            }
        }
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
        for (List<Tile> g : groups) for (Tile t : g) { pl.remove(t); if (t == mustUse) mustUse = null; }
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
        return v >= OPEN_MIN ? g : null;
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
        return g.size() >= OPEN_PAIRS ? g : null;
    }

    /** After opening: sets/runs (pairs) the hand could still lay, leaving a tile to discard. */
    public List<List<Tile>> moreMelds(int p) {
        Player pl = players[p];
        List<Tile> h = pl.hand();
        List<List<Tile>> g;
        if (pl.pairsOpened) g = Solver.pairGroups(h, jokers);
        else g = Solver.realize(Solver.solve(h, jokers, false, Solver.Goal.COVER, mustUse).groups, h, jokers, mustUse);
        keepOne(g, h.size());
        return g;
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
            else if (inOne) d = okey ? 808 : 404;
            else if (!pl.opened) d = Math.min(202 * mult, 404);
            else {
                int rem = 0;
                for (Tile t : pl.hand()) rem += jokers.penaltyValue(t);
                d = rem * mult * (pl.pairsOpened ? 2 : 1);
            }
            r.delta[q] = d + pl.handPenalty;
        }
        String how = inOne ? " elden bitti" : w.pairsOpened ? " çiftten bitti" : " eli bitirdi";
        r.title = w.name + how + (okey ? ", okey atarak! (x2)" : "!");
        r.detail = "Açmayanlar " + Math.min(202 * mult, 404) + " ceza yer; açanlar elindeki taşların toplamını yer.";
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
        r.ranking = ranking();
        last = r;
        phase = over ? Phase.GAME_OVER : Phase.HAND_OVER;
        emit(EvType.HAND_END, r.winner, null, r.title);
    }

    /** Seats from best to worst (classic: most points; 101: fewest). */
    public int[] ranking() {
        Integer[] s = {0, 1, 2, 3};
        Arrays.sort(s, (a, b) -> classic() ? players[b].total - players[a].total : players[a].total - players[b].total);
        int[] out = new int[4];
        for (int i = 0; i < 4; i++) out[i] = s[i];
        return out;
    }
}
