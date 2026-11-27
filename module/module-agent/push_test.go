package main

import (
	"context"
	"encoding/json"
	"errors"
	"io"
	"net"
	"net/http"
	"net/http/httptest"
	"os"
	"path/filepath"
	"strings"
	"testing"
	"time"
)

func TestPushHTTPClientToleratesSlowCellularTLS(t *testing.T) {
	client := newPushHTTPClient()
	transport, ok := client.Transport.(*http.Transport)
	if !ok {
		t.Fatalf("Push client Transport type=%T", client.Transport)
	}
	if client.Timeout < 25*time.Second || transport.TLSHandshakeTimeout < 15*time.Second {
		t.Fatalf(
			"Cellular HTTPS timeout is too short: client=%s tls=%s",
			client.Timeout, transport.TLSHandshakeTimeout,
		)
	}
}

func TestPushDNSFallbackPrefersReliableIPv4Resolvers(t *testing.T) {
	if len(pushDNSServers) < 2 || pushDNSServers[0] != "1.1.1.1:53" || pushDNSServers[1] != "8.8.8.8:53" {
		t.Fatalf("Public DNS order is unreliable: %#v", pushDNSServers)
	}
	addresses := pushIPv4Addresses([]net.IPAddr{
		{IP: net.ParseIP("2606:4700:3037::6815:1e0")},
		{IP: net.ParseIP("104.21.1.224")},
	})
	if len(addresses) != 1 || addresses[0].String() != "104.21.1.224" {
		t.Fatalf("Public push must be filtered to IPv6: %#v", addresses)
	}
}

func testPushRegistration(relayURL string) pushRegistration {
	return pushRegistration{
		AndroidAgentID: "android-test",
		DeviceID:       "iphone-air", DeviceSecret: strings.Repeat("s", 32),
		VoIPToken: strings.Repeat("a", 64), AlertToken: strings.Repeat("b", 64),
		WatchVoIPToken: strings.Repeat("c", 64),
		WatchBundleID:  "com.example.airsim.watchkitapp",
		BundleID:       "com.example.airsim", Environment: "sandbox", RelayURL: relayURL,
	}
}

func TestValidatePushRegistrationRequiresHTTPSRelay(t *testing.T) {
	registration := testPushRegistration("http://push.example.com")
	if err := validatePushRegistration(registration); err == nil {
		t.Fatal("Public push relay should be rejected when using plaintext HTTP")
	}
	registration.RelayURL = "https://push.example.com"
	if err := validatePushRegistration(registration); err != nil {
		t.Fatalf("Legitimate push registration rejected: %v", err)
	}
}

func TestPushRegistrationAcceptsEitherTokenButNotNeither(t *testing.T) {
	registration := testPushRegistration("https://push.example.com")
	registration.AlertToken = ""
	if err := validatePushRegistration(registration); err != nil {
		t.Fatalf("Only VoIP tokens should be registered: %v", err)
	}
	registration.VoIPToken = ""
	registration.AlertToken = strings.Repeat("b", 64)
	if err := validatePushRegistration(registration); err != nil {
		t.Fatalf("Only alert tokens should be registered: %v", err)
	}
	registration.AlertToken = ""
	registration.WatchVoIPToken = ""
	registration.WatchBundleID = ""
	if err := validatePushRegistration(registration); err == nil {
		t.Fatal("Registration without any APNs token should be rejected")
	}
}

func TestLocalModeRegistrationNeedsNoRelayOrAPNsToken(t *testing.T) {
	disabled := false
	registration := pushRegistration{LocalMode: true, CloudEnabled: &disabled}
	if err := validatePushRegistration(registration); err != nil {
		t.Fatalf("Local mode registration should not rely on cloud parameters: %v", err)
	}

	enabled := true
	registration.CloudEnabled = &enabled
	if err := validatePushRegistration(registration); err == nil {
		t.Fatal("Local mode cannot be enabled at the same time")
	}
}

