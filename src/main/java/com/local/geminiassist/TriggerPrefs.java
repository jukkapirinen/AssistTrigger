package com.local.geminiassist;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

public final class TriggerPrefs {

    public static final String PREFS_NAME = "assist_trigger_prefs";
    public static final String KEY_TRIGGER_MODE = "trigger_mode";

    public static final String MODE_HOME_LONG_PRESS = "home_long_press";
    public static final String MODE_POWER_LONG_PRESS = "power_long_press";
    public static final String MODE_ASSIST_BUTTON = "assist_button";
    public static final String MODE_CORNER_GESTURE = "corner_gesture";
    public static final String MODE_PASSIVE_OVERLAY = "passive_overlay";
    public static final String MODE_ACTION_ASSIST = "action_assist";

    private static final String INVOCATION_TYPE_KEY = "invocation_type";
    private static final int INVOCATION_TYPE_GESTURE = 1;
    private static final int INVOCATION_TYPE_HOME_BUTTON_LONG_PRESS = 5;
    private static final int INVOCATION_TYPE_POWER_BUTTON_LONG_PRESS = 6;
    private static final int INVOCATION_TYPE_ASSIST_BUTTON = 7;

    private TriggerPrefs() {
    }

    public static String getMode(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_TRIGGER_MODE, MODE_HOME_LONG_PRESS);
    }

    public static void setMode(Context context, String mode) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_TRIGGER_MODE, mode).apply();
    }

    public static Bundle buildAssistArgs(String mode) {
        Bundle args = new Bundle();
        if (MODE_HOME_LONG_PRESS.equals(mode)) {
            args.putInt(INVOCATION_TYPE_KEY, INVOCATION_TYPE_HOME_BUTTON_LONG_PRESS);
            args.putBoolean(Intent.EXTRA_ASSIST_INPUT_HINT_KEYBOARD, false);
        } else if (MODE_POWER_LONG_PRESS.equals(mode)) {
            args.putInt(INVOCATION_TYPE_KEY, INVOCATION_TYPE_POWER_BUTTON_LONG_PRESS);
            args.putBoolean(Intent.EXTRA_ASSIST_INPUT_HINT_KEYBOARD, false);
        } else if (MODE_ASSIST_BUTTON.equals(mode)) {
            args.putInt(INVOCATION_TYPE_KEY, INVOCATION_TYPE_ASSIST_BUTTON);
            args.putBoolean(Intent.EXTRA_ASSIST_INPUT_HINT_KEYBOARD, false);
        } else if (MODE_CORNER_GESTURE.equals(mode)) {
            args.putInt(INVOCATION_TYPE_KEY, INVOCATION_TYPE_GESTURE);
            args.putBoolean(Intent.EXTRA_ASSIST_INPUT_HINT_KEYBOARD, false);
        }
        return args;
    }
}
