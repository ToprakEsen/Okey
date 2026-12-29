package io.github.toprakesen.okey.game;

import java.util.Random;

/** What the human can say at the table with one tap, and what the rivals answer: everybody in their own way. Answers know nothing about anybody's tiles. */
public final class Talk {
    public enum Line {
        NUDGE("Hadi be!", "Geliyorum ortak!", "Tamam, tamam!", "Atıyorum işte"),
        PRAISE("Eline sağlık", "Sağ ol ortak!", "Sağ ol!", "Teşekkürler"),
        LUCK("Şans işte", "Şansımız dönüyor", "Şans da lazım", "Ustalık o, ustalık"),
        CLAIM("Bu el benim", "Arkandayım ortak!", "Göreceğiz!", "Rüyanda görürsün"),
        WORRY("Taş gelmiyor ki", "Ben hallederim ortak", "Bana da gelmiyor", "Gelir, gelir"),
        ASK("Okey kimde?", "Söyleyemem, duyarlar", "Söyler miyim hiç!", "Bende değil... belki"),
        TEA("Çaylar benden", "Yenilenler ödesin", "Benimki demli olsun", "Eyvallah!"),
        SORRY("Kusura bakma", "Boş ver ortak, devam", "Estağfurullah", "Olur öyle");

        public final String text;
        final String ally;
        final String[] any;

        Line(String text, String ally, String... any) { this.text = text; this.ally = ally; this.any = any; }
    }

    /** By character (the order of Rivals.Style) and line. */
    private static final String[][] OWN = {
            {"Düşünüyorum, az dur", "Sıradan bir eldi", "Biraz şans, biraz akıl", "Belli olmaz", "Dizilişi değiştir", "Arayan bulur", "İki şekerli lütfen", "Oyun bu, olur"},
            {"Çiftlerimi sayıyorum", "Çift uğurludur", "Şans çift gelir", "Çifte gidersem görürsün", "Çifte dön, çifte", "Çiftimin yanında!", "Çift şekerli olsun", "İki kere affettim"},
            {"Dur, okeyi düşünüyorum", "Okey sağ olsun", "Okey beni sever", "Okeyi görünce konuş", "Okey çek, düzelir", "Bende olsa vermem", "Kaybeden ödesin", "Unutmam ama"},
            {"Ben hep hızlıyım!", "Erken davrandım", "Cesaretin şansı", "Benden önce mi? Zor", "Aç gitsin elindekini", "Bende olsa açardım", "Çabuk gelsin!", "Geç geç, devam!"},
            {"Acele işe şeytan karışır", "Sabrın sonu", "Bekleyene gelir", "Erken konuşma", "Sabret biraz", "Vakti gelince görürsün", "Demlensin, beklerim", "Canın sağ olsun"},
            {"Büyükleri ayırıyorum", "Yükü atınca oluyor", "Hafif elin şansı", "Elim hafif, dikkat", "Büyükleri at, rahatla", "Bende olsa uçardım", "Açık olsun, hafif", "Yük etme kendine"},
    };

    private Talk() { }

    /** ally: the human's partner speaks. */
    public static String answer(Line l, Rivals.Style s, boolean ally, Random rnd) {
        if (ally && rnd.nextInt(3) > 0) return l.ally;
        return rnd.nextInt(2) == 0 ? OWN[s.ordinal()][l.ordinal()] : l.any[rnd.nextInt(l.any.length)];
    }

    /** Who answers. praised: the rival who did something worth it last (0 = nobody). */
    public static int who(Line l, Game g, int praised, Random rnd) {
        if (l == Line.NUDGE && g.turn > 0) return g.turn;
        if (l == Line.PRAISE && praised > 0) return praised;
        if (g.partners && l != Line.NUDGE && rnd.nextInt(5) < 3) return Game.partner(0);
        return 1 + rnd.nextInt(3);
    }
}