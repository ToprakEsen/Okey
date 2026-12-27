package io.github.toprakesen.okey;

/** Colours of the table, the rack and the tiles. */
final class Themes {
    static final String[] NAMES = {"Yeşil", "Lacivert", "Bordo", "Ahşap"};
    /** Centre, middle and edge of the radial gradient. */
    private static final int[][] FELT = {
            {0xFF17594F, 0xFF0F3F38, 0xFF082621},
            {0xFF24477C, 0xFF172F57, 0xFF0B1830},
            {0xFF74283A, 0xFF4E1826, 0xFF2A0B13},
            {0xFF5E412A, 0xFF3F2A1A, 0xFF22160D},
    };

    static final String[] RACKS = {"Ceviz", "Meşe", "Siyah"};
    /** Top, middle and bottom of the board. */
    private static final int[][] RACK = {
            {0xFFA26B37, 0xFF7E4E26, 0xFF5D3819},
            {0xFFD8AE74, 0xFFBC8D53, 0xFF946A39},
            {0xFF4A4644, 0xFF312E2D, 0xFF1D1B1B},
    };

    static final String[] TILES = {"Fildişi", "Beyaz", "Koyu", "Tema"};

    private Themes() { }

    private static int[] of(int[][] all, int i) { return all[i >= 0 && i < all.length ? i : 0]; }

    static int[] felt(int theme) { return of(FELT, theme); }

    static boolean wooden(int theme) { return theme == 3; }

    static int[] rack(int rack) { return of(RACK, rack); }
}