func TestLocalModeStatusIsConfiguredButCloudDisabled(t *testing.T) {
	path := filepath.Join(t.TempDir(), "push.json")
	manager := newPushManager(path)
	disabled := false
	if err := manager.store(pushRegistration{LocalMode: true, CloudEnabled: &disabled}); err != nil {
		t.Fatal(err)
	}
	status := manager.status()
	if !status.Configured || status.CloudEnabled || status.CallPushReady || status.MessagePushReady {
		t.Fatalf("Local mode state mismatch: %#v", status)
	}
}

func TestPushRegistrationPersistsWithoutLeakingTokensOrSecretInStatus(t *testing.T) {
	path := filepath.Join(t.TempDir(), "push.json")
	manager := newPushManager(path)
	registration := testPushRegistration("https://push.example.com")
	if err := manager.store(registration); err != nil {
		t.Fatal(err)
	}

	status := newPushManager(path).status()
	if !status.Configured || !status.CallPushReady || !status.MessagePushReady {
		t.Fatalf("Status mismatch after persistence: %#v", status)
	}
	encoded, _ := json.Marshal(status)
	for _, secret := range []string{registration.DeviceSecret, registration.VoIPToken, registration.AlertToken} {
		if strings.Contains(string(encoded), secret) {
			t.Fatalf("Status interface leaks push credentials: %s", encoded)
		}
	}
}

func TestPushManagerRestoresLastGoodRegistrationWhenPrimaryIsTruncated(t *testing.T) {
	path := filepath.Join(t.TempDir(), "push.json")
	manager := newPushManager(path)
	if err := manager.store(testPushRegistration("https://push.example.com")); err != nil {
		t.Fatal(err)
	}
	if err := os.WriteFile(path, nil, 0o600); err != nil {
		t.Fatal(err)
	}

	restored := newPushManager(path).status()
	if !restored.Configured || !restored.CallPushReady || !restored.MessagePushReady {
		t.Fatalf("No recent valid registration resumed after master configuration was truncated: %#v", restored)
	}
	if restored.LastError != "" {
		t.Fatalf("Configuration errors should not continue to be displayed after successful recovery: %q", restored.LastError)
	}
}

func TestWritePushConfigDataSyncFailurePreservesPublishedFile(t *testing.T) {
	path := filepath.Join(t.TempDir(), "push.json")
	if err := os.WriteFile(path, []byte(`{"device_id":"old"}`), 0o600); err != nil {
		t.Fatal(err)
	}
	wantError := errors.New("data sync failed")
	err := writePushConfigAtomicallyWithDurability(
		path,
		[]byte(`{"device_id":"new"}`),
		func(string) error { return wantError },
		func(string) error { return nil },
	)
	if !errors.Is(err, wantError) {
		t.Fatalf("Release must be blocked when the data is not stable: %v", err)
	}
	data, readErr := os.ReadFile(path)
	if readErr != nil {
		t.Fatal(readErr)
	}
	if string(data) != `{"device_id":"old"}` {
		t.Fatalf("Sync failed but overwritten the published configuration: %s", data)
	}
	if _, statErr := os.Stat(path + ".tmp"); !os.IsNotExist(statErr) {
		t.Fatalf("Temporary files not cleaned after sync failure: %v", statErr)
	}
}

func TestWritePushConfigDirectorySyncFailureIsReported(t *testing.T) {
	path := filepath.Join(t.TempDir(), "push.json")
	wantError := errors.New("directory sync failed")
	err := writePushConfigAtomicallyWithDurability(
		path,
		[]byte(`{"device_id":"new"}`),
		func(string) error { return nil },
		func(string) error { return wantError },
	)
	if !errors.Is(err, wantError) {
		t.Fatalf("Cannot report success when stable drop is not confirmed: %v", err)
	}
}

