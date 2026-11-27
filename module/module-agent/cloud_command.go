package main

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"net/url"
	"regexp"
	"strings"
	"time"
)

var cloudCommandIDPattern = regexp.MustCompile(`^[0-9a-fA-F]{8}-[0-9a-fA-F-]{27,36}$`)

type cloudCommandCall struct {
	AgentID        string `json:"agent_id,omitempty"`
	CallID         string `json:"call_id"`
	CallUUID       string `json:"call_uuid"`
	Generation     uint64 `json:"generation,omitempty"`
	CallSecret     string `json:"call_secret"`
	RelayURL       string `json:"relay_url"`
	Direction      string `json:"direction"`
	MediaTransport string `json:"media_transport,omitempty"`
}

type cloudDeviceCommand struct {
	TargetAgentID string            `json:"target_agent_id,omitempty"`
	CommandID     string            `json:"command_id"`
	Type          string            `json:"type"`
	Action        string            `json:"action,omitempty"`
	TraceID       string            `json:"trace_id,omitempty"`
	Owner         string            `json:"owner,omitempty"`
	ExpiresAt     string            `json:"expires_at"`
	Number        string            `json:"number"`
	Message       string            `json:"message,omitempty"`
	Call          *cloudCommandCall `json:"call,omitempty"`
}

type cloudCommandResult struct {
	CommandID string         `json:"command_id"`
	Status    string         `json:"status"`
	Result    map[string]any `json:"result,omitempty"`
	Error     string         `json:"error,omitempty"`
}

func cloudCommandURL(registration pushRegistration) (string, error) {
	relay, err := url.Parse(strings.TrimSpace(registration.RelayURL))
	if err != nil || relay.Scheme != "https" || relay.Host == "" || relay.User != nil {
		return "", errors.New("Public commands must use a credentialless HTTPS Relay")
	}
	if registration.DeviceID == "" || registration.DeviceSecret == "" {
		return "", errors.New("Public command device identity is invalid")
	}
	if !validCommandAgentID(registration.AndroidAgentID) {
		return "", errors.New("Android Agent identity to be filled in the original pairing configuration")
	}
	relay.Scheme = "wss"
	relay.Path = "/v2/devices/" + registration.DeviceID + "/commands/connect"
	relay.RawPath = "/v2/devices/" + url.PathEscape(registration.DeviceID) + "/commands/connect"
	query := url.Values{}
	query.Set("agent_id", registration.AndroidAgentID)
	relay.RawQuery = query.Encode()
	return relay.String(), nil
}

func cloudCommandReconnectDelay(failures int) time.Duration {
	if failures < 1 {
		failures = 1
	}
	delay := 3 * time.Second
	for attempt := 1; attempt < failures && delay < 60*time.Second; attempt++ {
		delay *= 2
	}
	if delay > 60*time.Second {
		return 60 * time.Second
	}
	return delay
}

func (a *agent) cloudCommandLoop() {
	failures := 0
	for {
		relayEpoch := a.push.relayGate.generation()
		registration, ready := a.push.commandRegistration()
		if !ready {
			failures = 0
			time.Sleep(3 * time.Second)
			continue
		}
		a.push.mu.Lock()
		remaining := time.Until(a.push.commandRetryAt)
		a.push.mu.Unlock()
		if remaining > 0 {
			if remaining > 2*time.Second {
				remaining = 2 * time.Second
			}
			time.Sleep(remaining)
			continue
		}
		endpoint, err := cloudCommandURL(registration)
		if err != nil {
			a.debug.add("cloud-command", "error", "Public command address is invalid", err.Error(), nil)
			failures++
			time.Sleep(cloudCommandReconnectDelay(failures))
			continue
		}
		if err := a.syncCloudCommandsOnce(); err != nil {
			failures++
			a.push.commandFailedFor(&registration, failures, err)
			continue
		}
		ctx, cancel := context.WithCancel(context.Background())
		socket, err := a.dialRelayWebSocket(ctx, endpoint, registration.DeviceSecret, relayEpoch)
		if err != nil {
			cancel()
			a.debug.add("cloud-command", "error", "Connecting public command channel failed", err.Error(), nil)
			failures++
			a.push.commandFailedFor(&registration, failures, err)
			continue
		}
		connectedAt := time.Now()
		a.push.mu.Lock()
		currentRegistration, ready := a.push.commandRegistrationLocked()
		if !sameCommandRegistration(currentRegistration, registration) || !ready {
			a.push.mu.Unlock()
			_ = socket.Close()
			cancel()
			continue
		}
		a.push.commandConnected = true
		a.push.commandSocket = socket
		a.push.mu.Unlock()
		a.debug.add("cloud-command", "event", "Public dial and SMS channel connected", "", nil)
		err = a.serveCloudCommands(ctx, socket, registration)
		a.push.mu.Lock()
		a.push.commandConnected = false
		a.push.commandSocket = nil
		a.push.mu.Unlock()
		_ = socket.Close()
		cancel()
		if time.Since(connectedAt) >= time.Minute {
			failures = 0
		} else {
			failures++
		}
		a.push.commandFailedFor(&registration, failures, err)
	}
}

