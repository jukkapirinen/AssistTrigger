#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$PROJECT_DIR"

# ---------------------------------------------------------------------------
# 1. Resolve JDK (JDK 11+ required for Android build-tools 34 / d8 / apksigner)
# ---------------------------------------------------------------------------
java_major_version() {
    local java_bin="$1"
    "$java_bin" -version 2>&1 | awk -F'"' '/version/ {
        split($2, v, ".");
        if (v[1] == "1") print v[2]; else print v[1];
        exit
    }'
}

RESOLVED_JAVA_HOME=""
if [[ -n "${JAVA_HOME:-}" && -x "${JAVA_HOME}/bin/javac" ]]; then
    if [[ "$(java_major_version "${JAVA_HOME}/bin/java")" -ge 11 ]]; then
        RESOLVED_JAVA_HOME="$JAVA_HOME"
    fi
fi

if [[ -z "$RESOLVED_JAVA_HOME" && -x "$PROJECT_DIR/.toolchain/jdk/bin/javac" ]]; then
    RESOLVED_JAVA_HOME="$PROJECT_DIR/.toolchain/jdk"
fi

if [[ -z "$RESOLVED_JAVA_HOME" ]] && command -v javac >/dev/null 2>&1; then
    if [[ "$(java_major_version "$(command -v java)")" -ge 11 ]]; then
        RESOLVED_JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")"
    fi
fi

if [[ -z "$RESOLVED_JAVA_HOME" ]]; then
    echo "Error: JDK 11+ not found. Set JAVA_HOME to JDK 11+ or install into .toolchain/jdk." >&2
    exit 1
fi

export JAVA_HOME="$RESOLVED_JAVA_HOME"
export PATH="$JAVA_HOME/bin:$PATH"

# ---------------------------------------------------------------------------
# 2. Resolve ANDROID_HOME, android-34 platform, and build-tools
# ---------------------------------------------------------------------------
SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$SDK_DIR" || ! -f "$SDK_DIR/platforms/android-34/android.jar" ]]; then
    if [[ -f "$PROJECT_DIR/.toolchain/android-sdk/platforms/android-34/android.jar" ]]; then
        SDK_DIR="$PROJECT_DIR/.toolchain/android-sdk"
    fi
fi

if [[ -z "$SDK_DIR" || ! -f "$SDK_DIR/platforms/android-34/android.jar" ]]; then
    echo "Error: Android SDK with platforms/android-34 not found. Set ANDROID_HOME." >&2
    exit 1
fi

export ANDROID_HOME="$SDK_DIR"
ANDROID_JAR="$ANDROID_HOME/platforms/android-34/android.jar"

if [[ -d "$ANDROID_HOME/build-tools/34.0.0" ]]; then
    BUILD_TOOLS="$ANDROID_HOME/build-tools/34.0.0"
else
    BUILD_TOOLS="$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
fi

if [[ -z "$BUILD_TOOLS" || ! -x "$BUILD_TOOLS/aapt2" ]]; then
    echo "Error: Android build-tools not found under $ANDROID_HOME/build-tools." >&2
    exit 1
fi

AAPT2="$BUILD_TOOLS/aapt2"
D8="$BUILD_TOOLS/d8"
ZIPALIGN="$BUILD_TOOLS/zipalign"
APKSIGNER="$BUILD_TOOLS/apksigner"

# ---------------------------------------------------------------------------
# 3. Prepare build directories
# ---------------------------------------------------------------------------
BUILD_DIR="$PROJECT_DIR/build"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/res" "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex" "$BUILD_DIR/apk"

echo "Using JAVA_HOME:    $JAVA_HOME"
echo "Using ANDROID_HOME: $ANDROID_HOME"
echo "Using build-tools:  $BUILD_TOOLS"

# ---------------------------------------------------------------------------
# 4. Compile & link resources with aapt2
# ---------------------------------------------------------------------------
"$AAPT2" compile \
    --dir "$PROJECT_DIR/src/main/res" \
    -o "$BUILD_DIR/res/resources.zip"

