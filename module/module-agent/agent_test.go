package main

import (
	"context"
	"crypto/sha256"
	"encoding/hex"
	"encoding/json"
	"errors"
	"io"
	"log"
	"net"
	"net/http"
	"net/http/httptest"
	"os"
	"path/filepath"
	"strings"
	"sync"
	"testing"
	"time"

	sgp22 "github.com/damonto/euicc-go/v2"
)

func TestRequestAdmissionReservesCallControlCapacity(t *testing.T) {
	admission := newRequestAdmission(1, 1, 1)
	release, ok := admission.acquire(context.Background(), "/api/status")
	if !ok {
		t.Fatal("The first ordinary status request shall be granted")
	}
	defer release()
	if _, ok := admission.acquire(context.Background(), "/api/router/status"); ok {
		t.Fatal("Should be quickly rejected when normal request channel saturation")
	}
	criticalRelease, ok := admission.acquire(context.Background(), "/api/calls/hangup")
	if !ok {
		t.Fatal("Ordinary request saturation should not block hang up control")
	}
	criticalRelease()
}

func TestAudioHostConfigExposesListenerReadinessBeforeHandshake(t *testing.T) {
	service := &agent{}
	service.voice.mu.Lock()
	service.voice.listening = true
	service.voice.ready = false
	service.voice.mu.Unlock()

	request := httptest.NewRequest(http.MethodGet, "/api/calls/audio/host/config", nil)
	response := httptest.NewRecorder()
	service.audioHostConfig(response, request)

	var payload map[string]any
	if err := json.Unmarshal(response.Body.Bytes(), &payload); err != nil {
		t.Fatal(err)
	}
	if payload["route_listening"] != true {
		t.Fatalf("route_listening=%v, want true", payload["route_listening"])
	}
	if payload["route_ready"] != false {
		t.Fatalf("route_ready=%v, want false before AIRSIMREADY", payload["route_ready"])
	}
}

func TestRequestAdmissionSeparatesLongPolls(t *testing.T) {
	admission := newRequestAdmission(1, 1, 1)
	release, ok := admission.acquire(context.Background(), "/api/events")
	if !ok {
		t.Fatal("First long poll should be granted")
	}
	defer release()
	normalRelease, ok := admission.acquire(context.Background(), "/api/status")
	if !ok {
		t.Fatal("Long polling should not take up ordinary state request channels")
	}
	normalRelease()
}

func TestAndroidCommandPollHasReservedAdmission(t *testing.T) {
	admission := newRequestAdmission(1, 1, 2)
	firstRelease, ok := admission.acquire(context.Background(), "/api/events")
	if !ok {
		t.Fatal("First iPhone event poll should be approved")
	}
	defer firstRelease()
	secondRelease, ok := admission.acquire(context.Background(), "/api/calls/events")
	if !ok {
		t.Fatal("Second iPhone event long poll should be approved")
	}
	defer secondRelease()

	androidRelease, ok := admission.acquire(context.Background(), "/api/android/commands/next")
	if !ok {
		t.Fatal("iPhone Long Poll Saturation Must Reserve Capacity for Android Command Polling")
	}
	androidRelease()

	if got := classifyRequest("/api/android/commands/result"); got != requestClassControl {
		t.Fatalf("Android command result class=%v, want control", got)
	}
}

func TestOperationFlightCoalescesConcurrentHangups(t *testing.T) {
	var flight operationFlight
	started := make(chan struct{})
	finish := make(chan struct{})
	var mu sync.Mutex
	runs := 0
	operation := func() error {
		mu.Lock()
		runs++
		mu.Unlock()
		close(started)
		<-finish
		return nil
	}
	results := make(chan error, 2)
	go func() { results <- flight.Do(operation) }()
	<-started
	go func() { results <- flight.Do(operation) }()
	// Gives the second request access to an existing flight; the first operation is still locked by the finish door.
	time.Sleep(10 * time.Millisecond)
	close(finish)
	for range 2 {
		if err := <-results; err != nil {
			t.Fatalf("Merge hangup returns error: %v", err)
		}
	}
	mu.Lock()
	defer mu.Unlock()
	if runs != 1 {
		t.Fatalf("Concurrent hang-up actually performed %d times, expect 1", runs)
	}
}

func TestVoiceRuntimeValidatorCachesStreamingValidation(t *testing.T) {
	directory := t.TempDir()
	payload := strings.Repeat("voice-runtime", 100_000)
	path := filepath.Join(directory, "runtime.bin")
	if err := os.WriteFile(path, []byte(payload), 0o644); err != nil {
		t.Fatal(err)
	}
	digest := sha256.Sum256([]byte(payload))
	files := map[string]string{"runtime.bin": hex.EncodeToString(digest[:])}
	var validator voiceRuntimeValidator
	installed, err := validator.validate(directory, files)
	if err != nil || !installed {
		t.Fatalf("Initial stream check failed: installed=%v err=%v", installed, err)
	}
	if err := os.WriteFile(path, []byte("changed"), 0o644); err != nil {
		t.Fatal(err)
	}
	installed, err = validator.validate(directory, files)
	if err != nil || !installed {
		t.Fatalf("Multiplex the passed check result in the same process: installed=%v err=%v", installed, err)
	}
}

func TestAllowedRemote(t *testing.T) {
	tests := []struct {
		remote string
		want   bool
	}{
		{"192.168.225.2:54321", true},
		{"192.168.225.254:1", true},
		{"127.0.0.1:7575", true},
		{"[::1]:7575", true},
		{"10.185.5.63:41000", true},
		{"192.168.224.2:7575", false},
		{"10.185.6.63:41000", false},
		{"8.8.8.8:53", false},
		{"invalid", false},
	}
	for _, test := range tests {
		if got := allowedRemote(test.remote); got != test.want {
			t.Errorf("allowedRemote(%q)=%v, expect %v", test.remote, got, test.want)
		}
	}
}

func TestAndroidAVFAllowsPrivatePeerOnDirectlyConnectedSubnet(t *testing.T) {
	networks := []*net.IPNet{
		{IP: net.ParseIP("172.29.240.25").To4(), Mask: net.CIDRMask(24, 32)},
	}
	if !allowedRemoteWithNetworks("172.29.240.24:41000", runtimeProfileFrom("android-avf"), networks) {
		t.Fatal("current AVF host peer should be accepted")
	}
	if allowedRemoteWithNetworks("172.29.241.24:41000", runtimeProfileFrom("android-avf"), networks) {
		t.Fatal("unrelated private subnet must remain rejected")
	}
}

