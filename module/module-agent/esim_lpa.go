package main

import (
	"encoding/hex"
	"errors"
	"fmt"
	"log"
	"regexp"
	"strings"
	"sync"
	"time"

	"github.com/damonto/euicc-go/lpa"
	sgp22 "github.com/damonto/euicc-go/v2"
)

var cglaResponsePattern = regexp.MustCompile(`\+CGLA:\s*\d+\s*,\s*"?([0-9A-Fa-f]+)"?`)

// moduleLPAChannel bridges the SmartCardChannel interface of euicc-go to the module’s native SMD AT port.
// The AT port itself is responsible for global serialization; locks here protect only the lifecycle of a single logical channel.
type moduleLPAChannel struct {
	at      *atPort
	channel byte
	mu      sync.Mutex
}

func (c *moduleLPAChannel) Connect() error { return nil }

func (c *moduleLPAChannel) Disconnect() error { return nil }

func (c *moduleLPAChannel) OpenLogicalChannel(aid []byte) (byte, error) {
	c.mu.Lock()
	defer c.mu.Unlock()

	aidHex := strings.ToUpper(hex.EncodeToString(aid))
	result, err := c.at.command(fmt.Sprintf(`AT+CCHO="%s"`, aidHex), 8*time.Second)
	if err != nil {
		return 0, fmt.Errorf("Failed to open eUICC logical channel (AID=%s): %w", aidHex, err)
	}
	channel := parseLogicalChannel(result)
	if channel <= 0 || channel > 19 {
		return 0, fmt.Errorf("Parsing CCHO response failed: %s", result)
	}
	c.channel = byte(channel)
	return c.channel, nil
}

func (c *moduleLPAChannel) Transmit(command []byte) ([]byte, error) {
	c.mu.Lock()
	defer c.mu.Unlock()

	if c.channel == 0 {
		return nil, errors.New("The eUICC logical channel is not open yet")
	}
	commandHex := strings.ToUpper(hex.EncodeToString(command))
	result, err := c.at.command(
		fmt.Sprintf(`AT+CGLA=%d,%d,"%s"`, c.channel, len(commandHex), commandHex),
		20*time.Second,
	)
	if err != nil {
		return nil, fmt.Errorf("APDU passthrough failed: %w", err)
	}
	match := cglaResponsePattern.FindStringSubmatch(result)
	if len(match) != 2 {
		return nil, fmt.Errorf("Parsing CGLA response failed: %s", result)
	}
	response, err := hex.DecodeString(match[1])
	if err != nil {
		return nil, fmt.Errorf("Parsing APDU in response to hex failed: %w", err)
	}
	return response, nil
}

func (c *moduleLPAChannel) CloseLogicalChannel(channel byte) error {
	c.mu.Lock()
	defer c.mu.Unlock()

	if channel == 0 {
		return nil
	}
	_, err := c.at.command(fmt.Sprintf("AT+CCHC=%d", channel), 8*time.Second)
	if c.channel == channel {
		c.channel = 0
	}
	if err != nil {
		return fmt.Errorf("Close eUICC logical channel %d Failed: %w", channel, err)
	}
	return nil
}

type moduleEUICCInfo struct {
	AID       string `json:"aid"`
	EID       string `json:"eid"`
	SpecGuess string `json:"spec_guess,omitempty"`
	InfoError string `json:"info_error,omitempty"`
}

type moduleESIMChipInfo struct {
	EIDs []moduleEUICCInfo `json:"eids"`
}

type moduleESIMProfile struct {
	ICCID               string `json:"iccid"`
	Name                string `json:"name"`
	ServiceProviderName string `json:"service_provider_name"`
	State               int    `json:"state"`
	StateText           string `json:"state_text"`
	ClassText           string `json:"class_text,omitempty"`
}

type moduleESIMProfileGroup struct {
	EID      string              `json:"eid"`
	AIDHex   string              `json:"aid_hex"`
	Profiles []moduleESIMProfile `json:"profiles"`
}

type moduleESIMOverview struct {
	CardType string                   `json:"card_type"`
	Message  string                   `json:"message,omitempty"`
	ChipInfo moduleESIMChipInfo       `json:"chip_info"`
	Profiles []moduleESIMProfileGroup `json:"profiles"`
}

func (a *agent) newLPAClient(aidHex string) (*lpa.Client, error) {
	aid, err := hex.DecodeString(aidHex)
	if err != nil {
		return nil, fmt.Errorf("AID hex invalid %q: %w", aidHex, err)
	}
	return lpa.New(&lpa.Options{
		Channel: &moduleLPAChannel{at: a.at},
		AID:     aid,
		MSS:     254,
	})
}

// safeListProfiles isolates third-party BER-TLV decoder panics over non-standard Profile data.
func safeListProfiles(client *lpa.Client, filter any) (profiles []*sgp22.ProfileInfo, err error) {
	defer func() {
		if recovered := recover(); recovered != nil {
			err = fmt.Errorf("Parsing Profile data failed: %v", recovered)
		}
	}()
	return client.ListProfile(filter, nil)
}