func TestIncomingCallRelayUsesStableUUIDAndDeduplicates(t *testing.T) {
	type payload struct {
		CallID     string `json:"call_id"`
		CallUUID   string `json:"call_uuid"`
		CallSecret string `json:"call_secret"`
	}
	var received []payload
	server := httptest.NewTLSServer(http.HandlerFunc(func(response http.ResponseWriter, request *http.Request) {
		if request.URL.Path != "/v2/events/call" {
			t.Fatalf("Request path = %q", request.URL.Path)
		}
		var value payload
		if err := json.NewDecoder(request.Body).Decode(&value); err != nil {
			t.Fatal(err)
		}
		received = append(received, value)
		response.WriteHeader(http.StatusAccepted)
	}))
	defer server.Close()

	manager := newPushManager(filepath.Join(t.TempDir(), "push.json"))
	manager.client = server.Client()
	if err := manager.store(testPushRegistration(server.URL)); err != nil {
		t.Fatal(err)
	}
	call := callRecord{ID: "call-9", Direction: "incoming", State: "incoming", Number: "10086"}
	if sent, err := manager.sendIncoming(call, time.Now()); err != nil || !sent {
		t.Fatalf("First call was not sent: sent=%v err=%v", sent, err)
	}
	if sent, err := manager.sendIncoming(call, time.Now()); err != nil || sent {
		t.Fatalf("Repeated calls should not be sent again: sent=%v err=%v", sent, err)
	}
	if len(received) != 1 || received[0].CallID != call.ID || received[0].CallUUID == "" ||
		len(received[0].CallSecret) < 24 {
		t.Fatalf("Relay load error: %#v", received)
	}
}

func TestPushRegistrationValidatesWatchVoIPIdentity(t *testing.T) {
	registration := testPushRegistration("https://push.example.com")
	registration.WatchBundleID = "com.attacker.watch"
	if err := validatePushRegistration(registration); err == nil {
		t.Fatal("Watch VoIP tokens must not be tied to other App IDs")
	}
	registration.WatchBundleID = ""
	if err := validatePushRegistration(registration); err == nil {
		t.Fatal("A Watch bundle id must be provided when a Watch token exists")
	}
}

func TestCloudMediaURLRequiresTLSAndCarriesAgentRole(t *testing.T) {
	got, err := cloudMediaURL(
		"https://push.airsim.example", "D9B59660-05BB-4EA8-9AEB-4505B35C93F9",
		"call-secret-0123456789abcdef",
	)
	if err != nil {
		t.Fatal(err)
	}
	want := "wss://push.airsim.example/v1/calls/d9b59660-05bb-4ea8-9aeb-4505b35c93f9/connect?role=agent&token=call-secret-0123456789abcdef"
	if got != want {
		t.Fatalf("Media address = %q, expect %q", got, want)
	}
	if _, err := cloudMediaURL("http://push.example.com", "call", "secret"); err == nil {
		t.Fatal("Plaintext Relay must not generate a media address")
	}
}

func TestDecodeCloudCallActionAllowsOnlyBoundCall(t *testing.T) {
	for _, action := range []string{"answer", "reject", "end"} {
		value, err := decodeCloudCallAction([]byte(`{"action":"`+action+`","call_id":"call-9","owner":"iphone"}`), "call-9")
		if err != nil || value.Action != action || value.Owner != "iphone" {
			t.Fatalf("action=%s value=%#v err=%v", action, value, err)
		}
	}
	if _, err := decodeCloudCallAction([]byte(`{"action":"answer","call_id":"call-9","owner":"attacker"}`), "call-9"); err == nil {
		t.Fatal("Public network control must not fake unknown media owners")
	}
	if _, err := decodeCloudCallAction([]byte(`{"action":"answer","call_id":"old"}`), "call-9"); err == nil {
		t.Fatal("Old call controls should not be enforced")
	}
	if _, err := decodeCloudCallAction([]byte(`{"action":"dial","call_id":"call-9"}`), "call-9"); err == nil {
		t.Fatal("Public media controls may not perform arbitrary actions")
	}
}

