import SwiftUI

struct VoBLEPairingView: View {
    @Environment(\.locale) private var presentationLocale
    @EnvironmentObject private var model: AppModel
    @State private var showingUnpairConfirmation = false
    @State private var unpairing = false
    @State private var pulse = false
    @State private var qrMessage = ""
    let scannedQR: iTamasPairingQR?

    init(scannedQR: iTamasPairingQR? = nil) { self.scannedQR = scannedQR }

    var body: some View {
        let _ = presentationLocale
        List {
            Section {
                VStack(spacing: 16) {
                    ZStack {
                        Circle()
                            .fill(stateColor.opacity(pulse && model.vobleHub.pairingState != .ready ? 0.22 : 0.12))
                            .frame(width: 96, height: 96)
                            .scaleEffect(pulse && model.vobleHub.pairingState != .ready ? 1.08 : 0.96)
                            .animation(.easeInOut(duration: 1.4).repeatForever(autoreverses: true), value: pulse)
                        Circle()
                            .fill(stateColor.opacity(0.18))
                            .frame(width: 74, height: 74)
                        Image(systemName: stateSymbol)
                            .font(.system(size: 32, weight: .semibold))
                            .foregroundStyle(stateColor)
                    }
                    .padding(.top, 8)

                    VStack(spacing: 6) {
                        Text(dashboardText(stateTitleEN, stateTitleFA))
                            .font(.title3.weight(.bold))
                            .multilineTextAlignment(.center)
                        Text(dashboardText(stateDetailEN, stateDetailFA))
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                            .multilineTextAlignment(.center)
                            .fixedSize(horizontal: false, vertical: true)
                    }

                    if model.vobleHub.pairingState != .ready {
                        Button {
                            qrMessage = ""
                            model.resumeBridgeConnection(.bluetooth)
                            model.vobleHub.radio.rescan()
                            if #available(iOS 18.0, *) {
                                model.vobleHub.radio.presentAccessorySetupPicker { error in
                                    if let error {
                                        qrMessage = error.localizedDescription
                                    }
                                }
                            }
                        } label: {
                            Label(dashboardText("Pair Android Device", "جفت‌سازی دستگاه اندروید"),
                                  systemImage: "antenna.radiowaves.left.and.right")
                                .font(.headline)
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 12)
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(.blue)
                        .disabled(model.callLifecycleSnapshot.state.representsCall)
                        .padding(.top, 4)
                    }
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 10)
            }

            if let sas = model.voble.pendingSAS {
                Section(dashboardText("Verify Security Code", "تأیید کد امنیتی")) {
                    VStack(spacing: 14) {
                        Text(sas)
                            .font(.system(size: 36, weight: .bold, design: .monospaced))
                            .monospacedDigit()
                            .environment(\.layoutDirection, .leftToRight)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 6)
                        Button {
                            model.voble.confirmPairing()
                        } label: {
                            Label(dashboardText("Confirm Pairing", "تأیید جفت‌سازی"), systemImage: "checkmark.shield.fill")
                                .font(.headline)
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 10)
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(.green)
                        Button(dashboardText("Cancel", "لغو"), role: .cancel) {
                            model.voble.cancelPairing()
                        }
                    }
                    .padding(.vertical, 4)
                }
            }

            if !visiblePeers.isEmpty && model.vobleHub.pairingState != .ready {
                Section(dashboardText("Nearby Android Devices", "دستگاه‌های اندروید نزدیک")) {
                    ForEach(visiblePeers) { peer in
                        Button {
                            if let scannedQR, scannedQR.expires <= Date().timeIntervalSince1970 {
                                qrMessage = QRScanError.invalid.localizedDescription
                            } else {
                                model.vobleHub.connect(peer, qr: scannedQR)
                            }
                        } label: {
                            HStack(spacing: 12) {
                                Image(systemName: "smartphone")
                                    .font(.title3)
                                    .foregroundStyle(.blue)
                                Text(peer.name)
                                    .font(.body.weight(.medium))
                                    .foregroundStyle(.primary)
                                    .lineLimit(1)
                                Spacer()
                                Image(systemName: "chevron.forward")
                                    .font(.caption.weight(.semibold))
                                    .foregroundStyle(.tertiary)
                            }
                            .frame(minHeight: 40)
                        }
                        .disabled(model.callLifecycleSnapshot.state.representsCall || pairingInProgress)
                    }
                }
            }

