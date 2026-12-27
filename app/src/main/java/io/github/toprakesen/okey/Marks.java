package io.github.toprakesen.okey;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

/** Little ivory tiles with an icon or a number on them, drawn as shapes so that they stay sharp while they move. */
final class Marks {
    static final int PLAY = 1, BARS = 2, BOOK = 3, AGAIN = 4, HOME = 5, CUP = 6, GEAR = 7, PERSON = 8, BRUSH = 9, NOTE = 10;

    final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path = new Path();
    final RectF box = new RectF();
    private final Shader ivory = new LinearGradient(0, 0, 0, 45, 0xFFFFFDF5, 0xFFECE1C8, Shader.TileMode.CLAMP);

    Marks() {
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
    }

    float write(Canvas c, String s, float x, float y, float size, Typeface face, int color) {
        text.setTypeface(face);
        text.setTextSize(size);
        text.setColor(color);
        c.drawText(s, x, y, text);
        return text.measureText(s);
    }

    float width(String s, float size, Typeface face) {
        text.setTypeface(face);
        text.setTextSize(size);
        return text.measureText(s);
    }

    /** An empty tile, 39 by 48, its corner at 0,0. */
    void drawTile(Canvas c, float a) {
        int al = Math.round(255 * a);
        fill.setShader(null);
        fill.setColor(0x59000000);
        fill.setAlpha(al * 0x59 / 255);
        box.set(1, 3, 38, 50);
        c.drawRoundRect(box, 7.5f, 7.5f, fill);
        fill.setColor(0xFFBFAE86);
        fill.setAlpha(al);
        box.set(0, 0, 39, 48);
        c.drawRoundRect(box, 7.5f, 7.5f, fill);
        fill.setColor(0xFF000000);
        fill.setAlpha(al);
        fill.setShader(ivory);
        box.set(0, 0, 39, 45);
        c.drawRoundRect(box, 7.5f, 7.5f, fill);
        fill.setShader(null);
        line.setColor(0xCCFFFFFF);
        line.setAlpha(al * 0xCC / 255);
        line.setStrokeWidth(1.2f);
        box.set(0.75f, 0.75f, 38.25f, 44.25f);
        c.drawRoundRect(box, 6.8f, 6.8f, line);
    }

    /** A number with its dot, or a star in a ring for "*". */
    void drawFace(Canvas c, String s, int color) {
        fill.setShader(null);
        fill.setColor(color);
        if (s.equals("*")) {
            line.setColor(color);
            line.setStrokeWidth(2);
            c.drawCircle(19.5f, 22.5f, 13, line);
            Look.star(path, 19.5f, 23, 9.5f, 3.9f, 0);
            c.drawPath(path, fill);
            return;
        }
        text.setTextAlign(Paint.Align.CENTER);
        write(c, s, 19.5f, s.length() > 2 ? 25 : 27.5f, s.length() > 2 ? 20 : 27, Look.HEAD, color);
        text.setTextAlign(Paint.Align.LEFT);
        c.drawCircle(19.5f, 37, 3.4f, fill);
    }

    void drawIcon(Canvas c, int icon, String mark, int color) {
        if (icon == 0) { drawFace(c, mark, color); return; }
        c.save();
        c.translate(6.5f, 5);
        c.scale(1.08f, 1.08f);
        path.reset();
        switch (icon) {
            case PLAY:
                path.moveTo(8, 5); path.lineTo(8, 19); path.lineTo(19, 12); path.close();
                break;
            case BARS:
                path.moveTo(5, 19); path.lineTo(5, 14); path.moveTo(12, 19); path.lineTo(12, 5); path.moveTo(19, 19); path.lineTo(19, 10);
                break;
            case BOOK:
                path.moveTo(12, 7); path.cubicTo(10, 5.5f, 7, 5, 4, 5.5f); path.lineTo(4, 18); path.cubicTo(7, 17.5f, 10, 18, 12, 19.5f);
                path.cubicTo(14, 18, 17, 17.5f, 20, 18); path.lineTo(20, 5.5f); path.cubicTo(17, 5, 14, 5.5f, 12, 7); path.lineTo(12, 19);
                break;
            case AGAIN:
                path.addArc(4.5f, 4.5f, 19.5f, 19.5f, 0, 315); path.moveTo(19.5f, 3.5f); path.lineTo(19.5f, 7.5f); path.lineTo(15.5f, 7.5f);
                break;
            case HOME:
                path.moveTo(4, 11.5f); path.lineTo(12, 4.5f); path.lineTo(20, 11.5f); path.moveTo(6.5f, 10); path.lineTo(6.5f, 19); path.lineTo(17.5f, 19); path.lineTo(17.5f, 10);
                break;
            case GEAR:
                path.addCircle(12, 12, 3.2f, Path.Direction.CW);
                path.addCircle(12, 12, 6.6f, Path.Direction.CW);
                for (int k = 0; k < 8; k++) {
                    float dx = (float) Math.cos(k * Math.PI / 4), dy = (float) Math.sin(k * Math.PI / 4);
                    path.moveTo(12 + dx * 6.8f, 12 + dy * 6.8f);
                    path.lineTo(12 + dx * 9.4f, 12 + dy * 9.4f);
                }
                break;
            case PERSON:
                path.addCircle(12, 8, 4, Path.Direction.CW);
                path.moveTo(4.5f, 19.5f); path.cubicTo(5, 12.5f, 19, 12.5f, 19.5f, 19.5f);
                break;
            case BRUSH:
                path.moveTo(19.5f, 4.5f); path.lineTo(11, 13); path.moveTo(10.5f, 13); path.cubicTo(7, 12, 6, 15, 6, 16.5f);
                path.cubicTo(6, 18, 5, 19, 4, 19.5f); path.cubicTo(8, 21, 12, 18.5f, 11, 13.5f);
                break;
            case NOTE:
                path.addCircle(7.2f, 17, 2.6f, Path.Direction.CW);
                path.addCircle(16.8f, 15, 2.6f, Path.Direction.CW);
                path.moveTo(9.8f, 17); path.lineTo(9.8f, 6.5f); path.lineTo(19.4f, 4.5f); path.lineTo(19.4f, 15);
                break;
            default: // a cup
                path.moveTo(7, 4); path.lineTo(17, 4); path.lineTo(17, 9); path.cubicTo(17, 16, 7, 16, 7, 9); path.close();
                path.moveTo(7, 6); path.cubicTo(2, 5, 3, 11, 7.5f, 11.5f); path.moveTo(17, 6); path.cubicTo(22, 5, 21, 11, 16.5f, 11.5f);
                path.moveTo(12, 14); path.lineTo(12, 19); path.moveTo(8, 19.5f); path.lineTo(16, 19.5f);
                break;
        }
        if (icon == PLAY) { fill.setColor(color); c.drawPath(path, fill); }
        line.setColor(color);
        line.setStrokeWidth(2.4f);
        c.drawPath(path, line);
        c.restore();
        fill.setColor(color);
        c.drawCircle(19.5f, 38, 3.2f, fill);
    }
}