func TestDecodeCloudCallActionCarriesStableTraceIdentity(t *testing.T) {
	descriptor := cloudCallDescriptor{
		CallID: "call-9", CallUUID: "d9b59660-05bb-4ea8-9aeb-4505b35c93f9", Generation: 7,
	}
	value, err := decodeCloudCallActionForDescriptor([]byte(`{
		"action":"end","call_id":"call-9",
		"call_uuid":"d9b59660-05bb-4ea8-9aeb-4505b35c93f9","generation":7,
		"command_id":"9f9dc60b-3a36-4a0a-b87a-63a3ffb27145","trace_id":"9f9dc60b","owner":"iphone"
	}`), descriptor)
	if err != nil {
		t.Fatal(err)
	}
	fields := cloudCallTraceFields(descriptor, value)
	if fields["call_uuid"] != descriptor.CallUUID || fields["generation"] != "7" ||
		fields["command_id"] != value.CommandID || fields["trace_id"] != "9f9dc60b" {
		t.Fatalf("Link field not fully reserved: %#v", fields)
	}
	if _, err := decodeCloudCallActionForDescriptor(
		[]byte(`{"action":"end","call_id":"call-9","generation":6,"owner":"iphone"}`),
		descriptor,
	); err == nil {
		t.Fatal("Control orders for the old generation must be rejected")
	}
}

func TestCloudCommandURLKeepsPersistentSecretOutOfURL(t *testing.T) {
	registration := testPushRegistration("https://push.airsim.example")
	endpoint, err := cloudCommandURL(registration)
	if err != nil {
		t.Fatal(err)
	}
	if !strings.Contains(endpoint, "/v2/devices/") || strings.Contains(endpoint, registration.DeviceSecret) {
		t.Fatalf("Public command address leaked device key or path error: %q", endpoint)
	}
}

func TestExpiredCloudCommandIsRejectedAndDeduplicatedBeforeAT(t *testing.T) {
	agent := &agent{cloudCommandResults: make(map[string]cloudCommandResult)}
	command := cloudDeviceCommand{
		CommandID: "2d33c399-1030-4e9a-90ea-bb429e16ac5a",
		Type:      "dial", Number: "10086",
		ExpiresAt: time.Now().Add(-time.Minute).UTC().Format(time.RFC3339Nano),
	}
	first := agent.executeCloudCommand(command)
	second := agent.executeCloudCommand(command)
	if first.Status != "failed" || first.Error != "Cloud command expired" ||
		second.Status != first.Status || second.Error != first.Error {
		t.Fatalf("Expired command result is unstable: first=%#v second=%#v", first, second)
	}
}

func TestCloudPCMFramerPreservesTCPBoundaries(t *testing.T) {
	framer := cloudPCMFramer{}
	first := framer.append(make([]byte, 321))
	if len(first) != 1 || len(first[0]) != cloudPCMFrameBytes {
		t.Fatalf("First frame = %d Length = %v", len(first), frameLengths(first))
	}
	second := framer.append(make([]byte, 319))
	if len(second) != 1 || len(second[0]) != cloudPCMFrameBytes {
		t.Fatalf("The remainder across TCP read must form a full frame, frame=%d length=%v", len(second), frameLengths(second))
	}
	if framer.buffered() != 0 {
		t.Fatalf("There should be no remaining bytes after full two frames, actual =%d", framer.buffered())
	}
}

func TestCloudPCMReadTimeoutTriggersVoiceRouteRecovery(t *testing.T) {
	if !shouldRecoverCloudPCM(&net.OpError{Op: "read", Err: timeoutError{}}, 0) {
		t.Fatal("Voice bridge must be restarted when Audio Bridge connection is established but persists without downlink bytes")
	}
	if shouldRecoverCloudPCM(io.EOF, 12_800) {
		t.Fatal("Normal EOFs that have been transmitted downlink should be handed over to the connection retry and should not reset media routing immediately")
	}
}

