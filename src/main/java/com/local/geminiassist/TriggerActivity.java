package com.local.geminiassist;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

public class TriggerActivity extends Activity {

    private static final long FALLBACK_DELAY_MS = 250L;
    private static final long FINISH_DELAY_MS = 150L;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean assistLaunched = false;
    private String triggerMode = TriggerPrefs.MODE_HOME_LONG_PRESS;

    private final Runnable fallbackRunnable = this::runFallbackAndFinish;
    private final Runnable finishRunnable = this::finishSilently;

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(0, 0);
        triggerMode = TriggerPrefs.getMode(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!assistLaunched) {
            if (TriggerPrefs.MODE_ACTION_ASSIST.equals(triggerMode)) {
                launchActionAssist();
                finishSilently();
                return;
            }
            if (tryShowAssist()) {
                scheduleFinish();
            } else {
                mainHandler.removeCallbacks(fallbackRunnable);
                mainHandler.postDelayed(fallbackRunnable, FALLBACK_DELAY_MS);
            }
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && !assistLaunched && !TriggerPrefs.MODE_ACTION_ASSIST.equals(triggerMode)) {
            if (tryShowAssist()) {
                mainHandler.removeCallbacks(fallbackRunnable);
                scheduleFinish();
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (assistLaunched) {
            finishSilently();
        }
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacks(fallbackRunnable);
        mainHandler.removeCallbacks(finishRunnable);
        super.onDestroy();
    }

    private boolean tryShowAssist() {
        try {
            Bundle args = TriggerPrefs.buildAssistArgs(triggerMode);
            if (showAssist(args)) {
                assistLaunched = true;
                return true;
            }
        } catch (Exception ignored) {
            // Retry on focus or fall back to ACTION_ASSIST.
        }
        return false;
    }

    private void runFallbackAndFinish() {
        if (assistLaunched || isFinishing() || isDestroyed()) {
            return;
        }
        if (tryShowAssist()) {
            scheduleFinish();
            return;
        }
        launchActionAssist();
        finishSilently();
    }

    private void launchActionAssist() {
        try {
            Intent assistIntent = new Intent(Intent.ACTION_ASSIST);
            assistIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(assistIntent);
            assistLaunched = true;
        } catch (Exception ignored) {
            // Ignore if no assist activity is available.
        }
    }

    private void scheduleFinish() {
        mainHandler.removeCallbacks(finishRunnable);
        mainHandler.postDelayed(finishRunnable, FINISH_DELAY_MS);
    }

    @SuppressWarnings("deprecation")
    private void finishSilently() {
        if (!isFinishing()) {
            finish();
            overridePendingTransition(0, 0);
        }
    }
}
