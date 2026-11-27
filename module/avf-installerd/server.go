package main

import (
	"crypto/ed25519"
	"crypto/subtle"
	"encoding/base64"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net"
	"net/http"
	"os"
	"path/filepath"
	"regexp"
	"strings"
	"sync"
	"time"
)

const (
	debianPackageContentType = "application/vnd.debian.binary-package"
	maximumPackageBytes      = 64 * 1024 * 1024
	expectedPackageName      = "airsim-avf-agent"
	expectedArchitecture     = "arm64"
)

var debianVersionPattern = regexp.MustCompile(`^[0-9][0-9A-Za-z.+:~_-]{0,127}$`)

type packageMetadata struct {
	Name         string `json:"name"`
	Architecture string `json:"architecture"`
	Version      string `json:"version"`
}

type installationState struct {
	Phase             string `json:"phase"`
	InstalledVersion  string `json:"installed_version,omitempty"`
	TargetVersion     string `json:"target_version,omitempty"`
	Message           string `json:"message"`
	Error             string `json:"error,omitempty"`
	RollbackAvailable bool   `json:"rollback_available"`
	UpdatedAt         string `json:"updated_at"`
}

type installerBackend interface {
	packageMetadata(path string) (packageMetadata, error)
	installedVersion() (string, error)
	install(path string) error
	restartAgent() error
	agentHealthy(version string) bool
	compareVersions(left, right string) (int, error)
}

type installerConfig struct {
	Token          string
	PublicKey      ed25519.PublicKey
	StateDirectory string
}

type installerServer struct {
	config  installerConfig
	backend installerBackend
	mu      sync.Mutex
}

func newInstallerServer(config installerConfig, backend installerBackend) http.Handler {
	return &installerServer{config: config, backend: backend}
}

func (server *installerServer) ServeHTTP(response http.ResponseWriter, request *http.Request) {
	response.Header().Set("Content-Type", "application/json; charset=utf-8")
	response.Header().Set("Cache-Control", "no-store")
	response.Header().Set("X-Content-Type-Options", "nosniff")
	if !allowedInstallerPeer(request.RemoteAddr) {
		writeInstallerError(response, http.StatusForbidden, "installer only accepts AVF private or native connections")
		return
	}
	if !validBearer(request.Header.Get("Authorization"), server.config.Token) {
		response.Header().Set("WWW-Authenticate", "Bearer")
		writeInstallerError(response, http.StatusUnauthorized, "Installer Authentication Failed")
		return
	}
	switch request.URL.Path {
	case "/v1/status":
		server.status(response, request)
	case "/v1/packages/install":
		server.install(response, request)
	case "/v1/packages/rollback":
		server.rollback(response, request)
	default:
		writeInstallerError(response, http.StatusNotFound, "The installer path does not exist.")
	}
}

func allowedInstallerPeer(remote string) bool {
	host, _, err := net.SplitHostPort(remote)
	if err != nil {
		return false
	}
	ip := net.ParseIP(host)
	if ip == nil {
		return false
	}
	if ip.IsLoopback() {
		return true
	}
	v4 := ip.To4()
	return v4 != nil && (v4[0] == 10 || (v4[0] == 172 && v4[1] >= 16 && v4[1] <= 31))
}

func validBearer(header, expected string) bool {
	const prefix = "Bearer "
	if len(expected) < 24 || !strings.HasPrefix(header, prefix) {
		return false
	}
	provided := strings.TrimSpace(strings.TrimPrefix(header, prefix))
	return len(provided) == len(expected) &&
		subtle.ConstantTimeCompare([]byte(provided), []byte(expected)) == 1
}

func (server *installerServer) status(response http.ResponseWriter, request *http.Request) {
	if request.Method != http.MethodGet {
		writeInstallerError(response, http.StatusMethodNotAllowed, "status only supports GET")
		return
	}
	state := server.readState()
	if version, err := server.backend.installedVersion(); err == nil {
		state.InstalledVersion = version
	}
	state.RollbackAvailable = fileExists(server.previousPackagePath())
	writeInstallerJSON(response, http.StatusOK, state)
}

