package io.github.toprakesen.okey;

/** Table colours: centre, middle and edge of the radial gradient. */
final class Themes {
    static final String[] NAMES = {"Yeşil", "Lacivert", "Bordo", "Ahşap"};
    private static final int[][] FELT = {
            {0xFF17594F, 0xFF0F3F38, 0xFF082621},
            {0xFF24477C, 0xFF172F57, 0xFF0B1830},
            {0xFF74283A, 0xFF4E1826, 0xFF2A0B13},
            {0xFF5E412A, 0xFF3F2A1A, 0xFF22160D},
    };

    private Themes() { }

    static int[] felt(int theme) { return FELT[theme >= 0 && theme < FELT.length ? theme : 0]; }
}