"$AAPT2" link \
    -I "$ANDROID_JAR" \
    --manifest "$PROJECT_DIR/src/main/AndroidManifest.xml" \
    --min-sdk-version 26 \
    --target-sdk-version 34 \
    --version-code 8 \
    --version-name 1.7 \
    --java "$BUILD_DIR/gen" \
    -o "$BUILD_DIR/apk/unsigned-unaligned.apk" \
    "$BUILD_DIR/res/resources.zip"

# ---------------------------------------------------------------------------
# 5. Compile Java sources -> .class -> classes.dex
# ---------------------------------------------------------------------------
JAVA_SOURCES=()
while IFS= read -r -d '' src_file; do
    JAVA_SOURCES+=("$src_file")
done < <(find "$PROJECT_DIR/src/main/java" "$BUILD_DIR/gen" -name '*.java' -print0)

javac \
    -source 8 \
    -target 8 \
    -Xlint:all,-options \
    -Werror \
    -classpath "$ANDROID_JAR" \
    -d "$BUILD_DIR/classes" \
    "${JAVA_SOURCES[@]}"

CLASS_FILES=()
while IFS= read -r -d '' cls_file; do
    CLASS_FILES+=("$cls_file")
done < <(find "$BUILD_DIR/classes" -name '*.class' -print0)

"$D8" \
    --release \
    --min-api 26 \
    --lib "$ANDROID_JAR" \
    --output "$BUILD_DIR/dex" \
    "${CLASS_FILES[@]}"

# ---------------------------------------------------------------------------
# 6. Package classes.dex into APK and zipalign
# ---------------------------------------------------------------------------
python3 - "$BUILD_DIR/apk/unsigned-unaligned.apk" "$BUILD_DIR/dex/classes.dex" <<'PY'
import sys, zipfile
apk_path, dex_path = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk_path, "a", compression=zipfile.ZIP_DEFLATED) as zf:
    zf.write(dex_path, "classes.dex")
PY

"$ZIPALIGN" -f -p 4 \
    "$BUILD_DIR/apk/unsigned-unaligned.apk" \
    "$BUILD_DIR/apk/unsigned-aligned.apk"

# ---------------------------------------------------------------------------
# 7. Sign APK with apksigner
# ---------------------------------------------------------------------------
KEYSTORE_PATH="${KEYSTORE_PATH:-$PROJECT_DIR/keystore/geminiassist.jks}"
KEY_ALIAS="${KEY_ALIAS:-geminiassist}"
KEYSTORE_PASS="${KEYSTORE_PASS:-geminiassist}"
KEY_PASS="${KEY_PASS:-geminiassist}"

if [[ ! -f "$KEYSTORE_PATH" ]]; then
    mkdir -p "$(dirname "$KEYSTORE_PATH")"
    keytool -genkeypair \
        -keystore "$KEYSTORE_PATH" \
        -storetype PKCS12 \
        -storepass "$KEYSTORE_PASS" \
        -keypass "$KEY_PASS" \
        -alias "$KEY_ALIAS" \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -dname "CN=GeminiAssist, OU=Local, O=Local, L=Local, ST=Local, C=US" \
        >/dev/null 2>&1
fi

OUTPUT_APK="$PROJECT_DIR/AssistTrigger.apk"

"$APKSIGNER" sign \
    --ks "$KEYSTORE_PATH" \
    --ks-key-alias "$KEY_ALIAS" \
    --ks-pass "pass:$KEYSTORE_PASS" \
    --key-pass "pass:$KEY_PASS" \
    --v4-signing-enabled false \
    --out "$OUTPUT_APK" \
    "$BUILD_DIR/apk/unsigned-aligned.apk"

# ---------------------------------------------------------------------------
# 8. Verify APK signature
# ---------------------------------------------------------------------------
"$APKSIGNER" verify --print-certs "$OUTPUT_APK"

echo "Build succeeded: $OUTPUT_APK ($(stat -c%s "$OUTPUT_APK") bytes)"
