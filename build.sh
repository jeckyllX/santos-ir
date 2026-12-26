#!/usr/bin/env bash
set -euo pipefail

SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [ -z "$SDK" ]; then
  echo "Error: Set ANDROID_SDK_ROOT or ANDROID_HOME to your Android SDK path." >&2
  exit 1
fi

BT="$SDK/build-tools/30.0.3"
AJAR="$SDK/platforms/android-27/android.jar"
OUT="build"
rm -rf "$OUT"
mkdir -p "$OUT/compiled" "$OUT/gen" "$OUT/classes" "$OUT/dex"

"$BT/aapt2" compile --dir res -o "$OUT/compiled/res.zip"
"$BT/aapt2" link -o "$OUT/unaligned.apk" \
  -I "$AJAR" \
  --manifest AndroidManifest.xml \
  --java "$OUT/gen" \
  -A assets \
  -0 zip \
  "$OUT/compiled/res.zip" \
  --auto-add-overlay

javac --release 8 -cp "$AJAR" -d "$OUT/classes" \
  "$OUT/gen/com/santos/irremote/R.java" \
  src/com/santos/irremote/*.java

"$BT/d8" --lib "$AJAR" --output "$OUT/dex" "$OUT"/classes/com/santos/irremote/*.class
cp "$OUT/unaligned.apk" "$OUT/withdex.apk"
(cd "$OUT/dex" && zip -q "../withdex.apk" classes.dex)
"$BT/zipalign" -f -p 4 "$OUT/withdex.apk" "$OUT/aligned.apk"

KS="debug.jks"
if [ ! -f "$KS" ]; then
  keytool -genkeypair -v -keystore "$KS" -storepass android -alias santos \
    -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=SantosIR,O=Local,C=US" >/dev/null 2>&1
fi

"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
  --out "$OUT/santos-ir-remote.apk" "$OUT/aligned.apk"

echo "Built $OUT/santos-ir-remote.apk"
