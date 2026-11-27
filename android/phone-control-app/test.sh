#!/bin/sh
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
OUT="$ROOT/build/jvm-test"
JAVA_HOME=${JAVA_HOME:-/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home}
JAVAC="$JAVA_HOME/bin/javac"
JAVA="$JAVA_HOME/bin/java"
CRYPTO_JAR=$(sh "$ROOT/crypto-dependency.sh")

assert_contains() {
  file=$1
  expected=$2
  message=$3
  if ! grep -Fq "$expected" "$file"; then
    echo "FAIL: $message" >&2
    exit 1
  fi
}

assert_not_contains() {
  file=$1
  unexpected=$2
  message=$3
  if grep -Fq "$unexpected" "$file"; then
    echo "FAIL: $message" >&2
    exit 1
  fi
}

assert_contains "$ROOT/src/com/itamas/PairingServer.java" \
  'pairing_direct_gateway_unavailable state=' \
  'manual pairing must diagnose missing live control/PCM listeners'
assert_contains "$ROOT/src/com/itamas/PairingServer.java" \
  'listener.onFailed("Keys were saved, but the direct gateway is not ready. Manual pairing is incomplete."' \
  'missing direct gateway must not report complete pairing success on Android'

assert_contains "$ROOT/AndroidManifest.xml" \
  'android.permission.FOREGROUND_SERVICE_REMOTE_MESSAGING' \
  'boot-safe watchdog permission is missing'
assert_contains "$ROOT/AndroidManifest.xml" \
  'android:foregroundServiceType="remoteMessaging"' \
  'boot-safe foreground service type is missing'
assert_contains "$ROOT/src/com/itamas/AgentWatchdogService.java" \
  'ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING' \
  'watchdog still requests a boot-blocked foreground service type'
assert_contains "$ROOT/src/com/itamas/VoWLANGatewayService.java" \
  'ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING' \
  'VoWLAN gateway still requests a boot-blocked foreground service type'
assert_contains "$ROOT/src/com/itamas/AgentWatchdogService.java" \
  'setPendingIntentCreatorBackgroundActivityStartMode' \
  'Terminal recovery does not grant creator-side background launch privileges'
assert_contains "$ROOT/src/com/itamas/AgentWatchdogService.java" \
  'setPendingIntentBackgroundActivityStartMode' \
  'Terminal recovery does not grant sender-side background launch privileges'
assert_contains "$ROOT/src/com/itamas/AgentWatchdogService.java" \
  'PendingIntent.getActivity' \
  'Terminal recovery still bypasses the supported PendingIntent launch path'
assert_not_contains "$ROOT/src/com/itamas/AgentWatchdogService.java" \
  'startActivity(terminal)' \
  'Terminal recovery still uses a background activity start that Android blocks'
assert_contains "$ROOT/src/com/itamas/AgentWatchdogService.java" \
  'String payload = new AgentClient(this).nextCommand();' \
  'watchdog does not refresh the AVF Agent endpoint for each reconnect'
assert_not_contains "$ROOT/src/com/itamas/AgentWatchdogService.java" \
  'AgentClient client = new AgentClient(this);' \
  'watchdog still caches a pre-boot AVF endpoint for its entire lifetime'
assert_contains "$ROOT/AndroidManifest.xml" \
  'android:name=".BridgeApplication"' \
  'persistent diagnostics are not initialized at process start'
assert_contains "$ROOT/AndroidManifest.xml" 'android.permission.RECEIVE_SMS' \
  'incoming SMS permission is missing'
assert_contains "$ROOT/AndroidManifest.xml" 'android.permission.READ_SMS' \
  'optional inbox fallback permission is missing'
assert_contains "$ROOT/AndroidManifest.xml" 'android:name=".IncomingSMSReceiver"' \
  'carrier SMS receiver is missing'
assert_contains "$ROOT/src/com/itamas/StandaloneAgentGateway.java" \
  'smsStore.localMessages().toString()' 'standalone SMS inbox is not exposed to iPhone'
