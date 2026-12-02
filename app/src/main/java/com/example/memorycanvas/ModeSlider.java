package com.example.memorycanvas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * Слайдер выбора количества карт: 8, 10, 12, 14, 16.
 * Ползунок - красный кружок со снежинкой, при отпускании «примагничивается» к ближайшему делению.
 */
public class ModeSlider extends View {

    interface OnValueChangeListener {
        void onValueChanged(int cards);
    }

    static final int[] VALUES = {8, 10, 12, 14, 16};

    final float density;
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    int index = 0;           // выбранное деление
    float thumbPos = 0;      // положение ползунка 0..(VALUES.length-1), дробное во время перетаскивания
    boolean dragging = false;
    OnValueChangeListener listener;

    public ModeSlider(Context context) {
        this(context, null);
    }

    public ModeSlider(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        textPaint.setTextSize(14 * density);
    }

    void setOnValueChangeListener(OnValueChangeListener l) {
        listener = l;
    }

    void setValue(int cards) {
        for (int i = 0; i < VALUES.length; i++) {
            if (VALUES[i] == cards) {
                index = i;
                thumbPos = i;
            }
        }
        invalidate();
    }

    int getValue() {
        return VALUES[index];
    }

    private float left() {
        return 22 * density;
    }

    private float right() {
        return getWidth() - 22 * density;
    }

    private float xOf(float pos) {
        return left() + (right() - left()) * pos / (VALUES.length - 1);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cy = 26 * density;

        // если не тянут - ползунок плавно доезжает до выбранного деления
        if (!dragging && Math.abs(thumbPos - index) > 0.01f) {
            thumbPos += (index - thumbPos) * 0.3f;
            postInvalidateOnAnimation();
        } else if (!dragging) {
            thumbPos = index;
        }

        // дорожка
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(8 * density);
        paint.setColor(Color.rgb(226, 214, 190));
        canvas.drawLine(left(), cy, right(), cy, paint);
        paint.setColor(Color.rgb(200, 50, 58));
        canvas.drawLine(left(), cy, xOf(thumbPos), cy, paint);

        // деления и подписи
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < VALUES.length; i++) {
            float x = xOf(i);
            paint.setColor(i <= thumbPos + 0.01f ? Color.rgb(142, 31, 39) : Color.rgb(200, 186, 160));
            canvas.drawCircle(x, cy, 4 * density, paint);
            textPaint.setColor(i == index ? Color.rgb(200, 50, 58) : Color.rgb(138, 122, 102));
            canvas.drawText(String.valueOf(VALUES[i]), x, cy + 34 * density, textPaint);
        }

        // ползунок-снежинка
        float tx = xOf(thumbPos);
        float tr = (dragging ? 17 : 15) * density;
        paint.setColor(Color.argb(60, 0, 0, 0));
        canvas.drawCircle(tx, cy + 2 * density, tr, paint);
        paint.setColor(Color.rgb(200, 50, 58));
        canvas.drawCircle(tx, cy, tr, paint);
        IcePainter.drawSnowflake(canvas, tx, cy, tr * 0.6f, Color.WHITE, 1.8f * density);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float pos = (event.getX() - left()) / (right() - left()) * (VALUES.length - 1);
        pos = Math.max(0, Math.min(VALUES.length - 1, pos));
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                getParent().requestDisallowInterceptTouchEvent(true);
                dragging = true;
                thumbPos = pos;
                updateIndex(Math.round(pos));
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                updateIndex(Math.round(pos));
                invalidate();
                return true;
        }
        return true;
    }

    private void updateIndex(int i) {
        if (i == index) return;
        index = i;
        if (listener != null) listener.onValueChanged(VALUES[index]);
    }
}
