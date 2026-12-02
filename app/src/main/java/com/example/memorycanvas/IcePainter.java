package com.example.memorycanvas;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

/** Рисование замёрзшей рубашки карты и открытой карты с мемом. */
final class IcePainter {
    private IcePainter() {}

    /** Рисует рубашку-льдинку со снежинкой в прямоугольнике r. */
    static void drawIce(Canvas c, RectF r, float radius, float density) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // лёд: диагональный градиент
        p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                Color.rgb(232, 247, 255), Color.rgb(140, 198, 236), Shader.TileMode.CLAMP));
        c.drawRoundRect(r, radius, radius, p);
        p.setShader(null);

        // блик сверху слева
        p.setColor(Color.argb(110, 255, 255, 255));
        Path shine = new Path();
        shine.moveTo(r.left + radius, r.top + 2);
        shine.lineTo(r.left + r.width() * 0.55f, r.top + 2);
        shine.lineTo(r.left + 2, r.top + r.height() * 0.45f);
        shine.lineTo(r.left + 2, r.top + radius);
        shine.close();
        c.drawPath(shine, p);

        // трещинки инея по углам
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f * density);
        p.setColor(Color.argb(150, 255, 255, 255));
        float w = r.width(), h = r.height();
        c.drawLine(r.right - w * 0.05f, r.bottom - h * 0.30f, r.right - w * 0.22f, r.bottom - h * 0.18f, p);
        c.drawLine(r.right - w * 0.22f, r.bottom - h * 0.18f, r.right - w * 0.18f, r.bottom - h * 0.05f, p);
        c.drawLine(r.left + w * 0.08f, r.bottom - h * 0.12f, r.left + w * 0.25f, r.bottom - h * 0.22f, p);

        // снежинка в центре
        drawSnowflake(c, r.centerX(), r.centerY(), Math.min(w, h) * 0.28f,
                Color.argb(220, 255, 255, 255), 2.2f * density);

        // рамка
        p.setStrokeWidth(2f * density);
        p.setColor(Color.argb(200, 255, 255, 255));
        c.drawRoundRect(r, radius, radius, p);
    }

    /** Снежинка из шести лучей с веточками. */
    static void drawSnowflake(Canvas c, float cx, float cy, float size, int color, float stroke) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(stroke);
        p.setColor(color);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i;
            float ex = cx + (float) Math.cos(a) * size;
            float ey = cy + (float) Math.sin(a) * size;
            c.drawLine(cx, cy, ex, ey, p);
            // веточки на 60% длины луча
            float bx = cx + (float) Math.cos(a) * size * 0.6f;
            float by = cy + (float) Math.sin(a) * size * 0.6f;
            float b = size * 0.25f;
            c.drawLine(bx, by, bx + (float) Math.cos(a + 0.7) * b, by + (float) Math.sin(a + 0.7) * b, p);
            c.drawLine(bx, by, bx + (float) Math.cos(a - 0.7) * b, by + (float) Math.sin(a - 0.7) * b, p);
        }
    }

    /** Открытая карта: светлая бумажная сторона с мемом, вписанным целиком. */
    static void drawMeme(Canvas c, RectF r, float radius, Bitmap bmp, Paint bmpPaint, int alpha) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.rgb(255, 253, 246));
        p.setAlpha(alpha);
        c.drawRoundRect(r, radius, radius, p);

        if (bmp != null) {
            float pad = Math.min(r.width(), r.height()) * 0.035f;
            float availW = r.width() - 2 * pad, availH = r.height() - 2 * pad;
            float scale = Math.min(availW / bmp.getWidth(), availH / bmp.getHeight());
            float dw = bmp.getWidth() * scale, dh = bmp.getHeight() * scale;
            RectF dst = new RectF(r.centerX() - dw / 2, r.centerY() - dh / 2,
                    r.centerX() + dw / 2, r.centerY() + dh / 2);
            bmpPaint.setAlpha(alpha);
            c.drawBitmap(bmp, new Rect(0, 0, bmp.getWidth(), bmp.getHeight()), dst, bmpPaint);
        }

        // тонкая красная рамка
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, r.width() * 0.012f));
        p.setColor(Color.rgb(200, 50, 58));
        p.setAlpha(alpha);
        c.drawRoundRect(r, radius, radius, p);
    }
}
