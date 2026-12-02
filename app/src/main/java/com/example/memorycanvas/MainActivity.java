package com.example.memorycanvas;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class MainActivity extends AppCompatActivity implements TilesView.GameListener {

    TilesView view;
    TextView status, modeIcon, calendarIcon, modeValue;
    View header, bottomBar, dim, modePanel, btnRestart;
    ModeSlider modeSlider;
    CalendarStore store;
    final Random random = new Random();
    int cardCount = 8;          // выбранный режим: 8..16 карт
    boolean panelOpen = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        MemeRepo.init(this);
        store = new CalendarStore(this);

        view = findViewById(R.id.view);
        status = findViewById(R.id.status);
        modeIcon = findViewById(R.id.modeIcon);
        calendarIcon = findViewById(R.id.calendarIcon);
        modeValue = findViewById(R.id.modeValue);
        header = findViewById(R.id.header);
        bottomBar = findViewById(R.id.bottomBar);
        dim = findViewById(R.id.dim);
        modePanel = findViewById(R.id.modePanel);
        btnRestart = findViewById(R.id.btnRestart);
        modeSlider = findViewById(R.id.modeSlider);
        view.setGameListener(this);

        // карты раскладываются между заголовком и нижней панелью
        View.OnLayoutChangeListener insets = new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                if (view.getHeight() == 0) return;
                view.setInsets(header.getBottom() + 8 * getResources().getDisplayMetrics().density,
                        view.getHeight() - bottomBar.getTop() + 8 * getResources().getDisplayMetrics().density);
            }
        };
        header.addOnLayoutChangeListener(insets);
        bottomBar.addOnLayoutChangeListener(insets);
        cardCount = store.cardMode();
        updateModeLabels(cardCount);
        modeSlider.setValue(cardCount);
        modeSlider.setOnValueChangeListener(new ModeSlider.OnValueChangeListener() {
            @Override
            public void onValueChanged(int cards) {
                modeValue.setText(getString(R.string.mode_cards, cards));
            }
        });
        findViewById(R.id.btnStart).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cardCount = modeSlider.getValue();
                store.setCardMode(cardCount);
                updateModeLabels(cardCount);
                closeModePanel();
                view.newGame(cardCount);
            }
        });
        dim.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeModePanel();
            }
        });

        view.newGame(cardCount);
    }

    @Override
    protected void onResume() {
        super.onResume();
        calendarIcon.setText(getString(R.string.nav_calendar_count, store.openedCount()));
    }

    @Override
    public void onBackPressed() {
        if (panelOpen) closeModePanel();
        else super.onBackPressed();
    }

    void updateModeLabels(int cards) {
        modeIcon.setText("❄ " + cards);
        modeValue.setText(getString(R.string.mode_cards, cards));
    }

    // кнопки нижней панели

    /** «Заново»: кнопка крутится, карты перемешиваются и раздаются заново */
    public void onNewGameClick(View v) {
        View icon = ((android.view.ViewGroup) v).getChildAt(0);
        icon.setRotation(0);
        icon.animate().rotation(360).setDuration(500).setInterpolator(new DecelerateInterpolator()).start();
        view.newGame(cardCount);
    }

    public void onModeClick(View v) {
        if (panelOpen) closeModePanel();
        else openModePanel();
    }

    public void onCalendarClick(View v) {
        startActivity(new Intent(this, CalendarActivity.class));
    }

    // панель режима

    void openModePanel() {
        panelOpen = true;
        modeSlider.setValue(cardCount);
        modeValue.setText(getString(R.string.mode_cards, cardCount));

        dim.setVisibility(View.VISIBLE);
        dim.setAlpha(0f);
        dim.animate().alpha(1f).setDuration(200).start();

        modePanel.setVisibility(View.VISIBLE);
        float from = modePanel.getHeight() > 0 ? modePanel.getHeight() + 120 * getResources().getDisplayMetrics().density : 1200;
        modePanel.setTranslationY(from);
        modePanel.animate().translationY(0).setDuration(380)
                .setInterpolator(new OvershootInterpolator(0.9f)).start();
    }

    void closeModePanel() {
        panelOpen = false;
        dim.animate().alpha(0f).setDuration(200).withEndAction(new Runnable() {
            @Override
            public void run() {
                dim.setVisibility(View.GONE);
            }
        }).start();
        modePanel.animate().translationY(modePanel.getHeight() + 120 * getResources().getDisplayMetrics().density)
                .setDuration(260).setInterpolator(new DecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        modePanel.setVisibility(View.INVISIBLE);
                    }
                }).start();
    }

    // события игры

    @Override
    public void onPairsLeftChanged(int pairsLeft, int totalPairs) {
        status.setText(getString(R.string.pairs_left, pairsLeft, totalPairs));
    }

    /**
     * Победа. Какое окошко календаря открыть:
     * 1) окошко мема последней угаданной пары, если оно ещё закрыто;
     * 2) иначе - случайное закрытое окошко среди мемов этой партии;
     * 3) если все мемы партии уже открыты - новое предсказание для последней пары.
     */
    @Override
    public void onWin(int lastMeme, List<Integer> memesInGame) {
        int day = -1;
        if (!store.isOpen(lastMeme)) {
            day = lastMeme;
        } else {
            ArrayList<Integer> closed = new ArrayList<>();
            for (int m : memesInGame) if (!store.isOpen(m)) closed.add(m);
            if (!closed.isEmpty()) {
                Collections.shuffle(closed, random);
                day = closed.get(0);
            }
        }

        boolean newWindow = day >= 0;
        int meme = newWindow ? day : lastMeme;
        int count = MemeRepo.predictions(this, meme).length;
        int prediction = newWindow
                ? random.nextInt(count)
                : (store.prediction(meme) + 1 + random.nextInt(count - 1)) % count; // точно другое
        store.open(meme, prediction);
        calendarIcon.setText(getString(R.string.nav_calendar_count, store.openedCount()));

        String sub = newWindow
                ? getString(R.string.win_new_window, meme + 1)
                : getString(R.string.win_old_window);
        String fin = newWindow && store.openedCount() == MemeRepo.COUNT ? getString(R.string.win_all_done) : null;

        NoteDialog.show(this, getString(R.string.win_title), sub, meme, prediction, fin,
                getString(R.string.btn_play_again), new Runnable() {
                    @Override
                    public void run() {
                        view.newGame(cardCount);
                    }
                },
                getString(R.string.btn_open_calendar), new Runnable() {
                    @Override
                    public void run() {
                        view.newGame(cardCount);
                        startActivity(new Intent(MainActivity.this, CalendarActivity.class));
                    }
                }, false);
    }
}
