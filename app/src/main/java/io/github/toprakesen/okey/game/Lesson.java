package io.github.toprakesen.okey.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The first lesson: one prepared 101 hand that is played with the real table, one thing at a time:
 * sort, draw, open, discard, add to a meld, take an okey, lay a set and finish.
 */
public final class Lesson {
    public enum Step { SORT, DRAW, OPEN, THROW, WATCH, DRAW_AGAIN, ADD, SWAP, LAY, FINISH, DONE }
    public enum Act { SORT, DRAW, TAKE, OPEN, DISCARD, ADD, LAY, OTHER }

    public static final int COUNT = 9;

    public final Game game;
    public Step step = Step.SORT;
    /** The tile a step is about. */
    private final Tile junk, last, fits, swaps;
    private final List<List<Tile>> rivalOpening = new ArrayList<>();

    public Lesson(String myName) {
        game = new Game(Game.Mode.YUZBIR, new String[]{myName, "Ayşe", "Mehmet", "Elif"}, 1, 20, 1);
        List<Tile> all = Tile.fullSet();
        // yellow 2 is shown, so yellow 3 is the okey
        game.indicator = pick(all, "Y2");
        game.jokers = new Jokers(game.indicator);
        List<Tile> mine = picks(all, "R8 B13 K7 Y6 R1 B3 K11 R10 Y13 R4 B2 K9 Y10 R2 B9 R9 K8 Y7 R5 B4 R3");
        junk = named(mine, "K11");
        last = named(mine, "B9");
        swaps = named(mine, "Y10");
        // in the order they are drawn: me, right, top, left, me
        List<Tile> draws = picks(all, "K13 Y1 K1 B10 R11");
        fits = draws.get(4);
        rivalOpening.add(picks(all, "R11 R12 R13"));
        rivalOpening.add(picks(all, "Y9 Y3 Y11"));
        rivalOpening.add(picks(all, "B12 K12 Y12"));
        Collections.shuffle(all, new Random(5));
        game.players[0].arrange(Collections.emptyList(), mine);
        for (int p = 1; p < 4; p++) {
            List<Tile> h = new ArrayList<>();
            if (p == 2) for (List<Tile> g : rivalOpening) h.addAll(g);
            while (h.size() < 21) h.add(all.remove(all.size() - 1));
            game.players[p].arrange(Collections.emptyList(), h);
        }
        Collections.reverse(draws);
        game.stock.addAll(all);
        game.stock.addAll(draws);
        game.handNo = 1;
        game.dealer = 3;
        game.turn = 0;
        game.phase = Game.Phase.DRAW;
    }

    private static Tile named(List<Tile> l, String s) {
        int c = "RYBK".indexOf(s.charAt(0)), n = Integer.parseInt(s.substring(1));
        for (Tile t : l) if (!t.fake && t.color == c && t.num == n) return t;
        throw new IllegalStateException("no " + s);
    }

    private static Tile pick(List<Tile> all, String s) { Tile t = named(all, s); all.remove(t); return t; }

    private static List<Tile> picks(List<Tile> all, String s) {
        List<Tile> l = new ArrayList<>();
        for (String x : s.split(" ")) l.add(pick(all, x));
        return l;
    }

    /** Is this what the current step asks for? */
    public boolean allows(Act a, Tile t) {
        switch (step) {
            case SORT: return a == Act.SORT;
            case DRAW:
            case DRAW_AGAIN: return a == Act.DRAW || a == Act.SORT;
            case OPEN: return a == Act.OPEN || a == Act.SORT;
            case THROW: return a == Act.DISCARD && t == junk || a == Act.SORT;
            case ADD: return a == Act.ADD && t == fits || a == Act.SORT;
            case SWAP: return a == Act.ADD && t == swaps || a == Act.SORT;
            case LAY: return a == Act.LAY || a == Act.SORT;
            case FINISH: return a == Act.DISCARD && t == last || a == Act.SORT;
            default: return a == Act.SORT;
        }
    }

