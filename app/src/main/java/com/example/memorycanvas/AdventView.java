package com.example.memorycanvas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;

/**
 * Адвент-календарь в виде мозаики из 31 плитки разного размера (3 колонки).
 * Закрытая плитка - узор, большая цифра и украшение; открытая - мем дня.
 */
public class AdventView extends View {

    interface DayClickListener {
        void onDayClick(int day); // day = 0..30
    }

    static final int COLUMNS = 3;
    // размеры плиток в клетках (ширина, высота) - повторяющийся узор
    static final int[][] PATTERN = {
            {2, 2}, {1, 1}, {1, 1}, {1, 1}, {2, 1}, {1, 2}, {2, 2}, {1, 1}, {1, 1}, {2, 1}, {1, 1}
    };
    static final int[] STYLE_ORDER = {
            XmasPainter.LIGHT_GREEN_STRIPES, XmasPainter.DARK_GREEN, XmasPainter.RED_SNOW,
            XmasPainter.RED_STRIPES, XmasPainter.CREAM_STRIPES, XmasPainter.DARK_GREEN, XmasPainter.RED_STRIPES
    };

    final float density;
    final int[] tileCol = new int[MemeRepo.COUNT], tileRow = new int[MemeRepo.COUNT],
            tileW = new int[MemeRepo.COUNT], tileH = new int[MemeRepo.COUNT];
    int gridRows;
    final RectF[] rects = new RectF[MemeRepo.COUNT];
    final Paint numberPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    CalendarStore store;
    DayClickListener listener;

    // дрожание замёрзшей плитки при нажатии
    int shakeDay = -1;
    long shakeStart;

    public AdventView(Context context) {
        this(context, null);
    }

