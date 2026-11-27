#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
BASE="$ROOT/build/jvm-test"
OUT="$BASE/audio-policy"
TASK_JAVA_HOME=${JAVA_HOME:-/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home}
SDK=${ANDROID_SDK_ROOT:-/opt/homebrew/share/android-commandlinetools}
ANDROID_JAR="$SDK/platforms/android-35/android.jar"
mkdir -p "$OUT"
"$TASK_JAVA_HOME/bin/javac" --release 17 -cp "$BASE:$ANDROID_JAR" -d "$OUT" \
  "$ROOT"/test/android/telecom/Call.java \
  "$ROOT"/test/com/itamas/AppConfig.java \
  "$ROOT"/test/audio-policy/android/os/Handler.java \
  "$ROOT"/test/audio-policy/android/telecom/InCallService.java \
  "$ROOT"/test/audio-policy/com/itamas/*.java \
  "$ROOT"/test/audio-policy/com/itamas/voble/VoBLEGatewayService.java \
  "$ROOT"/src/com/itamas/TelecomStateMapper.java \
  "$ROOT"/src/com/itamas/LocalOutputMuteController.java \
  "$ROOT"/src/com/itamas/LocalCallAudioController.java \
  "$ROOT"/src/com/itamas/RemoteOutputTail.java \
  "$ROOT"/src/com/itamas/RemoteAudioSessionRegistry.java \
  "$ROOT"/src/com/itamas/voble/VoBLEMediaSession.java \
  "$ROOT"/src/com/itamas/iTamasInCallService.java \
  "$ROOT"/test/com/itamas/RemoteCallMuteLifecycleTests.java
"$TASK_JAVA_HOME/bin/java" -cp "$OUT:$BASE:$ANDROID_JAR" com.itamas.RemoteCallMuteLifecycleTests

"$TASK_JAVA_HOME/bin/javac" --release 17 -cp "$OUT" -d "$OUT" "$ROOT"/test/com/itamas/RemoteOutputTailTests.java
"$TASK_JAVA_HOME/bin/java" -cp "$OUT" com.itamas.RemoteOutputTailTests