assert_contains "$ROOT/src/com/itamas/AgentClient.java" \
  'http_request_started' \
  'Agent HTTP connection attempts are missing from debug diagnostics'
assert_contains "$ROOT/src/com/itamas/AgentClient.java" \
  'http_request_finished' \
  'Agent HTTP response status and timing are missing from debug diagnostics'
assert_contains "$ROOT/src/com/itamas/MainActivity.java" \
  'Enable Debug Logging' \
  'the Android app has no user-visible debug log controls'
assert_contains "$ROOT/src/com/itamas/MainActivity.java" \
  'BridgeLog.clear()' \
  'the Android app cannot clear captured diagnostics'

rm -rf "$OUT"
mkdir -p "$OUT"
"$JAVAC" --release 17 -d "$OUT" \
  "$ROOT"/src/com/itamas/FeedbackUploadPolicy.java \
  "$ROOT"/test/com/itamas/FeedbackUploadPolicyTests.java
"$JAVA" -cp "$OUT" com.itamas.FeedbackUploadPolicyTests
assert_contains "$ROOT/src/com/itamas/FeedbackUploader.java" \
  '!FeedbackUploadPolicy.allows(trigger)' 'feedback upload must gate collection and network access'
"$JAVAC" --release 17 -d "$OUT" \
  "$ROOT"/src/com/itamas/AppUpdatePolicy.java \
  "$ROOT"/src/com/itamas/AppUpdateSession.java \
  "$ROOT"/test/com/itamas/AppUpdatePolicyTests.java \
  "$ROOT"/test/com/itamas/AppUpdateSessionTests.java
"$JAVA" -cp "$OUT" com.itamas.AppUpdatePolicyTests
"$JAVA" -cp "$OUT" com.itamas.AppUpdateSessionTests
"$JAVAC" --release 17 -cp "$CRYPTO_JAR" -d "$OUT" \
  "$ROOT"/src/com/itamas/RelayHTTPException.java \
  "$ROOT"/src/com/itamas/CloudCallTarget.java \
  "$ROOT"/src/com/itamas/RelayCommandRetryState.java \
  "$ROOT"/src/com/itamas/RelayCommandConfiguration.java \
  "$ROOT"/src/com/itamas/StandaloneWebSocket.java \
  "$ROOT"/src/com/itamas/RelayEgressGate.java \
  "$ROOT"/test/android/util/Base64.java \
  "$ROOT"/test/com/itamas/StandaloneCommandLifecycleTests.java \
  "$ROOT"/src/com/itamas/WebSocketPeerClose.java \
  "$ROOT"/src/com/itamas/CommandPollingPolicy.java \
  "$ROOT"/test/com/itamas/RelayCommandRetryTests.java \
  "$ROOT"/test/com/itamas/WebSocketPeerCloseTests.java
"$JAVA" -cp "$OUT" com.itamas.RelayCommandRetryTests
"$JAVA" -cp "$OUT" com.itamas.WebSocketPeerCloseTests
"$JAVA" -cp "$OUT" com.itamas.StandaloneCommandLifecycleTests
"$JAVAC" --release 17 -d "$OUT" \
  "$ROOT"/src/com/itamas/RelayHTTPException.java \
  "$ROOT"/src/com/itamas/RelayRegistrationRecovery.java \
  "$ROOT"/test/com/itamas/RelayRegistrationRecoveryTests.java
"$JAVA" -cp "$OUT" com.itamas.RelayRegistrationRecoveryTests
"$JAVAC" --release 17 -d "$OUT" \
  "$ROOT"/src/com/itamas/RelayHTTPException.java \
  "$ROOT"/src/com/itamas/CloudCallRetryPolicy.java \
  "$ROOT"/test/com/itamas/CloudCallRetryPolicyTests.java
"$JAVA" -cp "$OUT" com.itamas.CloudCallRetryPolicyTests
"$JAVAC" --release 17 -d "$OUT" \
  "$ROOT"/src/com/itamas/RelayHTTPException.java \
  "$ROOT"/src/com/itamas/RelayCommandRetryState.java \
  "$ROOT"/src/com/itamas/WebSocketPeerClose.java \
  "$ROOT"/src/com/itamas/CloudSMSUploader.java \
  "$ROOT"/test/com/itamas/CloudSMSUploaderTests.java
