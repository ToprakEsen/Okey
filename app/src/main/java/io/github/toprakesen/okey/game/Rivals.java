package io.github.toprakesen.okey.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The computer players' names and characters; a name always plays the same way, so one can learn it. */
public final class Rivals {
    public enum Style {
        BALANCED("Dengeli oynar", "Kolay gelsin!"),
        PAIRS("Çifte gitmeyi sever", "Ben çifte giderim"),
        KEEPER("Okeyi sona saklar", "Okeyimi kolay vermem"),
        EARLY("Bir an önce açmaya bakar", "Erken açarım ben"),
        PATIENT("Açmak için acele etmez", "Acelem yok benim"),
        LIGHT("Büyük taşları elinde tutmaz", "Büyük taş bana yük");

        public final String about, greeting;

        Style(String about, String greeting) { this.about = about; this.greeting = greeting; }

        /** What the character amounts to in this kind of game: most of them only show in 101. */
        public Style in(Game.Mode mode) { return mode == Game.Mode.CLASSIC && this != PAIRS ? BALANCED : this; }
    }

    private static final Object[][] ALL = {
            {"Ayşe", Style.EARLY}, {"Mehmet", Style.KEEPER}, {"Zeynep", Style.LIGHT}, {"Hasan", Style.PATIENT},
            {"Elif", Style.BALANCED}, {"Murat", Style.EARLY}, {"Fatma", Style.PAIRS}, {"Emre", Style.LIGHT},
            {"Selin", Style.PAIRS}, {"Kemal", Style.PATIENT}, {"Derya", Style.KEEPER}, {"Burak", Style.BALANCED},
            {"Cem", Style.PAIRS}, {"Nuran", Style.LIGHT}, {"Ece", Style.EARLY},
    };

    private Rivals() { }

    public static Style styleOf(String name) {
        for (Object[] r : ALL) if (r[0].equals(name)) return (Style) r[1];
        return Style.BALANCED;
    }

    /** All names, always in the same order. */
    public static List<String> names() {
        List<String> l = new ArrayList<>();
        for (Object[] r : ALL) l.add((String) r[0]);
        return l;
    }

    /** All names in random order. */
    public static List<String> shuffled(Random rnd) {
        List<String> l = new ArrayList<>();
        for (Object[] r : ALL) l.add((String) r[0]);
        Collections.shuffle(l, rnd);
        return l;
    }

    /** The human and three different rivals. */
    public static String[] table(String human, Random rnd) {
        List<String> l = shuffled(rnd);
        return new String[]{human, l.get(0), l.get(1), l.get(2)};
    }
}