type timeoutError struct{}

func (timeoutError) Error() string   { return "timeout" }
func (timeoutError) Timeout() bool   { return true }
func (timeoutError) Temporary() bool { return true }

func frameLengths(frames [][]byte) []int {
	result := make([]int, len(frames))
	for index, frame := range frames {
		result[index] = len(frame)
	}
	return result
}

func TestCallOwnershipPreservesAuthenticatedIPhoneOwner(t *testing.T) {
	var received callOwnerPushEvent
	server := httptest.NewTLSServer(http.HandlerFunc(func(response http.ResponseWriter, request *http.Request) {
		if request.URL.Path != "/v1/events/call-owner" {
			t.Fatalf("Request path = %q", request.URL.Path)
		}
		if err := json.NewDecoder(request.Body).Decode(&received); err != nil {
			t.Fatal(err)
		}
		response.WriteHeader(http.StatusAccepted)
	}))
	defer server.Close()
	manager := newPushManager(filepath.Join(t.TempDir(), "push.json"))
	manager.client = server.Client()
	if err := manager.store(testPushRegistration(server.URL)); err != nil {
		t.Fatal(err)
	}
	if err := manager.sendCallOwner("call-9", "d9b59660-05bb-4ea8-9aeb-4505b35c93f9", "iphone", "active"); err != nil {
		t.Fatal(err)
	}
	if received.Owner != "iphone" || received.Phase != "active" || received.DeviceSecret == "" {
		t.Fatalf("Ownership Load Error: %#v", received)
	}
}

func TestPushManagerSendsActivityStateWithOriginalCallUUID(t *testing.T) {
	var received callStatePushEvent
	server := httptest.NewTLSServer(http.HandlerFunc(func(response http.ResponseWriter, request *http.Request) {
		if request.URL.Path != "/v2/events/call-state" {
			t.Fatalf("path=%s", request.URL.Path)
		}
		if err := json.NewDecoder(request.Body).Decode(&received); err != nil {
			t.Fatal(err)
		}
		response.WriteHeader(http.StatusAccepted)
	}))
	defer server.Close()
	manager := newPushManager(filepath.Join(t.TempDir(), "push.json"))
	manager.client = server.Client()
	manager.config = testPushRegistration(server.URL)
	manager.lastCallID = "call-live"
	manager.lastUUID = "d9b59660-05bb-4ea8-9aeb-4505b35c93f9"

	manager.lastGeneration = 7
	if err := manager.sendCallState("call-live", "ringing"); err != nil {
		t.Fatal(err)
	}
	if received.CallUUID != manager.lastUUID || received.Phase != "ringing" ||
		received.Generation != 7 || received.Source != "agent" || received.Timestamp == "" {
		t.Fatalf("Call status event error: %#v", received)
	}
}

func TestIncomingSMSUsesAlertEndpointAndDeduplicates(t *testing.T) {
	var received []map[string]any
	server := httptest.NewTLSServer(http.HandlerFunc(func(response http.ResponseWriter, request *http.Request) {
		if request.URL.Path != "/v1/events/sms" {
			t.Fatalf("Request path = %q", request.URL.Path)
		}
		var value map[string]any
		if err := json.NewDecoder(request.Body).Decode(&value); err != nil {
			t.Fatal(err)
		}
		received = append(received, value)
		response.WriteHeader(http.StatusAccepted)
	}))
	defer server.Close()

	manager := newPushManager(filepath.Join(t.TempDir(), "push.json"))
	manager.client = server.Client()
	if err := manager.store(testPushRegistration(server.URL)); err != nil {
		t.Fatal(err)
	}
	// iOS automatic re-registration does not repeat Android's pairing identity.
	automatic := testPushRegistration(server.URL)
	automatic.AndroidAgentID = ""
	if err := manager.store(automatic); err != nil {
		t.Fatal(err)
	}
	message := smsMessage{
		Sender: "10010", Content: "Balance reminder", Timestamp: time.Now(), DeliveryID: "SM-7-test",
	}
	if sent, err := manager.sendSMS(message); err != nil || !sent {
		t.Fatalf("First SMS was not sent: sent=%v err=%v", sent, err)
	}
	if sent, err := manager.sendSMS(message); err != nil || sent {
		t.Fatalf("Repeated SMS should not be sent again: sent=%v err=%v", sent, err)
	}
	if len(received) != 1 || received[0]["delivery_id"] != message.DeliveryID || received[0]["content"] != message.Content {
		t.Fatalf("SMS relay load error: %#v", received)
	}
	if received[0]["agent_id"] != "android-test" {
		t.Fatalf("SMS relay missing Android Agent Identity: %#v", received)
	}
}

