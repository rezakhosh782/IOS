import SwiftUI

struct VoBLEPairingView: View {
    @Environment(\.locale) private var presentationLocale
    @EnvironmentObject private var model: AppModel
    @State private var showingUnpairConfirmation = false
    @State private var unpairing = false
    @State private var pulse = false
    @State private var qrMessage = ""
    @State private var enteredCode = ""
    @State private var codeMismatch = false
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
                        let hasKnownGateway = !PairedAndroidDeviceStore.records().isEmpty
                        if hasKnownGateway {
                            // SimBridge-style: Reconnect Gateway without reopening AccessorySetupKit picker
                            Button {
                                qrMessage = ""
                                model.resumeBridgeConnection(.bluetooth)
                                model.vobleHub.start()
                                if let peer = visiblePeers.first {
                                    model.vobleHub.connect(peer, qr: scannedQR)
                                } else {
                                    model.vobleHub.radio.rescan()
                                }
                            } label: {
                                HStack(spacing: 8) {
                                    Spacer(minLength: 0)
                                    Image(systemName: "arrow.triangle.2.circlepath")
                                    Text(dashboardText("Reconnect Gateway", "اتصال مجدد به درگاه"))
                                    Spacer(minLength: 0)
                                }
                                .font(.headline)
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 12)
                            }
                            .buttonStyle(.borderedProminent)
                            .tint(.blue)
                            .disabled(model.callLifecycleSnapshot.state.representsCall)
                            .padding(.top, 4)

