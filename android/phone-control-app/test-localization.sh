#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
JAVA_HOME=${JAVA_HOME:-/usr/lib/jvm/default-java}
OUT="$ROOT/build/localization-tests"
mkdir -p "$OUT"
JSON_JAR=${JSON_JAR:-"$OUT/json-20240303.jar"}
if [ ! -f "$JSON_JAR" ]; then
 curl -fsSL https://repo1.maven.org/maven2/org/json/json/20240303/json-20240303.jar -o "$JSON_JAR"
fi
EXPECTED=3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed
ACTUAL=$(shasum -a 256 "$JSON_JAR" | awk '{print $1}')
[ "$EXPECTED" = "$ACTUAL" ] || { echo 'JSON dependency checksum mismatch' >&2; exit 1; }
"$JAVA_HOME/bin/javac" --release 17 -cp "$JSON_JAR" -d "$OUT" \
 "$ROOT/test/localization/android/content/Context.java" \
 "$ROOT/test/localization/android/content/res/AssetManager.java" \
 "$ROOT/test/android/content/SharedPreferences.java" \
 "$ROOT/src/com/itamas/AppLocalization.java" \
 "$ROOT/src/com/itamas/DebugRedactor.java" \
 "$ROOT/test/com/itamas/LocalizationTests.java"
"$JAVA_HOME/bin/java" -Dairsim.test.assets="$ROOT/assets" -cp "$OUT:$JSON_JAR" com.itamas.LocalizationTests
