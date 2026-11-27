#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
node "$ROOT/test/check-egress-startup.cjs"
OUT="$ROOT/build/pure-local-tests"
TASK_JAVA_HOME=${JAVA_HOME:-/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home}
CRYPTO=$(sh "$ROOT/crypto-dependency.sh")
JSON_JAR="$ROOT/build/dependencies/json-20240303.jar"
if [ ! -f "$JSON_JAR" ]; then
  mkdir -p "$ROOT/build/dependencies"
  curl -fsSL https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar -o "$JSON_JAR"
fi
test "$(shasum -a 256 "$JSON_JAR" | awk '{print $1}')" = 3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed
mkdir -p "$OUT"
"$TASK_JAVA_HOME/bin/javac" --release 17 -cp "$CRYPTO:$JSON_JAR" -d "$OUT" \
  "$ROOT/src/com/itamas/StandaloneRelayClient.java" \
  "$ROOT/src/com/itamas/RelayHTTPException.java" \
  "$ROOT/src/com/itamas/RelayCommandRetryState.java" \
  "$ROOT/src/com/itamas/WebSocketPeerClose.java" \
  "$ROOT/test/com/itamas/StandaloneRelayEgressTests.java" \
  "$ROOT/src/com/itamas/PureLocalModePolicy.java" \
  "$ROOT/src/com/itamas/PureLocalModeProof.java" \
  "$ROOT/src/com/itamas/PureLocalModeWire.java" \
  "$ROOT/test/com/itamas/PureLocalModeWireTests.java" \
  "$ROOT/src/com/itamas/RelayEgressGate.java" \
  "$ROOT/src/com/itamas/RelayEventQueue.java" \
  "$ROOT/test/com/itamas/RelayEventQueueTests.java" \
  "$ROOT/src/com/itamas/PureLocalModeStore.java" \
  "$ROOT/src/com/itamas/PureLocalModeCoordinator.java" \
  "$ROOT/test/com/itamas/PureLocalModeCoordinatorTests.java" \
  "$ROOT/test/com/itamas/PureLocalModeStoreTests.java" \
  "$ROOT/test/com/itamas/RelayEgressGateTests.java" \
  "$ROOT/test/com/itamas/PureLocalModePolicyTests.java"
"$TASK_JAVA_HOME/bin/java" -ea -cp "$OUT:$CRYPTO" com.itamas.PureLocalModePolicyTests
"$TASK_JAVA_HOME/bin/java" -ea -cp "$OUT:$CRYPTO" com.itamas.RelayEgressGateTests
"$TASK_JAVA_HOME/bin/java" -ea -cp "$OUT:$CRYPTO" com.itamas.RelayEventQueueTests
"$TASK_JAVA_HOME/bin/java" -ea -cp "$OUT:$CRYPTO" com.itamas.PureLocalModeStoreTests
"$TASK_JAVA_HOME/bin/java" -ea -cp "$OUT:$CRYPTO" com.itamas.PureLocalModeCoordinatorTests
"$TASK_JAVA_HOME/bin/java" -ea -cp "$OUT:$CRYPTO:$JSON_JAR" com.itamas.StandaloneRelayEgressTests
"$TASK_JAVA_HOME/bin/java" -ea -cp "$OUT:$CRYPTO:$JSON_JAR" com.itamas.PureLocalModeWireTests