func TestAndroidAVFAllowsHostOnSocketSubnetWithGuest32Mask(t *testing.T) {
	profile := runtimeProfileFrom("android-avf")
	local := &net.TCPAddr{IP: net.ParseIP("10.178.104.25"), Port: 8575}
	if !allowedAVFRemoteOnSocket("10.178.104.226:41000", local, profile) {
		t.Fatal("Android host on the AVF link should be accepted even if guest has a /32 mask")
	}
	for _, remote := range []string{"10.178.105.226:41000", "192.168.31.203:41000", "203.0.113.9:41000", "invalid"} {
		if allowedAVFRemoteOnSocket(remote, local, profile) {
			t.Fatalf("unrelated peer %q must remain rejected", remote)
		}
	}
	if allowedAVFRemoteOnSocket("10.178.104.226:41000", &net.TCPAddr{IP: net.ParseIP("192.168.31.25"), Port: 8575}, profile) {
		t.Fatal("a LAN listener must not gain AVF access")
	}
	if allowedAVFRemoteOnSocket("10.178.104.226:41000", local, runtimeProfileFrom("qdc507")) {
		t.Fatal("the QDC507 runtime must not gain AVF access")
	}
}

func TestCompareModuleVersions(t *testing.T) {
	tests := []struct {
		left, right string
		want        int
	}{
		{"0.3.0", "0.2.8", 1},
		{"0.3.0", "0.3.0", 0},
		{"0.2.9", "0.3.0", -1},
		{"1.0", "1.0.0", 0},
	}
	for _, test := range tests {
		if got := compareModuleVersions(test.left, test.right); got != test.want {
			t.Errorf("compareModuleVersions(%q, %q) = %d, expect %d", test.left, test.right, got, test.want)
		}
	}
}

func TestValidateModuleUpdateManifestRejectsIncompleteOrWrongTarget(t *testing.T) {
	validFiles := make([]moduleUpdateFile, 0, len(moduleUpdateTargets))
	for name, target := range moduleUpdateTargets {
		validFiles = append(validFiles, moduleUpdateFile{
			Name: name, Target: target.target, SHA256: strings.Repeat("a", 64), Size: 1, Mode: target.mode,
		})
	}
	manifest := moduleUpdateManifest{
		FormatVersion: moduleUpdateFormat,
		Version:       "0.3.7",
		Platform:      moduleUpdatePlatform,
		Files:         validFiles,
	}
	if err := validateModuleUpdateManifest(manifest); err != nil {
		t.Fatalf("Legitimate update checklist rejected: %v", err)
	}
	manifest.Files[0].Target = "bin/unsafe"
	if err := validateModuleUpdateManifest(manifest); err == nil {
		t.Fatal("Offside goal in updated list not rejected")
	}
}

func TestWriteVoiceMediaRoutePreservesCommands(t *testing.T) {
	path := t.TempDir() + "/voc_svr"
	if err := os.WriteFile(path, nil, 0o600); err != nil {
		t.Fatal(err)
	}
	if err := writeVoiceMediaRoute(path, "S\n"); err != nil {
		t.Fatalf("Write voice start command failed: %v", err)
	}
	data, err := os.ReadFile(path)
	if err != nil {
		t.Fatal(err)
	}
	if string(data) != "S\n" {
		t.Fatalf("Voice start command=%q, Expectations %q", data, "S\\n")
	}
}

func TestVoiceHelperChecksumMatchesBuiltArtifact(t *testing.T) {
	path := filepath.Join("pcm-bridge", voiceHelperName)
	data, err := os.ReadFile(path)
	if os.IsNotExist(err) {
		t.Skip("No Audio Bridge helper built yet")
	}
	if err != nil {
		t.Fatal(err)
	}
	digest := sha256.Sum256(data)
	if actual := hex.EncodeToString(digest[:]); actual != voiceHelperSHA256 {
		t.Fatalf("Audio Bridge helper SHA-256=%s, Agent whitelist=%s", actual, voiceHelperSHA256)
	}
}

func TestParseCLCC(t *testing.T) {
	response := "+CLCC: 1,1,4,0,0,\"+8613800138000\",145\r\n" +
		"+CLCC: 2,0,0,1,0,\"data\",129\r\nOK\r\n"
	calls := parseCLCC(response)
	if len(calls) != 1 {
		t.Fatalf("Number of voice calls = %d, expect 1", len(calls))
	}
	if calls[0].Direction != "incoming" || calls[0].State != "incoming" || calls[0].Number != "+8613800138000" {
		t.Fatalf("Call Resolution Error: %#v", calls[0])
	}
}

func TestParseDSCIIncomingAndEnd(t *testing.T) {
	call, ended, ok := parseDSCI(`^DSCI: 1,1,4,0,13022100000,129,0`)
	if !ok || ended || call.Index != 1 || call.Direction != "incoming" ||
		call.State != "incoming" || call.Number != "13022100000" {
		t.Fatalf("Call DSCI parse error: call=%#v ended=%v ok=%v", call, ended, ok)
	}
	_, ended, ok = parseDSCI(`^DSCI: 1,1,6,0,13022100000,129,0`)
	if !ok || !ended {
		t.Fatalf("End DSCI parsing error: ended=%v ok=%v", ended, ok)
	}
	if _, _, ok := parseDSCI(`^DSCI: 1,1,4,1,data,129,0`); ok {
		t.Fatal("PS sessions should not be parsed as voice calls")
	}
}

func TestATPortDispatchesChunkedURCWithoutTreatingResponsesAsEvents(t *testing.T) {
	port := newATPort("unused")
	var lines []string
	port.urcHandler = func(line string) { lines = append(lines, line) }
	pending := port.dispatchCompleteURCLines(nil, []byte("\r\n^DSCI: 1,1,"))
	pending = port.dispatchCompleteURCLines(pending, []byte("4,0,10086,129,0\r\n+CLCC: 1,1,4,0,0\r\n"))
	if len(pending) != 0 {
		t.Fatalf("Remains after URC chunking: %q", pending)
	}
	if len(lines) != 1 || lines[0] != "^DSCI: 1,1,4,0,10086,129,0" {
		t.Fatalf("URC distribution result error: %#v", lines)
	}
}