"$JAVA" -cp "$OUT" com.itamas.CloudSMSUploaderTests
"$JAVAC" --release 17 -cp "$CRYPTO_JAR" -d "$OUT" \
  "$ROOT"/test/android/Manifest.java \
  "$ROOT"/test/android/provider/Settings.java \
  "$ROOT"/test/android/content/SharedPreferences.java \
  "$ROOT"/test/android/content/ComponentName.java \
  "$ROOT"/test/android/content/Intent.java \
  "$ROOT"/test/android/content/IntentFilter.java \
  "$ROOT"/test/android/os/BatteryManager.java \
  "$ROOT"/src/com/itamas/AndroidBatteryStatus.java \
  "$ROOT"/test/com/itamas/AndroidBatteryStatusTests.java \
  "$ROOT"/test/android/content/pm/PackageManager.java \
  "$ROOT"/test/android/content/pm/PackageInfo.java \
  "$ROOT"/test/android/os/Bundle.java \
  "$ROOT"/test/android/os/Build.java \
  "$ROOT"/test/android/telecom/PhoneAccount.java \
  "$ROOT"/test/android/telecom/PhoneAccountHandle.java \
  "$ROOT"/test/android/telephony/TelephonyManager.java \
  "$ROOT"/test/android/telephony/PhoneNumberUtils.java \
  "$ROOT"/test/android/telephony/SubscriptionManager.java \
  "$ROOT"/test/android/telephony/SubscriptionInfo.java \
  "$ROOT"/test/android/content/Context.java \
  "$ROOT"/test/android/net/Uri.java \
  "$ROOT"/test/android/os/Looper.java \
  "$ROOT"/test/android/os/Handler.java \
  "$ROOT"/test/android/telecom/Call.java \
  "$ROOT"/test/android/telecom/DisconnectCause.java \
  "$ROOT"/test/android/telecom/TelecomManager.java \
  "$ROOT"/test/android/telecom/VideoProfile.java \
  "$ROOT"/test/com/itamas/AppConfig.java \
  "$ROOT"/test/com/itamas/BridgeLog.java \
	"$ROOT"/test/com/itamas/RuntimeMode.java \
	"$ROOT"/test/com/itamas/StandaloneAgentGateway.java \
  "$ROOT"/test/org/json/JSONObject.java \
  "$ROOT"/test/com/itamas/PureLocalModeCoordinator.java \
  "$ROOT"/test/com/itamas/PureLocalModeProof.java \
  "$ROOT"/test/com/itamas/PureLocalModeWire.java \
  "$ROOT"/src/com/itamas/SIMSlotObserver.java \
  "$ROOT"/test/com/itamas/SIMSlotObserverTests.java \
  "$ROOT"/src/com/itamas/AgentClient.java \
  "$ROOT"/src/com/itamas/InstallerClient.java \
  "$ROOT"/src/com/itamas/ReleaseAssetSelector.java \
  "$ROOT"/src/com/itamas/AVFStartupPolicy.java \
	"$ROOT"/src/com/itamas/RuntimePermissionPolicy.java \
	"$ROOT"/src/com/itamas/SMSDeliveryIdentity.java \
	"$ROOT"/src/com/itamas/E2ESMSCrypto.java \
	"$ROOT"/src/com/itamas/SMSRecentDeliveryIDs.java \
	"$ROOT"/src/com/itamas/SMSInboxCursor.java \
  "$ROOT"/src/com/itamas/TelecomStateMapper.java \
	"$ROOT"/src/com/itamas/TelecomRolePolicy.java \
	"$ROOT"/src/com/itamas/DialerRoleSetupPolicy.java \
	"$ROOT"/src/com/itamas/ShizukuStartupPolicy.java \
	"$ROOT"/src/com/itamas/TelecomInvocation.java \
	"$ROOT"/src/com/itamas/PrivilegedBridgeProtocol.java \
	"$ROOT"/src/com/itamas/PrivilegedBridgeCoordinator.java \
  "$ROOT"/src/com/itamas/AudioWatchdogSnapshot.java \
  "$ROOT"/src/com/itamas/PCMHealthEvidence.java \
  "$ROOT"/src/com/itamas/AgentAudioCompatibility.java \
  "$ROOT"/src/com/itamas/AudioHealthReportCache.java \
  "$ROOT"/src/com/itamas/RootHelperIdentity.java \
  "$ROOT"/src/com/itamas/PrivilegeChannelGate.java \
  "$ROOT"/src/com/itamas/EarlyMediaLeases.java \
  "$ROOT"/test/com/itamas/EarlyMediaLeaseTests.java \
  "$ROOT"/src/com/itamas/ServiceBindAttempt.java \
  "$ROOT"/test/com/itamas/ServiceBindAttemptTests.java \
  "$ROOT"/test/com/itamas/RootHelperLifecycleTests.java \
  "$ROOT"/test/com/itamas/AgentAudioCompatibilityTests.java \
  "$ROOT"/test/com/itamas/PCMHealthEvidenceTests.java \
	"$ROOT"/src/com/itamas/PhoneAudioBridgeProcessPolicy.java \
  "$ROOT"/src/com/itamas/WireJson.java \
  "$ROOT"/src/com/itamas/DebugRedactor.java \
  "$ROOT"/src/com/itamas/CrashReportFormatter.java \
  "$ROOT"/src/com/itamas/AppInformation.java \
  "$ROOT"/src/com/itamas/CrashReportStore.java \
  "$ROOT"/src/com/itamas/CrashReportSharePayload.java \
  "$ROOT"/src/com/itamas/AgentCommand.java \
  "$ROOT"/src/com/itamas/CallRepository.java \
  "$ROOT"/src/com/itamas/DefaultCallAccount.java \
  "$ROOT"/src/com/itamas/CloudCallTarget.java \
  "$ROOT"/src/com/itamas/AgentCommandDispatcher.java \
  "$ROOT"/src/com/itamas/SMSPayloadPolicy.java \
  "$ROOT"/src/com/itamas/SMSConfirmation.java \
  "$ROOT"/src/com/itamas/RetryPolicy.java \
  "$ROOT"/src/com/itamas/RelayHTTPException.java \
  "$ROOT"/src/com/itamas/RelayRetryPolicy.java \
  "$ROOT"/src/com/itamas/CommandPollingPolicy.java \
  "$ROOT"/src/com/itamas/RecoveryPolicy.java \
	"$ROOT"/src/com/itamas/RecoveryLaunchPolicy.java \
  "$ROOT"/src/com/itamas/CallEventDeduplicator.java \
  "$ROOT"/src/com/itamas/PairingCrypto.java \
  "$ROOT"/src/com/itamas/PairingSession.java \
	"$ROOT"/src/com/itamas/AVFNetworkPolicy.java \
  "$ROOT"/src/com/itamas/VoWLANAuth.java \
  "$ROOT"/src/com/itamas/VoWLANControlPolicy.java \
	"$ROOT"/src/com/itamas/VoWLANAcceptLoop.java \
	"$ROOT"/src/com/itamas/VoWLANPeerLifecycle.java \
  "$ROOT"/src/com/itamas/VoWLANReplayCache.java \
  "$ROOT"/src/com/itamas/VoWLANPCMProtocol.java \
  "$ROOT"/src/com/itamas/VoWLANPortBinder.java \
	"$ROOT"/src/com/itamas/PrivateNetworkPolicy.java \
	"$ROOT"/src/com/itamas/VoWLANNetworkPolicy.java \
    "$ROOT"/src/com/itamas/DirectGatewayRoutes.java \
    "$ROOT"/src/com/itamas/DirectCallOwnership.java \
    "$ROOT"/test/com/itamas/RemoteCallHangupGuard.java \
    "$ROOT"/src/com/itamas/RemoteCallAudioScope.java \
	"$ROOT"/src/com/itamas/StandaloneLongPoll.java \
	"$ROOT"/src/com/itamas/MainScreenPresentation.java \
	"$ROOT"/src/com/itamas/LiveStatusPoller.java \
	"$ROOT"/src/com/itamas/PCMBridgeStatus.java \
	"$ROOT"/src/com/itamas/MuteRequestRetrier.java \
	"$ROOT"/src/com/itamas/NotificationUpdateGate.java \
	"$ROOT"/src/com/itamas/voble/VoBLEProtocol.java \
	"$ROOT"/src/com/itamas/voble/VoBLEAudioQueue.java \
	"$ROOT"/src/com/itamas/voble/VoBLEPairingManager.java \
	"$ROOT"/src/com/itamas/voble/VoBLECredentialStore.java \
	"$ROOT"/src/com/itamas/voble/VoBLEReplayWindow.java \
	"$ROOT"/src/com/itamas/voble/VoBLEControlChannel.java \
	"$ROOT"/src/com/itamas/voble/VoBLECallController.java \
	"$ROOT"/src/com/itamas/voble/VoBLEPCMBackendResolver.java \
	"$ROOT"/src/com/itamas/voble/VoBLEDiagnostics.java \
	"$ROOT"/src/com/itamas/voble/VoBLEPCMBridgeSession.java \
	"$ROOT"/src/com/itamas/voble/VoBLEMediaSession.java \
	"$ROOT"/test/com/itamas/CoreTests.java \
  "$ROOT"/test/com/itamas/VoBLEQRTrustTests.java \
  "$ROOT"/test/com/itamas/PairingPeerPolicyTests.java \
  "$ROOT"/test/com/itamas/HealthIdentityProofTests.java \
  "$ROOT"/test/com/itamas/PairingCryptoCompatibilityTests.java \
  "$ROOT"/test/com/itamas/NotificationUpdateGateTests.java \
  "$ROOT"/test/com/itamas/CallRepositoryTests.java \
  "$ROOT"/test/com/itamas/DefaultCallAccountTests.java \
  "$ROOT"/test/com/itamas/ShizukuStartupPolicyTests.java \
  "$ROOT"/test/com/itamas/PrivateNetworkPolicyTests.java
