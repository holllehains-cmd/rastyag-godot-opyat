package com.rebase.hook;

import android.app.Activity;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

public final class EntryPoint {
    private static final Handler UI = new Handler(Looper.getMainLooper());
    public static volatile float stretchX = 1.0f;
    private static boolean done = false;

    public static void onActivityCreate(final Activity activity) {
        if (activity == null || done) return;
        done = true;
        UI.post(new Runnable() {
            @Override
            public void run() {
                if (activity.isFinishing()) return;
                ViewGroup root = (ViewGroup) activity.getWindow().getDecorView();

                final LinearLayout panel = new LinearLayout(activity);
                panel.setOrientation(LinearLayout.VERTICAL);
                panel.setPadding(24, 18, 24, 18);
                panel.setBackgroundColor(Color.parseColor("#CC141820"));

                final TextView label = new TextView(activity);
                label.setTextColor(Color.WHITE);
                label.setText("Растяг X: 1.00x");

                SeekBar bar = new SeekBar(activity);
                bar.setMax(100);
                bar.setProgress(0);
                bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                        float factor = 1.0f + (progress / 100.0f);
                        stretchX = factor;
                        label.setText(String.format("Растяг X: %.2fx", factor));

                        View content = activity.findViewById(android.R.id.content);
                        if (content != null) {
                            content.setPivotX(0f);
                            content.setPivotY(0f);
                            content.setScaleX(factor);
                        }

                        float uiScale = 1.0f + (factor - 1.0f) * 0.25f;
                        panel.setPivotX(0f);
                        panel.setPivotY(0f);
                        panel.setScaleX(uiScale / factor);
                        panel.setScaleY(uiScale);
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {}
                });

                panel.addView(label);
                panel.addView(bar);

                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(420, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.gravity = Gravity.TOP | Gravity.START;
                lp.leftMargin = 24;
                lp.topMargin = 40;
                root.addView(panel, lp);
            }
        });
    }
}
