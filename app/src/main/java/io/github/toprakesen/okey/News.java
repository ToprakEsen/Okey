package io.github.toprakesen.okey;

import java.util.ArrayList;
import java.util.List;

/** What each version brought, newest first; told once after an update. */
final class News {
    private static final String[][] ALL = {
            {"1.19.0",
                    "Lig: her hafta 12 oyuncu, 7 maç. Pazartesi ilk üç yükselir, son üç düşer (Turnuva sayfasında)",
                    "Dört lig: Mahalle, İlçe, Türkiye ve Ustalar; rakipler her ligde güçlenir",
                    "Sefer'in dönüş yolu: Kars'ı geçince Çanakkale'ye 12 yeni durak ve 36 yıldız",
                    "Dönüşte masalar çetin: 121 ile açış, 20 saniyelik hamle, ipucusuz el, geriden başlama"},
            {"1.18.0",
                    "Koç: el bitince en önemli üç hatanı, doğrusuyla birlikte gösterir (eski El özeti'nin yerinde)",
                    "Koçta Göster tuşu seni o ana götürür: attığın taş kırmızı, doğrusu yeşil çerçeveli",
                    "Koç yalnız o an bilebileceğin şeylere bakar; şansa kalan işlere hata demez"},
            {"1.17.0",
                    "Son taş artık her temada başka iner: ok, yumruk, kesik, lale ve ötesi",
                    "Laf at: oyunda yüzüne dokun, bir söz seç; rakipler huylarına göre cevap verir",
                    "Haftanın özeti: İstatistik sayfasında, resim olarak da paylaşılır",
                    "Tuhaf ve Maske temalarının artık kendi sesleri ve müziği var"},
            {"1.16.0",
                    "Yenilikler: her güncellemeden sonra neyin değiştiğini burada görürsün",
                    "Sonucu paylaş: el sonu ekranındaki yuvarlak tuş, tabloyu resim olarak arkadaşlarına gönderir",
                    "Bulmacalar: 36 el, üç tür. Günün Eli sayfasında, üç yıldızla çözmeyi dene",
                    "Eli izle: biten eli baştan sona, herkesin taşları açıkken seyret (El özeti içinde)",
                    "Rakiplerin: her rakibe karşı kaç kez önde bitirdiğin İstatistik sayfasında",
                    "Güncellemeler artık çok daha çabuk bulunur"},
            {"1.15.0",
                    "Yeni tema: Robot, kendi taşları, simgeleri ve sesleriyle",
                    "Ayarlarda Tema seç: temaları resimleriyle gezip seçersin",
                    "Günlük görevler, seviye ve yedekleme"},
    };

    private News() { }

    /**
     * The lines of the versions after this one, up to the installed one; without a known last version only the newest.
     * At most eight, so that the card stays short.
     */
    static List<String> since(String seen, String now) {
        List<String> out = new ArrayList<>();
        for (String[] v : ALL) {
            if (Updater.compare(v[0], now) > 0) continue;
            if (seen != null && Updater.compare(v[0], seen) <= 0) break;
            for (int i = 1; i < v.length && out.size() < 8; i++) out.add(v[i]);
            if (seen == null) break;
        }
        return out;
    }
}