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
import android.view.ViewTreeObserver;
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

    private static float progressToStretch(int progress) {
        int clamped = Math.max(0, Math.min(100, progress));
        return 1.0f + (clamped * 0.005f);
    }

    private static int stretchToProgress(float stretch) {
        float clamped = Math.max(1.0f, Math.min(1.5f, stretch));
        return Math.round(((clamped - 1.0f) / 0.005f));
    }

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
                seekBar.setProgress(stretchToProgress(stretchX));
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

                final Runnable applyLayoutAndScale = new Runnable() {
                    @Override
                    public void run() {
                        int cw = contentGroup.getWidth();
                        int ch = contentGroup.getHeight();
                        if (cw > 0 && ch > 0) {
                            contentGroup.setPivotX(cw * 0.5f);
                            contentGroup.setPivotY(ch * 0.5f);
                            contentGroup.setScaleX(stretchX);
                        }

                        float invScale = stretchX != 0f ? (1.0f / stretchX) : 1.0f;

                        if (floatingBtn.getWidth() > 0 && floatingBtn.getHeight() > 0) {
                            floatingBtn.setPivotX(0f);
                            floatingBtn.setPivotY(floatingBtn.getHeight() * 0.5f);
                            floatingBtn.setScaleX(invScale);
                        }

                        float scaledBtnW = floatingBtn.getWidth() * invScale;
                        if (cw > 0 && scaledBtnW > 0f) {
                            bubbleX = Math.max(0f, Math.min(cw - scaledBtnW, bubbleX));
                        }
                        if (ch > 0 && floatingBtn.getHeight() > 0) {
                            bubbleY = Math.max(0f, Math.min(ch - floatingBtn.getHeight(), bubbleY));
                        }
                        floatingBtn.setTranslationX(bubbleX);
                        floatingBtn.setTranslationY(bubbleY);

                        if (menuPanel.getWidth() > 0 && menuPanel.getHeight() > 0) {
                            menuPanel.setPivotX(0f);
                            menuPanel.setPivotY(0f);
                            menuPanel.setScaleX(invScale);

                            float scaledPanelW = menuPanel.getWidth() * invScale;
                            float panelX = bubbleX;
                            float panelY = bubbleY + floatingBtn.getHeight() + 10f;

                            if (cw > 0) {
                                panelX = Math.max(8f, Math.min(panelX, cw - scaledPanelW - 8f));
                            }
                            if (ch > 0 && panelY + menuPanel.getHeight() > ch - 8f) {
                                panelY = Math.max(8f, bubbleY - menuPanel.getHeight() - 10f);
                            }
                            menuPanel.setTranslationX(panelX);
                            menuPanel.setTranslationY(panelY);
                        }
                    }
                };

                contentGroup.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        applyLayoutAndScale.run();
                    }
                });

                seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                        stretchX = progressToStretch(progress);
                        title.setText(String.format(Locale.US, "Растяг X: %.2fx", stretchX));
                        applyLayoutAndScale.run();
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
                                float dx = (event.getRawX() - lastRawX) / stretchX;
                                float dy = event.getRawY() - lastRawY;
                                lastRawX = event.getRawX();
                                lastRawY = event.getRawY();

                                if (Math.hypot(event.getRawX() - downRawX, event.getRawY() - downRawY) > touchSlop) {
                                    moved = true;
                                }

                                float invScale = stretchX != 0f ? (1.0f / stretchX) : 1.0f;
                                float maxX = Math.max(0f, contentGroup.getWidth() - v.getWidth() * invScale);
                                float maxY = Math.max(0f, contentGroup.getHeight() - v.getHeight());
                                bubbleX = Math.max(0f, Math.min(maxX, v.getTranslationX() + dx));
                                bubbleY = Math.max(0f, Math.min(maxY, v.getTranslationY() + dy));

                                applyLayoutAndScale.run();
                                return true;
                            }

                            case MotionEvent.ACTION_UP:
                                if (!moved) {
                                    menuOpen = !menuOpen;
                                    menuPanel.setVisibility(menuOpen ? View.VISIBLE : View.GONE);
                                    if (menuOpen) {
                                        menuPanel.post(applyLayoutAndScale);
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

                floatingBtn.post(applyLayoutAndScale);
            }
        });
    }
}
