package com.local.geminiassist;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.Toast;

public class SettingsActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        RadioGroup modeGroup = findViewById(R.id.trigger_mode_group);
        Button testButton = findViewById(R.id.btn_test_trigger);
        Button defaultAssistantButton = findViewById(R.id.btn_default_assistant_settings);

        selectCurrentMode(modeGroup, TriggerPrefs.getMode(this));

        modeGroup.setOnCheckedChangeListener((group, checkedId) -> {
            String mode = modeForRadioId(checkedId);
            TriggerPrefs.setMode(this, mode);
            Toast.makeText(this, R.string.saved_default, Toast.LENGTH_SHORT).show();
        });

        testButton.setOnClickListener(v -> {
            Intent triggerIntent = new Intent(this, TriggerActivity.class);
            startActivity(triggerIntent);
        });

        defaultAssistantButton.setOnClickListener(v -> openDefaultAssistantSettings());
    }

    private void selectCurrentMode(RadioGroup group, String mode) {
        if (TriggerPrefs.MODE_POWER_LONG_PRESS.equals(mode)) {
            group.check(R.id.mode_power_long_press);
        } else if (TriggerPrefs.MODE_ASSIST_BUTTON.equals(mode)) {
            group.check(R.id.mode_assist_button);
        } else if (TriggerPrefs.MODE_CORNER_GESTURE.equals(mode)) {
            group.check(R.id.mode_corner_gesture);
        } else if (TriggerPrefs.MODE_PASSIVE_OVERLAY.equals(mode)) {
            group.check(R.id.mode_passive_overlay);
        } else if (TriggerPrefs.MODE_ACTION_ASSIST.equals(mode)) {
            group.check(R.id.mode_action_assist);
        } else {
            group.check(R.id.mode_home_long_press);
        }
    }

    private String modeForRadioId(int checkedId) {
        if (checkedId == R.id.mode_power_long_press) {
            return TriggerPrefs.MODE_POWER_LONG_PRESS;
        }
        if (checkedId == R.id.mode_assist_button) {
            return TriggerPrefs.MODE_ASSIST_BUTTON;
        }
        if (checkedId == R.id.mode_corner_gesture) {
            return TriggerPrefs.MODE_CORNER_GESTURE;
        }
        if (checkedId == R.id.mode_passive_overlay) {
            return TriggerPrefs.MODE_PASSIVE_OVERLAY;
        }
        if (checkedId == R.id.mode_action_assist) {
            return TriggerPrefs.MODE_ACTION_ASSIST;
        }
        return TriggerPrefs.MODE_HOME_LONG_PRESS;
    }

    private void openDefaultAssistantSettings() {
        String[] actions = new String[] {
                Settings.ACTION_VOICE_INPUT_SETTINGS,
                Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
                Settings.ACTION_SETTINGS
        };
        for (String action : actions) {
            try {
                Intent intent = new Intent(action);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                return;
            } catch (Exception ignored) {
                // Try next fallback settings screen.
            }
        }
        Toast.makeText(this, R.string.error_open_settings, Toast.LENGTH_SHORT).show();
    }
}
