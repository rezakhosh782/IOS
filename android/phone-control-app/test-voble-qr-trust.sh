#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
OUT="$ROOT/build/voble-qr-trust-tests"
TASK_JAVAC=${JAVAC:-javac}
TASK_JAVA=${JAVA:-java}
CRYPTO_JAR=$(sh "$ROOT/crypto-dependency.sh")
mkdir -p "$OUT"
"$TASK_JAVAC" --release 17 -cp "$CRYPTO_JAR" -d "$OUT" \
  "$ROOT/src/com/itamas/PairingCrypto.java" \
  "$ROOT/src/com/itamas/voble/VoBLEPairingManager.java" \
  "$ROOT/src/com/itamas/voble/VoBLEReplayWindow.java" \
  "$ROOT/src/com/itamas/voble/VoBLECredentialStore.java" \
  "$ROOT/test/com/itamas/VoBLEQRTrustTests.java"
"$TASK_JAVA" -cp "$OUT:$CRYPTO_JAR" com.itamas.VoBLEQRTrustTests
