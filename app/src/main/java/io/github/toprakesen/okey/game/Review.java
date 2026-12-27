package io.github.toprakesen.okey.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Notes down the human's turns of one hand and works out afterwards what could have gone better. The
 * game fills it in while it is played; {@link #insights} is slow (many solver runs): call it off the
 * screen's thread. What-ifs assume that the pile and the others would have played the same.
 */
public final class Review {
    public static final class Insight {
        public final String text;
        public final List<Tile> tiles;
        public final boolean good;

        Insight(boolean good, String text, Tile... tiles) {
            this.good = good; this.text = text;
            this.tiles = new ArrayList<>();
            for (Tile t : tiles) if (t != null) this.tiles.add(t);
        }
    }

    /** One turn of the human, after drawing. */
    public static final class Step {
        public int round;
        /** 101: what the sets and runs in hand were worth, and what opening needed. Classic: tiles in sets/runs, and 14. */
        public int value, bar;
        public boolean opened, openedHere;
        List<Tile> hand;
        Tile offered, drawn, discard;
        int pairsBar;
    }

    final List<Step> steps = new ArrayList<>();
    Jokers jokers;
    private boolean classic, won, opened, pairsOpened;
    private int openValue, okeyPenalties, fitPenalties, lostOkeys;
    private Tile fitTile;
    private List<Tile> left = new ArrayList<>(), couldAdd = new ArrayList<>();

    // ------------------------------------------------------------------ filled in by Game

    void begin(Game g) {
        jokers = g.jokers;
        classic = g.classic();
        if (g.turn == 0 && g.phase == Game.Phase.PLAY) step(g, null, null);
    }

    void step(Game g, Tile offered, Tile drawn) {
        Step s = new Step();
        s.round = g.turnCount / 4 + 1;
        s.hand = g.players[0].hand();
        s.offered = offered;
        s.drawn = drawn;
        s.opened = g.players[0].opened;
        s.bar = classic ? 14 : g.pointsBar(0);
        s.pairsBar = g.pairsBar(0);
        steps.add(s);
    }

    /** The taken discard was put back: that turn starts again. */
    void undo() { if (!steps.isEmpty()) steps.remove(steps.size() - 1); }

    /** As it is now; what happens later does not change the copy. */
    Review copy() {
        Review r = new Review();
        for (Step s : steps) {
            Step c = new Step();
            c.round = s.round; c.value = s.value; c.bar = s.bar; c.opened = s.opened; c.openedHere = s.openedHere;
            c.hand = s.hand; c.offered = s.offered; c.drawn = s.drawn; c.discard = s.discard; c.pairsBar = s.pairsBar;
            r.steps.add(c);
        }
        r.jokers = jokers;
        r.classic = classic; r.won = won; r.opened = opened; r.pairsOpened = pairsOpened;
        r.openValue = openValue; r.okeyPenalties = okeyPenalties; r.fitPenalties = fitPenalties; r.lostOkeys = lostOkeys;
        r.fitTile = fitTile;
        r.left = new ArrayList<>(left);
        r.couldAdd = new ArrayList<>(couldAdd);
        return r;
    }

    void opened(int value, boolean pairs) {
        opened = true;
        pairsOpened = pairs;
        openValue = value;
        if (!steps.isEmpty()) steps.get(steps.size() - 1).openedHere = true;
    }

    void discarded(Tile t) { if (!steps.isEmpty()) steps.get(steps.size() - 1).discard = t; }

    void penalty(Tile t) {
        if (t == null) lostOkeys++;
        else if (jokers.isWild(t)) okeyPenalties++;
        else { fitPenalties++; fitTile = t; }
    }

    void end(Game g, int winner) {
        won = winner == 0;
        opened = g.players[0].opened;
        pairsOpened = g.players[0].pairsOpened;
        left = g.players[0].hand();
        if (classic || !opened || won) return;
        Set<Tile> more = new HashSet<>(g.fittingTiles(0));
        for (List<Tile> m : g.moreMelds(0)) more.addAll(m);
        for (Tile t : left) if (more.contains(t)) couldAdd.add(t);
    }

    // ------------------------------------------------------------------ afterwards

    public boolean isEmpty() { return steps.isEmpty(); }

    public boolean classic() { return classic; }

    /** Every turn up to the opening, with the value filled in. */
    public List<Step> progress() {
        List<Step> out = new ArrayList<>();
        for (Step s : steps) {
            if (s.opened) break;
            s.value = classic ? Math.min(14, cover(s.hand)) : value(s.hand);
            out.add(s);
        }
        return out;
    }

    private int cover(List<Tile> h) { return Solver.solve(h, jokers, true, Solver.Goal.COVER, null).covered(); }

    private int value(List<Tile> h) { return Solver.solve(h, jokers, false, Solver.Goal.VALUE, null).value(); }

    public List<Insight> insights() {
        List<Insight> out = new ArrayList<>();
        List<Step> before = progress();
        if (okeyPenalties > 0) out.add(new Insight(false, "Okey attın: " + 101 * okeyPenalties + " ceza."));
        if (fitPenalties > 0) out.add(new Insight(false, (fitPenalties == 1 ? "Bir işlek taş attın" : fitPenalties + " işlek taş attın") + ": " + 101 * fitPenalties + " ceza.", fitTile));
        if (lostOkeys > 0) out.add(new Insight(false, "Yere koyduğun okeyi rakibin aldı: " + 101 * lostOkeys + " ceza."));

        if (classic) {
            Insight k = won ? null : keptClassic(before);
            for (Step s : before)
                if (s.discard != null && s != before.get(before.size() - 1) && finishes(s.hand)) {
                    out.add(new Insight(false, s.round + ". turda elin bitiyordu, taş atıp devam ettin."));
                    k = null;
                    break;
                }
            if (k != null) out.add(k);
            if (won) out.add(new Insight(true, "Eli " + lastRound() + ". turda bitirdin."));
            else if (!before.isEmpty()) {
                int best = 0;
                for (Step s : before) best = Math.max(best, s.value);
                if (out.isEmpty()) out.add(new Insight(best >= 11, "En iyi anında 14 taşın " + best + " tanesi perdeydi."));
            }
            return out;
        }

        Insight open = missedOpening(before), take = open == null ? missedTake(before) : null;
        if (open != null) out.add(open);
        if (take != null) out.add(take);
        if (open == null) {
            Insight k = kept(before);
            if (k != null) out.add(k);
        }
        if (!couldAdd.isEmpty()) {
            int sum = 0;
            for (Tile t : couldAdd) sum += jokers.penaltyValue(t);
            out.add(new Insight(false, "Elinde yere koyabileceğin " + couldAdd.size() + " taş kaldı (" + sum + " ceza).", couldAdd.toArray(new Tile[0])));
        }
        if (!won) for (Tile t : left) if (jokers.isWild(t) && opened) { out.add(new Insight(false, "Okey elinde kaldı: tek başına 101 ceza yazar.", t)); break; }
        if (opened && !before.isEmpty() && before.get(before.size() - 1).openedHere)
            out.add(new Insight(true, before.get(before.size() - 1).round + ". turda " + (pairsOpened ? openValue + " çiftle" : openValue + " ile") + " açtın."));
        else if (!opened && open == null && !before.isEmpty()) {
            Step b = before.get(0);
            for (Step s : before) if (s.bar - s.value < b.bar - b.value) b = s;
            if (b.value < b.bar) out.add(new Insight(b.bar - b.value <= 15, "Açmaya en çok " + b.round + ". turda yaklaştın: " + b.value + " / " + b.bar + "."));
        }
        if (won) out.add(new Insight(true, "Eli " + lastRound() + ". turda bitirdin."));
        return out;
    }

    private int lastRound() { return steps.isEmpty() ? 0 : steps.get(steps.size() - 1).round; }

    /** Could have opened with the hand as it was. */
    private Insight missedOpening(List<Step> before) {
        for (Step s : before) {
            if (s.openedHere || s.discard == null) continue;
            if (s.value >= s.bar && Solver.solve(s.hand, jokers, false, Solver.Goal.VALUE, null).covered() < s.hand.size())
                return new Insight(false, s.round + ". turda " + s.value + " ile açabilirdin" + instead() + ".");
            int pairs = Solver.pairCount(s.hand, jokers);
            if (pairs >= s.pairsBar) return new Insight(false, s.round + ". turda " + pairs + " çiftle açabilirdin" + instead() + ".");
        }
        return null;
    }

    private String instead() {
        for (Step s : steps) if (s.openedHere) return ", " + s.round + ". turda açtın";
        return opened ? "" : ", bu elde hiç açmadın";
    }

    /** The left neighbour's discard would have been enough. */
    private Insight missedTake(List<Step> before) {
        for (Step s : before) {
            if (s.offered == null || s.drawn == null || s.openedHere) continue;
            List<Tile> h = new ArrayList<>(s.hand);
            h.remove(s.drawn);
            h.add(s.offered);
            Solver.Result r = Solver.solve(h, jokers, false, Solver.Goal.VALUE, s.offered);
            if (r.forcedUsed && r.value() >= s.bar && r.covered() < h.size())
                return new Insight(false, s.round + ". turda soldaki " + name(s.offered) + " taşını alsaydın " + r.value() + " ile açabilirdin" + instead() + ".", s.offered);
        }
        return null;
    }

    /** Throwing something else instead of a tile would have opened earlier. */
    private Insight kept(List<Step> before) {
        for (int k = 1; k < before.size(); k++) {
            Step later = before.get(k);
            if (later.openedHere) return null;
            for (int i = 0; i < k; i++) {
                Step s = before.get(i);
                Tile x = s.discard;
                if (x == null || later.hand.contains(x)) continue;
                List<Tile> pool = new ArrayList<>(later.hand);
                pool.add(x);
                Solver.Result r = Solver.solve(pool, jokers, false, Solver.Goal.VALUE, x);
                if (!r.forcedUsed || r.value() < later.bar || r.covered() > pool.size() - 2) continue;
                if (spare(pool, Solver.realize(r.groups, pool, jokers, x), s, x) == null) continue;
                return new Insight(false, s.round + ". turda attığın " + name(x) + " taşını tutsaydın " + later.round + ". turda "
                        + r.value() + " ile açabilirdin" + instead() + ".", x);
            }
        }
        return null;
    }

    private Insight keptClassic(List<Step> before) {
        for (int k = 1; k < before.size(); k++) {
            Step later = before.get(k);
            for (int i = 0; i < k; i++) {
                Step s = before.get(i);
                Tile x = s.discard;
                if (x == null || later.hand.contains(x)) continue;
                List<Tile> pool = new ArrayList<>(later.hand);
                pool.add(x);
                Solver.Result r = Solver.solve(pool, jokers, true, Solver.Goal.COVER, x);
                if (!r.forcedUsed || r.covered() != 14) continue;
                if (spare(pool, Solver.realize(r.groups, pool, jokers, x), s, x) == null) continue;
                return new Insight(false, s.round + ". turda attığın " + name(x) + " taşını tutsaydın eli " + later.round + ". turda bitirebilirdin.", x);
            }
        }
        return null;
    }

    /** A tile that was in hand at that turn and is not needed: it could have been thrown instead. */
    private static Tile spare(List<Tile> pool, List<List<Tile>> used, Step s, Tile x) {
        Set<Tile> need = new HashSet<>();
        for (List<Tile> g : used) need.addAll(g);
        for (Tile t : pool) if (t != x && !need.contains(t) && s.hand.contains(t)) return t;
        return null;
    }

    private boolean finishes(List<Tile> h) {
        for (Tile t : h) {
            List<Tile> rest = new ArrayList<>(h);
            rest.remove(t);
            if (Solver.classicWin(rest, jokers)) return true;
        }
        return false;
    }

    private String name(Tile t) {
        if (jokers.isWild(t)) return "okey";
        if (t.fake) return "sahte okey";
        return Tile.COLOR_NAMES[t.color].toLowerCase(new Locale("tr")) + " " + t.num;
    }

    public Jokers jokers() { return jokers; }
}