func (a *agent) syncCloudCommandsOnce() error {
	registration, ready := a.push.commandRegistration()
	if !ready {
		return nil
	}
	if !a.push.beginCommandPull(time.Now()) {
		return nil
	}
	commands, err := a.push.pullCommandsFor(registration)
	if err != nil {
		a.push.commandFailedFor(&registration, 1, err)
		return err
	}
	for _, command := range commands {
		result := a.executeCloudCommandFor(command, &registration)
		current, ready := a.push.commandRegistration()
		if !ready || !sameCommandRegistration(current, registration) || result.Error == "command_configuration_changed" {
			return nil
		}
		if err := a.push.completeCommandFor(registration, result); err != nil {
			return fmt.Errorf("Write back command result failed: %w", err)
		}
	}
	return nil
}

func (a *agent) serveCloudCommands(ctx context.Context, socket *cloudWebSocket, registration pushRegistration) error {
	keepaliveDone := make(chan struct{})
	go func() {
		ticker := time.NewTicker(20 * time.Second)
		defer ticker.Stop()
		for {
			select {
			case <-ctx.Done():
				return
			case <-keepaliveDone:
				return
			case <-ticker.C:
				current, ready := a.push.commandRegistration()
				if !ready || !sameCommandRegistration(current, registration) {
					_ = socket.conn.Close()
					return
				}
				if err := socket.writeMessage(cloudOpcodePing, []byte("command-keepalive")); err != nil {
					_ = socket.Close()
					return
				}
			}
		}
	}()
	defer close(keepaliveDone)
	for ctx.Err() == nil {
		opcode, payload, err := socket.ReadMessage()
		if err != nil {
			return err
		}
		if opcode != cloudOpcodeText {
			continue
		}
		var command cloudDeviceCommand
		if err := json.Unmarshal(payload, &command); err != nil {
			continue
		}
		current, ready := a.push.commandRegistration()
		if !ready || !sameCommandRegistration(current, registration) {
			return errors.New("command configuration changed")
		}
		result := a.executeCloudCommandFor(command, &registration)
		encoded, _ := json.Marshal(result)
		if err := socket.WriteText(encoded); err != nil {
			return err
		}
	}
	return ctx.Err()
}

func sameCommandRegistration(a, b pushRegistration) bool {
	return sameCommandIdentity(a, b) && a.commandEpoch == b.commandEpoch && a.relayEpoch == b.relayEpoch
}

func sameCommandIdentity(a, b pushRegistration) bool {
	return a.RelayURL == b.RelayURL && a.DeviceID == b.DeviceID && a.DeviceSecret == b.DeviceSecret && a.AndroidAgentID == b.AndroidAgentID
}

func (a *agent) executeCloudCommand(command cloudDeviceCommand) cloudCommandResult {
	return a.executeCloudCommandFor(command, nil)
}