    public AdventView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        numberPaint.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC));
        numberPaint.setTextAlign(Paint.Align.CENTER);
        packTiles();
    }

    void setStore(CalendarStore s) {
        store = s;
        invalidate();
    }

    void setDayClickListener(DayClickListener l) {
        listener = l;
    }

    /** Раскладываем плитки в сетку 3 колонки: каждая встаёт в первую свободную клетку */
    void packTiles() {
        ArrayList<boolean[]> occ = new ArrayList<>();
        for (int d = 0; d < MemeRepo.COUNT; d++) {
            int w = PATTERN[d % PATTERN.length][0], h = PATTERN[d % PATTERN.length][1];
            // первая свободная клетка
            int r = 0, c = -1;
            while (c < 0) {
                ensureRows(occ, r + 1);
                for (int col = 0; col < COLUMNS; col++) {
                    if (!occ.get(r)[col]) {
                        c = col;
                        break;
                    }
                }
                if (c < 0) r++;
            }
            // пробуем нужный размер, иначе поменьше
            int[][] tries = {{w, h}, {1, h}, {w, 1}, {1, 1}};
            for (int[] t : tries) {
                if (fits(occ, r, c, t[0], t[1])) {
                    w = t[0];
                    h = t[1];
                    break;
                }
            }
            ensureRows(occ, r + h);
            for (int i = 0; i < h; i++) for (int j = 0; j < w; j++) occ.get(r + i)[c + j] = true;
            tileRow[d] = r;
            tileCol[d] = c;
            tileW[d] = w;
            tileH[d] = h;
        }
        // последняя плитка растягивается до конца строки, чтобы не было дырки
        int last = MemeRepo.COUNT - 1;
        while (tileCol[last] + tileW[last] < COLUMNS
                && !occ.get(tileRow[last])[tileCol[last] + tileW[last]]) {
            tileW[last]++;
        }
        gridRows = 0;
        for (int d = 0; d < MemeRepo.COUNT; d++) gridRows = Math.max(gridRows, tileRow[d] + tileH[d]);
    }

    private static void ensureRows(ArrayList<boolean[]> occ, int n) {
        while (occ.size() < n) occ.add(new boolean[COLUMNS]);
    }

    private static boolean fits(ArrayList<boolean[]> occ, int r, int c, int w, int h) {
        if (c + w > COLUMNS) return false;
        ensureRows(occ, r + h);
        for (int i = 0; i < h; i++) for (int j = 0; j < w; j++) if (occ.get(r + i)[c + j]) return false;
        return true;
    }

    private float margin() {
        return 16 * density;
    }

    private float gap() {
        return 8 * density;
    }

    private float unit(int width) {
        return (width - 2 * margin() - (COLUMNS - 1) * gap()) / COLUMNS;
    }

    /** Высота view зависит от ширины: столько строк мозаики, сколько получилось */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        float u = unit(w);
        int h = (int) (gridRows * u + (gridRows - 1) * gap() + 2 * margin());
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float u = unit(w), g = gap(), m = margin();
        for (int d = 0; d < MemeRepo.COUNT; d++) {
            float x = m + tileCol[d] * (u + g);
            float y = m + tileRow[d] * (u + g);
            rects[d] = new RectF(x, y, x + tileW[d] * u + (tileW[d] - 1) * g, y + tileH[d] * u + (tileH[d] - 1) * g);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (rects[0] == null) return;
        long now = SystemClock.uptimeMillis();
        boolean animating = false;
        float radius = 10 * density;

        for (int d = 0; d < MemeRepo.COUNT; d++) {
            RectF r = rects[d];
            int style = STYLE_ORDER[d % STYLE_ORDER.length];
            boolean open = store != null && store.isOpen(d);

            canvas.save();
            if (d == shakeDay) {
                float t = (now - shakeStart) / 400f;
                if (t < 1) {
                    canvas.translate((float) Math.sin(t * Math.PI * 6) * 6 * density * (1 - t), 0);
                    animating = true;
                } else {
                    shakeDay = -1;
                }
            }

            // тень
            paint.setColor(Color.argb(40, 60, 30, 10));
            canvas.drawRoundRect(new RectF(r.left, r.top + 3 * density, r.right, r.bottom + 3 * density),
                    radius, radius, paint);

            XmasPainter.drawTile(canvas, r, radius, style, density);
            float small = Math.min(r.width(), r.height());

            if (open) {
                // открытое окошко: мем на бумажной вставке поверх узора
                float inset = 6 * density;
                RectF inner = new RectF(r.left + inset, r.top + inset, r.right - inset, r.bottom - inset);
                IcePainter.drawMeme(canvas, inner, radius * 0.7f, MemeRepo.bitmap(getContext(), d), bmpPaint, 255);
                // номер дня в красном кружке
                float br = Math.max(13 * density, small * 0.13f);
                float bx = r.left + br + 2 * density, by = r.top + br + 2 * density;
                paint.setColor(Color.WHITE);
                canvas.drawCircle(bx, by, br + 2 * density, paint);
                paint.setColor(XmasPainter.RED);
                canvas.drawCircle(bx, by, br, paint);
                numberPaint.setColor(Color.WHITE);
                numberPaint.setTextSize(br * 1.15f);
                canvas.drawText(String.valueOf(d + 1), bx, by + br * 0.4f, numberPaint);
            } else {
                // закрытое: украшение и большая цифра
                // украшение в нижнем левом углу - только на больших плитках
                if (tileW[d] * tileH[d] > 1) {
                    float s = small * 0.26f;
                    XmasPainter.drawDecor(canvas, d % 4, r.left + s * 0.95f, r.bottom - s * 0.85f, s);
                }
                numberPaint.setColor(XmasPainter.numberColor(style));
                numberPaint.setTextSize(small * (tileW[d] * tileH[d] > 1 ? 0.42f : 0.5f));
                canvas.drawText(String.valueOf(d + 1), r.centerX(), r.centerY() + numberPaint.getTextSize() * 0.35f,
                        numberPaint);
            }
            canvas.restore();
        }
        if (animating) postInvalidateOnAnimation();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) return true;
        if (event.getAction() == MotionEvent.ACTION_UP) {
            for (int d = 0; d < MemeRepo.COUNT; d++) {
                if (rects[d] != null && rects[d].contains(event.getX(), event.getY())) {
                    if (store != null && !store.isOpen(d)) {
                        shakeDay = d;
                        shakeStart = SystemClock.uptimeMillis();
                        invalidate();
                    }
                    if (listener != null) listener.onDayClick(d);
                    performClick();
                    break;
                }
            }
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
