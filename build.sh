#!/usr/bin/env bash
# 天青天气 APK build (no Gradle, no third-party dependencies).
#
# Requirements: JDK 17 recommended (javac 8 target), Android Build-Tools 34
#               (aapt, d8, zipalign, apksigner),
#               Android Platform 29 android.jar, zip, and a local signing keystore.
# Environment:
#   ANDROID_JAR     path to android.jar (API 29)
#   LAMBDA_STUBS    path to core-lambda-stubs.jar
#   KEYSTORE        signing keystore (default keystore/release.jks)
#   KEY_ALIAS       key alias (default release)
#   KEYSTORE_PASS   keystore password (or set in .env)
#   OUT             output path (default build/TianQingWeather-1.0.1.apk)
#   COPY_TO         optionally copy the signed APK here
set -euo pipefail
cd "$(dirname "$0")"

if [ -f .env ]; then
  set -a
  # shellcheck disable=SC1091
  . ./.env
  set +a
fi

ANDROID_JAR="${ANDROID_JAR:-${ANDROID_HOME:-$HOME/Android/Sdk}/platforms/android-29/android.jar}"
KEYSTORE="${KEYSTORE:-keystore/release.jks}"
KEY_ALIAS="${KEY_ALIAS:-release}"
OUT="${OUT:-build/TianQingWeather-1.0.1.apk}"
KEY_PASS="${KEY_PASS:-${KEYSTORE_PASS:-}}"
LAMBDA_STUBS="${LAMBDA_STUBS:-$(dirname "$(command -v d8 2>/dev/null || echo ./d8)")/core-lambda-stubs.jar}"

if [ -z "${KEYSTORE_PASS:-}" ]; then
  echo "error: KEYSTORE_PASS is not set (see README / .env.example)" >&2
  exit 1
fi
if [ ! -f "$ANDROID_JAR" ]; then
  echo "error: android.jar not found: $ANDROID_JAR" >&2
  exit 1
fi
if [ ! -f "$KEYSTORE" ]; then
  echo "error: keystore not found: $KEYSTORE" >&2
  exit 1
fi
for tool in aapt javac d8 zipalign apksigner zip; do
  if ! command -v "$tool" >/dev/null 2>&1; then
    echo "error: '$tool' is not on PATH (add Android build-tools to PATH)" >&2
    exit 1
  fi
done

echo "[1/6] generating R.java"
rm -rf build
mkdir -p build/gen build/classes build/dex build/package "$(dirname "$OUT")"
aapt package -f -m -J build/gen \
  -M app/AndroidManifest.xml \
  -S app/res \
  -I "$ANDROID_JAR"

echo "[2/6] compiling Java"
mapfile -t SOURCES < <(find app/src build/gen -name '*.java' | sort)
javac -source 8 -target 8 -encoding UTF-8 -Xlint:-options \
  -bootclasspath "$ANDROID_JAR" -classpath "$ANDROID_JAR:$LAMBDA_STUBS" \
  -d build/classes "${SOURCES[@]}"

echo "[3/6] dexing"
mapfile -t CLASSES < <(find build/classes -name '*.class' | sort)
d8 -JXmx1G --release --min-api 26 --lib "$ANDROID_JAR" \
  --output build/dex "${CLASSES[@]}"

echo "[4/6] packaging"
aapt package -f -M app/AndroidManifest.xml \
  -S app/res -I "$ANDROID_JAR" -F build/package/app.unsigned.apk
cp build/dex/classes.dex build/package/classes.dex
(cd build/package && zip -q -u app.unsigned.apk classes.dex)

echo "[5/6] aligning and signing"
zipalign -f -p 4 build/package/app.unsigned.apk build/package/app.aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KEYSTORE_PASS" --key-pass "pass:$KEY_PASS" \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out "$OUT" build/package/app.aligned.apk
apksigner verify --verbose "$OUT" >/dev/null
OUT_DIR="$(dirname "$OUT")"
OUT_NAME="$(basename "$OUT")"
(cd "$OUT_DIR" && sha256sum "$OUT_NAME" > "$OUT_NAME.sha256")

echo "[6/6] done"
if [ -n "${COPY_TO:-}" ]; then
  mkdir -p "$(dirname "$COPY_TO")"
  cp "$OUT" "$COPY_TO"
  COPY_NAME="$(basename "$COPY_TO")"
  (cd "$(dirname "$COPY_TO")" && sha256sum "$COPY_NAME" > "$COPY_NAME.sha256")
  ls -lh "$OUT" "$COPY_TO" "$COPY_TO.sha256"
else
  ls -lh "$OUT" "$OUT.sha256"
fi
echo "OK: $OUT"