func TestManualHeartbeatRequiresEnabledRelayAndPropagatesFailure(t *testing.T) {
	manager := newPushManager(filepath.Join(t.TempDir(), "push.json"))
	snapshot := agentHeartbeatSnapshot{CellularState: "registered"}
	if err := manager.sendHeartbeatRequired(snapshot, true); err == nil {
		t.Fatal("unconfigured heartbeat must not report success")
	}
	requests := 0
	server := httptest.NewTLSServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		requests++
		if r.URL.Path != "/v1/events/heartbeat" {
			t.Errorf("unexpected side effect: %s", r.URL.Path)
		}
		if requests == 1 {
			w.WriteHeader(http.StatusServiceUnavailable)
		} else {
			w.WriteHeader(http.StatusAccepted)
		}
	}))
	defer server.Close()
	manager.client = server.Client()
	if err := manager.store(testPushRegistration(server.URL)); err != nil {
		t.Fatal(err)
	}
	if err := manager.sendHeartbeatRequired(snapshot, true); err == nil {
		t.Fatal("Relay failure must reach caller")
	}
	if requests != 1 {
		t.Fatalf("requests=%d", requests)
	}
	if err := manager.sendHeartbeatRequired(snapshot, true); err != nil {
		t.Fatal(err)
	}
	if requests != 2 {
		t.Fatalf("successful heartbeat requests=%d", requests)
	}
	if err := manager.relayGate.disableAndDrain(context.Background()); err != nil {
		t.Fatal(err)
	}
	if err := manager.sendHeartbeatRequired(snapshot, true); err == nil {
		t.Fatal("pure local mode must reject heartbeat")
	}
	if requests != 2 {
		t.Fatal("pure local mode emitted heartbeat")
	}
	if err := manager.relayGate.enable(); err != nil {
		t.Fatal(err)
	}
	if err := manager.setCloudEnabled(false); err != nil {
		t.Fatal(err)
	}
	if err := manager.sendHeartbeatRequired(snapshot, true); err == nil {
		t.Fatal("disabled cloud must not report success")
	}
	if requests != 2 {
		t.Fatal("disabled cloud emitted heartbeat")
	}
}

func TestAgentHeartbeatReportsCellularStateWithoutSecrets(t *testing.T) {
	var received agentHeartbeatEvent
	server := httptest.NewTLSServer(http.HandlerFunc(func(response http.ResponseWriter, request *http.Request) {
		if request.URL.Path != "/v1/events/heartbeat" {
			t.Fatalf("Request path = %q", request.URL.Path)
		}
		if err := json.NewDecoder(request.Body).Decode(&received); err != nil {
			t.Fatal(err)
		}
		response.WriteHeader(http.StatusAccepted)
	}))
	defer server.Close()
	manager := newPushManager(filepath.Join(t.TempDir(), "push.json"))
	manager.client = server.Client()
	if err := manager.store(testPushRegistration(server.URL)); err != nil {
		t.Fatal(err)
	}
	if err := manager.sendHeartbeat(agentHeartbeatSnapshot{
		ATOK: true, CellularState: "searching", CellularRegistration: "In Search",
		CellularRecovery: "Selecting network automatically", ECMCarrier: "1", SignalDBM: intPointer(-91),
	}); err != nil {
		t.Fatal(err)
	}
	if received.Event != "agent_heartbeat" || received.CellularState != "searching" ||
		received.DeviceSecret == "" || received.SignalDBM == nil || *received.SignalDBM != -91 {
		t.Fatalf("Heartbeat Load Error: %#v", received)
	}
}

