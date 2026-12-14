#!/usr/bin/env bash
set -euo pipefail

SDK_DIR="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-/usr/lib/android-sdk}}"
PLATFORM="$SDK_DIR/platforms/android-23"
TOOLS="$SDK_DIR/build-tools/debian"
if [[ ! -x "$TOOLS/aapt" ]]; then
    TOOLS="$(find "$SDK_DIR/build-tools" -mindepth 1 -maxdepth 1 -type d -name '[0-9]*' | sort -V | tail -n 1)"
fi

if [[ ! -f "$PLATFORM/android.jar" || ! -x "$TOOLS/aapt" || ! -x "$TOOLS/zipalign" || ! -x "$TOOLS/apksigner" ]]; then
    echo "Android SDK API 23 and build tools (aapt, zipalign, apksigner) are required." >&2
    exit 1
fi

ROOT="$(cd "$(dirname "$0")" && pwd)"
BUILD="$ROOT/build"
OUTPUT="$ROOT/dist/File-Extention-Pak-SberBox2.apk"
mkdir -p "$BUILD/classes" "$ROOT/dist"
rm -rf "$BUILD/classes"
mkdir -p "$BUILD/classes"

javac --release 8 -classpath "$PLATFORM/android.jar" \
    -d "$BUILD/classes" \
    "$ROOT/src/com/gerasimovanadezda185/fileextentionpak/MainActivity.java"

python3 - "$BUILD/classes" <<'PY'
import pathlib
import sys

for class_file in pathlib.Path(sys.argv[1]).rglob("*.class"):
    data = bytearray(class_file.read_bytes())
    version = int.from_bytes(data[6:8], "big")
    if version == 52:
        data[6:8] = (51).to_bytes(2, "big")
        class_file.write_bytes(data)
    elif version > 51:
        raise SystemExit("Unsupported Java bytecode version: {}".format(version))
PY

if command -v dx >/dev/null 2>&1; then
    dx --dex --output="$BUILD/classes.dex" "$BUILD/classes"
elif [[ -f /usr/share/java/com.android.tools.build.builder-2.2.2.jar ]]; then
    java -cp /usr/share/java/com.android.tools.build.builder-2.2.2.jar:/usr/share/java/guava.jar \
        com.android.dx.command.Main --dex --output="$BUILD/classes.dex" "$BUILD/classes"
else
    echo "A dx executable is required to convert Java bytecode to Android DEX." >&2
    exit 1
fi

"$TOOLS/aapt" package -f -M "$ROOT/AndroidManifest.xml" -S "$ROOT/res" \
    -I "$PLATFORM/android.jar" -F "$BUILD/unsigned.apk"
zip -q -j "$BUILD/unsigned.apk" "$BUILD/classes.dex"
"$TOOLS/zipalign" -f 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"

if [[ ! -f "$BUILD/debug.keystore" ]]; then
    keytool -genkeypair -noprompt -keystore "$BUILD/debug.keystore" \
        -storepass android -keypass android -alias androiddebugkey \
        -dname "CN=Android Debug,O=Android,C=US" -keyalg RSA -keysize 2048 -validity 10000
fi
"$TOOLS/apksigner" sign --ks "$BUILD/debug.keystore" --ks-key-alias androiddebugkey \
    --ks-pass pass:android --key-pass pass:android --out "$OUTPUT" "$BUILD/aligned.apk"
"$TOOLS/apksigner" verify "$OUTPUT"
echo "Built $OUTPUT"