            if !qrMessage.isEmpty {
                Section {
                    Text(L10n.t(qrMessage))
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }

            if let error = model.voble.errorMessage, !error.isEmpty {
                Section {
                    Text(L10n.t(error))
                        .font(.footnote)
                        .foregroundStyle(.red)
                }
            }

            Section {
                Button {
                    if BridgeUserConnection.paused { model.resumeBridgeConnection(.bluetooth) }
                    else { model.disconnectBridgeConnection() }
                } label: {
                    Label(
                        BridgeUserConnection.paused
                            ? dashboardText("Connect", "اتصال")
                            : dashboardText("Disconnect", "قطع اتصال"),
                        systemImage: BridgeUserConnection.paused ? "link" : "link.slash"
                    )
                }
                .disabled(model.callLifecycleSnapshot.state.representsCall)

                if model.voble.authenticatedIdentity != nil || model.voble.recoverableIdentity != nil {
                    Button(role: .destructive) {
                        showingUnpairConfirmation = true
                    } label: {
                        Label(dashboardText("Forget Android Device", "حذف دستگاه اندروید"), systemImage: "trash")
                    }
                    .disabled(unpairing || model.callLifecycleSnapshot.state.representsCall)
                }
            }
        }
        .listStyle(.insetGrouped)
        .scrollContentBackground(.hidden)
        .background(PhoneBackdrop())
        .navigationTitle(dashboardText("Bluetooth Pairing", "جفت‌سازی بلوتوث"))
        .navigationBarTitleDisplayMode(.inline)
        .onAppear {
            pulse = true
            guard !model.callLifecycleSnapshot.state.representsCall else { return }
            if scannedQR != nil, BridgeUserConnection.paused {
                model.resumeBridgeConnection(.bluetooth)
            } else if !BridgeUserConnection.paused {
                model.vobleHub.start()
            }
        }
        .onChange(of: model.vobleHub.pairingState) { state in
            if state == .ready { qrMessage = "" }
        }
        .confirmationDialog(
            dashboardText("Forget Android Device?", "حذف جفت‌سازی دستگاه اندروید؟"),
            isPresented: $showingUnpairConfirmation,
            titleVisibility: .visible
        ) {
            Button(dashboardText("Forget Device", "حذف جفت‌سازی"), role: .destructive) {
                unpairing = true
                Task {
                    defer { unpairing = false }
                    model.vobleHub.radio.removeAuthorizedAccessories()
                    do { try await model.voble.unpairCurrentPeer() }
                    catch { qrMessage = error.localizedDescription }
                }
            }
            Button(dashboardText("Cancel", "لغو"), role: .cancel) {}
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

    private var stateTitleEN: String {
        switch model.vobleHub.pairingState {
        case .stopped: "Disconnected"
        case .bluetoothUnavailable: "Bluetooth Off"
        case .scanning: "Ready to Pair"
        case .connecting, .connected: "Connecting…"
        case .authenticating: "Verifying Code…"
        case .ready: "Connected Securely"
        case .failed: "Connection Failed"
        }
    }

    private var stateTitleFA: String {
        switch model.vobleHub.pairingState {
        case .stopped: "متصل نیست"
        case .bluetoothUnavailable: "بلوتوث خاموش است"
        case .scanning: "آماده جفت‌سازی"
        case .connecting, .connected: "در حال اتصال…"
        case .authenticating: "در حال تأیید امنیتی…"
        case .ready: "اتصال امن برقرار است"
        case .failed: "اتصال ناموفق بود"
        }
    }

    private var stateDetailEN: String {
        switch model.vobleHub.pairingState {
        case .ready: "Your Android device is linked and ready for calls and SMS."
        case .failed(let message): message
        case .bluetoothUnavailable: "Turn on Bluetooth and allow iTamas access in iPhone Settings."
        default: "Open iTamas on your Android phone, then tap Pair Android Device."
        }
    }

    private var stateDetailFA: String {
        switch model.vobleHub.pairingState {
        case .ready: "گوشی اندروید متصل است و تماس و پیامک آماده استفاده هستند."
        case .failed(let message): message
        case .bluetoothUnavailable: "بلوتوث آیفون را روشن کنید و دسترسی آی‌تماس را در تنظیمات فعال کنید."
        default: "برنامه آی‌تماس را روی گوشی اندروید باز کنید و روی جفت‌سازی دستگاه اندروید بزنید."
        }
    }

    private var stateSymbol: String {
        switch model.vobleHub.pairingState {
        case .ready: "checkmark.circle.fill"
        case .failed, .bluetoothUnavailable: "exclamationmark.triangle.fill"
        default: "iphone.radiowaves.left.and.right"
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
