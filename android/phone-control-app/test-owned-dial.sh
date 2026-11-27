#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
BASE="$ROOT/build/jvm-test"
OUT="$BASE/owned-dial"
TASK_JAVA_HOME=${JAVA_HOME:-/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home}
SDK=${ANDROID_SDK_ROOT:-/opt/homebrew/share/android-commandlinetools}
ANDROID_JAR="$SDK/platforms/android-35/android.jar"
BUILT="$ROOT/../../android-standalone/build/android/classes"
JSON_JAR="$ROOT/build/dependencies/json-20240303.jar"
mkdir -p "$OUT" "$ROOT/build/dependencies"
if [ ! -f "$JSON_JAR" ]; then
  curl -fsSL https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar -o "$JSON_JAR"
fi
test "$(shasum -a 256 "$JSON_JAR" | awk '{print $1}')" = 3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed
"$TASK_JAVA_HOME/bin/javac" --release 17 -cp "$JSON_JAR:$BUILT:$BASE:$ANDROID_JAR" -d "$OUT" \
  "$ROOT"/test/owned-dial/com/itamas/*.java \
  "$ROOT"/test/pcm/com/itamas/VoWLANPairingStore.java \
  "$ROOT"/test/gateway-lifecycle/com/itamas/RuntimeMode.java \
  "$ROOT"/src/com/itamas/VoWLANControlGateway.java \
  "$ROOT"/test/com/itamas/OwnedDialGatewayTests.java
"$TASK_JAVA_HOME/bin/java" -cp "$OUT:$JSON_JAR:$BASE:$BUILT:$ANDROID_JAR" com.itamas.OwnedDialGatewayTests
"$TASK_JAVA_HOME/bin/javac" --release 17 -cp "$JSON_JAR:$BASE:$ANDROID_JAR" -d "$OUT" \
  "$ROOT"/src/com/itamas/AppReleaseClient.java \
  "$ROOT"/test/com/itamas/AppReleaseClientTests.java
"$TASK_JAVA_HOME/bin/java" -cp "$OUT:$JSON_JAR:$BASE:$ANDROID_JAR" com.itamas.AppReleaseClientTests

"$TASK_JAVA_HOME/bin/javac" --release 17 -cp "$OUT:$JSON_JAR:$BUILT:$BASE:$ANDROID_JAR" -d "$OUT" \
  "$ROOT"/test/watch-direct/com/itamas/StandaloneCloudMediaManager.java \
  "$ROOT"/src/com/itamas/WatchMediaGrant.java \
  "$ROOT"/src/com/itamas/WatchMediaSessions.java \
  "$ROOT"/src/com/itamas/WatchDirectGateway.java \
  "$ROOT"/test/com/itamas/WatchDirectGatewayTests.java
"$TASK_JAVA_HOME/bin/java" -cp "$OUT:$JSON_JAR:$BASE:$BUILT:$ANDROID_JAR" com.itamas.WatchDirectGatewayTests "$ROOT/../../docs/protocols/watch-direct-v2-vectors.json"