    /** The tile to move in this step, or null. */
    public Tile tile() {
        switch (step) {
            case THROW: return junk;
            case ADD: return fits;
            case SWAP: return swaps;
            case FINISH: return last;
            default: return null;
        }
    }

    /** The meld on the table to move it to, or -1. */
    public int meld() {
        Tile t = tile();
        if (step != Step.ADD && step != Step.SWAP) return -1;
        for (int i = 0; i < game.table.size(); i++) {
            Meld m = game.table.get(i);
            if (step == Step.SWAP ? m.okeyFor(t, game.jokers) >= 0 : m.owner == 0 && m.canAdd(t, game.jokers) != 0) return i;
        }
        return -1;
    }

    public void sorted() { if (step == Step.SORT) step = Step.DRAW; }

    /** Moves on when the step was done; to be called with every event of the game. */
    public void onEvent(Game.Event e) {
        if (e.type == Game.EvType.HAND_END) { step = Step.DONE; return; }
        if (e.type == Game.EvType.DISCARD && e.player == 3 && step == Step.WATCH) step = Step.DRAW_AGAIN;
        if (e.player != 0) return;
        switch (e.type) {
            case DRAW_STOCK: step = step == Step.DRAW ? Step.OPEN : Step.ADD; break;
            case OPEN: step = Step.THROW; break;
            case DISCARD: if (step == Step.THROW) step = Step.WATCH; break;
            case ADD: step = Step.SWAP; break;
            case TAKE_OKEY: step = Step.LAY; break;
            case MELD: step = Step.FINISH; break;
            default: break;
        }
    }

    /** The rivals follow the script: they throw what they draw; the one across opens with an okey. */
    public void rivalStep() {
        int p = game.turn;
        if (p == 0) return;
        if (game.phase == Game.Phase.DRAW) { game.drawStock(p, -1); return; }
        Tile drawn = null;
        for (Tile t : game.players[p].hand()) drawn = t; // the drawn tile is put behind the others
        if (p == 2 && !game.players[2].opened) game.open(2, rivalOpening);
        game.discard(p, drawn);
    }

    /** 1..COUNT; watching belongs to the discard before it. */
    public int number() {
        int i = step.ordinal() + 1;
        return Math.min(COUNT, step.ordinal() >= Step.WATCH.ordinal() ? i - 1 : i);
    }

    public String title() {
        switch (step) {
            case SORT: return "Taşlarını diz";
            case DRAW: return "Taş çek";
            case OPEN: return "Elini aç";
            case THROW: return "Bir taş at";
            case WATCH: return "Sıra rakiplerde";
            case DRAW_AGAIN: return "Yeniden taş çek";
            case ADD: return "Taş işle";
            case SWAP: return "Okeyi al";
            case LAY: return "Okeyi kullan";
            case FINISH: return "Eli bitir";
            default: return "";
        }
    }

    public String text() {
        switch (step) {
            case SORT: return "Aynı rengin sıralı sayıları ya da aynı sayının farklı renkleri per olur. Sağdaki Seri Diz tuşuna dokun.";
            case DRAW: return "Her sıran bir taş çekmekle başlar. Üstteki desteye dokun.";
            case OPEN: return "13'ler tamamlandı, perlerin 101'i geçti. Aç düğmesine dokun.";
            case THROW: return "Sıran taş atarak biter. İşine yaramayan siyah 11'i sağdaki At alanına sürükle.";
            case WATCH: return "Sıra sağa doğru döner. Mehmet de okeyli bir perle elini açacak.";
            case DRAW_AGAIN: return "Sıra yine sende. Desteye dokun.";
            case ADD: return "Yeşil parlayan taş yerdeki bir pere uyar. Kırmızı 11'i kırmızı 8-9-10'un üstüne sürükle.";
            case SWAP: return "Altın parlayan sarı 10, yerdeki okeyin yerine geçer. Onu okeyin olduğu pere sürükle.";
            case LAY: return "Okey her taşın yerine geçer: sarı 6 ve 7 ile per oldu. Per Aç düğmesine dokun.";
            case FINISH: return "Son taşını atan eli kazanır. Mavi 9'u At alanına sürükle.";
            default: return "";
        }
    }
}