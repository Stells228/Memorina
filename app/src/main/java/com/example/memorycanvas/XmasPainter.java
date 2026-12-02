package com.example.memorycanvas;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Узоры плиток календаря и новогодние украшения */
final class XmasPainter {
    private XmasPainter() {}

    // стили плиток
    static final int LIGHT_GREEN_STRIPES = 0, DARK_GREEN = 1, RED_SNOW = 2, RED_STRIPES = 3, CREAM_STRIPES = 4;
    static final int STYLES = 5;

    static final int RED = Color.rgb(200, 50, 58);
    static final int RED_DARK = Color.rgb(126, 20, 27);

    /** Цвет большой цифры на плитке данного стиля */
    static int numberColor(int style) {
        switch (style) {
            case RED_SNOW:
            case RED_STRIPES:
                return RED_DARK;
            default:
                return RED;
        }
    }

    /** Фон плитки: заливка + полоски или снежинки, обрезанные по скруглённому прямоугольнику */
    static void drawTile(Canvas c, RectF r, float radius, int style, float density) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int base, extra;
        switch (style) {
            case LIGHT_GREEN_STRIPES: base = Color.rgb(140, 199, 161); extra = Color.rgb(124, 184, 146); break;
            case DARK_GREEN:          base = Color.rgb(31, 91, 67);    extra = Color.rgb(46, 112, 85);   break;
            case RED_SNOW:            base = Color.rgb(176, 36, 45);   extra = Color.rgb(196, 62, 70);   break;
            case RED_STRIPES:         base = Color.rgb(192, 48, 58);   extra = Color.rgb(172, 37, 47);   break;
            default:                  base = Color.rgb(239, 228, 204); extra = Color.rgb(229, 214, 184); break;
        }

        c.save();
        Path clip = new Path();
        clip.addRoundRect(r, radius, radius, Path.Direction.CW);
        c.clipPath(clip);
        c.drawColor(base);

        if (style == DARK_GREEN || style == RED_SNOW) {
            // россыпь маленьких снежинок
            float step = 26 * density;
            int row = 0;
            for (float y = r.top + step / 2; y < r.bottom + step; y += step, row++) {
                float shift = (row % 2) * step / 2;
                for (float x = r.left + step / 2 - shift; x < r.right + step; x += step) {
                    IcePainter.drawSnowflake(c, x, y, 4.5f * density, extra, 1.2f * density);
                }
            }
        } else {
            // диагональные полоски
            p.setColor(extra);
            p.setStrokeWidth(9 * density);
            float step = 22 * density;
            float span = r.width() + r.height();
            for (float d = -r.height(); d < span; d += step) {
                c.drawLine(r.left + d, r.bottom, r.left + d + r.height(), r.top, p);
            }
        }
        c.restore();
    }

    /** Украшение в углу плитки: 0 - подарок, 1 - леденец, 2 - шар, 3 - звезда */
    static void drawDecor(Canvas c, int kind, float cx, float cy, float s) {
        switch (kind) {
            case 0: drawGift(c, cx, cy, s); break;
            case 1: drawCandyCane(c, cx, cy, s); break;
            case 2: drawOrnament(c, cx, cy, s); break;
            default: drawStar(c, cx, cy, s); break;
        }
    }

    static void drawGift(Canvas c, float cx, float cy, float s) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF box = new RectF(cx - s * 0.45f, cy - s * 0.2f, cx + s * 0.45f, cy + s * 0.5f);
        RectF lid = new RectF(cx - s * 0.52f, cy - s * 0.38f, cx + s * 0.52f, cy - s * 0.18f);
        p.setColor(Color.rgb(214, 59, 66));
        c.drawRoundRect(box, s * 0.05f, s * 0.05f, p);
        p.setColor(Color.rgb(232, 76, 82));
        c.drawRoundRect(lid, s * 0.05f, s * 0.05f, p);
        p.setColor(Color.rgb(247, 214, 120));
        c.drawRect(cx - s * 0.07f, lid.top, cx + s * 0.07f, box.bottom, p);
        // бант
        c.drawOval(new RectF(cx - s * 0.36f, cy - s * 0.62f, cx - s * 0.02f, cy - s * 0.36f), p);
        c.drawOval(new RectF(cx + s * 0.02f, cy - s * 0.62f, cx + s * 0.36f, cy - s * 0.36f), p);
    }

    static void drawCandyCane(Canvas c, float cx, float cy, float s) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(s * 0.16f);
        Path cane = new Path();
        cane.moveTo(cx + s * 0.1f, cy + s * 0.55f);
        cane.lineTo(cx + s * 0.1f, cy - s * 0.25f);
        cane.quadTo(cx + s * 0.1f, cy - s * 0.55f, cx - s * 0.15f, cy - s * 0.55f);
        cane.quadTo(cx - s * 0.38f, cy - s * 0.55f, cx - s * 0.38f, cy - s * 0.3f);
        p.setColor(Color.WHITE);
        c.drawPath(cane, p);
        // красные полоски поверх - пунктиром
        p.setColor(Color.rgb(214, 46, 56));
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setPathEffect(new android.graphics.DashPathEffect(new float[]{s * 0.1f, s * 0.12f}, 0));
        c.drawPath(cane, p);
    }

    static void drawOrnament(Canvas c, float cx, float cy, float s) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.rgb(196, 160, 90));
        c.drawRect(cx - s * 0.12f, cy - s * 0.52f, cx + s * 0.12f, cy - s * 0.36f, p);
        p.setColor(Color.rgb(234, 190, 74));
        c.drawCircle(cx, cy, s * 0.42f, p);
        p.setColor(Color.rgb(214, 59, 66));
        c.drawRect(cx - s * 0.42f, cy - s * 0.06f, cx + s * 0.42f, cy + s * 0.08f, p);
        p.setColor(Color.argb(150, 255, 255, 255));
        c.drawCircle(cx - s * 0.16f, cy - s * 0.18f, s * 0.09f, p);
    }

    static void drawStar(Canvas c, float cx, float cy, float s) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.rgb(247, 205, 90));
        Path star = new Path();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = (i % 2 == 0) ? s * 0.5f : s * 0.22f;
            float x = cx + (float) Math.cos(a) * rr, y = cy + (float) Math.sin(a) * rr;
            if (i == 0) star.moveTo(x, y);
            else star.lineTo(x, y);
        }
        star.close();
        c.drawPath(star, p);
    }
}