func TestParseSMSStorageURC(t *testing.T) {
	notice, ok := parseSMSStorageURC(`+CMTI: "SM",7`)
	if !ok || notice.Memory != "SM" || notice.Index != 7 {
		t.Fatalf("Message Storage URC Parsing Error: notice=%#v ok=%v", notice, ok)
	}
}

func TestApplyCallPollRecordsMissedCall(t *testing.T) {
	a := &agent{}
	started := time.Date(2026, 8, 15, 10, 0, 0, 0, time.UTC)
	a.applyCallPoll([]parsedCall{{Index: 1, Direction: "incoming", State: "incoming", Number: "10086"}}, started)
	a.applyCallPoll(nil, started.Add(3*time.Second))
	if a.calls.Active != nil || len(a.calls.History) != 1 {
		t.Fatalf("End of call status error: active=%#v history=%d", a.calls.Active, len(a.calls.History))
	}
	if !a.calls.History[0].Missed || a.calls.History[0].EndedAt == nil {
		t.Fatalf("Missing Call Log Error: %#v", a.calls.History[0])
	}
}

func TestEndedDSCIRejectsStaleCLCCResurrection(t *testing.T) {
	a := &agent{}
	started := time.Now()
	incoming := parsedCall{Index: 1, Direction: "incoming", State: "incoming", Number: "10086"}
	a.applyCallPoll([]parsedCall{incoming}, started)
	if a.calls.Active == nil {
		t.Fatal("Caller did not enter active tracker")
	}
	originalID := a.calls.Active.ID

	// The baseband explicitly notifies the end of the call via the URC, but a nearby AT+CLCC may still return the old cache.
	a.handleURC(`^DSCI: 1,1,6,0,10086,129,0`)
	a.applyCallPoll([]parsedCall{incoming}, started.Add(1500*time.Millisecond))

	if a.calls.Active != nil {
		t.Fatalf("Old CLCC recreated caller: %#v", a.calls.Active)
	}
	if len(a.calls.History) != 1 || a.calls.History[0].ID != originalID {
		t.Fatalf("End records are duplicated or replaced: %#v", a.calls.History)
	}
}

func TestUSBSoftwareReconnectRequiresIdleECMOnlyProfile(t *testing.T) {
	if err := validateUSBSoftwareReconnect(false, false, "diag,ecm,ffs"); err != nil {
		t.Fatalf("Idle ECM combination should allow software reconnection: %v", err)
	}
	for name, test := range map[string]struct {
		callActive  bool
		voiceActive bool
		functions   string
	}{
		"On Call":     {callActive: true, functions: "diag,ecm,ffs"},
		"Media Route Run":  {voiceActive: true, functions: "diag,ecm,ffs"},
		"Lack of ECM":   {functions: "diag,ffs"},
		"Contains serial port":    {functions: "diag,serial,ecm,ffs"},
		"Includes USB audio": {functions: "diag,ecm,ffs,audio"},
	} {
		t.Run(name, func(t *testing.T) {
			if err := validateUSBSoftwareReconnect(test.callActive, test.voiceActive, test.functions); err == nil {
				t.Fatal("Dangerous status should not allow USB software to reconnect")
			}
		})
	}
}

func TestCallHistoryAckRemovesOnlyConfirmedRecords(t *testing.T) {
	a := &agent{calls: callTracker{History: []callRecord{{ID: "keep"}, {ID: "remove"}}}}
	request := httptest.NewRequest("POST", "/api/calls/history/ack", strings.NewReader(`{"ids":["remove"]}`))
	response := httptest.NewRecorder()
	a.callHistoryAck(response, request)
	if response.Code != 200 {
		t.Fatalf("Confirm interface status = %d, response = %s", response.Code, response.Body.String())
	}
	if len(a.calls.History) != 1 || a.calls.History[0].ID != "keep" {
		t.Fatalf("Call queue error after confirmation: %#v", a.calls.History)
	}
}

func TestUCS2RoundTripAndSplit(t *testing.T) {
	value := "Verification code 123456, test 🙂"
	encoded := encodeUCS2(value)
	if decoded := decodeMaybeUCS2(encoded); decoded != value {
		t.Fatalf("UCS2 round trip = %q, expect %q", decoded, value)
	}
	segments := splitUCS2("A🙂B", 2)
	if len(segments) != 3 || segments[0] != "A" || segments[1] != "🙂" || segments[2] != "B" {
		t.Fatalf("Proxy pair split error: %#v", segments)
	}
}

func TestParseTextModeSMS(t *testing.T) {
	response := "+CMGL: 7,\"REC READ\",\"002B0038003600310033003800300030003100330038003000300030\",,\"26/08/15,12:34:56+32\"\r\n" +
		"9A8C8BC17801662F003100320033003400350036\r\nOK\r\n"
	items := parseTextModeSMS(response, "ME")
	if len(items) != 1 {
		t.Fatalf("Number of SMS = %d, Expected 1", len(items))
	}
	message := items[0].Message
	if message.Sender != "+8613800138000" || message.Content != "\u9a8c\u8bc1\u7801\u662f123456" || message.Code != "123456" {
		t.Fatalf("Text message parsing error: %#v", message)
	}
	_, offset := message.Timestamp.Zone()
	if offset != 8*60*60 {
		t.Fatalf("SMS time zone offset = %d, expect 28800", offset)
	}
	if message.DeliveryID == "" || !containsStoredSMS(items, items[0]) {
		t.Fatalf("SMS Delivery Identifier or De-Restate Error: %#v", items[0])
	}
}

func TestParseModemFields(t *testing.T) {
	if got := parseSignalDBM("+CSQ: 29,99\r\nOK"); got == nil || *got != -55 {
		t.Fatalf("Signal Resolution = %v, Expected -55", got)
	}
	mode, band := parseNetworkInfo(`+QNWINFO: "FDD LTE","46001","LTE BAND 3",1650`)
	if mode != "FDD LTE" || band != "BAND 3" {
		t.Fatalf("Network resolution mode=%q band=%q", mode, band)
	}
	if got := normalizeOperator("CHN-UNICOM"); got != "China Unicom" {
		t.Fatalf("Carrier normalization = %q", got)
	}
}

