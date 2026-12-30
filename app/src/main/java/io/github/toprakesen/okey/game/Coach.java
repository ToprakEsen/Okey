package io.github.toprakesen.okey.game;

import java.util.ArrayList;
import java.util.List;

/**
 * Looks at a finished hand like somebody who sat behind the player: the mistakes that mattered most, worst first.
 * It only blames what could be known at that moment; what only luck decided is a remark. Slow (many solver
 * runs): use it off the screen's thread.
 */
public final class Coach {
    public static final int MOST = 3;
    /** A discard this much worse than the best one is a mistake, up to {@link #SAME} it is as good. */
    static final int WORSE = 45, SAME = 25;

    public static final class Mistake {
        public final int round;
        public final String title, why;
        /** What it cost for certain ("101 ceza"), or null. */
        public final String cost;
        /** The tile that went wrong and the better one; each may be null. */
        public final Tile did, better;
        /** What should have been done with the better one. */
        public final String advice;
        /** The moment on the hand's tape, -1 if it was not taped. */
        public final int frame;
        final int weight;

        Mistake(int weight, int round, int frame, String title, String why, String cost, Tile did, Tile better) {
            this.weight = weight; this.round = round; this.frame = frame; this.title = title; this.why = why;
            this.cost = cost; this.did = did; this.better = better;
            advice = title.startsWith("Soldaki") || title.equals("Okeyi almadın") ? "bunu al" : title.startsWith("Taşını") ? "bunu koy" : "bunu at";
        }
    }

    /** Worst first, at most {@link #MOST}. */
    public final List<Mistake> mistakes = new ArrayList<>();
    /** What else there is to say. */
    public final List<Review.Insight> remarks = new ArrayList<>();
    /** Discards that were looked at, and how many of them were (nearly) the best choice. */
    public int judged, right;

    private final Review r;
    private final Jokers j;
    private final Bot eye = new Bot(2, 0);

    public Coach(Review review) {
        r = review;
        j = r.jokers;
        List<Review.Step> before = r.progress();
        List<Mistake> all = new ArrayList<>();
        Review.Step missed = chances(before, all);
        for (Review.Step s : r.steps) {
            if (s.discard == null) continue;
            if (s.fined) { fined(s, all); continue; }
            Mistake m = discard(s);
            if (m != null && s != missed) all.add(m);
        }
        if (!r.classic) table(all);
        all.sort((a, b) -> a.weight != b.weight ? b.weight - a.weight : a.round - b.round);
        mistakes.addAll(all.subList(0, Math.min(MOST, all.size())));
        remarks(before, missed);
    }

    // ------------------------------------------------------------------ chances not taken

    /** The first turn at which the hand could have been opened (classic: finished), if it was not. */
    private Review.Step chances(List<Review.Step> before, List<Mistake> all) {
        if (r.classic) {
            for (Review.Step s : before) {
                if (s.discard == null || !r.finishes(s.hand)) continue;
                all.add(new Mistake(300, s.round, s.at, "Eli bitirmedin", "Elin bitiyordu: on dört taşın perdeydi, taş atıp devam ettin.", null, s.discard, null));
                return s;
            }
            for (Review.Step s : before) {
                if (s.offered == null || s.drawn == null) continue;
                List<Tile> h = new ArrayList<>(s.hand);
                h.remove(s.drawn);
                int was = r.cover(h);
                h.add(s.offered);
                int with = Math.min(14, r.cover(h));
                boolean wild = j.isWild(s.offered);
                // what came instead was as good
                if (!wild && (with - was < 3 || Math.min(14, r.cover(s.hand)) >= with)) continue;
                all.add(new Mistake(wild ? 200 : 40 + 8 * (with - was), s.round, s.drawAt, wild ? "Okeyi almadın" : "Soldaki taşı almadın",
                        wild ? "Solundaki rakip okey attı, sen desteden çektin." : "Soldaki " + r.name(s.offered) + " ile perdeki taşların " + was + " yerine " + with + " olurdu.",
                        null, null, s.offered));
            }
            return null;
        }
        Review.Insight open = r.missedOpening(before);
        boolean took = open == null;
        if (took) open = r.missedTake(before);
        if (open == null) return null;
        Review.Step s = open.step;
        int late = -1;
        for (Review.Step x : r.steps) if (x.openedHere) late = x.round - s.round;
        boolean never = !r.opened && !r.won && r.factor > 0;
        if (!never && !took && s.value < s.bar) return null; // waiting a little instead of opening with pairs: a matter of taste
        int weight = never ? 180 : r.won ? 25 : 35 + 15 * Math.max(0, late);
        all.add(new Mistake(took ? weight * 4 / 5 : weight, s.round, took ? s.drawAt : s.at, took ? "Soldaki taşı almadın" : "Açmadan bekledin", open.text,
                never ? Math.min(202 * r.factor, 404) + " ceza" : null, null, took ? s.offered : null));
        return s;
    }

    // ------------------------------------------------------------------ discards

    private void fined(Review.Step s, List<Mistake> all) {
        boolean okey = j.isWild(s.discard);
        all.add(new Mistake(okey ? 230 : 210, s.round, s.at, okey ? "Okey attın" : "İşlek taş attın",
                okey ? "Okey atmak ceza yazar; son taşın değilse elinde tut." : "Attığın " + r.name(s.discard) + " yerdeki bir pere işleniyordu.", "101 ceza", s.discard, okey ? null : other(s)));
    }

    /** The best discard of that turn, or null when there was no choice. */
    private Tile other(Review.Step s) {
        Tile best = null;
        double top = -1e18;
        for (Tile t : Bot.distinct(s.rest, j)) {
            if (j.isWild(t) || s.could.contains(t) || s.fits.contains(t)) continue;
            double v = score(s, t);
            if (v > top) { top = v; best = t; }
        }
        return best;
    }

