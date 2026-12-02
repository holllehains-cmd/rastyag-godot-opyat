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
import android.view.ViewConfiguration;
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
    private static boolean menuOpen = false;
    private static float bubbleX = 24f;
    private static float bubbleY = 120f;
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

                final int touchSlop = ViewConfiguration.get(act).getScaledTouchSlop();

                // Перемещаемая кнопка открытия/закрытия меню
                final Button floatingBtn = new Button(act);
                floatingBtn.setText("Меню");
                floatingBtn.setTextSize(12f);
                floatingBtn.setTextColor(Color.WHITE);
                floatingBtn.setAllCaps(false);
                floatingBtn.setMinimumWidth(0);
                floatingBtn.setMinimumHeight(0);
                floatingBtn.setPadding(24, 14, 24, 14);

                GradientDrawable btnBg = new GradientDrawable();
                btnBg.setColor(Color.parseColor("#E61E2430"));
                btnBg.setCornerRadius(24f);
                btnBg.setStroke(2, Color.parseColor("#66FFFFFF"));
                floatingBtn.setBackground(btnBg);

                // Панель ползунка растяга (открывается/закрывается тапом по кнопке)
                final LinearLayout menuPanel = new LinearLayout(act);
                menuPanel.setOrientation(LinearLayout.VERTICAL);
                menuPanel.setPadding(24, 18, 24, 18);
                menuPanel.setVisibility(menuOpen ? View.VISIBLE : View.GONE);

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

                final Runnable applyGameMenuCenterScale = new Runnable() {
                    @Override
                    public void run() {
                        Activity cur = activeActivity.get();
                        if (cur == null || cur.isFinishing() || cur.isDestroyed()) return;
                        View c = cur.findViewById(android.R.id.content);
                        if (!(c instanceof ViewGroup)) return;
                        ViewGroup group = (ViewGroup) c;

                        for (int i = 0; i < group.getChildCount(); i++) {
                            View child = group.getChildAt(i);
                            if (child == floatingBtn || child == menuPanel) continue;
                            if (child.getWidth() > 0 && child.getHeight() > 0) {
                                child.setPivotX(child.getWidth() * 0.5f);
                                child.setPivotY(child.getHeight() * 0.5f);
                                child.setScaleX(stretchX);
                            }
                        }
                    }
                };

                final Runnable syncMenuPosition = new Runnable() {
                    @Override
                    public void run() {
                        float panelX = bubbleX;
                        float panelY = bubbleY + floatingBtn.getHeight() + 10f;
                        int parentW = contentGroup.getWidth();
                        int parentH = contentGroup.getHeight();
                        if (parentW > 0 && menuPanel.getWidth() > 0) {
                            panelX = Math.max(8f, Math.min(panelX, parentW - menuPanel.getWidth() - 8f));
                        }
                        if (parentH > 0 && menuPanel.getHeight() > 0) {
                            if (panelY + menuPanel.getHeight() > parentH - 8f) {
                                panelY = Math.max(8f, bubbleY - menuPanel.getHeight() - 10f);
                            }
                        }
                        menuPanel.setTranslationX(panelX);
                        menuPanel.setTranslationY(panelY);
                    }
                };

                seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                        stretchX = 1.0f + (progress / 100.0f);
                        title.setText(String.format(Locale.US, "Растяг X: %.2fx", stretchX));
                        applyGameMenuCenterScale.run();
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

                floatingBtn.setOnTouchListener(new View.OnTouchListener() {
                    private float downRawX;
                    private float downRawY;
                    private float lastRawX;
                    private float lastRawY;
                    private boolean moved = false;

                    @Override
                    public boolean onTouch(View v, MotionEvent event) {
                        switch (event.getActionMasked()) {
                            case MotionEvent.ACTION_DOWN:
                                downRawX = lastRawX = event.getRawX();
                                downRawY = lastRawY = event.getRawY();
                                moved = false;
                                return true;

                            case MotionEvent.ACTION_MOVE: {
                                float dx = event.getRawX() - lastRawX;
                                float dy = event.getRawY() - lastRawY;
                                lastRawX = event.getRawX();
                                lastRawY = event.getRawY();

                                if (Math.hypot(event.getRawX() - downRawX, event.getRawY() - downRawY) > touchSlop) {
                                    moved = true;
                                }

                                float maxX = Math.max(0f, contentGroup.getWidth() - v.getWidth());
                                float maxY = Math.max(0f, contentGroup.getHeight() - v.getHeight());
                                bubbleX = Math.max(0f, Math.min(maxX, v.getTranslationX() + dx));
                                bubbleY = Math.max(0f, Math.min(maxY, v.getTranslationY() + dy));

                                v.setTranslationX(bubbleX);
                                v.setTranslationY(bubbleY);
                                if (menuOpen) {
                                    syncMenuPosition.run();
                                }
                                return true;
                            }

                            case MotionEvent.ACTION_UP:
                                if (!moved) {
                                    menuOpen = !menuOpen;
                                    menuPanel.setVisibility(menuOpen ? View.VISIBLE : View.GONE);
                                    if (menuOpen) {
                                        menuPanel.post(syncMenuPosition);
                                    }
                                }
                                return true;

                            case MotionEvent.ACTION_CANCEL:
                                return true;

                            default:
                                return false;
                        }
                    }
                });

                FrameLayout.LayoutParams menuLp = new FrameLayout.LayoutParams(
                        440, ViewGroup.LayoutParams.WRAP_CONTENT);
                menuLp.gravity = Gravity.TOP | Gravity.START;
                contentGroup.addView(menuPanel, menuLp);

                FrameLayout.LayoutParams btnLp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                btnLp.gravity = Gravity.TOP | Gravity.START;
                contentGroup.addView(floatingBtn, btnLp);

                floatingBtn.post(new Runnable() {
                    @Override
                    public void run() {
                        floatingBtn.setTranslationX(bubbleX);
                        floatingBtn.setTranslationY(bubbleY);
                        applyGameMenuCenterScale.run();
                        if (menuOpen) {
                            syncMenuPosition.run();
                        }
                    }
                });
            }
        });
    }
}