func (server *installerServer) install(response http.ResponseWriter, request *http.Request) {
	if request.Method != http.MethodPost {
		writeInstallerError(response, http.StatusMethodNotAllowed, "Install only supports POST")
		return
	}
	if mediaType := strings.TrimSpace(strings.Split(request.Header.Get("Content-Type"), ";")[0]); mediaType != debianPackageContentType {
		writeInstallerError(response, http.StatusUnsupportedMediaType, "Installation Package Content-Type Invalid")
		return
	}
	signature, err := decodeSignature(request.Header.Get("X-AirSIM-Signature"))
	if err != nil {
		writeInstallerError(response, http.StatusBadRequest, err.Error())
		return
	}
	payload, err := io.ReadAll(io.LimitReader(request.Body, maximumPackageBytes+1))
	if err != nil {
		writeInstallerError(response, http.StatusBadRequest, "Failed to read installation package")
		return
	}
	if len(payload) == 0 || len(payload) > maximumPackageBytes {
		writeInstallerError(response, http.StatusRequestEntityTooLarge, "Installation package is empty or over 64 MiB")
		return
	}
	if len(server.config.PublicKey) != ed25519.PublicKeySize || !ed25519.Verify(server.config.PublicKey, payload, signature) {
		writeInstallerError(response, http.StatusBadRequest, "Installation package signature is invalid")
		return
	}

	server.mu.Lock()
	defer server.mu.Unlock()
	if err := os.MkdirAll(filepath.Join(server.config.StateDirectory, "packages"), 0o700); err != nil {
		writeInstallerError(response, http.StatusInternalServerError, "Unable to prepare installer status directory")
		return
	}
	stagedPath := filepath.Join(server.config.StateDirectory, "packages", "staged.deb")
	if err := writeAtomic(stagedPath, payload, 0o600); err != nil {
		writeInstallerError(response, http.StatusInternalServerError, "Unable to save installation package")
		return
	}
	defer os.Remove(stagedPath)
	metadata, err := server.backend.packageMetadata(stagedPath)
	if err != nil {
		writeInstallerError(response, http.StatusBadRequest, "Unable to read Debian package metadata")
		return
	}
	if err := validatePackageMetadata(metadata); err != nil {
		writeInstallerError(response, http.StatusBadRequest, err.Error())
		return
	}
	mode := strings.TrimSpace(request.Header.Get("X-AirSIM-Install-Mode"))
	if mode == "" {
		mode = "normal"
	}
	if mode != "normal" && mode != "repair" {
		writeInstallerError(response, http.StatusBadRequest, "Installation mode must be normal or repair")
		return
	}
	currentPath := server.currentPackagePath()
	installedVersion, installedErr := server.backend.installedVersion()
	if installedErr == nil && installedVersion != "" && !fileExists(currentPath) {
		writeInstallerError(response, http.StatusConflict,
			"Lack of first-time install package, reject no rollback point upgrade; re-enact one-time AVF boot")
		return
	}
	if installedErr == nil && installedVersion != "" {
		relation, compareErr := server.backend.compareVersions(metadata.Version, installedVersion)
		if compareErr != nil {
			writeInstallerError(response, http.StatusInternalServerError, "Cannot compare Debian package versions")
			return
		}
		if mode == "normal" && relation <= 0 {
			writeInstallerError(response, http.StatusConflict, "normal mode only accepts signature packages higher than the current version")
			return
		}
		if mode == "repair" && relation != 0 {
			writeInstallerError(response, http.StatusConflict, "repair mode only accepts the same signature package as the current version")
			return
		}
	} else if mode == "repair" {
		writeInstallerError(response, http.StatusConflict, "Can’t use repair mode when Agent is not installed")
		return
	}
	server.writeState(installationState{
		Phase: "installing", TargetVersion: metadata.Version,
		Message: "Signature with arm64 package authentication passed, is installing",
	})

	previousPath := server.previousPackagePath()
	if fileExists(currentPath) {
		if err := copyFileAtomic(currentPath, previousPath); err != nil {
			writeInstallerError(response, http.StatusInternalServerError, "Unable to create rollback package")
			return
		}
	}
	if err := server.backend.install(stagedPath); err != nil {
		installErr := err
		if fileExists(previousPath) {
			previousMetadata, metadataErr := server.backend.packageMetadata(previousPath)
			if metadataErr == nil && validatePackageMetadata(previousMetadata) == nil {
				restoreErr := server.backend.install(previousPath)
				if restoreErr == nil {
					restoreErr = server.backend.restartAgent()
				}
				if restoreErr == nil && !server.backend.agentHealthy(agentVersionForPackage(previousMetadata.Version)) {
					restoreErr = errors.New("Restore Version Health Check Failed")
				}
				if restoreErr != nil {
					installErr = errors.Join(installErr, fmt.Errorf("Recovery Failed: %w", restoreErr))
				} else {
					_ = os.Remove(previousPath)
				}
			} else {
				installErr = errors.Join(installErr, errors.New("Rollback packet metadata is invalid"))
			}
		}
		server.failState(metadata.Version, "dpkg installation failed, tried to restore current version", installErr)
		writeInstallerError(response, http.StatusInternalServerError, "Debian package installation failed")
		return
	}
	agentVersion := agentVersionForPackage(metadata.Version)
	if err := server.backend.restartAgent(); err != nil || !server.backend.agentHealthy(agentVersion) {
		healthErr := err
		if healthErr == nil {
			healthErr = errors.New("New Agent Health Check Fails")
		}
		if fileExists(previousPath) {
			previousMetadata, metadataErr := server.backend.packageMetadata(previousPath)
			if metadataErr != nil || validatePackageMetadata(previousMetadata) != nil {
				healthErr = errors.Join(healthErr, errors.New("Rollback packet metadata is invalid"))
				server.failState(metadata.Version, "New version is unhealthy and rollback package invalid", healthErr)
				writeInstallerError(response, http.StatusInternalServerError, "New version is unhealthy and rollback package invalid")
				return
			}
			rollbackErr := server.backend.install(previousPath)
			if rollbackErr == nil {
				rollbackErr = server.backend.restartAgent()
			}
			if rollbackErr == nil && !server.backend.agentHealthy(agentVersionForPackage(previousMetadata.Version)) {
				rollbackErr = errors.New("Rollback Agent Health Check Failure")
			}
			if rollbackErr != nil {
				healthErr = errors.Join(healthErr, fmt.Errorf("Rollback failed: %w", rollbackErr))
				server.failState(metadata.Version, "New version is unhealthy and rollback fails", healthErr)
				writeInstallerError(response, http.StatusInternalServerError, "New version is unhealthy and rollback fails")
				return
			}
			_ = os.Remove(previousPath)
			server.writeState(installationState{
				Phase: "rolled_back", TargetVersion: metadata.Version,
				Message: "New Agent Health Check Failed, Restored to Previous Version",
				Error:   healthErr.Error(), RollbackAvailable: false,
			})
			writeInstallerError(response, http.StatusBadGateway, "New Agent Health Check Failed, Automatic Rollback")
			return
		}
		server.failState(metadata.Version, "New Agent Health Check Fails and No Rollback Package", healthErr)
		writeInstallerError(response, http.StatusBadGateway, "New Agent Health Check Fails and No Rollback Package")
		return
	}
	if err := copyFileAtomic(stagedPath, currentPath); err != nil {
		server.failState(metadata.Version, "Agent is running but cannot keep rollback packages", err)
		writeInstallerError(response, http.StatusInternalServerError, "Unable to keep installed package")
		return
	}
	state := installationState{
		Phase: "completed", InstalledVersion: metadata.Version, TargetVersion: metadata.Version,
		Message:           "iTamas AVF Agent installed and passed health checks",
		RollbackAvailable: fileExists(previousPath),
	}
	server.writeState(state)
	writeInstallerJSON(response, http.StatusOK, state)
}

