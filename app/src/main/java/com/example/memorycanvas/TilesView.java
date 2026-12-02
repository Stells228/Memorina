package com.example.memorycanvas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Camera;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.AsyncTask;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

class Card {
    final int meme;           // какой мем на карте (0..30)
    float x, y, size;         // положение на поле

    // переворот: от flipFrom к flipTo (0 - рубашка, 1 - мем) начиная с flipStart
    float flipFrom = 0, flipTo = 0;
    long flipStart = 0;

    long dealStart = 0;       // начало анимации раздачи
    long vanishStart = -1;    // начало исчезновения (-1 -> карта на месте)

    Card(int meme) {
        this.meme = meme;
    }

    boolean isOpen() {
        return flipTo == 1;
    }

    boolean isVanishing() {
        return vanishStart >= 0;
    }

    /** Текущий угол переворота 0..1 с плавным разгоном и торможением */
    float flip(long now, long duration) {
        float t = Math.min(1f, Math.max(0f, (now - flipStart) / (float) duration));
        float eased = t * t * (3 - 2 * t);
        return flipFrom + (flipTo - flipFrom) * eased;
    }

    void startFlip(float target, long now) {
        flipFrom = flip(now, TilesView.FLIP_LENGTH);
        flipTo = target;
        flipStart = now;
    }

    boolean contains(float tx, float ty) {
        return tx >= x && tx <= x + size && ty >= y && ty <= y + size;
    }
}

/** Снежинка-искорка, на которые рассыпается угаданная пара */
class Particle {
    float x, y, vx, vy, size, life, age;
    int color;
    boolean flake; // true - снежинка из лучей, false - кружок
}

public class TilesView extends View {

    interface GameListener {
        void onPairsLeftChanged(int pairsLeft, int totalPairs);

        void onWin(int lastMeme, List<Integer> memesInGame);
    }

    static final long FLIP_LENGTH = 380;   // переворот карты, мс
    static final int PAUSE_LENGTH = 900;   // показать несовпавшую пару, мс
    static final int MATCH_LENGTH = 350;   // показать угаданную пару перед исчезновением
    static final long VANISH_LENGTH = 750; // исчезновение пары
    static final long DEAL_LENGTH = 520;   // полёт одной карты при раздаче
    static final long DEAL_STEP = 55;      // задержка между картами при раздаче
    static final long BANNER_LENGTH = 2200;

    boolean isOnPauseNow = false;
    ArrayList<Card> cards = new ArrayList<>();
    Card firstCard, secondCard;   // открытые сейчас карты (не более двух)

    int totalPairs = 0, pairsLeft = 0;
    int lastMatchedMeme = -1;
    ArrayList<Integer> memesInGame = new ArrayList<>();
    int gameId = 0; // номер партии: устаревшие фоновые задачи игнорируются

    // увеличение мема, пока палец держит открытую карту
    Card zoomCard;
    long zoomStart;

    // баннер «Новая партия!»
    String bannerText;
    long bannerStart = -1;

    final ArrayList<Particle> particles = new ArrayList<>();
    final Random random = new Random();
    final float density;
    final WinterScene scene;
    final Camera camera = new Camera();
    final Matrix matrix = new Matrix();
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    int width, height;
    float topInset, bottomInset;  // место под заголовок и нижнюю панель
    float radius;
    Bitmap iceBitmap;             // рубашка карты, рисуется один раз на размер
    long lastFrame;
    GameListener listener;

    public TilesView(Context context) {
        this(context, null);
    }

