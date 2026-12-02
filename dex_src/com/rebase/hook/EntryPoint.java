package com.rebase.hook;

import android.app.Activity;
import android.app.Application;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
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
    private static boolean minimized = false;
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

                final LinearLayout panel = new LinearLayout(act);
                panel.setOrientation(LinearLayout.VERTICAL);
                panel.setPadding(24, 18, 24, 18);

                GradientDrawable bg = new GradientDrawable();
                bg.setColor(Color.parseColor("#D9141820"));
                bg.setCornerRadius(18f);
                bg.setStroke(2, Color.parseColor("#33FFFFFF"));
                panel.setBackground(bg);

                LinearLayout header = new LinearLayout(act);
                header.setOrientation(LinearLayout.HORIZONTAL);
                header.setGravity(Gravity.CENTER_VERTICAL);

                final TextView title = new TextView(act);
                title.setTextColor(Color.WHITE);
                title.setTextSize(13f);
                title.setText(String.format(Locale.US, "Растяг X: %.2fx", stretchX));

                final Button toggleBtn = new Button(act);
                toggleBtn.setText(minimized ? "Меню" : "Скрыть");
                toggleBtn.setTextSize(11f);
                toggleBtn.setTextColor(Color.WHITE);
                toggleBtn.setBackgroundColor(Color.parseColor("#33FFFFFF"));
                toggleBtn.setAllCaps(false);
                toggleBtn.setMinimumWidth(0);
                toggleBtn.setMinimumHeight(0);
                toggleBtn.setPadding(14, 6, 14, 6);

                LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                header.addView(title, titleLp);
                header.addView(toggleBtn);

                final LinearLayout body = new LinearLayout(act);
                body.setOrientation(LinearLayout.VERTICAL);
                body.setPadding(0, 12, 0, 0);
                body.setVisibility(minimized ? View.GONE : View.VISIBLE);

                final SeekBar seekBar = new SeekBar(act);
                seekBar.setMax(100);
                seekBar.setProgress(Math.max(0, Math.min(100, Math.round((stretchX - 1.0f) * 100f))));

                final Button resetBtn = new Button(act);
                resetBtn.setText("Сброс (1.00x)");
                resetBtn.setTextSize(11f);
                resetBtn.setTextColor(Color.WHITE);
                resetBtn.setBackgroundColor(Color.parseColor("#26FFFFFF"));
                resetBtn.setAllCaps(false);
                resetBtn.setMinimumWidth(0);
                resetBtn.setMinimumHeight(0);
                resetBtn.setPadding(14, 8, 14, 8);

                SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                        float factor = 1.0f + (progress / 100.0f);
                        stretchX = factor;
                        title.setText(String.format(Locale.US, "Растяг X: %.2fx", factor));

                        Activity cur = activeActivity.get();
                        if (cur != null && !cur.isFinishing() && !cur.isDestroyed()) {
                            View c = cur.findViewById(android.R.id.content);
                            if (c != null) {
                                c.setPivotX(0f);
                                c.setPivotY(0f);
                                c.setScaleX(factor);
                            }
                        }

                        float uiScale = 1.0f + (factor - 1.0f) * 0.25f;
                        panel.setPivotX(0f);
                        panel.setPivotY(0f);
                        panel.setScaleX(uiScale / factor);
                        panel.setScaleY(uiScale);
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar bar) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar bar) {}
                };

                seekBar.setOnSeekBarChangeListener(listener);

                resetBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        seekBar.setProgress(0);
                    }
                });

                toggleBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        minimized = !minimized;
                        body.setVisibility(minimized ? View.GONE : View.VISIBLE);
                        toggleBtn.setText(minimized ? "Меню" : "Скрыть");
                    }
                });

                header.setOnTouchListener(new View.OnTouchListener() {
                    private float lastRawX;
                    private float lastRawY;
                    private boolean dragging = false;

                    @Override
                    public boolean onTouch(View v, MotionEvent event) {
                        switch (event.getActionMasked()) {
                            case MotionEvent.ACTION_DOWN:
                                lastRawX = event.getRawX();
                                lastRawY = event.getRawY();
                                dragging = true;
                                return true;
                            case MotionEvent.ACTION_MOVE:
                                if (!dragging) return false;
                                float dx = event.getRawX() - lastRawX;
                                float dy = event.getRawY() - lastRawY;
                                lastRawX = event.getRawX();
                                lastRawY = event.getRawY();

                                panel.setTranslationX(Math.max(0f, panel.getTranslationX() + dx));
                                panel.setTranslationY(Math.max(0f, panel.getTranslationY() + dy));
                                return true;
                            case MotionEvent.ACTION_UP:
                            case MotionEvent.ACTION_CANCEL:
                                dragging = false;
                                return true;
                            default:
                                return false;
                        }
                    }
                });

                body.addView(seekBar);
                body.addView(resetBtn);

                panel.addView(header);
                panel.addView(body);

                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                        440, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.gravity = Gravity.TOP | Gravity.START;
                lp.leftMargin = 24;
                lp.topMargin = 48;

                contentGroup.addView(panel, lp);
            }
        });
    }
}