    private static List<Tile> without(List<Tile> h, Tile t) {
        List<Tile> l = new ArrayList<>(h);
        l.remove(t);
        return l;
    }

    private boolean open(Review.Step s) { return s.opened || s.openedHere; }

    /** How good the hand is after throwing this tile, as the best rivals see it. */
    private double score(Review.Step s, Tile t) {
        double v = eye.worth(j, r.classic, open(s), without(s.rest, t));
        return r.classic ? v : v + j.n(t) * (open(s) ? 6 : -2);
    }

    private Mistake discard(Review.Step s) {
        if (s.rest.size() < 3 || r.pairsOpened && open(s)) return null;
        Tile x = s.discard, b = other(s);
        if (b == null) return null;
        if (j.isWild(x)) return new Mistake(250, s.round, s.at, "Okeyi attın", "Okey her taşın yerine geçer; elinde kalsaydı her peri tamamlardı.", null, x, b);
        judged++;
        double loss = score(s, b) - score(s, x);
        if (loss <= SAME || j.idx(x) == j.idx(b)) { right++; return null; }
        if (loss < WORSE) return null;
        if (open(s)) {
            // written at the end: only what really stayed in hand
            int more = j.n(b) - j.n(x);
            if (r.won || r.factor == 0 || more < 4 || !r.left.contains(b)) return null;
            return new Mistake(more * r.factor, s.round, s.at, "Büyük taşı tuttun",
                    "Açtıktan sonra büyük taşlardan kurtul: " + r.name(b) + " elinde kaldı, sen " + r.name(x) + " attın.", more * r.factor + " ceza", x, b);
        }
        List<Tile> mine = without(s.rest, x), best = without(s.rest, b);
        int a = melds(mine), c = melds(best);
        if (c > a) return new Mistake(r.classic ? 15 * (c - a) : Math.min(90, 20 + c - a), s.round, s.at, "Perini bozdun",
                "Attığın " + r.name(x) + " perdeydi: " + (r.classic ? "perdeki taşların " + c + " yerine " + a + " oldu." : "perlerin " + c + " yerine " + a + " puan etti."), null, x, b);
        int p = Solver.pairCount(mine, j), q = Solver.pairCount(best, j);
        if (q > p && q >= 4) return new Mistake(15 + 5 * q, s.round, s.at, "Çiftini bozdun", "Attığın " + r.name(x) + " çiftti: " + q + " çiftin " + p + " oldu.", null, x, b);
        if (c < a) return null; // a matter of taste
        int now = outs(s, mine, a), then = outs(s, best, c);
        if (then - now < 3) return null;
        return new Mistake(8 + 3 * (then - now), s.round, s.at, "Bekleyen taşını attın",
                "Bu atıştan sonra elini " + now + " çeşit taş büyütebilirdi; " + r.name(b) + " atsan " + then + " çeşit olurdu.", null, x, b);
    }

    private int melds(List<Tile> h) { return r.classic ? Math.min(14, r.cover(h)) : r.value(h); }

    /** How many different tiles, not all seen yet, would make the sets and runs worth more. */
    private int outs(Review.Step s, List<Tile> h, int now) {
        int n = 0;
        List<Tile> with = new ArrayList<>(h);
        with.add(null);
        for (int i = 0; i < 52; i++) {
            if (s.gone[i] >= 2) continue;
            with.set(h.size(), new Tile(-1 - i, i / 13, i % 13 + 1, false));
            if (j.isWild(with.get(h.size()))) continue;
            if (melds(with) > now) n++;
        }
        return n;
    }

    // ------------------------------------------------------------------ after opening

    private void table(List<Mistake> all) {
        if (r.lostOkeys > 0) {
            int round = r.lastRound();
            all.add(new Mistake(100 * r.lostOkeys, round, r.lostAt, "Okeyini kaptırdın", "Yere koyduğun okeyin yerine geçtiği taş bir rakipteydi; okeyi alıp sana ceza yazdırdı.", 101 * r.lostOkeys + " ceza", null, null));
        }
        if (r.won || !r.opened || r.factor == 0 || r.steps.isEmpty()) return;
        Review.Step s = r.steps.get(r.steps.size() - 1);
        int sum = 0, n = 0;
        Tile big = null;
        for (Tile t : s.could) {
            if (!r.left.contains(t)) continue;
            n++;
            sum += j.penaltyValue(t);
            if (big == null || j.penaltyValue(t) > j.penaltyValue(big)) big = t;
        }
        if (n == 0) return;
        sum *= r.factor * (r.pairsOpened ? 2 : 1);
        all.add(new Mistake(sum, s.round, s.at, "Taşını elinde tuttun", j.isWild(big) && n == 1 ? "Okeyi yere koyabilirdin; elde kalan okey 101 yazar."
                : "Son turunda yere koyabileceğin " + n + " taş elinde kaldı.", sum + " ceza", null, big));
    }

    // ------------------------------------------------------------------ remarks

    private void remarks(List<Review.Step> before, Review.Step missed) {
        if (missed == null && !(r.classic && r.won)) {
            Review.Insight k = r.classic ? r.keptClassic(before) : r.kept(before);
            boolean told = false;
            if (k != null) for (Mistake m : mistakes) if (m.did == k.step.discard) told = true;
            if (k != null && !told) {
                Review.Insight l = new Review.Insight(false, "Şans işi: " + k.text + " O an bunu bilemezdin.", k.tiles.toArray(new Tile[0]));
                l.luck = true;
                remarks.add(l);
            }
        }
        for (Review.Insight i : r.insights()) if (i.step == null && (i.good || i.remark)) remarks.add(i);
    }
}