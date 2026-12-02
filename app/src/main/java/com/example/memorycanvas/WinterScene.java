package com.example.memorycanvas;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.Random;

/**
 * Фон игрового поля: ночное небо с луной, гирлянда с мигающими лампочками,
 * падающий снег и заснеженные холмы с ёлками внизу.
 */
final class WinterScene {
    private static final int FLAKES = 60;
    private static final int[] BULB_COLORS = {
            Color.rgb(255, 82, 82), Color.rgb(255, 202, 64), Color.rgb(102, 214, 140),
            Color.rgb(110, 180, 255), Color.rgb(255, 140, 200)
    };

    private final float density;
    private final Random rnd = new Random();
    private final float[] fx = new float[FLAKES], fy = new float[FLAKES], fr = new float[FLAKES],
            fspeed = new float[FLAKES], fphase = new float[FLAKES];
    private final Paint skyPaint = new Paint();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wire = new Path();
    private final Path hillsBack = new Path(), hillsFront = new Path();
    private float[] bulbX = new float[0], bulbY = new float[0];
    private float[] starX = new float[0], starY = new float[0];
    private int w, h;
    private long lastTime;

    WinterScene(float density) {
        this.density = density;
    }

    void setSize(int width, int height) {
        w = width;
        h = height;
        if (w == 0 || h == 0) return;
        skyPaint.setShader(new LinearGradient(0, 0, 0, h,
                Color.rgb(14, 34, 64), Color.rgb(42, 77, 122), Shader.TileMode.CLAMP));

        for (int i = 0; i < FLAKES; i++) {
            fx[i] = rnd.nextFloat() * w;
            fy[i] = rnd.nextFloat() * h;
            fr[i] = density * (1f + rnd.nextFloat() * 2.4f);
            fspeed[i] = density * (16f + rnd.nextFloat() * 38f);
            fphase[i] = rnd.nextFloat() * 6.28f;
        }

        // звёзды
        starX = new float[25];
        starY = new float[25];
        for (int i = 0; i < starX.length; i++) {
            starX[i] = rnd.nextFloat() * w;
            starY[i] = rnd.nextFloat() * h * 0.6f;
        }

        // гирлянда: провод провисает тремя дугами
        wire.reset();
        int spans = 3;
        float top = 6 * density, sag = 22 * density;
        wire.moveTo(-10, top);
        float spanW = (w + 20f) / spans;
        for (int s = 0; s < spans; s++) {
            float x0 = -10 + s * spanW;
            wire.quadTo(x0 + spanW / 2, top + sag * 2, x0 + spanW, top);
        }
        int bulbs = 15;
        bulbX = new float[bulbs];
        bulbY = new float[bulbs];
        for (int i = 0; i < bulbs; i++) {
            float x = -10 + (i + 0.5f) * (w + 20f) / bulbs;
            float local = ((x + 10) % spanW) / spanW;           // 0..1 внутри дуги
            float t = local;                                    // квадратичная кривая
            float y = (1 - t) * (1 - t) * top + 2 * (1 - t) * t * (top + sag * 2) + t * t * top;
            bulbX[i] = x;
            bulbY[i] = y + 5 * density;
        }

        // холмы
        hillsBack.reset();
        hillsBack.moveTo(0, h);
        hillsBack.lineTo(0, h - 120 * density);
        hillsBack.quadTo(w * 0.3f, h - 175 * density, w * 0.62f, h - 118 * density);
        hillsBack.quadTo(w * 0.85f, h - 80 * density, w, h - 135 * density);
        hillsBack.lineTo(w, h);
        hillsBack.close();

        hillsFront.reset();
        hillsFront.moveTo(0, h);
        hillsFront.lineTo(0, h - 70 * density);
        hillsFront.quadTo(w * 0.45f, h - 125 * density, w, h - 60 * density);
        hillsFront.lineTo(w, h);
        hillsFront.close();
    }

    /** Рисует всю сцену. Возвращает false, пока размеры неизвестны. */
    boolean draw(Canvas c) {
        if (w == 0 || h == 0) return false;
        long now = System.currentTimeMillis();
        float dt = lastTime == 0 ? 0 : Math.min((now - lastTime) / 1000f, 0.1f);
        lastTime = now;
        float time = (now % 100000) / 1000f;

        c.drawRect(0, 0, w, h, skyPaint);

        // звёзды мерцают
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < starX.length; i++) {
            float a = 0.5f + 0.5f * (float) Math.sin(time * 1.5f + i);
            paint.setColor(Color.argb((int) (60 + 120 * a), 255, 255, 255));
            c.drawCircle(starX[i], starY[i], density * 1.1f, paint);
        }