func TestGPSRefreshExecutesQGPSLOCWhenEnabled(t *testing.T) {
	var commands []string
	a := &agent{
		gps: gpsTracker{Enabled: true},
		gpsCommand: func(command string, timeout time.Duration) (string, error) {
			commands = append(commands, command)
			return "+QGPSLOC: 120000.0,22.7261,113.8420,0.8,42.1,1,0.0,0.0,0.0,18082026,12\r\nOK", nil
		},
	}
	request := httptest.NewRequest(http.MethodPost, "/api/gps/refresh", nil)
	response := httptest.NewRecorder()

	a.gpsRefresh(response, request)

	if response.Code != http.StatusOK {
		t.Fatalf("GPS refresh status = %d, response = %s", response.Code, response.Body.String())
	}
	if len(commands) != 1 || commands[0] != "AT+QGPSLOC=2" {
		t.Fatalf("GPS refresh AT instruction=%#v, expect [AT+QGPSLOC=2]", commands)
	}
	for _, expected := range []string{`"latitude":"22.7261"`, `"longitude":"113.8420"`, `"satellites":"12"`} {
		if !strings.Contains(response.Body.String(), expected) {
			t.Fatalf("GPS refresh response missing %s: %s", expected, response.Body.String())
		}
	}
}

func TestGPSRefreshPersistsNoFixError(t *testing.T) {
	a := &agent{
		gps: gpsTracker{Enabled: true},
		gpsCommand: func(command string, timeout time.Duration) (string, error) {
			return "OK", nil
		},
	}
	request := httptest.NewRequest(http.MethodPost, "/api/gps/refresh", nil)
	response := httptest.NewRecorder()

	a.gpsRefresh(response, request)

	if response.Code != http.StatusServiceUnavailable {
		t.Fatalf("GPS no location status = %d, expect %d", response.Code, http.StatusServiceUnavailable)
	}
	if a.gps.LastError != "Please try again after the window or outside." {
		t.Fatalf("GPS No Location Error Not Written Status: %q", a.gps.LastError)
	}
}

func TestParseUSBConfigurationRefusesMalformedInput(t *testing.T) {
	valid := `+QCFG: "usbcfg",0x2C7C,0x0125,1,1,1,1,1,1,1` + "\r\nOK"
	configuration, err := parseUSBConfiguration(valid)
	if err != nil || !configuration.uacEnabled() {
		t.Fatalf("Legitimate USBCFG resolution failed: config=%#v err=%v", configuration, err)
	}
	if _, err := parseUSBConfiguration(`+QCFG: "usbcfg",0x2C7C,0x0125,1`); err == nil {
		t.Fatal("Malformed USBCFG Not Rejected")
	}
}

func TestInferQDC507USBConfigurationFromGadget(t *testing.T) {
	files := map[string]string{
		usbGadgetPath + "/idVendor":  "2c7c\n",
		usbGadgetPath + "/idProduct": "0125\n",
		usbGadgetPath + "/functions": "diag,ecm,ffs\n",
	}
	readFile := func(path string) ([]byte, error) {
		value, ok := files[path]
		if !ok {
			return nil, os.ErrNotExist
		}
		return []byte(value), nil
	}
	configuration, raw, err := inferQDC507USBConfiguration(readFile)
	if err != nil || configuration.uacEnabled() || raw != "gadget functions=diag,ecm,ffs" {
		t.Fatalf("Move mode inference error: config=%#v raw=%q err=%v", configuration, raw, err)
	}
	if got := configuration.withUAC(true); got != `AT+QCFG="usbcfg",0x2C7C,0x0125,1,1,1,1,1,1,1` {
		t.Fatalf("Mac mode command =%q", got)
	}
	files[usbGadgetPath+"/functions"] = "diag,serial,ecm,ffs,audio\n"
	configuration, _, err = inferQDC507USBConfiguration(readFile)
	if err != nil || !configuration.uacEnabled() {
		t.Fatalf("Mac mode inference error: config=%#v err=%v", configuration, err)
	}
}

func TestInferQDC507USBConfigurationRejectsUnknownHardware(t *testing.T) {
	readFile := func(path string) ([]byte, error) {
		values := map[string]string{
			usbGadgetPath + "/idVendor":  "ffff",
			usbGadgetPath + "/idProduct": "0125",
			usbGadgetPath + "/functions": "diag,ecm,ffs",
		}
		return []byte(values[path]), nil
	}
	if _, _, err := inferQDC507USBConfiguration(readFile); err == nil {
		t.Fatal("Unknown hardware should not use fixed USBCFG fallback")
	}
}

func TestPersistUSBModeMarkerTracksExplicitMacSelection(t *testing.T) {
	marker := filepath.Join(t.TempDir(), "usb-mode-mac")
	if changed, err := persistUSBModeMarker(marker, "mac"); err != nil || !changed {
		t.Fatalf("Failed to write Mac mode tag: %v", err)
	}
	if data, err := os.ReadFile(marker); err != nil || string(data) != "mac\n" {
		t.Fatalf("Mac mode tag=%q err=%v", data, err)
	}
	if changed, err := persistUSBModeMarker(marker, "mobile"); err != nil || !changed {
		t.Fatalf("Failed to remove Mac mode tag: %v", err)
	}
	if _, err := os.Stat(marker); !os.IsNotExist(err) {
		t.Fatalf("Phone mode still retains Mac tag: %v", err)
	}
}

func TestRoutesRejectPublicRemote(t *testing.T) {
	a := &agent{started: time.Now()}
	request := httptest.NewRequest("GET", "/api/health", nil)
	request.RemoteAddr = "203.0.113.9:54321"
	recorder := httptest.NewRecorder()
	a.routes(testLogger()).ServeHTTP(recorder, request)
	if recorder.Code != 403 {
		t.Fatalf("Public access status code =%d, expect 403", recorder.Code)
	}
}

func TestLegacySelfUpdateRoutesDirectClientsToInstallerService(t *testing.T) {
	a := newAgent("unused")
	request := httptest.NewRequest(http.MethodPost, "/api/system/update", strings.NewReader("legacy-package"))
	request.RemoteAddr = "127.0.0.1:10001"
	response := httptest.NewRecorder()
	a.routes(testLogger()).ServeHTTP(response, request)
	if response.Code != http.StatusGone {
		t.Fatalf("legacy update status=%d body=%s", response.Code, response.Body.String())
	}
	if !strings.Contains(response.Body.String(), "8576") {
		t.Fatalf("legacy update response does not identify installerd: %s", response.Body.String())
	}
}