func (a *agent) executeCloudCommandFor(command cloudDeviceCommand, origin *pushRegistration) cloudCommandResult {
	ctx := context.Background()
	if a.push != nil && a.push.relayGate != nil {
		epoch := a.push.relayGate.generation()
		if origin != nil {
			epoch = origin.relayEpoch
		}
		operation, release, err := a.push.relayGate.acquire(ctx, epoch)
		if err != nil {
			return cloudCommandResult{CommandID: command.CommandID, Status: "failed", Error: "pure_local_relay_disabled"}
		}
		defer release()
		ctx = operation
	}
	a.cloudCommandExecMu.Lock()
	defer a.cloudCommandExecMu.Unlock()
	if ctx.Err() != nil {
		return cloudCommandResult{CommandID: command.CommandID, Status: "failed", Error: "pure_local_relay_disabled"}
	}
	if a.push != nil {
		current, ready := a.push.commandRegistration()
		if origin != nil && (!ready || !sameCommandRegistration(current, *origin)) {
			return cloudCommandResult{CommandID: command.CommandID, Status: "failed", Error: "command_configuration_changed"}
		}
		if !validCommandAgentID(command.TargetAgentID) || command.TargetAgentID != current.AndroidAgentID {
			return cloudCommandResult{CommandID: command.CommandID, Status: "failed", Error: "command_target_mismatch"}
		}
	}
	if !cloudCommandIDPattern.MatchString(command.CommandID) {
		return cloudCommandResult{CommandID: command.CommandID, Status: "failed", Error: "Cloud Command ID is invalid"}
	}
	if result, exists := a.cachedCloudCommandResult(command.CommandID); exists {
		return result
	}

	if expiry, err := time.Parse(time.RFC3339Nano, command.ExpiresAt); err != nil || time.Now().After(expiry) {
		return a.rememberCloudCommandResult(cloudCommandResult{
			CommandID: command.CommandID, Status: "failed", Error: "Cloud command expired",
		})
	}
	result := cloudCommandResult{CommandID: command.CommandID, Status: "completed"}
	switch command.Type {
	case "dial":
		value, err := a.dialNumber(command.Number)
		if err != nil {
			result.Status, result.Error = "failed", err.Error()
			break
		}
		result.Result = value
		if command.Call == nil || command.Call.Direction != "outgoing" {
			result.Status, result.Error = "failed", "Public Outcall Media Credentials Missing"
			break
		}
		a.startCloudCall(cloudCallDescriptor{
			CallID: command.Call.CallID, CallUUID: command.Call.CallUUID,
			Generation: command.Call.Generation,
			CallSecret: command.Call.CallSecret, RelayURL: command.Call.RelayURL,
			Direction: "outgoing", MediaTransport: command.Call.MediaTransport, StartedAt: time.Now(),
		})
	case "send_sms":
		segments, err := a.sendSMSMessage(command.Number, command.Message)
		if err != nil {
			result.Status, result.Error = "failed", err.Error()
			break
		}
		result.Result = map[string]any{"sent": true, "segments": segments}
	case "dtmf":
		if command.Call != nil || command.TargetAgentID != "" {
			if _, err := a.validateCloudCallCommand(command); err != nil {
				result.Status, result.Error = "failed", err.Error()
				break
			}
		}
		if err := a.sendDTMFDigit(command.Number); err != nil {
			result.Status, result.Error = "failed", err.Error()
			break
		}
		result.Result = map[string]any{"sent": true}
	case "call_control":
		descriptor, err := a.validateCloudCallCommand(command)
		if err != nil {
			result.Status, result.Error = "failed", err.Error()
			break
		}
		fields := cloudCallTraceFields(descriptor, cloudCallAction{
			Action: command.Action, CallID: descriptor.CallID, CallUUID: descriptor.CallUUID,
			Generation: descriptor.Generation, CommandID: command.CommandID,
			TraceID: command.TraceID, Owner: command.Owner,
		})
		a.debug.add("cloud-call-control", "received", "Independent control channel receives call command", "", fields)
		if a.profile.AndroidTelecom {
			androidAction := command.Action
			if androidAction == "rescue_hangup" {
				androidAction = "end"
			}
			androidResult := a.executeAndroidCallCommandForID(command.CommandID, androidAction, descriptor.CallID)
			if !androidResult.Success {
				result.Status, result.Error = "failed", androidResult.Error
				a.debug.add("cloud-call-control", "failed", "Android Telecom Command Failed", androidResult.Error, fields)
				break
			}
			switch command.Action {
			case "answer":
				result.Result = map[string]any{"answered": true, "android_confirmed": true}
			case "end", "reject", "rescue_hangup":
				result.Result = map[string]any{"ended": true, "android_confirmed": true}
				a.retireCloudCallDescriptor(descriptor)
				if a.push != nil {
					go func() { _ = a.push.sendCallOwner(descriptor.CallID, descriptor.CallUUID, command.Owner, "ended") }()
				}
			default:
				result.Status, result.Error = "failed", "Unsupported public call control actions"
			}
			break
		}
		switch command.Action {
		case "end", "reject", "rescue_hangup":
			a.debug.add("cloud-call-control", "modem_executing", "Perform a hang-up and confirm baseband status", "AT+CHUP (back when failed) → AT+CLCC", fields)
			attempts, lastCLCC, hangupErr := a.hangupCallConfirmed()
			if hangupErr != nil {
				result.Status, result.Error = "failed", hangupErr.Error()
				a.debug.add("cloud-call-control", "failed", "Standalone channel hang-up not confirmed by CLCC", hangupErr.Error(), fields)
				break
			}
			fields["clcc_attempts"] = fmt.Sprintf("%d", attempts)
			result.Result = map[string]any{
				"ended": true, "modem_confirmed": true,
				"clcc_attempts": attempts, "last_clcc": lastCLCC,
			}
			a.debug.add("cloud-call-control", "completed", "Independent channel hang-up confirmed by CLCC", lastCLCC, fields)
			a.retireCloudCallDescriptor(descriptor)
			if a.push != nil {
				go func() { _ = a.push.sendCallOwner(descriptor.CallID, descriptor.CallUUID, command.Owner, "ended") }()
			}
		case "answer":
			if err := a.answerCall(); err != nil {
				result.Status, result.Error = "failed", err.Error()
				break
			}
			result.Result = map[string]any{"answered": true}
		default:
			result.Status, result.Error = "failed", "Unsupported public call control actions"
		}
	default:
		result.Status, result.Error = "failed", fmt.Sprintf("Unsupported cloud command: %s", command.Type)
	}
	return a.rememberCloudCommandResult(result)
}