func (server *installerServer) rollback(response http.ResponseWriter, request *http.Request) {
	if request.Method != http.MethodPost {
		writeInstallerError(response, http.StatusMethodNotAllowed, "rollback only supports POST")
		return
	}
	server.mu.Lock()
	defer server.mu.Unlock()
	previousPath := server.previousPackagePath()
	if !fileExists(previousPath) {
		writeInstallerError(response, http.StatusConflict, "No rollback packages available")
		return
	}
	metadata, err := server.backend.packageMetadata(previousPath)
	if err != nil || validatePackageMetadata(metadata) != nil {
		writeInstallerError(response, http.StatusInternalServerError, "Rollback packet metadata is invalid")
		return
	}
	if err := server.backend.install(previousPath); err != nil {
		writeInstallerError(response, http.StatusInternalServerError, "Rollback Installation Failed")
		return
	}
	if err := server.backend.restartAgent(); err != nil || !server.backend.agentHealthy(agentVersionForPackage(metadata.Version)) {
		writeInstallerError(response, http.StatusBadGateway, "Rollback version health check fails")
		return
	}
	if err := swapRetainedPackages(server.currentPackagePath(), previousPath); err != nil {
		writeInstallerError(response, http.StatusInternalServerError, "Agent has rolled back, but can’t exchange reserved packets")
		return
	}
	state := installationState{
		Phase: "completed", InstalledVersion: metadata.Version, TargetVersion: metadata.Version,
		Message: "Have rolled back and passed health checks", RollbackAvailable: true,
	}
	server.writeState(state)
	writeInstallerJSON(response, http.StatusOK, state)
}

func decodeSignature(value string) ([]byte, error) {
	signature, err := base64.StdEncoding.DecodeString(strings.TrimSpace(value))
	if err != nil || len(signature) != ed25519.SignatureSize {
		return nil, errors.New("Missing valid Ed25519 installation package signature")
	}
	return signature, nil
}

