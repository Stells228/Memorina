package com.example.memorycanvas;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Прогресс адвент-календаря. Хранится в SharedPreferences,
 * поэтому не теряется после закрытия приложения.
 */
final class CalendarStore {
    private static final String PREFS = "advent_calendar";
    private static final String KEY_MODE = "card_mode";

    private final SharedPreferences prefs;

    CalendarStore(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    boolean isOpen(int day) {
        return prefs.getBoolean("open_" + day, false);
    }

    /** Номер показанного предсказания (0..4) для окошка */
    int prediction(int day) {
        return prefs.getInt("pred_" + day, 0);
    }

    /** Открыть окошко (или обновить предсказание уже открытого) */
    void open(int day, int prediction) {
        prefs.edit()
                .putBoolean("open_" + day, true)
                .putInt("pred_" + day, prediction)
                .apply();
    }

    int openedCount() {
        int n = 0;
        for (int i = 0; i < MemeRepo.COUNT; i++) if (isOpen(i)) n++;
        return n;
    }

    /** Заморозить все окошки заново (выбранный режим игры сохраняется) */
    void reset() {
        int mode = cardMode();
        prefs.edit().clear().putInt(KEY_MODE, mode).apply();
    }

    int cardMode() {
        return prefs.getInt(KEY_MODE, 8);
    }

    void setCardMode(int cards) {
        prefs.edit().putInt(KEY_MODE, cards).apply();
    }
}
