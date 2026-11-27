#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
OUT="$ROOT/build/pure-local-tests"
BASE="$ROOT/build/jvm-test"
BUILT="$ROOT/../../android-standalone/build/android/classes"
TASK_JAVA_HOME=${JAVA_HOME:-/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home}
SDK=${ANDROID_SDK_ROOT:-/opt/homebrew/share/android-commandlinetools}
ANDROID_JAR="$SDK/platforms/android-35/android.jar"
JSON_JAR="$ROOT/build/dependencies/json-20240303.jar"
# The standalone suite builds the real application and JVM Android fixtures first.
test -f "$BUILT/com/itamas/BridgeApplication.class"
test -f "$BASE/android/content/Context.class"
sh "$ROOT/test-pure-local.sh"
CP="$JSON_JAR:$ANDROID_JAR:$OUT:$BUILT"
"$TASK_JAVA_HOME/bin/javac" --release 17 -cp "$CP" -d "$OUT" \
  "$ROOT/src/com/itamas/FeedbackUploader.java" \
  "$ROOT/src/com/itamas/NotificationForwarder.java" \
  "$ROOT/test/com/itamas/PureLocalUploadEgressTests.java"
"$TASK_JAVA_HOME/bin/java" -ea -cp "$CP" com.itamas.PureLocalUploadEgressTests
CP="$OUT:$JSON_JAR:$BASE:$BUILT:$ANDROID_JAR"
"$TASK_JAVA_HOME/bin/javac" --release 17 -cp "$CP" -d "$OUT" \
  "$ROOT/test/android/content/SharedPreferences.java" \
  "$ROOT/src/com/itamas/StandaloneAgentStore.java" \
  "$ROOT/src/com/itamas/StandaloneSMSStore.java" \
  "$ROOT/src/com/itamas/SMSRecentDeliveryIDs.java" \
  "$ROOT/test/com/itamas/PureLocalSMSStoreTests.java" \
  "$ROOT/test/com/itamas/RegistrationE2EKeyTests.java"
"$TASK_JAVA_HOME/bin/java" -ea -cp "$CP" com.itamas.PureLocalSMSStoreTests
"$TASK_JAVA_HOME/bin/java" -ea -cp "$CP" com.itamas.RegistrationE2EKeyTests
