package com.example.memorycanvas;

import android.app.Dialog;
import android.content.Context;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * Окно в виде бумажной записки со скотчем:
 * мем-фотокарточка, предсказание и одна-две красные кнопки.
 */
final class NoteDialog {
    private NoteDialog() {}

    static Dialog show(Context context, String header, String sub, int meme, int prediction,
                       String finalText, String primaryText, final Runnable onPrimary,
                       String secondaryText, final Runnable onSecondary, boolean cancelable) {
        final Dialog dialog = new Dialog(context, R.style.NoteDialog);
        dialog.setContentView(R.layout.dialog_note);
        dialog.setCancelable(cancelable);

        ((TextView) dialog.findViewById(R.id.noteHeader)).setText(header);

        TextView subView = dialog.findViewById(R.id.noteSub);
        if (sub == null) subView.setVisibility(View.GONE);
        else subView.setText(sub);

        ((ImageView) dialog.findViewById(R.id.noteImage)).setImageBitmap(MemeRepo.bitmap(context, meme));
        ((TextView) dialog.findViewById(R.id.noteMemeTitle)).setText(MemeRepo.title(context, meme));
        ((TextView) dialog.findViewById(R.id.notePrediction))
                .setText("«" + MemeRepo.predictions(context, meme)[prediction] + "»");

        TextView fin = dialog.findViewById(R.id.noteFinal);
        if (finalText != null) {
            fin.setText(finalText);
            fin.setVisibility(View.VISIBLE);
        }

        Button primary = dialog.findViewById(R.id.notePrimary);
        primary.setText(primaryText);
        primary.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                if (onPrimary != null) onPrimary.run();
            }
        });

        if (secondaryText != null) {
            Button secondary = dialog.findViewById(R.id.noteSecondary);
            secondary.setVisibility(View.VISIBLE);
            secondary.setText(secondaryText);
            secondary.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    if (onSecondary != null) onSecondary.run();
                }
            });
        }

        dialog.show();

        // записка влетает с лёгким покачиванием
        View root = dialog.findViewById(R.id.noteRoot);
        root.setScaleX(0.6f);
        root.setScaleY(0.6f);
        root.setAlpha(0f);
        root.setRotation(-8f);
        root.animate().scaleX(1f).scaleY(1f).alpha(1f).rotation(0f)
                .setDuration(420).setInterpolator(new OvershootInterpolator(1.6f)).start();
        return dialog;
    }
}