func TestCoreCallAndSMSRoutesRemainAvailableForLegacyApps(t *testing.T) {
	a := newAgent("unused")
	handler := a.routes(testLogger())
	paths := []string{
		"/api/calls/status",
		"/api/calls/dial",
		"/api/calls/answer",
		"/api/calls/hangup",
		"/api/calls/audio/host/register",
		"/api/sms",
		"/api/sms/status",
		"/api/sms/send",
	}
	for _, path := range paths {
		// GET executes read-only routes and makes mutation routes return 405. Both
		// prove that the exact legacy path is registered without issuing an AT command.
		request := httptest.NewRequest(http.MethodGet, path, nil)
		request.RemoteAddr = "127.0.0.1:10001"
		response := httptest.NewRecorder()
		handler.ServeHTTP(response, request)
		if response.Code == http.StatusNotFound {
			t.Errorf("legacy core route unavailable: %s status=%d body=%s", path, response.Code, response.Body.String())
		}
	}
}

func TestDebugEndpointCapturesHTTPInputAndOutput(t *testing.T) {
	a := newAgent("unused")
	handler := a.routes(testLogger())

	platformRequest := httptest.NewRequest("GET", "/api/platform", nil)
	platformRequest.RemoteAddr = "127.0.0.1:10001"
	platformRequest.Header.Set("X-AirSIM-Trace-ID", "trace-http-platform")
	platformResponse := httptest.NewRecorder()
	handler.ServeHTTP(platformResponse, platformRequest)
	if platformResponse.Code != http.StatusOK {
		t.Fatalf("Platform Interface Status = %d", platformResponse.Code)
	}

	debugRequest := httptest.NewRequest("GET", "/?limit=50", nil)
	debugRequest.RemoteAddr = "127.0.0.1:10002"
	debugResponse := httptest.NewRecorder()
	handler.ServeHTTP(debugResponse, debugRequest)
	if debugResponse.Code != http.StatusOK {
		t.Fatalf("Debug interface status = %d, response = %s", debugResponse.Code, debugResponse.Body.String())
	}
	body := debugResponse.Body.String()
	for _, expected := range []string{`"events"`, `GET /api/platform`, `"category":"http"`, `"trace_id":"trace-http-platform"`, `"version":"` + agentVersion + `"`} {
		if !strings.Contains(body, expected) {
			t.Fatalf("Debug response missing %q: %s", expected, body)
		}
	}
}

func TestCallEventsWaitIsReleasedByMeaningfulCallChange(t *testing.T) {
	a := newAgent("unused")
	request := httptest.NewRequest(http.MethodGet, "/api/calls/events?after=0&timeout_ms=500", nil)
	response := httptest.NewRecorder()
	done := make(chan struct{})
	go func() {
		a.callEvents(response, request)
		close(done)
	}()

	select {
	case <-done:
		t.Fatal("Long Polls Return Early Before Call Status Change")
	case <-time.After(20 * time.Millisecond):
	}

	a.applyCallPoll([]parsedCall{{Index: 1, Direction: "incoming", State: "incoming", Number: "10086"}}, time.Now())
	select {
	case <-done:
	case <-time.After(300 * time.Millisecond):
		t.Fatal("Call Status Change No Wake Long Poll")
	}

	if response.Code != http.StatusOK {
		t.Fatalf("unexpected status: %d body=%s", response.Code, response.Body.String())
	}
	var payload struct {
		Active   *callRecord `json:"active"`
		Revision uint64      `json:"revision"`
	}
	if err := json.Unmarshal(response.Body.Bytes(), &payload); err != nil {
		t.Fatal(err)
	}
	if payload.Active == nil || payload.Active.Number != "10086" || payload.Revision == 0 {
		t.Fatalf("unexpected event payload: %+v", payload)
	}
}

func TestAgentEventsWaitIsReleasedByNewSMS(t *testing.T) {
	a := newAgent("unused")
	request := httptest.NewRequest(http.MethodGet, "/api/events?after=0&timeout_ms=500", nil)
	response := httptest.NewRecorder()
	done := make(chan struct{})
	go func() {
		a.agentEvents(response, request)
		close(done)
	}()

	select {
	case <-done:
		t.Fatal("Unified event awaits early return before new text messages arrive")
	case <-time.After(20 * time.Millisecond):
	}

	message := storedSMS{
		Index:  7,
		Memory: "SM",
		Message: smsMessage{
			Sender: "+8610010", Content: "Test text messages", Timestamp: time.Now(), DeliveryID: "SM-7-test",
		},
	}
	a.mergeSMS([]storedSMS{message})

	select {
	case <-done:
	case <-time.After(300 * time.Millisecond):
		t.Fatal("New SMS No Wake Up Uniform Event Waits")
	}

	if response.Code != http.StatusOK {
		t.Fatalf("Uniform event status = %d, response = %s", response.Code, response.Body.String())
	}
	var payload struct {
		Revision    uint64 `json:"revision"`
		SMSRevision uint64 `json:"sms_revision"`
		SMSPending  int    `json:"sms_pending"`
	}
	if err := json.Unmarshal(response.Body.Bytes(), &payload); err != nil {
		t.Fatal(err)
	}
	if payload.Revision == 0 || payload.SMSRevision == 0 || payload.SMSPending != 1 {
		t.Fatalf("Unified SMS Event Load Error: %+v", payload)
	}
}

func TestDuplicateSMSDoesNotProduceAnotherEvent(t *testing.T) {
	a := newAgent("unused")
	message := storedSMS{
		Index:  7,
		Memory: "SM",
		Message: smsMessage{
			Sender: "+8610010", Content: "Test text messages", Timestamp: time.Now(), DeliveryID: "SM-7-test",
		},
	}
	a.mergeSMS([]storedSMS{message})
	firstEventRevision := a.eventRevision
	firstSMSRevision := a.smsRevision

	a.mergeSMS([]storedSMS{message})

	if a.eventRevision != firstEventRevision || a.smsRevision != firstSMSRevision {
		t.Fatalf(
			"Repeated SMS incorrectly produces events: event=%d-›%d sms=%d-›%d",
			firstEventRevision, a.eventRevision, firstSMSRevision, a.smsRevision,
		)
	}
}