"$JAVAC" --release 17 -cp "$OUT" -d "$OUT" \
  "$ROOT"/src/com/itamas/AndroidAgentIdentity.java \
  "$ROOT"/test/com/itamas/AndroidAgentIdentityTests.java
sh "$ROOT/verify-io-api.sh" "$OUT"
"$JAVA" -cp "$OUT:$CRYPTO_JAR" com.itamas.CoreTests
"$JAVA" -cp "$OUT:$CRYPTO_JAR" com.itamas.VoBLEQRTrustTests
"$JAVA" -cp "$OUT:$CRYPTO_JAR" com.itamas.SIMSlotObserverTests
"$JAVA" -cp "$OUT" com.itamas.PairingPeerPolicyTests
"$JAVA" -cp "$OUT" com.itamas.PrivateNetworkPolicyTests
"$JAVA" -cp "$OUT" com.itamas.HealthIdentityProofTests
"$JAVA" -cp "$OUT:$CRYPTO_JAR" com.itamas.PairingCryptoCompatibilityTests
"$JAVA" -cp "$OUT" com.itamas.PCMHealthEvidenceTests
"$JAVA" -cp "$OUT" com.itamas.AgentAudioCompatibilityTests
"$JAVA" -cp "$OUT" com.itamas.RootHelperLifecycleTests
"$JAVA" -cp "$OUT" com.itamas.ServiceBindAttemptTests
"$JAVA" -cp "$OUT" com.itamas.EarlyMediaLeaseTests
sh "$ROOT/test-voble-gatt.sh"
"$JAVA" -cp "$OUT" com.itamas.NotificationUpdateGateTests
"$JAVA" -cp "$OUT" com.itamas.CallRepositoryTests
"$JAVA" -cp "$OUT" com.itamas.DefaultCallAccountTests
"$JAVA" -cp "$OUT" com.itamas.AndroidAgentIdentityTests
"$JAVA" -cp "$OUT" com.itamas.AndroidBatteryStatusTests
"$JAVA" -cp "$OUT" com.itamas.ShizukuStartupPolicyTests

