package io.github.toprakesen.okey;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Simple drawn faces for the computer players; the look depends only on the name. */
final class AvatarArt {
    private static final int[] SKIN = {0xFFF6D3B3, 0xFFEBBE96, 0xFFD9A27A};
    private static final int[] HAIR = {0xFF2B2320, 0xFF5A3A22, 0xFF8A5A2B, 0xFF9A9A9A};

    // name, long hair, hair colour, skin, moustache, glasses
    private static final Object[][] LOOKS = {
            {"Ayşe", true, 1, 0, false, false}, {"Mehmet", false, 0, 1, true, false},
            {"Zeynep", true, 0, 1, false, true}, {"Hasan", false, 3, 1, true, true},
            {"Elif", true, 2, 0, false, false}, {"Murat", false, 0, 2, false, false},
            {"Fatma", true, 3, 1, false, true}, {"Emre", false, 1, 0, false, true},
            {"Selin", true, 0, 0, false, false}, {"Kemal", false, 3, 0, true, false},
            {"Derya", true, 1, 2, false, false}, {"Burak", false, 2, 1, false, false},
    };

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path clip = new Path();

    AvatarArt() {
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
    }

    private static Object[] look(String name) {
        for (Object[] l : LOOKS) if (l[0].equals(name)) return l;
        return LOOKS[Math.floorMod(name.hashCode(), LOOKS.length)];
    }

    /** Head and shoulders inside the circle; the caller has already drawn the seat-coloured disc. */
    void draw(Canvas c, float x, float y, float rad, String name, int shirt) {
        Object[] l = look(name);
        boolean longHair = (Boolean) l[1];
        int hair = HAIR[(Integer) l[2]], skin = SKIN[(Integer) l[3]];
        c.save();
        clip.reset();
        clip.addCircle(x, y, rad, Path.Direction.CW);
        c.clipPath(clip);

        float fy = y - rad * 0.05f, fr = rad * 0.5f;
        fill.setColor(hair);
        if (longHair) {
            r.set(x - fr * 1.32f, fy - fr * 1.25f, x + fr * 1.32f, fy + fr * 1.75f);
            c.drawRoundRect(r, fr * 1.2f, fr * 1.2f, fill);
        }
        // shoulders, neck, head
        fill.setColor(shirt);
        r.set(x - rad * 0.8f, y + rad * 0.56f, x + rad * 0.8f, y + rad * 1.8f);
        c.drawOval(r, fill);
        fill.setColor(skin);
        c.drawRect(x - fr * 0.32f, fy + fr * 0.6f, x + fr * 0.32f, fy + fr * 1.4f, fill);
        c.drawCircle(x, fy, fr, fill);
        // hair on top of the head
        fill.setColor(hair);
        r.set(x - fr * 1.08f, fy - fr * 1.15f, x + fr * 1.08f, fy + fr * 0.85f);
        c.drawArc(r, 192, 156, false, fill);

        // eyes, mouth
        fill.setColor(0xFF2A2523);
        c.drawCircle(x - fr * 0.38f, fy + fr * 0.08f, fr * 0.1f, fill);
        c.drawCircle(x + fr * 0.38f, fy + fr * 0.08f, fr * 0.1f, fill);
        line.setColor(0xFF9C4A3C);
        line.setStrokeWidth(fr * 0.1f);
        r.set(x - fr * 0.36f, fy + fr * 0.1f, x + fr * 0.36f, fy + fr * 0.68f);
        c.drawArc(r, 30, 120, false, line);
        if ((Boolean) l[4]) {
            line.setColor(hair);
            line.setStrokeWidth(fr * 0.18f);
            c.drawLine(x - fr * 0.3f, fy + fr * 0.42f, x + fr * 0.3f, fy + fr * 0.42f, line);
        }
        if ((Boolean) l[5]) {
            line.setColor(0xFF39424E);
            line.setStrokeWidth(fr * 0.08f);
            c.drawCircle(x - fr * 0.38f, fy + fr * 0.08f, fr * 0.27f, line);
            c.drawCircle(x + fr * 0.38f, fy + fr * 0.08f, fr * 0.27f, line);
            c.drawLine(x - fr * 0.11f, fy + fr * 0.08f, x + fr * 0.11f, fy + fr * 0.08f, line);
        }
        c.restore();
    }
}
