#!/bin/bash
# Tests the logic, then builds CarHome.apk with the Android command-line tools (no Gradle).
# Signed with Speed Limit's key: the same key must sign every version, or updates stop installing.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
export JAVA_HOME="${JAVA_HOME:-$HOME/Android-tools/jdk-17.0.20.1+1/Contents/Home}"
SDK="$HOME/Android-tools/sdk"
TOOLS="$SDK/build-tools/34.0.0"
JAR="$SDK/platforms/android-29/android.jar"
KEYS="$ROOT/../speed-limit"
OUT="$ROOT/build"
read -r CODE NAME < "$ROOT/VERSION"

rm -rf "$OUT" && mkdir -p "$OUT/classes" "$OUT/test" "$OUT/gen" "$OUT/dex"
SRC="$ROOT/src/com/shalaboka/carhome"
"$JAVA_HOME/bin/javac" -d "$OUT/test" "$SRC/Speed.java" "$SRC/Shortcuts.java" "$SRC/Drive.java" "$SRC/Sun.java" "$SRC/Turn.java" "$SRC/Emirates.java" "$ROOT/test/LogicTest.java"
"$JAVA_HOME/bin/java" -cp "$OUT/test" com.shalaboka.carhome.LogicTest "$ROOT/assets/emirates.txt"

"$TOOLS/aapt2" compile --dir "$ROOT/res" -o "$OUT/res.zip"
"$TOOLS/aapt2" link -o "$OUT/base.apk" -I "$JAR" --manifest "$ROOT/AndroidManifest.xml" -R "$OUT/res.zip" -A "$ROOT/assets" \
    --auto-add-overlay --java "$OUT/gen" --min-sdk-version 26 --target-sdk-version 29 \
    --version-code "$CODE" --version-name "$NAME"
"$JAVA_HOME/bin/javac" -source 8 -target 8 -Xlint:-options -bootclasspath "$JAR" \
    -classpath "$TOOLS/core-lambda-stubs.jar" -d "$OUT/classes" $(find "$ROOT/src" "$OUT/gen" -name '*.java')
"$TOOLS/d8" --release --min-api 26 --lib "$JAR" --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
(cd "$OUT/dex" && zip -q -j "$OUT/base.apk" classes.dex)
"$TOOLS/zipalign" -f -p 4 "$OUT/base.apk" "$OUT/aligned.apk"
"$TOOLS/apksigner" sign --ks "$KEYS/helper.keystore" --ks-key-alias helper \
    --ks-pass "file:$KEYS/.keystore-pass" --out "$ROOT/CarHome.apk" "$OUT/aligned.apk"
"$TOOLS/apksigner" verify "$ROOT/CarHome.apk"
echo "Built $ROOT/CarHome.apk ($NAME)"