# Keep the real diagnostics class ahead of the unrelated suite's BridgeLog test double.
DIAGNOSTICS_OUT="$OUT/diagnostics"
mkdir -p "$DIAGNOSTICS_OUT"
"$JAVAC" --release 17 -cp "$OUT" -d "$DIAGNOSTICS_OUT" \
  "$ROOT"/test/android/util/Log.java \
  "$ROOT"/src/com/itamas/BridgeLog.java \
  "$ROOT"/test/com/itamas/DiagnosticFileTests.java
sh "$ROOT/verify-io-api.sh" "$DIAGNOSTICS_OUT"
"$JAVA" -cp "$DIAGNOSTICS_OUT:$OUT" com.itamas.DiagnosticFileTests

"$JAVAC" --release 17 -cp "$OUT" -d "$OUT" \
  "$ROOT"/src/com/itamas/LocalOutputMuteController.java \
  "$ROOT"/src/com/itamas/CallOutputPolicyMute.java \
  "$ROOT"/src/com/itamas/BoundedAudioOperation.java \
  "$ROOT"/src/com/itamas/SystemCallOutputPolicy.java \
  "$ROOT"/test/com/itamas/CallOutputPolicyMuteTests.java \
  "$ROOT"/test/com/itamas/LocalOutputMuteControllerTests.java
