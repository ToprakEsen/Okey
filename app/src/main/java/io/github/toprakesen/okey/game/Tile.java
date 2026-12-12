package io.github.toprakesen.okey.game;

import java.util.ArrayList;
import java.util.List;

/** One okey tile: 1-13 in four colours (two of each), or one of the two false jokers (sahte okey). */
public final class Tile {
    public static final int RED = 0, YELLOW = 1, BLUE = 2, BLACK = 3;
    public static final String[] COLOR_NAMES = {"Kırmızı", "Sarı", "Mavi", "Siyah"};

    public final int id;
    /** 0-3, or -1 for a false joker. */
    public final int color;
    /** 1-13, or 0 for a false joker. */
    public final int num;
    public final boolean fake;

    Tile(int id, int color, int num, boolean fake) {
        this.id = id; this.color = color; this.num = num; this.fake = fake;
    }

    /** All 106 tiles. */
    public static List<Tile> fullSet() {
        List<Tile> l = new ArrayList<>(106);
        int id = 0;
        for (int copy = 0; copy < 2; copy++)
            for (int c = 0; c < 4; c++)
                for (int n = 1; n <= 13; n++) l.add(new Tile(id++, c, n, false));
        l.add(new Tile(id++, -1, 0, true));
        l.add(new Tile(id, -1, 0, true));
        return l;
    }

    @Override public String toString() {
        return fake ? "SO" : "RYBK".charAt(color) + Integer.toString(num);
    }
}
