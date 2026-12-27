package io.github.toprakesen.okey;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Simple drawn faces: the computer players' look depends on their name, the human picks one. */
final class AvatarArt {
    private static final int[] SKIN = {0xFFF6D3B3, 0xFFEBBE96, 0xFFD9A27A, 0xFFA9744F};
    private static final int[] HAIR = {0xFF2B2320, 0xFF5A3A22, 0xFF8A5A2B, 0xFF9A9A9A, 0xFFD9A441};

    private static final int NONE = 0, SCARF = 1, CAP = 2, BEARD = 3;

    private static final class Look {
        final String name; final boolean longHair, moustache, glasses; final int hair, skin, extra, color;
        Look(String name, boolean longHair, int hair, int skin, boolean moustache, boolean glasses, int extra, int color) {
            this.name = name; this.longHair = longHair; this.hair = HAIR[hair]; this.skin = SKIN[skin];
            this.moustache = moustache; this.glasses = glasses; this.extra = extra; this.color = color;
        }
    }

    private static Look bot(String name, boolean longHair, int hair, int skin, boolean moustache, boolean glasses) {
        return new Look(name, longHair, hair, skin, moustache, glasses, NONE, 0);
    }

    private static final Look[] BOTS = {
            bot("Ayşe", true, 1, 0, false, false), bot("Mehmet", false, 0, 1, true, false),
            bot("Zeynep", true, 0, 1, false, true), bot("Hasan", false, 3, 1, true, true),
            bot("Elif", true, 2, 0, false, false), bot("Murat", false, 0, 2, false, false),
            bot("Fatma", true, 3, 1, false, true), bot("Emre", false, 1, 0, false, true),
            bot("Selin", true, 0, 0, false, false), bot("Kemal", false, 3, 0, true, false),
            bot("Derya", true, 1, 2, false, false), bot("Burak", false, 2, 1, false, false),
            new Look("Cem", false, 0, 2, false, false, BEARD, 0), new Look("Nuran", false, 0, 1, false, false, SCARF, 0xFF3F8F6B),
            bot("Ece", true, 4, 0, false, false),
    };

    /** What the human can choose from; the name is what a screen reader says. */
    private static final Look[] MINE = {
            new Look("Kısa saçlı", false, 1, 1, false, false, NONE, 0),
            new Look("Uzun saçlı", true, 0, 0, false, false, NONE, 0),
            new Look("Sakallı", false, 0, 1, false, false, BEARD, 0),
            new Look("Başörtülü", false, 0, 0, false, false, SCARF, 0xFF2C7F96),
            new Look("Kasketli", false, 3, 1, true, false, CAP, 0xFF5B6470),
            new Look("Sarışın", true, 4, 0, false, false, NONE, 0),
            new Look("Gözlüklü", false, 0, 2, false, true, NONE, 0),
            new Look("Gözlüklü, uzun saçlı", true, 1, 1, false, true, NONE, 0),
            new Look("Şapkalı", false, 1, 3, false, false, CAP, 0xFFB23A3A),
            new Look("Başörtülü, gözlüklü", false, 0, 1, false, true, SCARF, 0xFF8A5AA8),
    };
    /** After the faces come the icons of the theme in use: the same number is another picture in every theme. */
    static final int FACES = MINE.length, COUNT = FACES + Art.ICONS;

    /** Both kinds, for choosing. */
    static final String[] GROUPS = {"Yüzler", "Tema simgeleri"};

    /** What the human has chosen, and the last face: where a theme needs a head on shoulders. */
    private static int me, myFace;
    static void choose(int avatar, int face) { me = avatar; myFace = face; }

    /** Whose icons; -1 = of the theme in use. */
    int theme = -1;
    private int whose() { return theme >= 0 ? theme : Art.now(); }

    /** The icon of a computer player, none of those taken (bits). Kahvehane's are people: men and women get their own. */
    int iconFor(String name, int taken) {
        int n = Math.floorMod(name.hashCode(), BOTS.length);
        for (int i = 0; i < BOTS.length; i++) if (BOTS[i].name.equals(name)) n = i;
        boolean woman = BOTS[n].longHair || BOTS[n].extra == SCARF;
        int[] own = whose() != Skin.KAHVE ? new int[0] : woman ? new int[]{4, 5, 6} : new int[]{0, 1, 2, 3, 7, 8};
        for (int i = 0; i < own.length; i++) { int k = own[(n + i) % own.length]; if ((taken >> k & 1) == 0) return k; }
        for (int i = 0; i < Art.ICONS; i++) { int k = (n * 3 + 9 + i) % Art.ICONS; if ((taken >> k & 1) == 0) return k; }
        return 0;
    }

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    /** How far the eyes are open, for blinking. */
    float eyes = 1;
    private final Path clip = new Path();

    AvatarArt() {
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
    }

    private static Look mine(int i) { return MINE[i >= 0 && i < FACES ? i : myFace]; }

    static String describe(int i) { return i >= FACES ? Art.iconName(Art.now(), i - FACES) : mine(i).name; }
    static boolean longHair(int i) { return mine(i).longHair; }

    /** A whole portrait: seat-coloured ring, darker disc, face. mine < 0: the computer player of that name. */
    void portrait(Canvas c, float x, float y, float rad, String name, int mine, int color) { portrait(c, x, y, rad, name, mine, color, color, 0x59000000); }