"$JAVA" -cp "$OUT" com.itamas.LocalOutputMuteControllerTests
"$JAVA" -cp "$OUT" com.itamas.CallOutputPolicyMuteTests

"$JAVAC" --release 17 -cp "$OUT" -d "$OUT" \
  "$ROOT"/src/com/itamas/AudioWatchdogSnapshot.java \
  "$ROOT"/src/com/itamas/RemoteAudioWatchdog.java \
  "$ROOT"/src/com/itamas/RemoteCallAudioScope.java \
  "$ROOT"/src/com/itamas/AudioWatchdogReport.java \
  "$ROOT"/src/com/itamas/BoundedAudioOperation.java \
  "$ROOT"/test/com/itamas/BoundedAudioOperationTests.java \
  "$ROOT"/test/com/itamas/RemoteAudioWatchdogTests.java
"$JAVA" -cp "$OUT" com.itamas.RemoteAudioWatchdogTests
"$JAVA" -cp "$OUT" com.itamas.BoundedAudioOperationTests

"$JAVAC" --release 17 -cp "$OUT" -d "$OUT" \
  "$ROOT"/src/com/itamas/VoWLANNetworkRecoveryGate.java \
  "$ROOT"/src/com/itamas/VoWLANAdvertisementEpoch.java \
  "$ROOT"/test/com/itamas/VoWLANNetworkRecoveryTests.java
"$JAVA" -cp "$OUT" com.itamas.VoWLANNetworkRecoveryTests

# Compile the actual executor against Android; replace only the telephony boundary at runtime.
ANDROID_JAR="${ANDROID_SDK_ROOT:-/opt/homebrew/share/android-commandlinetools}/platforms/android-35/android.jar"
SMS_OUT="$OUT/sms-compat"
mkdir -p "$SMS_OUT"
"$JAVAC" --release 17 -cp "$ANDROID_JAR:$DIAGNOSTICS_OUT:$OUT" -d "$SMS_OUT" \
  "$ROOT"/src/com/itamas/SMSResultCode.java \
  "$ROOT"/src/com/itamas/SmsSendConfirmationGate.java \
  "$ROOT"/src/com/itamas/SMSCommandExecutor.java \
  "$ROOT"/src/com/itamas/SMSPrivilegedResult.java \
  "$ROOT"/test/com/itamas/FeedbackUploader.java
"$JAVAC" --release 17 -cp "$SMS_OUT:$OUT:$ANDROID_JAR" -d "$SMS_OUT" \
  "$ROOT"/test/android/content/pm/PackageManager.java \
  "$ROOT"/test/compat/android/telephony/SmsManager.java \
  "$ROOT"/test/com/itamas/SMSCompatibilityTests.java
