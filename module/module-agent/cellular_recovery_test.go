package main

import (
	"testing"
	"time"
)

func TestCellularRecoveryPolicyDoesNotResetUSBOrRadioForShortOutage(t *testing.T) {
	if action := chooseCellularRecoveryAction(2, 20*time.Second, cellularRecoveryIdle, time.Hour, false); action != cellularRecoveryNone {
		t.Fatalf("Searching the network briefly should not trigger recovery: %v", action)
	}
	if action := chooseCellularRecoveryAction(1, time.Hour, cellularRecoveryIdle, time.Hour, false); action != cellularRecoveryNone {
		t.Fatalf("Registered networks should not trigger recovery: %v", action)
	}
}

func TestCellularRecoveryPolicyUsesAutomaticSelectionBeforeRadioRestart(t *testing.T) {
	if action := chooseCellularRecoveryAction(2, 45*time.Second, cellularRecoveryIdle, time.Hour, false); action != cellularRecoveryAutomaticSelection {
		t.Fatalf("Continue search should automatically select the net first: %v", action)
	}
	if action := chooseCellularRecoveryAction(0, 3*time.Minute, cellularRecoverySelectedNetwork, 2*time.Minute, false); action != cellularRecoveryRadioRestart {
		t.Fatalf("Automatically select the network after still not registered should soft restart RF: %v", action)
	}
}

func TestCellularRecoveryPolicyNeverDisruptsAnActiveCallAndRespectsCooldown(t *testing.T) {
	if action := chooseCellularRecoveryAction(0, 10*time.Minute, cellularRecoveryIdle, time.Hour, true); action != cellularRecoveryNone {
		t.Fatalf("Radio frequency may not be restored during the call: %v", action)
	}
	if action := chooseCellularRecoveryAction(0, 10*time.Minute, cellularRecoveryRestartedRadio, 5*time.Minute, false); action != cellularRecoveryNone {
		t.Fatalf("RF restart cooling period must not be repeated: %v", action)
	}
}

func TestRegistrationParserAcceptsQueryAndURCFormats(t *testing.T) {
	if got := parseRegistration("+CEREG: 1,5\r\nOK"); got != 5 {
		t.Fatalf("Query Format Registration Status=%d", got)
	}
	if got := parseRegistration("+CEREG: 2"); got != 2 {
		t.Fatalf("URC format registration status = %d", got)
	}
}
