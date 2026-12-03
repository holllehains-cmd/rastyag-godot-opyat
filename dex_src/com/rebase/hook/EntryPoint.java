package com.rebase.hook;

import android.app.Activity;
import android.app.Application;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.lang.ref.WeakReference;
import java.util.Locale;

public final class EntryPoint {
    private static final Handler UI = new Handler(Looper.getMainLooper());
    public static volatile float stretchX = 1.0f;
    private static boolean initialized = false;
    private static WeakReference<Activity> activeActivity = new WeakReference<>(null);

    public static void onActivityCreate(final Activity activity) {
        if (activity == null) return;
        activeActivity = new WeakReference<>(activity);

        if (initialized) return;
        initialized = true;

        activity.getApplication().registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(Activity a, Bundle savedInstanceState) {}

            @Override
            public void onActivityStarted(Activity a) {}

            @Override
            public void onActivityResumed(Activity a) {
                activeActivity = new WeakReference<>(a);
            }

            @Override
            public void onActivityPaused(Activity a) {}

            @Override
            public void onActivityStopped(Activity a) {}

            @Override
            public void onActivitySaveInstanceState(Activity a, Bundle outState) {}

            @Override
            public void onActivityDestroyed(Activity a) {
                if (a == activity) {
                    initialized = false;
                    activeActivity.clear();
                    a.getApplication().unregisterActivityLifecycleCallbacks(this);
                }
            }
        });

        UI.post(new Runnable() {
            @Override
            public void run() {
                Activity act = activeActivity.get();
                if (act == null || act.isFinishing() || act.isDestroyed()) {
                    initialized = false;
                    return;
                }

                View contentView = act.findViewById(android.R.id.content);
                if (!(contentView instanceof ViewGroup)) {
                    initialized = false;
                    return;
                }
                final ViewGroup contentGroup = (ViewGroup) contentView;

                final LinearLayout menuPanel = new LinearLayout(act);
                menuPanel.setOrientation(LinearLayout.VERTICAL);
                menuPanel.setPadding(24, 18, 24, 18);

                GradientDrawable panelBg = new GradientDrawable();
                panelBg.setColor(Color.parseColor("#E6141820"));
                panelBg.setCornerRadius(18f);
                panelBg.setStroke(2, Color.parseColor("#33FFFFFF"));
                menuPanel.setBackground(panelBg);

                final TextView title = new TextView(act);
                title.setTextColor(Color.WHITE);
                title.setTextSize(13f);
                title.setText(String.format(Locale.US, "Растяг X: %.2fx", stretchX));

                final SeekBar seekBar = new SeekBar(act);
                seekBar.setMax(100);
                seekBar.setProgress(Math.max(0, Math.min(100, Math.round((stretchX - 1.0f) * 100f))));
                LinearLayout.LayoutParams seekLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                seekLp.topMargin = 10;

                final Button resetBtn = new Button(act);
                resetBtn.setText("Сброс (1.00x)");
                resetBtn.setTextSize(11f);
                resetBtn.setTextColor(Color.WHITE);
                resetBtn.setBackgroundColor(Color.parseColor("#26FFFFFF"));
                resetBtn.setAllCaps(false);
                resetBtn.setMinimumWidth(0);
                resetBtn.setMinimumHeight(0);
                resetBtn.setPadding(14, 8, 14, 8);
                LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                resetLp.topMargin = 10;

                menuPanel.addView(title);
                menuPanel.addView(seekBar, seekLp);
                menuPanel.addView(resetBtn, resetLp);

                final Runnable applyScale = new Runnable() {
                    @Override
                    public void run() {
                        Activity cur = activeActivity.get();
                        if (cur == null || cur.isFinishing() || cur.isDestroyed()) return;
                        View c = cur.findViewById(android.R.id.content);
                        if (c != null) {
                            c.setPivotX(0f);
                            c.setPivotY(0f);
                            c.setScaleX(stretchX);
                        }
                    }
                };

                seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                        stretchX = 1.0f + (progress / 100.0f);
                        title.setText(String.format(Locale.US, "Растяг X: %.2fx", stretchX));
                        applyScale.run();
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar bar) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar bar) {}
                });

                resetBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        seekBar.setProgress(0);
                    }
                });

                FrameLayout.LayoutParams menuLp = new FrameLayout.LayoutParams(
                        440, ViewGroup.LayoutParams.WRAP_CONTENT);
                menuLp.gravity = Gravity.TOP | Gravity.START;
                menuLp.leftMargin = 24;
                menuLp.topMargin = 120;
                contentGroup.addView(menuPanel, menuLp);

                applyScale.run();
            }
        });
    }
}
