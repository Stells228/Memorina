package com.example.memorycanvas;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;
import java.util.Locale;

/** Экран адвент-календаря: отсчёт до Нового года и мозаика из 31 окошка */
public class CalendarActivity extends AppCompatActivity implements AdventView.DayClickListener {

    AdventView advent;
    TextView status, cdDays, cdHours, cdMinutes;
    CalendarStore store;
    final Handler handler = new Handler(Looper.getMainLooper());

    // обновление обратного отсчёта раз в 10 секунд
    final Runnable tick = new Runnable() {
        @Override
        public void run() {
            updateCountdown();
            handler.postDelayed(this, 10_000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);
        MemeRepo.init(this);
        store = new CalendarStore(this);

        advent = findViewById(R.id.advent);
        status = findViewById(R.id.calendarStatus);
        cdDays = findViewById(R.id.cdDays);
        cdHours = findViewById(R.id.cdHours);
        cdMinutes = findViewById(R.id.cdMinutes);

        advent.setStore(store);
        advent.setDayClickListener(this);
        updateStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    /** Сколько осталось до 1 января 00:00 */
    void updateCountdown() {
        Calendar now = Calendar.getInstance();
        Calendar ny = Calendar.getInstance();
        ny.clear();
        ny.set(now.get(Calendar.YEAR) + 1, Calendar.JANUARY, 1, 0, 0, 0);
        long minutes = Math.max(0, (ny.getTimeInMillis() - now.getTimeInMillis()) / 60_000);
        cdDays.setText(String.format(Locale.getDefault(), "%02d", minutes / (60 * 24)));
        cdHours.setText(String.format(Locale.getDefault(), "%02d", (minutes / 60) % 24));
        cdMinutes.setText(String.format(Locale.getDefault(), "%02d", minutes % 60));
    }

    void updateStatus() {
        int n = store.openedCount();
        status.setText(n == MemeRepo.COUNT
                ? getString(R.string.calendar_done)
                : getString(R.string.calendar_progress, n));
    }

    @Override
    public void onDayClick(int day) {
        if (store.isOpen(day)) {
            NoteDialog.show(this, getString(R.string.calendar_day, day + 1), null,
                    day, store.prediction(day), null,
                    getString(R.string.btn_close), null, null, null, true);
        } else {
            Toast.makeText(this, getString(R.string.calendar_frozen, day + 1), Toast.LENGTH_SHORT).show();
        }
    }

    public void onBackClick(View v) {
        finish();
    }

    public void onResetClick(View v) {
        new AlertDialog.Builder(this)
                .setMessage(R.string.reset_question)
                .setPositiveButton(R.string.yes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        store.reset();
                        updateStatus();
                        advent.invalidate();
                    }
                })
                .setNegativeButton(R.string.no, null)
                .show();
    }
}