                            // SimBridge-style: Find a Different Gateway (opens AccessorySetupKit picker)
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
                                HStack(spacing: 8) {
                                    Spacer(minLength: 0)
                                    Image(systemName: "antenna.radiowaves.left.and.right")
                                    Text(dashboardText("Find a Different Gateway", "جستجوی درگاه دیگر"))
                                    Spacer(minLength: 0)
                                }
                                .font(.subheadline.weight(.semibold))
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 10)
                            }
                            .buttonStyle(.bordered)
                            .tint(.blue)
                            .disabled(model.callLifecycleSnapshot.state.representsCall)
                        } else {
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
                                HStack(spacing: 8) {
                                    Spacer(minLength: 0)
                                    Image(systemName: "antenna.radiowaves.left.and.right")
                                    Text(dashboardText("Pair Android Device", "جفت‌سازی دستگاه اندروید"))
                                    Spacer(minLength: 0)
                                }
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
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 10)
            }

            if model.vobleHub.pairingState != .ready && model.voble.pendingSAS == nil {
                Section(dashboardText("How to Connect", "مسیر اتصال")) {
                    VStack(alignment: .leading, spacing: 8) {
                        Label(dashboardText(
                            "1. Tap Pair Android Device (or Reconnect Gateway)",
                            "۱. روی جفت‌سازی دستگاه اندروید (یا اتصال مجدد) بزنید"
                        ), systemImage: "1.circle.fill")
                        Label(dashboardText(
                            "2. Tap your Android phone in Nearby Android Devices below",
                            "۲. گوشی اندروید را در لیست دستگاه‌های نزدیک پایین لمس کنید"
                        ), systemImage: "2.circle.fill")
                        Label(dashboardText(
                            "3. Enter the 6-digit security code shown on Android",
                            "۳. کد امنیتی ۶ رقمی نمایش‌داده‌شده در اندروید را وارد کنید"
                        ), systemImage: "3.circle.fill")
                    }
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .padding(.vertical, 4)
                }
            }

            if let sas = model.voble.pendingSAS {
                Section(dashboardText("Enter Security Code", "ورود کد امنیتی")) {
                    VStack(spacing: 14) {
                        Text(dashboardText(
                            "Enter the 6-digit code shown on your Android phone:",
                            "کد ۶ رقمی نمایش‌داده‌شده در گوشی اندروید را وارد کنید:"
                        ))
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                            .multilineTextAlignment(.center)
                            .frame(maxWidth: .infinity)

                        TextField("000000", text: $enteredCode)
                            .keyboardType(.numberPad)
                            .multilineTextAlignment(.center)
                            .font(.system(size: 32, weight: .bold, design: .monospaced))
                            .monospacedDigit()
                            .environment(\.layoutDirection, .leftToRight)
                            .padding(.vertical, 10)
                            .padding(.horizontal, 14)
                            .background(Color(.secondarySystemGroupedBackground))
                            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                            .onChange(of: enteredCode) { newValue in
                                let digits = Self.normalizedDigits(newValue)
                                let clamped = String(digits.prefix(6))
                                if clamped != newValue {
                                    enteredCode = clamped
                                }
                                codeMismatch = false
                            }

                        if codeMismatch {
                            Text(dashboardText(
                                "The code does not match. Check the number on Android and try again.",
                                "کد واردشده مطابقت ندارد. عدد نمایش‌داده‌شده در اندروید را بررسی و دوباره تلاش کنید."
                            ))
                                .font(.footnote)
                                .foregroundStyle(.red)
                                .multilineTextAlignment(.center)
                        }

                        Button {
                            let expected = Self.normalizedDigits(sas)
                            let actual = Self.normalizedDigits(enteredCode)
                            if !actual.isEmpty && actual == expected {
                                codeMismatch = false
                                enteredCode = ""
                                model.voble.confirmPairing()
                            } else {
                                codeMismatch = true
                            }
                        } label: {
                            HStack(spacing: 8) {
                                Spacer(minLength: 0)
                                Image(systemName: "checkmark.shield.fill")
                                Text(dashboardText("Confirm Pairing", "تأیید جفت‌سازی"))
                                Spacer(minLength: 0)
                            }
                            .font(.headline)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(.green)
                        .disabled(Self.normalizedDigits(enteredCode).count < 6)

                        Button(dashboardText("Cancel", "لغو"), role: .cancel) {
                            enteredCode = ""
                            codeMismatch = false
                            model.voble.cancelPairing()
                        }
                    }
                    .padding(.vertical, 6)
                }
            }

            if !visiblePeers.isEmpty && model.vobleHub.pairingState != .ready && model.voble.pendingSAS == nil {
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
                                ZStack {
                                    Circle()
                                        .fill(Color.blue.opacity(0.12))
                                        .frame(width: 36, height: 36)
                                    Image(systemName: "smartphone")
                                        .font(.subheadline.weight(.semibold))
                                        .foregroundStyle(.blue)
                                }
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(peer.name)
                                        .font(.body.weight(.semibold))
                                        .foregroundStyle(.primary)
                                        .lineLimit(1)
                                    Text(dashboardText("Tap to pair & connect", "برای جفت‌سازی و اتصال لمس کنید"))
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                Spacer(minLength: 8)
                                Text("\(peer.signal) dBm")
                                    .font(.caption2.monospacedDigit())
                                    .foregroundStyle(.secondary)
                                    .environment(\.layoutDirection, .leftToRight)
                                Image(systemName: "chevron.forward")
                                    .font(.caption.weight(.semibold))
                                    .foregroundStyle(.tertiary)
                            }
                            .padding(.vertical, 4)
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

    private static func normalizedDigits(_ raw: String) -> String {
        var result = ""
        for scalar in raw.unicodeScalars {
            switch scalar.value {
            case 0x30...0x39:
                result.append(Character(scalar))
            case 0x06F0...0x06F9: // Persian digits
                if let ascii = UnicodeScalar(scalar.value - 0x06F0 + 0x30) {
                    result.append(Character(ascii))
                }
            case 0x0660...0x0669: // Arabic-Indic digits
                if let ascii = UnicodeScalar(scalar.value - 0x0660 + 0x30) {
                    result.append(Character(ascii))
                }
            default:
                continue
            }
        }
        return result
    }
}
