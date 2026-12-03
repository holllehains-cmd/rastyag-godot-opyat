package com.rebase.hook;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.lang.ref.WeakReference;
import java.util.Locale;

public final class EntryPoint {
    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static final String PREFS_NAME = "pinzone_stretch_prefs";
    private static final String KEY_STRETCH = "stretch_x";
    private static final String KEY_ALPHA = "overlay_alpha";
    private static final String KEY_BTN_X = "btn_x";
    private static final String KEY_BTN_Y = "btn_y";
    private static final String KEY_PANEL_X = "panel_x";
    private static final String KEY_PANEL_Y = "panel_y";
    private static final float[] PRESETS = {1.00f, 1.15f, 1.25f, 1.35f};

    public static volatile float stretchX = 1.0f;
    private static float overlayAlpha = 0.92f;
    private static boolean menuOpen = false;
    private static float btnX = 24f;
    private static float btnY = 120f;
    private static float panelX = 24f;
    private static float panelY = 120f;
    private static boolean initialized = false;
    private static WeakReference<Activity> activeActivity = new WeakReference<>(null);

    private static void loadPrefs(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        stretchX = Math.max(1.0f, Math.min(2.0f, prefs.getFloat(KEY_STRETCH, 1.0f)));
        overlayAlpha = Math.max(0.25f, Math.min(1.0f, prefs.getFloat(KEY_ALPHA, 0.92f)));
        btnX = Math.max(0f, prefs.getFloat(KEY_BTN_X, 24f));
        btnY = Math.max(0f, prefs.getFloat(KEY_BTN_Y, 120f));
        panelX = Math.max(0f, prefs.getFloat(KEY_PANEL_X, 24f));
        panelY = Math.max(0f, prefs.getFloat(KEY_PANEL_Y, 120f));
        menuOpen = false;
    }

    private static void savePrefs(Context ctx) {
        if (ctx == null) return;
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putFloat(KEY_STRETCH, stretchX)
                .putFloat(KEY_ALPHA, overlayAlpha)
                .putFloat(KEY_BTN_X, btnX)
                .putFloat(KEY_BTN_Y, btnY)
                .putFloat(KEY_PANEL_X, panelX)
                .putFloat(KEY_PANEL_Y, panelY)
                .apply();
    }

