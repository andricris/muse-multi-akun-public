#!/bin/bash
# Build APK manual tanpa Gradle (daemon Gradle OOM di VM ini).
# aapt2 -> javac -> d8 -> zipalign -> apksigner
set -euo pipefail
cd "$(dirname "$0")"

SDK="$HOME/workspace/tools/android-sdk"
BT="$SDK/build-tools/35.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
OUT="build-manual"
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "== aapt2 compile =="
"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/res.zip"

echo "== aapt2 link =="
"$BT/aapt2" link -I "$ANDROID_JAR" \
  --manifest app/src/main/AndroidManifest.xml \
  --java "$OUT/gen" \
  -o "$OUT/unsigned.apk" \
  "$OUT/res.zip"

echo "== javac =="
find app/src/main/java "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 \
  -cp "$ANDROID_JAR" -d "$OUT/classes" @"$OUT/sources.txt"

echo "== d8 =="
(cd "$OUT/classes" && jar cf ../classes.jar .)
"$BT/d8" --lib "$ANDROID_JAR" --min-api 28 --output "$OUT/dex" "$OUT/classes.jar"

echo "== package =="
cp "$OUT/unsigned.apk" "$OUT/with-dex.apk"
(cd "$OUT/dex" && zip -q ../with-dex.apk classes.dex)
"$BT/zipalign" -f 4 "$OUT/with-dex.apk" "$OUT/aligned.apk"

echo "== sign =="
# shellcheck disable=SC1091
source <(sed 's/=/="/;s/$/"/' keystore.properties)
"$BT/apksigner" sign \
  --ks "$storeFile" --ks-key-alias "$keyAlias" \
  --ks-pass "pass:$storePassword" --key-pass "pass:$keyPassword" \
  --out "$OUT/MuseMultiAkun.apk" "$OUT/aligned.apk"

"$BT/apksigner" verify --verbose "$OUT/MuseMultiAkun.apk" | head -5
ls -lh "$OUT/MuseMultiAkun.apk"
