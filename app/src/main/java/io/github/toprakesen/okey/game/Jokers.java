package io.github.toprakesen.okey.game;

/**
 * The okey of one hand: the tile one higher than the indicator (gösterge), same colour, 13 → 1.
 * Real okey tiles are wild. False jokers stand for the okey tile itself, nothing else.
 */
public final class Jokers {
    public final int color, num;

    public Jokers(Tile indicator) {
        color = indicator.color;
        num = indicator.num == 13 ? 1 : indicator.num + 1;
    }

    public Jokers(int color, int num) { this.color = color; this.num = num; }

    public boolean isWild(Tile t) { return !t.fake && t.color == color && t.num == num; }

    /** Colour the tile plays as (false joker → okey colour). */
    public int c(Tile t) { return t.fake ? color : t.color; }

    /** Number the tile plays as (false joker → okey number). */
    public int n(Tile t) { return t.fake ? num : t.num; }

    /** Solver index 0..51 of a non-wild tile. */
    public int idx(Tile t) { return c(t) * 13 + n(t) - 1; }

    /** Points a tile left in hand costs in 101: its number, an okey 101. */
    public int penaltyValue(Tile t) { return isWild(t) ? 101 : n(t); }
}