func TestCallPollIntervalUsesURCAndActiveState(t *testing.T) {
	if got := callPollInterval(true, false); got != 30*time.Second {
		t.Fatalf("URC idle calibration interval = %s, expect 30s", got)
	}
	if got := callPollInterval(false, false); got != 5*time.Second {
		t.Fatalf("No URC Idle Bottom Interval =%s, expect 5s", got)
	}
	if got := callPollInterval(true, true); got != 2*time.Second {
		t.Fatalf("Calibration interval during call =%s, expect 2s", got)
	}
}

func TestATKeepaliveRetriesOnceAfterIdlePortTimeout(t *testing.T) {
	attempts := 0
	err := probeATWithRecovery(func(command string, timeout time.Duration) (string, error) {
		attempts++
		if command != "AT" {
			t.Fatalf("Keep command =%q, expect AT", command)
		}
		if attempts == 1 {
			return "", errors.New("Wait for AT response timeout")
		}
		return "OK", nil
	})

	if err != nil {
		t.Fatalf("Second probe after port reopening should be restored: %v", err)
	}
	if attempts != 2 {
		t.Fatalf("Number of AT recovery attempts = %d, expect 2", attempts)
	}
}

func TestATKeepaliveDoesNotRepeatHealthyProbe(t *testing.T) {
	attempts := 0
	err := probeATWithRecovery(func(command string, timeout time.Duration) (string, error) {
		attempts++
		return "OK", nil
	})

	if err != nil || attempts != 1 {
		t.Fatalf("Health AT detection should not be repeated: attempts=%d err=%v", attempts, err)
	}
}

func TestSMSNoticeOverflowRequestsFullRescan(t *testing.T) {
	a := newAgent("unused")
	for index := 0; index < cap(a.smsNotices); index++ {
		a.enqueueSMSNotice(smsStorageRef{Memory: "SM", Index: index})
	}
	a.enqueueSMSNotice(smsStorageRef{Memory: "SM", Index: 99})

	if !a.smsRescanRequested {
		t.Fatal("No full calibration requested after SMS URC queue overflow")
	}
}

func TestDebugLogBoundsPayloadAndEventCount(t *testing.T) {
	var log debugLog
	large := strings.Repeat("x", debugMaxPayload+100)
	for index := 0; index < debugMaxEvents+20; index++ {
		log.add("test", "rx", "event", large, nil)
	}
	events, latest, storedBytes := log.snapshot(0, debugMaxEvents)
	if len(events) == 0 || len(events) > debugMaxEvents {
		t.Fatalf("Number of loop log events = %d", len(events))
	}
	if latest != debugMaxEvents+20 || storedBytes > debugMaxStoredBytes {
		t.Fatalf("Ring log boundary error: latest=%d bytes=%d", latest, storedBytes)
	}
	if !strings.Contains(events[len(events)-1].Payload, "[truncated]") {
		t.Fatal("Extra long debug load unlabeled truncated")
	}
}

func testLogger() *log.Logger {
	return log.New(io.Discard, "", 0)
}

func TestNormalizeKnownEUICCAID(t *testing.T) {
	got, err := normalizeKnownEUICCAID("a06573746b6d65ffff4953442d522031")
	if err != nil || got != "A06573746B6D65FFFF4953442D522031" {
		t.Fatalf("eUICC 2 AID normalization failed: got=%q err=%v", got, err)
	}
	if _, err := normalizeKnownEUICCAID("A000000001"); err == nil {
		t.Fatal("Unverified AID Not Rejected")
	}
}

func TestCGLAResponsePattern(t *testing.T) {
	response := `AT+CGLA=1,10,"80E2910000"` + "\r\n+CGLA: 4,\"9000\"\r\nOK"
	match := cglaResponsePattern.FindStringSubmatch(response)
	if len(match) != 2 || match[1] != "9000" {
		t.Fatalf("CGLA Response Parsing Error: %#v", match)
	}
}

func TestPhysicalSIMESIMProbeError(t *testing.T) {
	err := errors.New("No eUICC found: Opening eUICC logical channel failed: AT instruction failed: ERROR")
	if !isPhysicalSIMESIMProbeError(err) {
		t.Fatal("CCHO ERROR of entity SIM should be recognized as card type result")
	}
	if isPhysicalSIMESIMProbeError(errors.New("Read the eUICC timeout")) {
		t.Fatal("Common communication errors must not be misidentified as entity SIM")
	}
}

func TestProfilePayloadKeepsEUICCState(t *testing.T) {
	iccid, err := sgp22.NewICCID("8944305293607172968")
	if err != nil {
		t.Fatal(err)
	}
	payload := profilePayload(&sgp22.ProfileInfo{
		ICCID:               iccid,
		ProfileState:        sgp22.ProfileEnabled,
		ProfileNickname:     "CTExcel eSIM",
		ServiceProviderName: "CTExcel",
		ProfileClass:        sgp22.ProfileClassOperational,
	})
	if payload.ICCID != "8944305293607172968" || payload.State != 1 || payload.StateText != "Enabled" {
		t.Fatalf("Profile mapping error: %#v", payload)
	}
}

func TestParseVoicePCMStatsUsesLatestCompleteLine(t *testing.T) {
	logData := []byte(
		"mavo-pcm-bridge[stats]: uplink_bytes=320 uplink_frames=1 uplink_peak=12 downlink_bytes=640 downlink_frames=2 downlink_peak=34 downlink_dropped_frames=0\n" +
			"qdc507-agent[event]: time=2026-08-16T00:00:00Z still-running\n" +
			"mavo-pcm-bridge[stats]: uplink_bytes=960 uplink_frames=3 uplink_peak=1234 downlink_bytes=1280 downlink_frames=4 downlink_peak=2345 downlink_dropped_frames=2\n",
	)
	stats, ok := parseVoicePCMStats(logData)
	if !ok {
		t.Fatal("Not parsed to speech Audio Bridge stats")
	}
	if stats.UplinkBytes != 960 || stats.UplinkFrames != 3 || stats.UplinkPeak != 1234 {
		t.Fatalf("Uplink statistical parsing error: %#v", stats)
	}
	if stats.DownlinkBytes != 1280 || stats.DownlinkFrames != 4 ||
		stats.DownlinkPeak != 2345 || stats.DownlinkDroppedFrame != 2 {
		t.Fatalf("Downline statistical parsing error: %#v", stats)
	}
}