    /** color: the shirt; ring and inner: the disc behind the face, 0 = none. */
    void portrait(Canvas c, float x, float y, float rad, String name, int mine, int color, int ring, int inner) {
        if (ring != 0 || inner != 0) {
            int icon = mine >= FACES ? mine - FACES : mine < 0 && me >= FACES ? iconFor(name, 1 << me - FACES) : -1;
            if (icon >= 0) { Art.icon(c, x, y, rad, whose(), icon, color == TileArt.GOLD ? 0 : color); return; }
        }
        if (ring != 0) { fill.setColor(ring); c.drawCircle(x, y, rad, fill); }
        if (inner != 0) { fill.setColor(inner); c.drawCircle(x, y, rad * 0.88f, fill); }
        if (mine >= 0) face(c, x, y, rad * 0.88f, mine(mine), color);
        else draw(c, x, y, rad * 0.88f, name, color);
    }

    /** Head and shoulders inside the circle; the caller has already drawn the seat-coloured disc. */
    void draw(Canvas c, float x, float y, float rad, String name, int shirt) {
        Look look = BOTS[Math.floorMod(name.hashCode(), BOTS.length)];
        for (Look l : BOTS) if (l.name.equals(name)) look = l;
        face(c, x, y, rad, look, shirt);
    }

    private void face(Canvas c, float x, float y, float rad, Look l, int shirt) {
        c.save();
        clip.reset();
        clip.addCircle(x, y, rad, Path.Direction.CW);
        c.clipPath(clip);

        float fy = y - rad * 0.05f, fr = rad * 0.5f;
        fill.setColor(l.hair);
        if (l.longHair) {
            r.set(x - fr * 1.32f, fy - fr * 1.25f, x + fr * 1.32f, fy + fr * 1.75f);
            c.drawRoundRect(r, fr * 1.2f, fr * 1.2f, fill);
        }
        // shoulders, neck, head
        fill.setColor(shirt);
        r.set(x - rad * 0.8f, y + rad * 0.56f, x + rad * 0.8f, y + rad * 1.8f);
        c.drawOval(r, fill);
        if (l.extra == SCARF) {
            fill.setColor(l.color);
            r.set(x - fr * 1.25f, fy - fr * 1.28f, x + fr * 1.25f, fy + fr * 1.35f);
            c.drawOval(r, fill);
            r.set(x - fr * 1.05f, fy + fr * 0.6f, x + fr * 1.05f, fy + fr * 2.1f);
            c.drawOval(r, fill);
            fill.setColor(l.skin);
            r.set(x - fr * 0.84f, fy - fr * 0.86f, x + fr * 0.84f, fy + fr * 0.95f);
            c.drawOval(r, fill);
            line.setColor(0x33000000);
            line.setStrokeWidth(fr * 0.07f);
            r.set(x - fr * 0.9f, fy + fr * 0.55f, x + fr * 0.9f, fy + fr * 1.5f);
            c.drawArc(r, 20, 140, false, line);
        } else {
            fill.setColor(l.skin);
            c.drawRect(x - fr * 0.32f, fy + fr * 0.6f, x + fr * 0.32f, fy + fr * 1.4f, fill);
            c.drawCircle(x, fy, fr, fill);
            if (l.extra == BEARD) {
                fill.setColor(l.hair);
                r.set(x - fr * 1.02f, fy - fr * 1.0f, x + fr * 1.02f, fy + fr * 1.14f);
                c.drawArc(r, 8, 164, false, fill);
                fill.setColor(l.skin);
                r.set(x - fr * 0.66f, fy - fr * 0.3f, x + fr * 0.66f, fy + fr * 0.36f);
                c.drawOval(r, fill);
            }
            // hair on top of the head
            fill.setColor(l.hair);
            r.set(x - fr * 1.08f, fy - fr * 1.15f, x + fr * 1.08f, fy + fr * 0.85f);
            c.drawArc(r, 192, 156, false, fill);
            if (l.extra == CAP) {
                fill.setColor(l.color);
                r.set(x - fr * 1.14f, fy - fr * 1.34f, x + fr * 1.14f, fy + fr * 0.56f);
                c.drawArc(r, 186, 168, false, fill);
                r.set(x - fr * 1.3f, fy - fr * 0.6f, x + fr * 1.3f, fy - fr * 0.34f);
                c.drawRoundRect(r, fr * 0.13f, fr * 0.13f, fill);
                fill.setColor(0x33000000);
                c.drawRoundRect(r, fr * 0.13f, fr * 0.13f, fill);
            }
        }

        // eyes, mouth
        fill.setColor(0xFF2A2523);
        for (int d = -1; d <= 1; d += 2) {
            r.set(x + d * fr * 0.38f - fr * 0.1f, fy + fr * (0.08f - 0.1f * eyes), x + d * fr * 0.38f + fr * 0.1f, fy + fr * (0.08f + 0.1f * eyes));
            c.drawOval(r, fill);
        }
        line.setColor(l.extra == BEARD ? 0xFFE29A86 : 0xFF9C4A3C);
        line.setStrokeWidth(fr * 0.1f);
        r.set(x - fr * 0.36f, fy + fr * 0.1f, x + fr * 0.36f, fy + fr * 0.68f);
        c.drawArc(r, 30, 120, false, line);
        if (l.moustache) {
            line.setColor(l.hair);
            line.setStrokeWidth(fr * 0.18f);
            c.drawLine(x - fr * 0.3f, fy + fr * 0.42f, x + fr * 0.3f, fy + fr * 0.42f, line);
        }
        if (l.glasses) {
            line.setColor(0xFF39424E);
            line.setStrokeWidth(fr * 0.08f);
            c.drawCircle(x - fr * 0.38f, fy + fr * 0.08f, fr * 0.27f, line);
            c.drawCircle(x + fr * 0.38f, fy + fr * 0.08f, fr * 0.27f, line);
            c.drawLine(x - fr * 0.11f, fy + fr * 0.08f, x + fr * 0.11f, fy + fr * 0.08f, line);
        }
        c.restore();
    }
}
