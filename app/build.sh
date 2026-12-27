#!/bin/bash
# Compila el APK sin Gradle: aapt2 + javac + d8 + zipalign + apksigner.
# Requisitos: JDK 17 y Android SDK (platform android-34, build-tools 34).
# Variables opcionales: JAVA_HOME, ANDROID_HOME (o ANDROID_SDK_ROOT).
# Si no están, se buscan en ~/workspace/tools (entorno Muse) y rutas comunes.
set -euo pipefail
APP_DIR="$(cd "$(dirname "$0")" && pwd)"
TOOLS="$HOME/workspace/tools"

if [ -z "${JAVA_HOME:-}" ]; then
  if [ -d "$TOOLS/jdk17" ]; then JAVA_HOME="$TOOLS/jdk17";
  elif command -v java >/dev/null 2>&1; then
    JAVA_HOME="$(dirname "$(dirname "$(command -v java)")")"
  else echo "Falta JDK 17: instala uno y define JAVA_HOME." >&2; exit 1; fi
fi
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$SDK" ]; then
  for cand in "$TOOLS/android-sdk" "$HOME/Android/Sdk" \
              "$HOME/Library/Android/sdk" "/opt/android-sdk"; do
    if [ -d "$cand" ]; then SDK="$cand"; break; fi
  done
fi
if [ -z "$SDK" ] || [ ! -d "$SDK" ]; then
  echo "Falta Android SDK: define ANDROID_HOME (platform android-34 + build-tools 34)." >&2
  exit 1
fi
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
BT="$SDK/build-tools/34.0.0"
[ -f "$ANDROID_JAR" ] || { echo "No existe $ANDROID_JAR" >&2; exit 1; }
[ -x "$BT/aapt2" ] || { echo "No existe $BT/aapt2" >&2; exit 1; }

# Fondos genéricos si faltan (binarios; ver tools/generate-assets.py).
if [ ! -f "$APP_DIR/res/drawable-nodpi/fondo.jpg" ]; then
  python3 "$APP_DIR/../tools/generate-assets.py"
fi

BUILD="$APP_DIR/build"
mkdir -p "$BUILD/classes" "$BUILD/dex" "$BUILD/res" "$BUILD/gen"
rm -f "$BUILD"/*.apk "$BUILD/dex/classes.dex" "$BUILD/res"/*.flat
rm -rf "$BUILD/gen"/* "$BUILD/classes"/*

"$BT/aapt2" compile --dir "$APP_DIR/res" -o "$BUILD/res"
"$BT/aapt2" link -o "$BUILD/unsigned.apk" -I "$ANDROID_JAR" \
  --manifest "$APP_DIR/AndroidManifest.xml" \
  --java "$BUILD/gen" \
  -A "$APP_DIR/assets" \
  "$BUILD"/res/*.flat

"$JAVA_HOME/bin/javac" -encoding UTF-8 -source 8 -target 8 \
  -bootclasspath "$ANDROID_JAR" \
  -d "$BUILD/classes" \
  "$BUILD/gen/com/muse/dotdashboard/R.java" \
  "$APP_DIR/src/com/muse/dotdashboard/MainActivity.java"

"$BT/d8" --min-api 14 --lib "$ANDROID_JAR" --output "$BUILD/dex" \
  $(find "$BUILD/classes" -name '*.class')

python3 - "$BUILD/unsigned.apk" "$BUILD/dex/classes.dex" <<'PY'
import sys, zipfile
apk, dex = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk, 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(dex, 'classes.dex')
PY

"$BT/zipalign" -f 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"

if [ ! -f "$BUILD/debug.keystore" ]; then
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$BUILD/debug.keystore" \
    -storepass android -keypass android -alias androiddebugkey \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=The Dot Dashboard,C=US" >/dev/null 2>&1
fi

"$BT/apksigner" sign --ks "$BUILD/debug.keystore" \
  --ks-pass pass:android --key-pass pass:android \
  --out "$APP_DIR/the-dot-dashboard.apk" "$BUILD/aligned.apk"

echo "APK: $APP_DIR/the-dot-dashboard.apk"
ls -lh "$APP_DIR/the-dot-dashboard.apk"