func TestPushManagerCloudModeDisablesPublicEvents(t *testing.T) {
	requests := 0
	server := httptest.NewTLSServer(http.HandlerFunc(func(response http.ResponseWriter, request *http.Request) {
		requests++
		response.WriteHeader(http.StatusAccepted)
	}))
	defer server.Close()
	manager := newPushManager(filepath.Join(t.TempDir(), "push.json"))
	manager.client = server.Client()
	if err := manager.store(testPushRegistration(server.URL)); err != nil {
		t.Fatal(err)
	}
	if err := manager.setCloudEnabled(false); err != nil {
		t.Fatal(err)
	}
	if err := manager.sendHeartbeat(agentHeartbeatSnapshot{ATOK: true, CellularState: "registered"}); err != nil {
		t.Fatal(err)
	}
	if sent, err := manager.sendSMS(smsMessage{
		Sender: "10010", Content: "Balance reminder", Timestamp: time.Now(), DeliveryID: "disabled-sms",
	}); err != nil || sent {
		t.Fatalf("SMS relay should not be sent after cloud mode is off: sent=%v err=%v", sent, err)
	}
	if requests != 0 {
		t.Fatalf("%d Public Requests After Cloud Mode Shutdown", requests)
	}
	if manager.status().CloudEnabled {
		t.Fatal("Status still reporting cloud mode on")
	}
}

func intPointer(value int) *int { return &value }

func TestNonRingingCallsNeverProduceVoIPPush(t *testing.T) {
	manager := newPushManager(filepath.Join(t.TempDir(), "push.json"))
	for _, call := range []callRecord{
		{ID: "out", Direction: "outgoing", State: "incoming"},
		{ID: "active", Direction: "incoming", State: "active"},
	} {
		if sent, err := manager.sendIncoming(call, time.Now()); err != nil || sent {
			t.Fatalf("VoIP Push should not be sent for non-ringing calls: call=%#v sent=%v err=%v", call, sent, err)
		}
	}
}

func TestSMSAgentIdentitySurvivesReregistrationAndRecovery(t *testing.T) {
	path := filepath.Join(t.TempDir(), "push.json")
	manager := newPushManager(path)
	registration := testPushRegistration("https://push.example.com")
	if err := manager.store(registration); err != nil {
		t.Fatal(err)
	}
	registration.AndroidAgentID = ""
	if err := manager.store(registration); err != nil {
		t.Fatal(err)
	}
	for _, name := range []string{path, path + ".last-good"} {
		data, err := os.ReadFile(name)
		if err != nil {
			t.Fatal(err)
		}
		var saved pushRegistration
		if err := json.Unmarshal(data, &saved); err != nil {
			t.Fatal(err)
		}
		if saved.AndroidAgentID != "android-test" {
			t.Fatalf("identity lost in %s", name)
		}
	}
	if err := os.WriteFile(path, []byte("broken"), 0600); err != nil {
		t.Fatal(err)
	}
	recovered := newPushManager(path)
	if recovered.config.AndroidAgentID != "android-test" {
		t.Fatal("backup lost identity")
	}
	registration.AndroidAgentID = "explicit-new-agent"
	if err := recovered.store(registration); err != nil {
		t.Fatal(err)
	}
	if newPushManager(path).config.AndroidAgentID != "explicit-new-agent" {
		t.Fatal("explicit replacement was ignored")
	}
}