    private static void attachPressBounce(final View target) {
        target.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        v.animate().cancel();
                        v.animate()
                                .scaleX(0.90f)
                                .scaleY(0.90f)
                                .setDuration(85)
                                .setInterpolator(new DecelerateInterpolator())
                                .start();
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        v.animate().cancel();
                        v.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(140)
                                .setInterpolator(new OvershootInterpolator(1.8f))
                                .start();
                        break;
                }
                return false;
            }
        });
    }

    public static void onActivityCreate(final Activity activity) {
        if (activity == null) return;
        activeActivity = new WeakReference<>(activity);
        loadPrefs(activity.getApplicationContext());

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
                final Activity act = activeActivity.get();
                if (act == null || act.isFinishing() || act.isDestroyed()) {
                    initialized = false;
                    return;
                }
                final Context appCtx = act.getApplicationContext();

                View contentView = act.findViewById(android.R.id.content);
                if (!(contentView instanceof ViewGroup)) {
                    initialized = false;
                    return;
                }
                final ViewGroup contentGroup = (ViewGroup) contentView;
                final int touchSlop = ViewConfiguration.get(act).getScaledTouchSlop();

                // Отдельный слой поверх контента — не растягивается вместе с игрой
                final FrameLayout overlayLayer = new FrameLayout(act);
                overlayLayer.setClipChildren(false);
                overlayLayer.setClipToPadding(false);

                final Button showBtn = new Button(act);
                showBtn.setText("Меню");
                showBtn.setTextSize(11f);
                showBtn.setTextColor(Color.WHITE);
                showBtn.setAllCaps(false);
                showBtn.setMinimumWidth(0);
                showBtn.setMinimumHeight(0);
                showBtn.setPadding(22, 12, 22, 12);

                GradientDrawable showBg = new GradientDrawable();
                showBg.setColor(Color.parseColor("#EE1E2430"));
                showBg.setCornerRadius(18f);
                showBg.setStroke(2, Color.parseColor("#66FFFFFF"));
                showBtn.setBackground(showBg);

                final LinearLayout menuPanel = new LinearLayout(act);
                menuPanel.setOrientation(LinearLayout.VERTICAL);
                menuPanel.setPadding(24, 16, 24, 16);

                GradientDrawable panelBg = new GradientDrawable();
                panelBg.setColor(Color.parseColor("#EE141820"));
                panelBg.setCornerRadius(20f);
                panelBg.setStroke(2, Color.parseColor("#33FFFFFF"));
                menuPanel.setBackground(panelBg);

                final TextView dragHeader = new TextView(act);
                dragHeader.setText("⋮⋮  Панель растяга");
                dragHeader.setTextColor(Color.parseColor("#B3FFFFFF"));
                dragHeader.setTextSize(11f);
                dragHeader.setPadding(0, 0, 0, 8);

                final TextView title = new TextView(act);
                title.setTextColor(Color.WHITE);
                title.setTextSize(13f);
                title.setText(String.format(Locale.US, "Растяг X: %.2fx", stretchX));

                final SeekBar seekBar = new SeekBar(act);
                seekBar.setMax(100);
                seekBar.setProgress(Math.max(0, Math.min(100, Math.round((stretchX - 1.0f) * 100f))));
                LinearLayout.LayoutParams seekLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                seekLp.topMargin = 8;

                LinearLayout presetRow = new LinearLayout(act);
                presetRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams presetRowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                presetRowLp.topMargin = 10;

                final TextView alphaTitle = new TextView(act);
                alphaTitle.setTextColor(Color.parseColor("#D9FFFFFF"));
                alphaTitle.setTextSize(11f);
                alphaTitle.setText(String.format(Locale.US, "Прозрачность: %d%%", Math.round(overlayAlpha * 100f)));
                LinearLayout.LayoutParams alphaTitleLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                alphaTitleLp.topMargin = 12;

                final SeekBar alphaSeekBar = new SeekBar(act);
                alphaSeekBar.setMax(75);
                alphaSeekBar.setProgress(Math.max(0, Math.min(75, Math.round((overlayAlpha - 0.25f) * 100f))));
                LinearLayout.LayoutParams alphaSeekLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                alphaSeekLp.topMargin = 6;

                LinearLayout actionsRow = new LinearLayout(act);
                actionsRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                actionsLp.topMargin = 12;

                final Button resetBtn = new Button(act);
                resetBtn.setText("Сброс");
                resetBtn.setTextSize(11f);
                resetBtn.setTextColor(Color.WHITE);
                resetBtn.setBackgroundColor(Color.parseColor("#26FFFFFF"));
                resetBtn.setAllCaps(false);
                resetBtn.setMinimumWidth(0);
                resetBtn.setMinimumHeight(0);
                resetBtn.setPadding(10, 8, 10, 8);
                attachPressBounce(resetBtn);
                LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);

                final Button hideBtn = new Button(act);
                hideBtn.setText("Скрыть");
                hideBtn.setTextSize(11f);
                hideBtn.setTextColor(Color.WHITE);
                hideBtn.setBackgroundColor(Color.parseColor("#33FF6B6B"));
                hideBtn.setAllCaps(false);
                hideBtn.setMinimumWidth(0);
                hideBtn.setMinimumHeight(0);
                hideBtn.setPadding(10, 8, 10, 8);
                attachPressBounce(hideBtn);
                LinearLayout.LayoutParams hideLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
                hideLp.leftMargin = 8;

                actionsRow.addView(resetBtn, resetLp);
                actionsRow.addView(hideBtn, hideLp);

                final TextView infoFooter = new TextView(act);
                infoFooter.setTextColor(Color.parseColor("#8CFFFFFF"));
                infoFooter.setTextSize(10f);
                infoFooter.setGravity(Gravity.CENTER_HORIZONTAL);
                LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                infoLp.topMargin = 10;

                final Runnable updateFooterInfo = new Runnable() {
                    @Override
                    public void run() {
                        DisplayMetrics dm = act.getResources().getDisplayMetrics();
                        int w = overlayLayer.getWidth() > 0 ? overlayLayer.getWidth() : dm.widthPixels;
                        int h = overlayLayer.getHeight() > 0 ? overlayLayer.getHeight() : dm.heightPixels;
                        int effW = Math.round(w * stretchX);
                        infoFooter.setText(String.format(
                                Locale.US,
                                "Экран: %dx%d (%ddpi) • Эфф. X: %dpx",
                                w, h, dm.densityDpi, effW
                        ));
                    }
                };

                final Runnable applyScale = new Runnable() {
                    @Override
                    public void run() {
                        Activity cur = activeActivity.get();
                        if (cur == null || cur.isFinishing() || cur.isDestroyed()) return;
                        View c = cur.findViewById(android.R.id.content);
                        if (c != null) {
                            int cw = c.getWidth();
                            int ch = c.getHeight();
                            if (cw > 0 && ch > 0) {
                                c.setPivotX(cw * 0.5f);
                                c.setPivotY(ch * 0.5f);
                            }
                            c.setScaleX(stretchX);
                        }
                        updateFooterInfo.run();
                    }
                };

                final Runnable clampPositions = new Runnable() {
                    @Override
                    public void run() {
                        int lw = overlayLayer.getWidth();
                        int lh = overlayLayer.getHeight();
                        if (lw > 0 && showBtn.getWidth() > 0) {
                            btnX = Math.max(0f, Math.min(lw - showBtn.getWidth(), btnX));
                        }
                        if (lh > 0 && showBtn.getHeight() > 0) {
                            btnY = Math.max(0f, Math.min(lh - showBtn.getHeight(), btnY));
                        }
                        showBtn.setTranslationX(btnX);
                        showBtn.setTranslationY(btnY);

                        if (lw > 0 && menuPanel.getWidth() > 0) {
                            panelX = Math.max(0f, Math.min(lw - menuPanel.getWidth(), panelX));
                        }
                        if (lh > 0 && menuPanel.getHeight() > 0) {
                            panelY = Math.max(0f, Math.min(lh - menuPanel.getHeight(), panelY));
                        }
                        menuPanel.setTranslationX(panelX);
                        menuPanel.setTranslationY(panelY);
                    }
                };

                for (int i = 0; i < PRESETS.length; i++) {
                    final float presetVal = PRESETS[i];
                    Button pBtn = new Button(act);
                    pBtn.setText(String.format(Locale.US, "%.2fx", presetVal));
                    pBtn.setTextSize(10f);
                    pBtn.setTextColor(Color.WHITE);
                    pBtn.setBackgroundColor(Color.parseColor("#26FFFFFF"));
                    pBtn.setAllCaps(false);
                    pBtn.setMinimumWidth(0);
                    pBtn.setMinimumHeight(0);
                    pBtn.setPadding(6, 6, 6, 6);
                    attachPressBounce(pBtn);

                    LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
                    if (i > 0) {
                        pLp.leftMargin = 6;
                    }
                    pBtn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            stretchX = presetVal;
                            title.setText(String.format(Locale.US, "Растяг X: %.2fx", stretchX));
                            seekBar.setProgress(Math.max(0, Math.min(100, Math.round((stretchX - 1.0f) * 100f))));
                            applyScale.run();
                            savePrefs(appCtx);
                        }
                    });
                    presetRow.addView(pBtn, pLp);
                }

                menuPanel.addView(dragHeader);
                menuPanel.addView(title);
                menuPanel.addView(seekBar, seekLp);
                menuPanel.addView(presetRow, presetRowLp);
                menuPanel.addView(alphaTitle, alphaTitleLp);
                menuPanel.addView(alphaSeekBar, alphaSeekLp);
                menuPanel.addView(actionsRow, actionsLp);
                menuPanel.addView(infoFooter, infoLp);

                seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                        stretchX = 1.0f + (progress / 100.0f);
                        title.setText(String.format(Locale.US, "Растяг X: %.2fx", stretchX));
                        applyScale.run();
                        savePrefs(appCtx);
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar bar) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar bar) {}
                });

                alphaSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                        overlayAlpha = 0.25f + (progress / 100.0f);
                        alphaTitle.setText(String.format(Locale.US, "Прозрачность: %d%%", Math.round(overlayAlpha * 100f)));
                        if (menuPanel.getVisibility() == View.VISIBLE) {
                            menuPanel.setAlpha(overlayAlpha);
                        }
                        if (showBtn.getVisibility() == View.VISIBLE) {
                            showBtn.setAlpha(overlayAlpha);
                        }
                        savePrefs(appCtx);
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar bar) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar bar) {}
                });

                resetBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        stretchX = 1.0f;
                        title.setText("Растяг X: 1.00x");
                        seekBar.setProgress(0);
                        applyScale.run();
                        savePrefs(appCtx);
                    }
                });

                hideBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        menuOpen = false;

                        menuPanel.animate().cancel();
                        menuPanel.setPivotX(menuPanel.getWidth() * 0.5f);
                        menuPanel.setPivotY(0f);
                        menuPanel.animate()
                                .alpha(0f)
                                .scaleX(0.88f)
                                .scaleY(0.88f)
                                .setDuration(170)
                                .setInterpolator(new DecelerateInterpolator())
                                .setListener(new AnimatorListenerAdapter() {
                                    @Override
                                    public void onAnimationEnd(Animator animation) {
                                        menuPanel.animate().setListener(null);
                                        menuPanel.setVisibility(View.GONE);
                                        menuPanel.setScaleX(1.0f);
                                        menuPanel.setScaleY(1.0f);

                                        showBtn.animate().cancel();
                                        showBtn.setAlpha(0f);
                                        showBtn.setScaleX(0.85f);
                                        showBtn.setScaleY(0.85f);
                                        showBtn.setVisibility(View.VISIBLE);
                                        showBtn.animate()
                                                .alpha(overlayAlpha)
                                                .scaleX(1.0f)
                                                .scaleY(1.0f)
                                                .setDuration(180)
                                                .setInterpolator(new OvershootInterpolator(1.4f))
                                                .start();
                                    }
                                })
                                .start();
                    }
                });

                showBtn.setOnTouchListener(new View.OnTouchListener() {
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
                                v.animate().cancel();
                                v.animate()
                                        .scaleX(0.90f)
                                        .scaleY(0.90f)
                                        .setDuration(85)
                                        .setInterpolator(new DecelerateInterpolator())
                                        .start();
                                return true;

                            case MotionEvent.ACTION_MOVE: {
                                float dx = event.getRawX() - lastRawX;
                                float dy = event.getRawY() - lastRawY;
                                lastRawX = event.getRawX();
                                lastRawY = event.getRawY();

                                if (Math.hypot(event.getRawX() - downRawX, event.getRawY() - downRawY) > touchSlop) {
                                    moved = true;
                                }

                                float maxX = Math.max(0f, overlayLayer.getWidth() - v.getWidth());
                                float maxY = Math.max(0f, overlayLayer.getHeight() - v.getHeight());
                                btnX = Math.max(0f, Math.min(maxX, v.getTranslationX() + dx));
                                btnY = Math.max(0f, Math.min(maxY, v.getTranslationY() + dy));
                                v.setTranslationX(btnX);
                                v.setTranslationY(btnY);
                                return true;
                            }

                            case MotionEvent.ACTION_UP:
                                v.animate().cancel();
                                v.animate()
                                        .scaleX(1.0f)
                                        .scaleY(1.0f)
                                        .setDuration(140)
                                        .setInterpolator(new OvershootInterpolator(1.8f))
                                        .start();
                                if (moved) {
                                    savePrefs(appCtx);
                                } else {
                                    menuOpen = true;

                                    showBtn.animate().cancel();
                                    showBtn.animate()
                                            .alpha(0f)
                                            .scaleX(0.85f)
                                            .scaleY(0.85f)
                                            .setDuration(140)
                                            .setListener(new AnimatorListenerAdapter() {
                                                @Override
                                                public void onAnimationEnd(Animator animation) {
                                                    showBtn.animate().setListener(null);
                                                    showBtn.setVisibility(View.GONE);
                                                    showBtn.setScaleX(1.0f);
                                                    showBtn.setScaleY(1.0f);

                                                    menuPanel.animate().cancel();
                                                    menuPanel.setAlpha(0f);
                                                    menuPanel.setScaleX(0.88f);
                                                    menuPanel.setScaleY(0.88f);
                                                    menuPanel.setVisibility(View.VISIBLE);
                                                    clampPositions.run();
                                                    menuPanel.animate()
                                                            .alpha(overlayAlpha)
                                                            .scaleX(1.0f)
                                                            .scaleY(1.0f)
                                                            .setDuration(210)
                                                            .setInterpolator(new OvershootInterpolator(1.2f))
                                                            .start();
                                                }
                                            })
                                            .start();
                                }
                                return true;

                            case MotionEvent.ACTION_CANCEL:
                                v.animate().cancel();
                                v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(140).start();
                                return true;

                            default:
                                return false;
                        }
                    }
                });

                dragHeader.setOnTouchListener(new View.OnTouchListener() {
                    private float lastRawX;
                    private float lastRawY;

                    @Override
                    public boolean onTouch(View v, MotionEvent event) {
                        switch (event.getActionMasked()) {
                            case MotionEvent.ACTION_DOWN:
                                lastRawX = event.getRawX();
                                lastRawY = event.getRawY();
                                return true;

                            case MotionEvent.ACTION_MOVE: {
                                float dx = event.getRawX() - lastRawX;
                                float dy = event.getRawY() - lastRawY;
                                lastRawX = event.getRawX();
                                lastRawY = event.getRawY();

                                float maxX = Math.max(0f, overlayLayer.getWidth() - menuPanel.getWidth());
                                float maxY = Math.max(0f, overlayLayer.getHeight() - menuPanel.getHeight());
                                panelX = Math.max(0f, Math.min(maxX, menuPanel.getTranslationX() + dx));
                                panelY = Math.max(0f, Math.min(maxY, menuPanel.getTranslationY() + dy));
                                menuPanel.setTranslationX(panelX);
                                menuPanel.setTranslationY(panelY);
                                return true;
                            }

                            case MotionEvent.ACTION_UP:
                            case MotionEvent.ACTION_CANCEL:
                                savePrefs(appCtx);
                                return true;

                            default:
                                return false;
                        }
                    }
                });

                FrameLayout.LayoutParams menuLp = new FrameLayout.LayoutParams(
                        520, ViewGroup.LayoutParams.WRAP_CONTENT);
                menuLp.gravity = Gravity.TOP | Gravity.START;
                overlayLayer.addView(menuPanel, menuLp);

                FrameLayout.LayoutParams showLp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                showLp.gravity = Gravity.TOP | Gravity.START;
                overlayLayer.addView(showBtn, showLp);

                ViewGroup rootDecor = (ViewGroup) act.getWindow().getDecorView();
                FrameLayout.LayoutParams layerLp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                rootDecor.addView(overlayLayer, layerLp);

                overlayLayer.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        clampPositions.run();
                        updateFooterInfo.run();
                    }
                });

                menuPanel.setAlpha(overlayAlpha);
                showBtn.setAlpha(overlayAlpha);
                menuPanel.setVisibility(View.GONE);
                showBtn.setVisibility(View.VISIBLE);

                overlayLayer.post(new Runnable() {
                    @Override
                    public void run() {
                        clampPositions.run();
                        applyScale.run();
                    }
                });
            }
        });
    }
}