func (a *agent) executeAndroidCallCommand(commandID, action string) androidCommandResult {
	return a.executeAndroidCallCommandWithNumber(commandID, action, "")
}

func (a *agent) executeAndroidCallCommandForID(commandID, action, expectedID string) androidCommandResult {
	return a.executeAndroidCallCommandWithNumberForID(commandID, action, "", expectedID)
}

func (a *agent) executeAndroidCallCommandWithNumber(commandID, action, number string) androidCommandResult {
	return a.executeAndroidCallCommandWithNumberForID(commandID, action, number, "")
}

func (a *agent) executeAndroidCallCommandWithNumberForID(commandID, action, number, expectedID string) androidCommandResult {
	switch action {
	case "answer", "reject", "end", "dtmf":
	default:
		return androidCommandResult{ID: commandID, Error: "unsupported Android Telecom action"}
	}
	a.mu.RLock()
	callID := ""
	if a.calls.Active != nil {
		if expectedID != "" && a.calls.Active.ID != expectedID {
			a.mu.RUnlock()
			return androidCommandResult{ID: commandID, Error: "Call ID is invalidated"}
		}
		callID = a.calls.Active.AndroidID
	}
	a.mu.RUnlock()
	if callID == "" {
		return androidCommandResult{ID: commandID, Error: "Android Telecom active call unavailable"}
	}
	result := a.android.execute(context.Background(), androidCommand{
		ID: commandID, Action: action, CallID: callID, Number: number,
	}, 12*time.Second)
	if action == "answer" && result.Success {
		if err := a.waitForAndroidCallState(callID, "active", 8*time.Second); err != nil {
			result.Success = false
			result.Error = err.Error()
		}
	}
	return result
}