func TestVoiceRouteMarkersRequireD4AndNetworkBridge(t *testing.T) {
	data := []byte("mavo-pcm-bridge[info]: network Audio Bridge listening on 192.168.225.1:7580\n" +
		"mavo-pcm-bridge[info]: network Audio Bridge client connected\n" +
		"mavo-pcm-bridge[info]: bridge active on 192.168.225.1:7580\n")
	if voiceRouteLogReady(data) {
		t.Fatal("Logs missing D4 route session should not be judged as full route")
	}
	data = append(data, []byte("mavo-pcm-bridge[info]: VoLTE route session active on hw:0,4\n")...)
	if !voiceRouteLogReady(data) {
		t.Fatal("D4 route session should be considered a complete route when fully marked with the network bridge")
	}
}

func TestVoiceRoutePhaseSeparatesListenerFromClient(t *testing.T) {
	listening := []byte("mavo-pcm-bridge[info]: VoLTE route session active on hw:0,4\n" +
		"mavo-pcm-bridge[info]: network Audio Bridge listening on 192.168.225.1:7580\n")
	if !voiceRouteListeningLogReady(listening) {
		t.Fatal("7580 listener marker should be independently observable")
	}
	if voiceRouteLogReady(listening) {
		t.Fatal("listener readiness must not be reported as a completed Audio Bridge handshake")
	}
	connected := append(listening,
		[]byte("mavo-pcm-bridge[info]: network Audio Bridge client connected\n"+
			"mavo-pcm-bridge[info]: bridge active on 192.168.225.1:7580\n")...)
	if !voiceRouteLogReady(connected) {
		t.Fatal("full route should be ready after handshake and worker startup")
	}
}

func TestVoiceListenerReadyTimeoutAllowsHelperStartup(t *testing.T) {
	// Here only waits for helper to create listening, no longer waits for future client connections.
	if voiceListenerReadyTimeout < 5*time.Second {
		t.Fatalf("Network Audio Bridge listening wait time = %s, at least 5s required", voiceListenerReadyTimeout)
	}
}

func TestVoiceRouteStartLeaseDoesNotBlockStateSnapshots(t *testing.T) {
	tracker := voiceTracker{}
	release, started := tracker.beginRouteStart(time.Now())
	if !started {
		t.Fatal("First Voice Bridge Start-Up Should Get Lifecycle Lease")
	}
	defer release()

	done := make(chan voiceRouteSnapshot, 1)
	go func() { done <- tracker.snapshot() }()
	select {
	case snapshot := <-done:
		if !snapshot.Starting {
			t.Fatal("Snapshots during cold start should show starting")
		}
	case <-time.After(100 * time.Millisecond):
		t.Fatal("Voice bridge cold start must not block status and diagnostic queries")
	}
}

func TestVoiceRouteStartLeaseSerializesConcurrentStarts(t *testing.T) {
	tracker := voiceTracker{}
	release, started := tracker.beginRouteStart(time.Now())
	if !started {
		t.Fatal("First Voice Bridge Launch Should Be Successful")
	}
	defer release()
	if _, duplicate := tracker.beginRouteStart(time.Now()); duplicate {
		t.Fatal("No second D4/D5/D6 route can be started when cold start is already underway")
	}
}

func TestStopVoiceRouteIsIdempotentWhileCleanupIsRunning(t *testing.T) {
	a := &agent{}
	a.voice.stopping = true

	a.stopVoiceRoute()

	a.voice.mu.Lock()
	stillStopping := a.voice.stopping
	a.voice.mu.Unlock()
	if !stillStopping {
		t.Fatal("concurrent second voice cleanup shall not take over or end the first cleanup early")
	}
}

func TestSamsungStopVoiceRouteNeverTouchesQDC507Media(t *testing.T) {
	original := stopVoiceMediaRouteForLifecycle
	defer func() { stopVoiceMediaRouteForLifecycle = original }()
	stops := 0
	stopVoiceMediaRouteForLifecycle = func() { stops++ }

	withoutPCM := &agent{}
	withoutPCM.stopVoiceRoute()
	if stops != 0 {
		t.Fatalf("Denial path of Audio Bridge not started should not clean media, actual =%d", stops)
	}

	withPCM := &agent{voiceBackend: voiceBackendConfig{kind: voiceBackendSamsungAndroid}}
	withPCM.voice.mediaRouteStarted = true
	withPCM.stopVoiceRoute()
	if stops != 0 {
		t.Fatalf("QDC507 media cleanup must not be performed when Samsung Audio Bridge stops, actual=%d", stops)
	}
	if withPCM.voice.mediaRouteStarted {
		t.Fatal("MediaRouteStarted must be reset after cleanup")
	}
}

func TestModuleUpdateModeAllowsSignedRepairAndDowngrade(t *testing.T) {
	if shouldInstallModuleVersion("0.3.38", "0.3.38", "normal") {
		t.Fatal("normal mode must not reinstall the same version")
	}
	if !shouldInstallModuleVersion("0.3.38", "0.3.38", "repair") {
		t.Fatal("repair mode must reinstall the same version")
	}
	if !shouldInstallModuleVersion("0.3.38", "0.3.37", "repair") {
		t.Fatal("explicit repair mode must allow a signed downgrade")
	}
	if shouldInstallModuleVersion("0.3.38", "0.3.37", "normal") {
		t.Fatal("automatic normal mode must not downgrade")
	}
}