"$JAVA" -cp "$SMS_OUT:$OUT:$ANDROID_JAR" com.itamas.SMSCompatibilityTests

"$JAVAC" --release 17 -cp "$OUT" -d "$OUT" \
  "$ROOT"/src/com/itamas/CloudPCMAudioQueue.java \
  "$ROOT"/test/com/itamas/CloudPCMAudioQueueTests.java
"$JAVA" -cp "$OUT" com.itamas.CloudPCMAudioQueueTests

"$JAVAC" --release 17 -cp "$DIAGNOSTICS_OUT:$OUT" -d "$OUT" \
  "$ROOT"/src/com/itamas/CloudPCMMediaPump.java \
  "$ROOT"/test/com/itamas/CloudPCMMediaPumpTests.java
"$JAVA" -cp "$DIAGNOSTICS_OUT:$OUT" com.itamas.CloudPCMMediaPumpTests

PCM_OUT="$OUT/direct-pcm"
mkdir -p "$PCM_OUT"
"$JAVAC" --release 17 -cp "$OUT:$ANDROID_JAR" -d "$PCM_OUT" \
  "$ROOT"/test/pcm/com/itamas/VoWLANPairingStore.java \
  "$ROOT"/test/pcm/com/itamas/RemoteAudioSessionRegistry.java \
  "$ROOT"/src/com/itamas/AndroidEarlyMedia.java \
  "$ROOT"/src/com/itamas/WatchMediaGrant.java \
  "$ROOT"/src/com/itamas/WatchMediaSessions.java \
  "$ROOT"/src/com/itamas/VoWLANPCMRelay.java \
  "$ROOT"/test/com/itamas/WatchMediaRelayIntegrationTests.java \
  "$ROOT"/test/com/itamas/DirectPCMIntegrationTests.java \
  "$ROOT"/test/com/itamas/EarlyMediaRelayIntegrationTests.java
"$JAVA" -cp "$PCM_OUT:$OUT:$ANDROID_JAR" com.itamas.DirectPCMIntegrationTests
"$JAVA" -cp "$PCM_OUT:$OUT:$ANDROID_JAR" com.itamas.EarlyMediaRelayIntegrationTests
"$JAVA" -cp "$PCM_OUT:$OUT:$ANDROID_JAR" com.itamas.WatchMediaRelayIntegrationTests

sh "$ROOT/test-audio-policy.sh"

sh "$ROOT/test-privileged-sms.sh"
# Read-only SIM mapping: core Telecom fixtures plus the actual privileged service.
"$JAVAC" --release 17 -cp "$OUT:$OUT/privileged-sms:$ANDROID_JAR" -d "$OUT/privileged-sms" \
  "$ROOT/test/com/itamas/PrivilegedSIMMappingTests.java"
"$JAVA" -cp "$OUT:$OUT/privileged-sms:$ANDROID_JAR" com.itamas.PrivilegedSIMMappingTests

sh "$ROOT/test-e2e-sms.sh"

"$JAVAC" --release 17 -d "$OUT" \
    "$ROOT/src/com/itamas/ServiceStartGate.java" \
    "$ROOT/src/com/itamas/voble/VoBLERecoveryRequest.java" \
    "$ROOT/test/com/itamas/ServiceStartupTests.java"
"$JAVA" -cp "$OUT" com.itamas.ServiceStartupTests

"$JAVAC" --release 17 -d "$OUT" \
  "$ROOT"/src/com/itamas/ConnectionLease.java \
  "$ROOT"/test/com/itamas/ConnectionLeaseTests.java
"$JAVA" -cp "$OUT" com.itamas.ConnectionLeaseTests

"$JAVAC" --release 17 -d "$OUT" \
  "$ROOT/src/com/itamas/BridgeTransportPolicy.java" \
  "$ROOT/test/com/itamas/BridgeConnectionPreferenceTests.java"
"$JAVA" -cp "$OUT" com.itamas.BridgeConnectionPreferenceTests
