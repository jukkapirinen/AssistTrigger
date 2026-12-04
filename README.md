# AssistTrigger

Lightweight Android helper app (`com.local.geminiassist`) designed for Android head units (such as DUDU7) and phones where `android.intent.action.VOICE_COMMAND` (steering-wheel / home-screen voice button) fails to launch the default digital assistant directly.

## Features (v1.7)

- **AssistTrigger (`TriggerActivity`)**: Single launcher icon and `android.intent.action.VOICE_COMMAND` handler — immediately launches your default digital assistant using the saved trigger behavior, with no UI or prompts. Map this to your SWC button (either via DUDU's stock Voice action or via "Launch App → AssistTrigger").
- **AssistTrigger Settings (`SettingsActivity`)**: Accessible by **long-pressing the AssistTrigger icon → Settings** (static app shortcut) or via **Android Settings → Apps → AssistTrigger → Additional settings in the app** (`APPLICATION_PREFERENCES`), where you can:
  - Choose the **Trigger Behavior** (saved in `SharedPreferences`):
    - Home Long-Press (`invocation_type = 5`, default — starts voice listening)
    - Power Long-Press (`invocation_type = 6`)
    - Physical Assist Button (`invocation_type = 7`)
    - Corner Swipe Gesture (`invocation_type = 1`)
    - Default Overlay (no `invocation_type`)
    - Direct `ACTION_ASSIST` Intent
  - Tap **Test Trigger** to test the selected mode immediately.
  - Tap **Default Digital Assistant Settings** to open Android's assistant picker (`Settings.ACTION_VOICE_INPUT_SETTINGS`, falling back to `Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS`).
- **Zero permissions**: No `AccessibilityService` or sensitive permissions, so it sideloads cleanly without triggering Google Play Protect's Enhanced Fraud Protection.

## Screenshots

### Assistant Overlay (DUDU7)
![Gemini overlay triggered on DUDU7](docs/screenshots/gemini-overlay.png)

### AssistTrigger Settings
![AssistTrigger Settings screen](docs/screenshots/settings.png)

## Building

```bash
./build.sh
```

Produces a signed `AssistTrigger.apk` in the project root.

## GitHub Actions & Releases

`.github/workflows/release.yml` automatically builds `AssistTrigger.apk` on every push to `main` and publishes a GitHub Release with the APK attached whenever a `v*` tag is pushed:

```bash
git tag v1.7
git push origin v1.7
```

To sign CI releases with your local keystore (so future releases upgrade in place without uninstalling), add a repository secret named `KEYSTORE_BASE64` containing the output of:

```bash
base64 -w 0 keystore/geminiassist.jks
```
