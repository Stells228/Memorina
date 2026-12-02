package com.example.memorycanvas;

import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

/**
 * Хранилище мемов: картинки, названия и предсказания.
 * Индекс мема (0..30) совпадает с номером дня декабря.
 */
final class MemeRepo {
    static final int COUNT = 31;

    private static int[] imageIds;
    private static int[] predictionArrayIds;
    private static String[] titles;
    private static final Bitmap[] cache = new Bitmap[COUNT];

    private MemeRepo() {}

    /** Один раз читает массивы из arrays.xml */
    static synchronized void init(Context context) {
        if (imageIds != null) return;
        Resources res = context.getResources();

        TypedArray images = res.obtainTypedArray(R.array.meme_images);
        imageIds = new int[images.length()];
        for (int i = 0; i < imageIds.length; i++) imageIds[i] = images.getResourceId(i, 0);
        images.recycle();

        TypedArray preds = res.obtainTypedArray(R.array.meme_predictions);
        predictionArrayIds = new int[preds.length()];
        for (int i = 0; i < predictionArrayIds.length; i++) predictionArrayIds[i] = preds.getResourceId(i, 0);
        preds.recycle();

        titles = res.getStringArray(R.array.meme_titles);
    }

    /** Картинка мема. Загружается один раз и дальше берётся из кэша. */
    static synchronized Bitmap bitmap(Context context, int meme) {
        init(context);
        if (cache[meme] == null) {
            cache[meme] = BitmapFactory.decodeResource(context.getResources(), imageIds[meme]);
        }
        return cache[meme];
    }

    static String title(Context context, int meme) {
        init(context);
        return titles[meme];
    }

    static String[] predictions(Context context, int meme) {
        init(context);
        return context.getResources().getStringArray(predictionArrayIds[meme]);
    }
}