func profilePayload(profile *sgp22.ProfileInfo) moduleESIMProfile {
	name := strings.TrimSpace(profile.ProfileNickname)
	if name == "" {
		name = strings.TrimSpace(profile.ProfileName)
	}
	stateText := "Disabled"
	if profile.ProfileState == sgp22.ProfileEnabled {
		stateText = "Enabled"
	}
	return moduleESIMProfile{
		ICCID:               profile.ICCID.String(),
		Name:                name,
		ServiceProviderName: profile.ServiceProviderName,
		State:               int(profile.ProfileState),
		StateText:           stateText,
		ClassText:           profile.ProfileClass.String(),
	}
}

// readESIMOverview scans the ISD-R AID one by one, and press EID to de-heavy; SE0/SE1 of eSTK Max is reserved for two groups.
func (a *agent) readESIMOverview() (moduleESIMOverview, error) {
	overview := moduleESIMOverview{
		CardType: "esim",
		Message:  "The eUICC Profile has been read through the module native LPA",
		ChipInfo: moduleESIMChipInfo{EIDs: []moduleEUICCInfo{}},
		Profiles: []moduleESIMProfileGroup{},
	}
	seenEIDs := make(map[string]bool)
	var lastError error

	for index, aidHex := range euiccAIDs {
		// The SE0/SE1 of the eSTK Max are probed; after hitting any one, no longer opens a generic AID that may be mapped to a duplicate chip.
		if index >= 2 && len(overview.ChipInfo.EIDs) > 0 {
			break
		}
		log.Printf("eSIM Probe: Open AID=%s", aidHex)
		client, err := a.newLPAClient(aidHex)
		if err != nil {
			log.Printf("eSIM probe: failed to open AID=%s err=%v", aidHex, err)
			lastError = err
			continue
		}
		log.Printf("eSIM Probe: Read EID AID=%s", aidHex)
		eidBytes, eidErr := client.EID()
		if eidErr != nil {
			log.Printf("eSIM probe: EID failed AID=%s err=%v", aidHex, eidErr)
			lastError = eidErr
			_ = client.Close()
			continue
		}
		eid := strings.ToUpper(hex.EncodeToString(eidBytes))
		log.Printf("eSIM Probe: EID Success AID=%s EID=%s", aidHex, eid)
		if seenEIDs[eid] {
			_ = client.Close()
			continue
		}
		seenEIDs[eid] = true

		info := moduleEUICCInfo{AID: aidHex, EID: eid, SpecGuess: "sgp22_compatible"}
		group := moduleESIMProfileGroup{EID: eid, AIDHex: aidHex, Profiles: []moduleESIMProfile{}}
		log.Printf("eSIM probe: Read Profile AID=%s", aidHex)
		profiles, profileErr := safeListProfiles(client, nil)
		if profileErr != nil {
			log.Printf("eSIM probe: Profile failed AID=%s err=%v", aidHex, profileErr)
			info.InfoError = profileErr.Error()
			lastError = profileErr
		} else {
			log.Printf("eSIM Probe: Profile Success AID=%s count=%d", aidHex, len(profiles))
			for _, profile := range profiles {
				if profile != nil {
					group.Profiles = append(group.Profiles, profilePayload(profile))
				}
			}
		}
		_ = client.Close()
		overview.ChipInfo.EIDs = append(overview.ChipInfo.EIDs, info)
		overview.Profiles = append(overview.Profiles, group)
	}

	if len(overview.ChipInfo.EIDs) == 0 {
		if lastError == nil {
			lastError = errors.New("All candidate AIDs are not open logical channel")
		}
		return moduleESIMOverview{}, fmt.Errorf("No eUICC was found: %w", lastError)
	}
	return overview, nil
}

func normalizeKnownEUICCAID(value string) (string, error) {
	normalized := strings.ToUpper(strings.TrimSpace(value))
	if normalized == "" {
		return "", nil
	}
	for _, candidate := range euiccAIDs {
		if normalized == candidate {
			return normalized, nil
		}
	}
	return "", fmt.Errorf("AID is not in the verified eUICC list: %s", normalized)
}

// resolveProfileTarget also validates the attribution of ICCID and AID, preventing misoperation of the same name parameter across eUICC.
func (a *agent) resolveProfileTarget(iccidText string, requestedAID string) (string, *sgp22.ProfileInfo, error) {
	iccid, err := sgp22.NewICCID(strings.TrimSpace(iccidText))
	if err != nil {
		return "", nil, fmt.Errorf("ICCID format is invalid: %w", err)
	}
	aid, err := normalizeKnownEUICCAID(requestedAID)
	if err != nil {
		return "", nil, err
	}
	candidates := euiccAIDs
	if aid != "" {
		candidates = []string{aid}
	}
	var lastError error
	for _, candidate := range candidates {
		client, openErr := a.newLPAClient(candidate)
		if openErr != nil {
			lastError = openErr
			continue
		}
		profiles, listErr := safeListProfiles(client, iccid)
		_ = client.Close()
		if listErr != nil {
			lastError = listErr
			continue
		}
		for _, profile := range profiles {
			if profile != nil && strings.EqualFold(profile.ICCID.String(), iccid.String()) {
				return candidate, profile, nil
			}
		}
	}
	if lastError != nil {
		return "", nil, fmt.Errorf("Finding Profile %s Failed: %w", iccidText, lastError)
	}
	return "", nil, fmt.Errorf("Profile %s not found", iccidText)
}