func (a *agent) waitForAndroidCallState(androidCallID, expectedState string, timeout time.Duration) error {
	timer := time.NewTimer(timeout)
	defer timer.Stop()
	for {
		a.mu.RLock()
		active := a.calls.Active
		changed := a.callChanged
		if active != nil && active.AndroidID == androidCallID && active.State == expectedState {
			a.mu.RUnlock()
			return nil
		}
		callStillExists := active != nil && active.AndroidID == androidCallID
		a.mu.RUnlock()
		if !callStillExists {
			return errors.New("Android Telecom Calls Ended Before Status Confirmation")
		}
		select {
		case <-changed:
		case <-timer.C:
			return fmt.Errorf("Android Telecom not confirmed call status %s", expectedState)
		}
	}
}

func (a *agent) cachedCloudCommandResult(commandID string) (cloudCommandResult, bool) {
	a.cloudCommandMu.Lock()
	defer a.cloudCommandMu.Unlock()
	result, exists := a.cloudCommandResults[commandID]
	if !exists {
		return cloudCommandResult{}, false
	}
	if expiry, ok := a.cloudCommandExpiry[commandID]; !ok || !expiry.After(time.Now()) {
		delete(a.cloudCommandResults, commandID)
		delete(a.cloudCommandExpiry, commandID)
		return cloudCommandResult{}, false
	}
	return result, true
}

func (a *agent) validateCloudCallCommand(command cloudDeviceCommand) (cloudCallDescriptor, error) {
	if command.Call == nil {
		return cloudCallDescriptor{}, errors.New("Public call control missing call identity")
	}
	current, ok := a.currentCloudCallDescriptor()
	if !ok {
		return cloudCallDescriptor{}, errors.New("No controllable public calls")
	}
	if command.Call.CallID != current.CallID ||
		!strings.EqualFold(command.Call.CallUUID, current.CallUUID) {
		return cloudCallDescriptor{}, errors.New("Cloud call control does not belong to the current call")
	}
	expectedGeneration := current.Generation
	if expectedGeneration == 0 {
		expectedGeneration = 1
	}
	generation := command.Call.Generation
	if generation == 0 {
		generation = 1
	}
	if generation != expectedGeneration {
		return cloudCallDescriptor{}, errors.New("Public call control generation has expired")
	}
	if command.Owner != "iphone" && command.Owner != "watch" {
		return cloudCallDescriptor{}, errors.New("Public network call control owner invalid")
	}
	if len(command.TraceID) > 128 {
		return cloudCallDescriptor{}, errors.New("Public network call control trace_id too long")
	}
	return current, nil
}

func (a *agent) rememberCloudCommandResult(result cloudCommandResult) cloudCommandResult {
	a.cloudCommandMu.Lock()
	defer a.cloudCommandMu.Unlock()
	if a.cloudCommandResults == nil {
		a.cloudCommandResults = make(map[string]cloudCommandResult)
	}
	if a.cloudCommandExpiry == nil {
		a.cloudCommandExpiry = make(map[string]time.Time)
	}
	now := time.Now()
	for commandID, expiry := range a.cloudCommandExpiry {
		if !expiry.After(now) {
			delete(a.cloudCommandExpiry, commandID)
			delete(a.cloudCommandResults, commandID)
		}
	}
	if len(a.cloudCommandResults) >= 256 {
		oldestID := ""
		oldestExpiry := time.Time{}
		for commandID, expiry := range a.cloudCommandExpiry {
			if oldestID == "" || expiry.Before(oldestExpiry) {
				oldestID, oldestExpiry = commandID, expiry
			}
		}
		if oldestID != "" {
			delete(a.cloudCommandExpiry, oldestID)
			delete(a.cloudCommandResults, oldestID)
		}
	}
	a.cloudCommandResults[result.CommandID] = result
	a.cloudCommandExpiry[result.CommandID] = now.Add(10 * time.Minute)
	return result
}