    public TilesView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        scene = new WinterScene(density);
        topInset = 130 * density;
        bottomInset = 110 * density;
        textPaint.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.CENTER);
        camera.setLocation(0, 0, -14);
    }

    void setGameListener(GameListener l) {
        listener = l;
    }

    /** Отступы сверху/снизу, чтобы карты не залезали под заголовок и панель */
    void setInsets(float top, float bottom) {
        if (Math.abs(top - topInset) < 1 && Math.abs(bottom - bottomInset) < 1) return;
        topInset = top;
        bottomInset = bottom;
        layoutCards();
        invalidate();
    }

    static long now() {
        return SystemClock.uptimeMillis();
    }

    // новая игра

    /**
     * Новая игра: случайно выбираем cardCount/2 мемов из 31, кладём каждый дважды
     * и перемешиваем. Карты «раздаются» с анимацией, сверху появляется баннер.
     */
    public void newGame(int cardCount) {
        gameId++;
        isOnPauseNow = false;
        firstCard = null;
        secondCard = null;
        zoomCard = null;
        lastMatchedMeme = -1;
        particles.clear();

        totalPairs = cardCount / 2;
        pairsLeft = totalPairs;

        ArrayList<Integer> all = new ArrayList<>();
        for (int i = 0; i < MemeRepo.COUNT; i++) all.add(i);
        Collections.shuffle(all, random);
        memesInGame = new ArrayList<>(all.subList(0, totalPairs));

        cards = new ArrayList<>();
        for (int meme : memesInGame) {
            cards.add(new Card(meme));
            cards.add(new Card(meme));
        }
        Collections.shuffle(cards, random);

        // картинки грузим заранее, чтобы переворот не подтормаживал
        for (int meme : memesInGame) MemeRepo.bitmap(getContext(), meme);

        long t = now() + 150;
        for (int i = 0; i < cards.size(); i++) cards.get(i).dealStart = t + i * DEAL_STEP;

        bannerText = getContext().getString(R.string.banner_new_game, cardCount);
        bannerStart = now();

        layoutCards();
        if (listener != null) listener.onPairsLeftChanged(pairsLeft, totalPairs);
        invalidate();
        Log.d("mytag", "New game: " + cardCount + " cards, memes " + memesInGame);
    }

    /** Квадратные карты, сетка подбирается так, чтобы они были как можно крупнее */
    void layoutCards() {
        if (width == 0 || height == 0 || cards.isEmpty()) return;
        int count = cards.size();
        float gap = 6 * density;
        float margin = 10 * density;
        float areaTop = topInset;
        float areaH = height - topInset - bottomInset;
        float availW = width - 2 * margin;

        int bestCols = 2;
        float bestScore = 0, bestSize = 0;
        for (int cols = 2; cols <= Math.min(count, 6); cols++) {
            int rows = (count + cols - 1) / cols;
            float s = Math.min((availW - gap * (cols - 1)) / cols, (areaH - gap * (rows - 1)) / rows);
            // ровная сетка без пустых мест чуть предпочтительнее
            float score = s * (count % cols == 0 ? 1f : 0.85f);
            if (score > bestScore) {
                bestScore = score;
                bestSize = s;
                bestCols = cols;
            }
        }
        int cols = bestCols;
        int rows = (count + cols - 1) / cols;
        float size = bestSize;
        float gridH = rows * size + (rows - 1) * gap;
        float startY = areaTop + (areaH - gridH) / 2;

        for (int i = 0; i < count; i++) {
            int row = i / cols;
            int inRow = Math.min(cols, count - row * cols); // в последнем ряду может быть меньше
            float rowW = inRow * size + (inRow - 1) * gap;
            float startX = (width - rowW) / 2;
            Card c = cards.get(i);
            c.x = startX + (i % cols) * (size + gap);
            c.y = startY + row * (size + gap);
            c.size = size;
        }

        radius = size * 0.09f;
        int s = Math.max(1, (int) size);
        if (iceBitmap == null || iceBitmap.getWidth() != s) {
            iceBitmap = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
            IcePainter.drawIce(new Canvas(iceBitmap), new RectF(0, 0, s, s), radius, density);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        width = w;
        height = h;
        scene.setSize(w, h);
        layoutCards();
    }

    // отрисовка

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long now = now();
        float dt = lastFrame == 0 ? 0 : Math.min((now - lastFrame) / 1000f, 0.05f);
        lastFrame = now;

        boolean ready = scene.draw(canvas);

        for (Card c : cards) drawCard(canvas, c, now);
        drawParticles(canvas, dt);
        drawBanner(canvas, now);
        drawZoom(canvas, now);

        // снег, гирлянда и анимации идут постоянно - просим следующий кадр
        if (ready) postInvalidateOnAnimation();
    }

    void drawCard(Canvas canvas, Card c, long now) {
        float cx = c.x + c.size / 2, cy = c.y + c.size / 2;
        float scale = 1f, rotation = 0f, dx = 0, dy = 0;
        int alpha = 255;
        float flash = 0;

        // 1) раздача: карта прилетает снизу, вращаясь
        if (now < c.dealStart) return;
        float deal = Math.min(1f, (now - c.dealStart) / (float) DEAL_LENGTH);
        if (deal < 1f) {
            float e = easeOutBack(deal);
            dx = (width / 2f - cx) * (1 - e);
            dy = (height + c.size - cy) * (1 - e);
            rotation = -35 * (1 - e);
            scale = 0.6f + 0.4f * e;
        }

        // 2) исчезновение: вспышка и «хлопок», карта сжимается и крутится
        if (c.isVanishing()) {
            float t = Math.min(1f, (now - c.vanishStart) / (float) VANISH_LENGTH);
            if (t < 0.25f) {
                float u = t / 0.25f;
                scale = 1f + 0.12f * u;
                flash = u;
            } else {
                float u = (t - 0.25f) / 0.75f;
                float e = u * u;
                scale = 1.12f * (1 - e);
                rotation = 30 * e * (c.meme % 2 == 0 ? 1 : -1);
                flash = 1 - u;
                alpha = (int) (255 * (1 - u));
            }
            if (scale <= 0.01f) return;
        }

        // 3) переворот: поворот вокруг вертикальной оси с перспективой
        float f = c.flip(now, FLIP_LENGTH);
        float angle = f * 180f;
        boolean showFace = angle > 90f;
        float lift = 1f + 0.08f * (float) Math.sin(Math.PI * f); // карта чуть «приподнимается»

        canvas.save();
        canvas.translate(dx, dy);
        canvas.rotate(rotation, cx, cy);
        canvas.scale(scale * lift, scale * lift, cx, cy);

        // тень
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(alpha * 70 / 255, 0, 0, 0));
        float shadowW = c.size * Math.abs((float) Math.cos(Math.toRadians(angle)));
        canvas.drawRoundRect(new RectF(cx - shadowW / 2 + 2 * density, c.y + 4 * density,
                cx + shadowW / 2 + 2 * density, c.y + c.size + 4 * density), radius, radius, paint);

        camera.save();
        camera.rotateY(showFace ? angle - 180f : angle);
        camera.getMatrix(matrix);
        camera.restore();
        matrix.preTranslate(-cx, -cy);
        matrix.postTranslate(cx, cy);
        canvas.concat(matrix);

        RectF r = new RectF(c.x, c.y, c.x + c.size, c.y + c.size);
        if (showFace) {
            IcePainter.drawMeme(canvas, r, radius, MemeRepo.bitmap(getContext(), c.meme), bmpPaint, alpha);
        } else if (iceBitmap != null) {
            paint.setAlpha(alpha);
            canvas.drawBitmap(iceBitmap, c.x, c.y, paint);
        }
        if (flash > 0) { // белая вспышка поверх карты
            paint.setColor(Color.argb((int) (200 * flash * alpha / 255f), 255, 255, 255));
            canvas.drawRoundRect(r, radius, radius, paint);
        }
        canvas.restore();

        // светящееся кольцо вокруг исчезающей карты
        if (c.isVanishing()) {
            float t = Math.min(1f, (now - c.vanishStart) / (float) VANISH_LENGTH);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3 * density * (1 - t));
            paint.setColor(Color.argb((int) (220 * (1 - t)), 255, 236, 170));
            canvas.drawCircle(cx, cy, c.size * (0.45f + 0.5f * t), paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    static float easeOutBack(float t) {
        float c1 = 1.4f, c3 = c1 + 1;
        float u = t - 1;
        return 1 + c3 * u * u * u + c1 * u * u;
    }

    // частицы

    void burst(Card c) {
        float cx = c.x + c.size / 2, cy = c.y + c.size / 2;
        int[] colors = {Color.WHITE, Color.rgb(255, 225, 130), Color.rgb(190, 226, 255), Color.rgb(255, 150, 150)};
        for (int i = 0; i < 22; i++) {
            Particle p = new Particle();
            double a = random.nextDouble() * Math.PI * 2;
            float speed = density * (90 + random.nextFloat() * 170);
            p.x = cx;
            p.y = cy;
            p.vx = (float) Math.cos(a) * speed;
            p.vy = (float) Math.sin(a) * speed - 60 * density;
            p.size = density * (2.5f + random.nextFloat() * 4f);
            p.life = 0.8f + random.nextFloat() * 0.6f;
            p.age = -0.18f; // появляются в момент «хлопка»
            p.color = colors[random.nextInt(colors.length)];
            p.flake = random.nextBoolean();
            particles.add(p);
        }
    }

    void drawParticles(Canvas canvas, float dt) {
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.age += dt;
            if (p.age < 0) continue;
            if (p.age > p.life) {
                it.remove();
                continue;
            }
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.vx *= 0.97f;
            p.vy = p.vy * 0.97f + 140 * density * dt; // медленно оседают, как снег
            float k = 1 - p.age / p.life;
            int a = (int) (255 * k);
            if (p.flake) {
                IcePainter.drawSnowflake(canvas, p.x, p.y, p.size * 1.6f,
                        Color.argb(a, Color.red(p.color), Color.green(p.color), Color.blue(p.color)),
                        1.4f * density);
            } else {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.argb(a, Color.red(p.color), Color.green(p.color), Color.blue(p.color)));
                canvas.drawCircle(p.x, p.y, p.size * (0.5f + 0.5f * k), paint);
            }
        }
    }

    // баннер

    void drawBanner(Canvas canvas, long now) {
        if (bannerStart < 0 || bannerText == null) return;
        float t = (now - bannerStart) / (float) BANNER_LENGTH;
        if (t > 1) {
            bannerStart = -1;
            return;
        }
        // выезжает сверху, держится, плавно исчезает
        float in = Math.min(1f, t / 0.15f);
        float out = t > 0.8f ? (t - 0.8f) / 0.2f : 0;
        float alpha = in * (1 - out);
        float offset = (1 - easeOutBack(in)) * -40 * density;

        // шрифт уменьшается, если текст не помещается по ширине
        textPaint.setTextSize(16 * density);
        float tw = textPaint.measureText(bannerText);
        float maxW = width - 64 * density;
        if (tw > maxW) {
            textPaint.setTextSize(16 * density * maxW / tw);
            tw = maxW;
        }
        float bw = tw + 36 * density, bh = 44 * density;
        float bx = (width - bw) / 2;
        float by = topInset - 8 * density + offset;
        RectF r = new RectF(bx, by, bx + bw, by + bh);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb((int) (60 * alpha), 0, 0, 0));
        canvas.drawRoundRect(new RectF(r.left, r.top + 3 * density, r.right, r.bottom + 3 * density), bh / 2, bh / 2, paint);
        paint.setColor(Color.argb((int) (255 * alpha), 251, 246, 234));
        canvas.drawRoundRect(r, bh / 2, bh / 2, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2 * density);
        paint.setColor(Color.argb((int) (255 * alpha), 200, 50, 58));
        canvas.drawRoundRect(r, bh / 2, bh / 2, paint);
        paint.setStyle(Paint.Style.FILL);

        textPaint.setColor(Color.argb((int) (255 * alpha), 200, 50, 58));
        canvas.drawText(bannerText, width / 2f, r.centerY() + 6 * density, textPaint);
    }

    // увеличение

    void drawZoom(Canvas canvas, long now) {
        if (zoomCard == null) return;
        float t = Math.min(1f, (now - zoomStart) / 180f);
        float e = t * (2 - t);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb((int) (170 * e), 5, 12, 25));
        canvas.drawRect(0, 0, width, height, paint);

        float big = Math.min(width * 0.86f, (height - topInset) * 0.75f);
        float bx = (width - big) / 2, by = (height - big) / 2;
        Card c = zoomCard;
        RectF r = new RectF(
                c.x + (bx - c.x) * e, c.y + (by - c.y) * e,
                c.x + c.size + (bx + big - c.x - c.size) * e, c.y + c.size + (by + big - c.y - c.size) * e);
        IcePainter.drawMeme(canvas, r, radius * (1 + e), MemeRepo.bitmap(getContext(), c.meme), bmpPaint, 255);

        textPaint.setTextSize(17 * density);
        textPaint.setColor(Color.argb((int) (255 * e), 243, 234, 216));
        canvas.drawText(MemeRepo.title(getContext(), c.meme), width / 2f, r.bottom + 30 * density, textPaint);
    }

    // касания

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        long now = now();
        int action = event.getAction();

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            zoomCard = null; // отпустили палец - увеличение пропадает
            return true;
        }
        if (action != MotionEvent.ACTION_DOWN) return true;

        for (Card c : cards) {
            if (!c.contains(x, y) || c.isVanishing()) continue;
            if (now < c.dealStart + DEAL_LENGTH) return true;     // карта ещё летит
            if (now < c.flipStart + FLIP_LENGTH) return true;     // карта ещё переворачивается

            if (c.isOpen()) {
                // открытая карта: показываем мем крупно, пока держат палец
                zoomCard = c;
                zoomStart = now;
                return true;
            }
            if (isOnPauseNow) return true;

            c.startFlip(1, now);
            if (firstCard == null) {
                firstCard = c;
                Log.d("mytag", "first card opened: " + c.meme);
            } else {
                // вторая карта: больше открывать нельзя, запускаем фоновую паузу
                secondCard = c;
                isOnPauseNow = true;
                boolean isPair = firstCard.meme == secondCard.meme;
                int pause = (int) FLIP_LENGTH + (isPair ? MATCH_LENGTH : PAUSE_LENGTH);
                new PauseTask(gameId, isPair).execute(pause);
            }
            return true;
        }
        return true;
    }

    // исчезновение и победа

    void startVanishing(final Card a, final Card b, final int forGame) {
        long now = now();
        a.vanishStart = now;
        b.vanishStart = now;
        burst(a);
        burst(b);
        // после анимации убираем карты с поля и проверяем победу
        postDelayed(new Runnable() {
            @Override
            public void run() {
                if (forGame != gameId) return;
                cards.remove(a);
                cards.remove(b);
                if (zoomCard == a || zoomCard == b) zoomCard = null;
                checkWin();
            }
        }, VANISH_LENGTH);
    }

    void checkWin() {
        if (cards.isEmpty() && listener != null) {
            Log.d("mytag", "WIN! last meme: " + lastMatchedMeme);
            listener.onWin(lastMatchedMeme, memesInGame);
        }
    }

    /** Фоновая пауза после открытия второй карты (из заготовки) */
    class PauseTask extends AsyncTask<Integer, Void, Void> {
        final int forGame;
        final boolean isPair;

        PauseTask(int forGame, boolean isPair) {
            this.forGame = forGame;
            this.isPair = isPair;
        }

        @Override
        protected Void doInBackground(Integer... integers) {
            Log.d("mytag", "Pause started");
            try {
                Thread.sleep(integers[0]);
            } catch (InterruptedException e) {
                // пауза прервана - просто продолжаем
            }
            Log.d("mytag", "Pause finished");
            return null;
        }

        @Override
        protected void onPostExecute(Void aVoid) {
            if (forGame != gameId || firstCard == null || secondCard == null) return;
            if (isPair) {
                lastMatchedMeme = firstCard.meme;
                pairsLeft--;
                if (listener != null) listener.onPairsLeftChanged(pairsLeft, totalPairs);
                startVanishing(firstCard, secondCard, forGame);
            } else {
                // не пара - обе карты переворачиваются обратно
                long now = now();
                firstCard.startFlip(0, now);
                secondCard.startFlip(0, now);
            }
            firstCard = null;
            secondCard = null;
            isOnPauseNow = false;
        }
    }
}
