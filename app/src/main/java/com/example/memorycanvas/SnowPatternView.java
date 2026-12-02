package com.example.memorycanvas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.Random;

/** Кремовый фон календаря с бледными снежинками. */
public class SnowPatternView extends View {
    final float density;

    public SnowPatternView(Context context) {
        this(context, null);
    }

    public SnowPatternView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        Random rnd = new Random(2026); // одинаковый узор при каждой отрисовке
        int color = Color.argb(45, 140, 120, 90);
        int count = (int) (getWidth() * getHeight() / (90 * 90 * density * density));
        for (int i = 0; i < count; i++) {
            float x = rnd.nextFloat() * getWidth();
            float y = rnd.nextFloat() * getHeight();
            float s = density * (5 + rnd.nextFloat() * 9);
            IcePainter.drawSnowflake(canvas, x, y, s, color, 1.3f * density);
        }
    }
}