func TestModuleUpdateDeltaStagesOnlyChangedPayloads(t *testing.T) {
	root := t.TempDir()
	matching := []byte("already-installed")
	changed := []byte("old-runtime")
	matchingDigest := sha256.Sum256(matching)
	newDigest := sha256.Sum256([]byte("new-runtime"))
	manifest := moduleUpdateManifest{Files: []moduleUpdateFile{
		{Name: "matching", Target: "bin/matching", SHA256: hex.EncodeToString(matchingDigest[:]), Size: int64(len(matching))},
		{Name: "changed", Target: "bin/changed", SHA256: hex.EncodeToString(newDigest[:]), Size: 11},
		{Name: "missing", Target: "bin/missing", SHA256: strings.Repeat("a", 64), Size: 7},
	}}
	if err := os.MkdirAll(filepath.Join(root, "bin"), 0o700); err != nil {
		t.Fatal(err)
	}
	if err := os.WriteFile(filepath.Join(root, "bin/matching"), matching, 0o600); err != nil {
		t.Fatal(err)
	}
	if err := os.WriteFile(filepath.Join(root, "bin/changed"), changed, 0o600); err != nil {
		t.Fatal(err)
	}

	files, err := moduleUpdateFilesRequiringReplacement(manifest, root)
	if err != nil {
		t.Fatal(err)
	}
	if len(files) != 2 || files[0].Name != "changed" || files[1].Name != "missing" {
		t.Fatalf("delta files=%+v, want changed and missing only", files)
	}
}

func TestModuleUpdateStateUsesStableWireFields(t *testing.T) {
	encoded, err := json.Marshal(moduleUpdateState{
		OperationID: "update-1", Mode: "repair", Phase: "installing",
		InstalledVersion: "0.3.38", TargetVersion: "0.3.39",
		Progress: 55, Message: "It is being installed", UpdatedAt: time.Unix(1, 0).UTC(),
	})
	if err != nil {
		t.Fatal(err)
	}
	for _, field := range []string{
		`"operation_id":"update-1"`, `"mode":"repair"`,
		`"phase":"installing"`, `"installed_version":"0.3.38"`,
		`"target_version":"0.3.39"`, `"progress":55`,
	} {
		if !strings.Contains(string(encoded), field) {
			t.Fatalf("missing %s in %s", field, encoded)
		}
	}
}

func TestModuleUpdateLogOmitsEmptyErrorField(t *testing.T) {
	success := formatModuleUpdateLogLine("completed", 100, "New Agent Health Check Passed", "")
	if strings.Contains(success, "error=") {
		t.Fatalf("Success logs should not contain empty error fields: %q", success)
	}
	failure := formatModuleUpdateLogLine("failed", 100, "Failed installation", "no space left on device")
	if !strings.Contains(failure, "error=no space left on device") {
		t.Fatalf("Failure log must keep true error: %q", failure)
	}
}

func TestModuleUpdateCompletionRecoversAfterStartupRemovedPendingMarker(t *testing.T) {
	state := moduleUpdateState{
		OperationID:      "update-restart-race",
		Mode:             "repair",
		Phase:            "restarting",
		InstalledVersion: "0.3.41",
		TargetVersion:    "0.3.42",
		Progress:         80,
		Message:          "Agent is installed and is restarting safely",
	}

	completed, ok := completedModuleUpdateState(state, "0.3.42", false)
	if !ok {
		t.Fatal("When the new agent is healthy and the version matches, the installation should be completed even if the startup script clears the pending mark first")
	}
	if completed.Phase != "completed" || completed.Progress != 100 {
		t.Fatalf("Completed status =%+v, expect completed/100", completed)
	}
}

func TestModuleUpdateCompletionWaitsForStartupToRemovePendingMarker(t *testing.T) {
	state := moduleUpdateState{
		OperationID:      "update-still-starting",
		Mode:             "repair",
		Phase:            "restarting",
		InstalledVersion: "0.3.39",
		TargetVersion:    "0.3.43",
		Progress:         80,
		Message:          "Agent is installed and is restarting safely",
	}

	if _, ok := completedModuleUpdateState(state, "0.3.43", true); ok {
		t.Fatal("When the startup script still retains the pending rollback tag, it cannot be installed with version number false positives alone")
	}
}

func TestModuleUpdateCompletionDoesNotConfirmDifferentRunningVersion(t *testing.T) {
	state := moduleUpdateState{
		OperationID:   "update-rollback",
		Phase:         "restarting",
		TargetVersion: "0.3.42",
		Progress:      80,
	}

	if _, ok := completedModuleUpdateState(state, "0.3.41", false); ok {
		t.Fatal("Run Agent version cannot falsely indicate completion of installation when inconsistent with target version")
	}
}

func TestCleanupStaleModuleUpdateArtifactsPreservesPendingRollback(t *testing.T) {
	root := t.TempDir()
	temporaryRoot := filepath.Join(root, "tmp")
	dataRoot := filepath.Join(root, "airsim")
	backupRoot := filepath.Join(dataRoot, "backup")
	for _, path := range []string{
		temporaryRoot,
		backupRoot,
		filepath.Join(dataRoot, ".update-stage-stale"),
		filepath.Join(backupRoot, "app-update-stale"),
		filepath.Join(backupRoot, "app-update-pending"),
	} {
		if err := os.MkdirAll(path, 0o700); err != nil {
			t.Fatal(err)
		}
	}
	staleUpload := filepath.Join(temporaryRoot, "airsim-update-stale.tar.gz")
	if err := os.WriteFile(staleUpload, []byte("stale"), 0o600); err != nil {
		t.Fatal(err)
	}
	marker := filepath.Join(dataRoot, "update-pending")
	pending := filepath.Join(backupRoot, "app-update-pending")
	if err := os.WriteFile(marker, []byte(pending+"\n"), 0o600); err != nil {
		t.Fatal(err)
	}

	if err := cleanupStaleModuleUpdateArtifacts(dataRoot, temporaryRoot, marker); err != nil {
		t.Fatal(err)
	}

	for _, removed := range []string{
		staleUpload,
		filepath.Join(dataRoot, ".update-stage-stale"),
		filepath.Join(backupRoot, "app-update-stale"),
	} {
		if _, err := os.Stat(removed); !os.IsNotExist(err) {
			t.Fatalf("expected stale artifact to be removed: %s", removed)
		}
	}
	if _, err := os.Stat(pending); err != nil {
		t.Fatalf("pending rollback must be preserved: %v", err)
	}
}

func TestLifecyclePhaseForModemState(t *testing.T) {
	tests := map[string]string{
		"incoming": "ringing",
		"waiting":  "ringing",
		"dialing":  "connecting",
		"alerting": "connecting",
		"active":   "active",
		"held":     "active",
		"idle":     "",
	}
	for state, want := range tests {
		if got := lifecyclePhaseForModemState(state); got != want {
			t.Errorf("state=%s phase=%s, want %s", state, got, want)
		}
	}
}