        // луна с ореолом
        float mx = w * 0.84f, my = h * 0.2f, mr = 34 * density;
        glowPaint.setShader(new RadialGradient(mx, my, mr * 2.6f,
                Color.argb(90, 230, 240, 255), Color.argb(0, 230, 240, 255), Shader.TileMode.CLAMP));
        c.drawCircle(mx, my, mr * 2.6f, glowPaint);
        paint.setColor(Color.rgb(236, 242, 250));
        c.drawCircle(mx, my, mr, paint);
        paint.setColor(Color.rgb(214, 224, 238));
        c.drawCircle(mx - mr * 0.3f, my + mr * 0.2f, mr * 0.18f, paint);
        c.drawCircle(mx + mr * 0.35f, my - mr * 0.25f, mr * 0.12f, paint);

        // дальние холмы и ёлки
        paint.setColor(Color.rgb(201, 216, 234));
        c.drawPath(hillsBack, paint);
        drawTree(c, w * 0.12f, h - 128 * density, 42 * density);
        drawTree(c, w * 0.2f, h - 135 * density, 30 * density);
        drawTree(c, w * 0.74f, h - 112 * density, 36 * density);
        drawTree(c, w * 0.9f, h - 122 * density, 48 * density);
        // ближний холм
        paint.setColor(Color.rgb(246, 249, 253));
        c.drawPath(hillsFront, paint);

        // снег
        for (int i = 0; i < FLAKES; i++) {
            fy[i] += fspeed[i] * dt;
            fphase[i] += dt;
            if (fy[i] > h + fr[i]) {
                fy[i] = -fr[i];
                fx[i] = rnd.nextFloat() * w;
            }
            float x = fx[i] + (float) Math.sin(fphase[i]) * fr[i] * 3;
            paint.setColor(Color.argb(130 + (int) (fr[i] / density * 40), 255, 255, 255));
            c.drawCircle(x, fy[i], fr[i], paint);
        }

        // гирлянда
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.6f * density);
        paint.setColor(Color.rgb(40, 52, 70));
        c.drawPath(wire, paint);
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < bulbX.length; i++) {
            int col = BULB_COLORS[i % BULB_COLORS.length];
            // лампочки мигают «волной»
            float on = 0.5f + 0.5f * (float) Math.sin(time * 3f - i * 0.8f);
            float br = 5.5f * density;
            glowPaint.setShader(new RadialGradient(bulbX[i], bulbY[i] + br, br * 3.5f,
                    Color.argb((int) (150 * on), Color.red(col), Color.green(col), Color.blue(col)),
                    Color.argb(0, Color.red(col), Color.green(col), Color.blue(col)), Shader.TileMode.CLAMP));
            c.drawCircle(bulbX[i], bulbY[i] + br, br * 3.5f, glowPaint);
            paint.setColor(Color.rgb(60, 66, 80));
            c.drawRect(bulbX[i] - br * 0.45f, bulbY[i] - br * 0.5f, bulbX[i] + br * 0.45f, bulbY[i] + br * 0.2f, paint);
            int dimR = (int) (Color.red(col) * (0.45f + 0.55f * on));
            int dimG = (int) (Color.green(col) * (0.45f + 0.55f * on));
            int dimB = (int) (Color.blue(col) * (0.45f + 0.55f * on));
            paint.setColor(Color.rgb(dimR, dimG, dimB));
            c.drawOval(new RectF(bulbX[i] - br * 0.8f, bulbY[i], bulbX[i] + br * 0.8f, bulbY[i] + br * 2.2f), paint);
        }
        return true;
    }

    private void drawTree(Canvas c, float cx, float baseY, float size) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(43, 79, 126));
        Path p = new Path();
        for (int i = 0; i < 3; i++) {
            float top = baseY - size * (1f - i * 0.28f);
            float half = size * (0.22f + i * 0.08f);
            float bottom = baseY - size * (0.45f - i * 0.22f);
            p.moveTo(cx, top);
            p.lineTo(cx + half, bottom);
            p.lineTo(cx - half, bottom);
            p.close();
        }
        c.drawPath(p, paint);
        c.drawRect(cx - size * 0.04f, baseY - size * 0.05f, cx + size * 0.04f, baseY + size * 0.05f, paint);
    }
}