func validatePackageMetadata(metadata packageMetadata) error {
	if metadata.Name != expectedPackageName {
		return fmt.Errorf("Allow only %s to be installed", expectedPackageName)
	}
	if metadata.Architecture != expectedArchitecture {
		return errors.New("Only the arm64 Debian package is allowed to install")
	}
	if !debianVersionPattern.MatchString(metadata.Version) {
		return errors.New("Debian package version is invalid")
	}
	return nil
}

// agentVersionForPackage converts a Debian package version such as 0.4.2-1
// into the upstream version reported by the Agent health endpoint.
func agentVersionForPackage(version string) string {
	if epoch := strings.IndexByte(version, ':'); epoch >= 0 {
		version = version[epoch+1:]
	}
	if revision := strings.LastIndexByte(version, '-'); revision >= 0 {
		version = version[:revision]
	}
	return version
}

func (server *installerServer) currentPackagePath() string {
	return filepath.Join(server.config.StateDirectory, "packages", "current.deb")
}

func (server *installerServer) previousPackagePath() string {
	return filepath.Join(server.config.StateDirectory, "packages", "previous.deb")
}

func (server *installerServer) statePath() string {
	return filepath.Join(server.config.StateDirectory, "state.json")
}

func (server *installerServer) readState() installationState {
	data, err := os.ReadFile(server.statePath())
	if err != nil {
		return installationState{Phase: "idle", Message: "Waiting for Android App Management", UpdatedAt: time.Now().UTC().Format(time.RFC3339)}
	}
	var state installationState
	if json.Unmarshal(data, &state) != nil || state.Phase == "" {
		return installationState{Phase: "idle", Message: "Installer state needs to be rebuilt", UpdatedAt: time.Now().UTC().Format(time.RFC3339)}
	}
	return state
}

func (server *installerServer) writeState(state installationState) {
	state.UpdatedAt = time.Now().UTC().Format(time.RFC3339)
	state.RollbackAvailable = state.RollbackAvailable || fileExists(server.previousPackagePath())
	data, err := json.Marshal(state)
	if err == nil {
		_ = os.MkdirAll(server.config.StateDirectory, 0o700)
		_ = writeAtomic(server.statePath(), append(data, '\n'), 0o600)
	}
}

func (server *installerServer) failState(target, message string, err error) {
	state := installationState{Phase: "failed", TargetVersion: target, Message: message}
	if err != nil {
		state.Error = err.Error()
	}
	server.writeState(state)
}

func writeAtomic(path string, data []byte, mode os.FileMode) error {
	if err := os.MkdirAll(filepath.Dir(path), 0o700); err != nil {
		return err
	}
	temporary, err := os.CreateTemp(filepath.Dir(path), ".airsim-write-*")
	if err != nil {
		return err
	}
	temporaryPath := temporary.Name()
	defer os.Remove(temporaryPath)
	if err := temporary.Chmod(mode); err != nil {
		temporary.Close()
		return err
	}
	if _, err = temporary.Write(data); err == nil {
		err = temporary.Sync()
	}
	closeErr := temporary.Close()
	if err != nil {
		return err
	}
	if closeErr != nil {
		return closeErr
	}
	return os.Rename(temporaryPath, path)
}

func copyFileAtomic(source, destination string) error {
	data, err := os.ReadFile(source)
	if err != nil {
		return err
	}
	return writeAtomic(destination, data, 0o600)
}

func swapRetainedPackages(currentPath, previousPath string) error {
	temporaryPath := filepath.Join(filepath.Dir(currentPath), ".swap.deb")
	_ = os.Remove(temporaryPath)
	if err := os.Rename(currentPath, temporaryPath); err != nil {
		return err
	}
	if err := os.Rename(previousPath, currentPath); err != nil {
		_ = os.Rename(temporaryPath, currentPath)
		return err
	}
	if err := os.Rename(temporaryPath, previousPath); err != nil {
		_ = os.Rename(currentPath, previousPath)
		_ = os.Rename(temporaryPath, currentPath)
		return err
	}
	return nil
}

func fileExists(path string) bool {
	info, err := os.Stat(path)
	return err == nil && info.Mode().IsRegular()
}

func writeInstallerJSON(response http.ResponseWriter, status int, value any) {
	response.WriteHeader(status)
	_ = json.NewEncoder(response).Encode(value)
}

func writeInstallerError(response http.ResponseWriter, status int, message string) {
	writeInstallerJSON(response, status, map[string]string{"error": message})
}
