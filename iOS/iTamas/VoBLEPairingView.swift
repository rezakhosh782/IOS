import SwiftUI

struct VoBLEPairingView: View {
    @Environment(\.locale) private var presentationLocale
    @EnvironmentObject private var model: AppModel
    @State private var showingUnpairConfirmation = false
    @State private var unpairing = false
    @State private var qrMessage = ""
    let scannedQR: iTamasPairingQR?

    init(scannedQR: iTamasPairingQR? = nil) { self.scannedQR = scannedQR }



    var body: some View {
        let _ = presentationLocale
        List {
            Section {
                HStack(alignment: .top, spacing: 14) {
                    Image(systemName: stateSymbol)
                        .font(.title2).foregroundStyle(stateColor)
                        .frame(width: 44, height: 44)
                        .background(stateColor.opacity(0.12), in: Circle())
                    VStack(alignment: .leading, spacing: 6) {
                        Text(L10n.t(stateTitle)).font(.headline)
                        Text(L10n.t(stateDetail)).font(.subheadline).foregroundStyle(.secondary)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(.vertical, 8)
                .accessibilityElement(children: .combine)
                if #available(iOS 18.0, *), model.vobleHub.pairingState != .ready {
                    Button {
                        qrMessage = ""
                        model.resumeBridgeConnection(.bluetooth)
                        model.vobleHub.radio.presentAccessorySetupPicker { error in
                            if let error {
                                qrMessage = error.localizedDescription
                            }
                        }
                    } label: {
                        Label(dashboardText("Pair Android Device", "جفت‌سازی دستگاه اندروید"),
                              systemImage: "antenna.radiowaves.left.and.right")
                            .font(.body.weight(.semibold))
                            .frame(minHeight: 38)
                    }
                    .disabled(model.callLifecycleSnapshot.state.representsCall)
                }
                Button {
                    if BridgeUserConnection.paused { model.resumeBridgeConnection(.bluetooth) }
                    else { model.disconnectBridgeConnection() }
                } label: {
                    Label(L10n.t(BridgeUserConnection.paused ? "Connect" : "Disconnect"),
                          systemImage: BridgeUserConnection.paused ? "link" : "link.slash")
                        .frame(minHeight: 36)
                }
                .disabled(model.callLifecycleSnapshot.state.representsCall)
            }
            if !qrMessage.isEmpty {
                Section { Text(L10n.t(qrMessage)).font(.subheadline).fixedSize(horizontal: false, vertical: true) }
            }
            if let error = model.voble.errorMessage, !error.isEmpty {
                Section { Text(L10n.t(error)).font(.subheadline).foregroundStyle(.red) }
            }
            // Compatibility for older Android builds without optical authentication.
            if let sas = model.voble.pendingSAS {
                Section(L10n.t("Check the security code")) {
                    Text(sas).font(.system(size: 34, weight: .semibold, design: .rounded))
                        .monospacedDigit().environment(\.layoutDirection, .leftToRight)
                        .frame(maxWidth: .infinity)
                    Button(L10n.t("Complete Pairing"), systemImage: "checkmark.shield") {
                        model.voble.confirmPairing()
                    }
                    Button(L10n.t("Cancel this pairing"), role: .cancel) { model.voble.cancelPairing() }
                }
            }
            if (scannedQR != nil || model.vobleHub.pairingState == .scanning),
               !visiblePeers.isEmpty {
                Section(L10n.t("Nearby devices")) {
                    ForEach(visiblePeers) { peer in
                        Button {
                            if let scannedQR, scannedQR.expires <= Date().timeIntervalSince1970 {
                                qrMessage = QRScanError.invalid.localizedDescription
                            } else {
                                model.vobleHub.connect(peer, qr: scannedQR)
                            }
                        } label: {
                            HStack(spacing: 12) {
                                Label(peer.name, systemImage: "smartphone")
                                    .lineLimit(2).frame(maxWidth: .infinity, alignment: .leading)
                                Image(systemName: "chevron.forward").font(.caption).foregroundStyle(.tertiary)
                            }.frame(minHeight: 40)
                        }
                        .disabled(model.callLifecycleSnapshot.state.representsCall || pairingInProgress)
                    }
                }
            }
            Section {
                Button(L10n.t("Rescan"), systemImage: "arrow.clockwise") {
                    model.resumeBridgeConnection(.bluetooth)
                    model.vobleHub.radio.rescan()
                }
                if model.voble.authenticatedIdentity != nil || model.voble.recoverableIdentity != nil {
                    Button(L10n.t("Remove Bluetooth pairing"), systemImage: "trash", role: .destructive) {
                        showingUnpairConfirmation = true
                    }
                    .disabled(unpairing || model.callLifecycleSnapshot.state.representsCall)
                }
            }
        }
        .listStyle(.insetGrouped)
        .scrollContentBackground(.hidden)
        .background(PhoneBackdrop())
        .navigationTitle(L10n.t("Bluetooth Pairing"))
        .navigationBarTitleDisplayMode(.inline)
        .onAppear {
            guard !model.callLifecycleSnapshot.state.representsCall else { return }
            if scannedQR != nil, BridgeUserConnection.paused {
                model.resumeBridgeConnection(.bluetooth)
            } else if !BridgeUserConnection.paused {
                model.vobleHub.start()
            }
        }
        .onChange(of: model.vobleHub.pairingState) { state in
            if state == .ready { qrMessage = "Connected securely" }
        }
        .confirmationDialog(L10n.t("Remove Bluetooth pairing?"),
                            isPresented: $showingUnpairConfirmation, titleVisibility: .visible) {
            Button(L10n.t("Remove pairing"), role: .destructive) {
                unpairing = true
                Task {
                    defer { unpairing = false }
                    model.vobleHub.radio.removeAuthorizedAccessories()
                    do { try await model.voble.unpairCurrentPeer() }
                    catch { qrMessage = error.localizedDescription }
                }
            }
            Button(L10n.t("Cancel"), role: .cancel) {}
        }
    }

    private var pairingInProgress: Bool {
        switch model.vobleHub.pairingState {
        case .connecting, .connected, .authenticating: return true
        default: return false
        }
    }

    private var visiblePeers: [VoBLEDiscoveredPeer] {
        let peers = model.vobleHub.radio.discoveredPeers
        guard let hint = scannedQR?.hint?.lowercased() else { return peers }
        return peers.filter { $0.identityHint?.lowercased() == hint }
    }

    private var stateTitle: String {
        switch model.vobleHub.pairingState {
        case .stopped: "Disconnected"
        case .bluetoothUnavailable: "Bluetooth not available"
        case .scanning: "Searching for devices"
        case .connecting, .connected: "Connecting"
        case .authenticating: "Verifying connection"
        case .ready: "Connected securely"
        case .failed: "Connection failed"
        }
    }
    private var stateDetail: String {
        switch model.vobleHub.pairingState {
        case .ready: "Ready for calls and messages."
        case .failed(let message): message
        case .bluetoothUnavailable: "Enable Bluetooth and allow iTamas access in Settings."
        default: "Keep Bluetooth enabled and iTamas open on your Android device."
        }
    }
    private var stateSymbol: String {
        switch model.vobleHub.pairingState {
        case .ready: "checkmark.circle.fill"
        case .failed, .bluetoothUnavailable: "exclamationmark.triangle.fill"
        default: "wave.3.right"
        }
    }
    private var stateColor: Color {
        switch model.vobleHub.pairingState {
        case .ready: .green
        case .failed, .bluetoothUnavailable: .red
        default: .blue
        }
    }
}
