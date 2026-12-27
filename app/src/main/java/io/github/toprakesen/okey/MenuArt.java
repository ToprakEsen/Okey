package io.github.toprakesen.okey;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** Drawn parts of the menu and the settings page. */
final class MenuArt {
    private MenuArt() { }

    /** The felt with a few faint tiles scattered around the edges. */
    static final class Backdrop extends View {
        // x, y (fractions of the view), size (of the height), angle, colour, number
        private static final float[][] TILES = {
                {0.03f, 0.10f, 0.30f, -18, 0, 7}, {0.30f, -0.03f, 0.20f, 14, 2, 11}, {0.62f, 0.00f, 0.17f, -9, 3, 4},
                {0.97f, 0.16f, 0.28f, 20, 1, 13}, {0.00f, 0.80f, 0.26f, 12, 3, 1}, {0.24f, 1.00f, 0.22f, -14, 1, 5},
                {0.78f, 1.02f, 0.22f, 10, 0, 9}, {1.00f, 0.84f, 0.30f, -16, 2, 2}};
        private final TileArt art = new TileArt();
        private final Paint copy = new Paint();
        private android.graphics.Bitmap scene;
        private final RectF r = new RectF();
        private int theme;

        Backdrop(Context c, int theme) { super(c); this.theme = theme; }

        void theme(int t) { theme = t; shade(getWidth(), getHeight()); invalidate(); }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) { shade(w, h); }

        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path path = new android.graphics.Path();

        /** Karma: a dark cut with a gold and a red edge, and a big pale star. */
        private void slashes(Canvas c, float w, float h) {
            p.setColor(0x0FFFFFFF);
            Look.star(path, w * 0.3f, h * 0.55f, h * 0.62f, h * 0.26f, 14);
            c.drawPath(path, p);
            float x = w * 0.7f, d = h * 0.37f;
            int[] col = {Look.RED, 0xFFE8B04B, 0xFF000000 | Look.dark(theme)};
            float[] off = {0, h * 0.02f, h * 0.034f};
            for (int i = 0; i < 3; i++) {
                path.reset();
                path.moveTo(x + off[i], 0);
                path.lineTo(w, 0);
                path.lineTo(w, h);
                path.lineTo(x + d + off[i], h);
                path.close();
                p.setColor(col[i]);
                c.drawPath(path, p);
            }
        }

        private void shade(int w, int h) {
            if (w == 0 || h == 0) return;
            scene = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            Textures.table(new Canvas(scene), w, h, theme);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (scene != null) c.drawBitmap(scene, 0, 0, copy);
            if (Look.karma) { slashes(c, w, h); return; }
            for (float[] t : TILES) {
                float th = h * t[2], tw = th / 1.36f, x = w * t[0], y = h * t[1];
                c.save();
                c.rotate(t[3], x, y);
                r.set(x - tw / 2, y - th / 2, x + tw / 2, y + th / 2);
                art.faceOf(c, r, (int) t[4], (int) t[5], false, false, 0.16f);
                c.restore();
            }
        }
    }

    /** A brass lamp on a cord. */
    static final class Lamp {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path path = new android.graphics.Path();
        private final Shader brass = new LinearGradient(0, -6, 0, 26, new int[]{0xFFD79A3C, 0xFF8A5519, 0xFF5E360C}, null, Shader.TileMode.CLAMP);

        /** Hangs from x0, y0 at x, y, turned by a (radians); on: its brightness. */
        void draw(Canvas c, float x0, float y0, float x, float y, float a, float on) {
            p.setShader(null);
            p.setColor(0xFF17110C);
            p.setStrokeWidth(3);
            c.drawLine(x0, y0, x, y, p);
            c.save();
            c.translate(x, y);
            c.rotate((float) -Math.toDegrees(a));
            p.setColor(TileArt.withAlpha(0xFFFFE2A0, 0.25f + 0.75f * on));
            c.drawOval(-14, 16, 14, 34, p);
            path.reset();
            path.moveTo(-9, -6);
            path.lineTo(9, -6);
            path.quadTo(18, 8, 44, 25);
            path.lineTo(-44, 25);
            path.quadTo(-18, 8, -9, -6);
            path.close();
            p.setColor(0xFF000000);
            p.setShader(brass);
            c.drawPath(path, p);
            p.setShader(null);
            p.setColor(TileArt.withAlpha(0xFFFFE2A0, 0.8f * on));
            c.drawRect(-43, 24, 43, 26, p);
            c.restore();
        }
    }

    /** Settings: how the table and the tiles will look. */
    static final class Preview extends View {
        final TileArt art = new TileArt();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final android.graphics.Path clip = new android.graphics.Path();
        int theme, rack;

        Preview(Context c, int theme, int rack, boolean big) { super(c); this.theme = theme; this.rack = rack; art.big = big; }

        @Override protected void onDraw(Canvas c) {
            float vw = getWidth(), vh = getHeight(), h = vh * 0.6f, w = h / 1.36f, top = vh * 0.17f;
            clip.reset();
            clip.addRoundRect(0, 0, vw, vh, vh * 0.14f, vh * 0.14f, android.graphics.Path.Direction.CW);
            c.save();
            c.clipPath(clip);
            Textures.table(c, vw, vh, theme);
            r.set(vw * 0.05f, vh * 0.08f, vw * 0.95f, vh * 0.92f);
            Textures.rack(c, r, vh * 0.08f, rack, h * 0.07f, top + h * 0.98f);
            c.restore();
            int[][] t = {{0, 7}, {1, 8}, {2, 12}, {3, 1}, {-1, 0}};
            float x = vw / 2 - w * 1.1f * t.length / 2 + w * 0.05f;
            for (int[] a : t) {
                r.set(x, top, x + w, top + h);
                art.faceOf(c, r, a[0], a[1], false, false, 1f);
                x += w * 1.1f;
            }
        }
    }
}
