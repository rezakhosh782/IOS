import SwiftUI
import UIKit

func dashboardText(_ english: String, _ persian: String) -> String {
    L10n.effectiveLanguage == .fa ? persian : english
}

struct BridgeDashboardView: View {
    @EnvironmentObject private var model: AppModel
    @Environment(\.dismiss) private var dismiss
    @Environment(\.locale) private var locale
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @AppStorage(SMSVerificationCodeClipboard.enabledKey) private var autoCopySMSCode = true
    @State private var copiedMessageID: String?
    @State private var cachedSIMSlots: [AndroidSIMSlot] = []
    @AppStorage("itamas.cached_android_name") private var cachedAndroidName = ""
    @AppStorage("itamas.cached_android_battery_percent") private var cachedBatteryPercent = -1
    @AppStorage("itamas.cached_android_battery_charging") private var cachedBatteryCharging = false


    let onCall: (String) -> Void
    let onMessage: (String) -> Void
    let onBluetoothPairing: () -> Void
    let onRecentCall: (RecentCallNotificationDestination) -> Void

    private var agent: AndroidAgentPresentation? { model.currentAndroidAgent }
    private var route: DialPadTransportPresentation? {
        BridgeUserConnection.paused ? nil : model.dialPadTransportPresentation
    }
    private var online: Bool { route != nil }
    private var connecting: Bool {
        agent != nil && !BridgeUserConnection.paused && model.isReconnecting && !online
    }
    private var canDisconnect: Bool { online || connecting }
    private var bridgeColor: Color { online ? .green : (connecting ? .orange : .secondary) }
    private static let genericAndroidNames: Set<String> = [
        "Android Bluetooth Agent", "Android Phone", "Android device", "دستگاه اندروید"
    ]
    private var androidDeviceName: String {
        if let agent {
            let configuredName = agent.deviceName.trimmingCharacters(in: .whitespacesAndNewlines)
            if !configuredName.isEmpty && !Self.genericAndroidNames.contains(configuredName) {
                return configuredName
            }
        }
        if !cachedAndroidName.isEmpty && !Self.genericAndroidNames.contains(cachedAndroidName) {
            return cachedAndroidName
        }
        if let stored = PairedAndroidDeviceStore.records().first?.deviceName.trimmingCharacters(in: .whitespacesAndNewlines),
           !stored.isEmpty && !Self.genericAndroidNames.contains(stored) {
            return stored
        }
        return dashboardText("Android device", "دستگاه اندروید")
    }
    private var iPhoneDisplayName: String {
        let raw = UIDevice.current.name.trimmingCharacters(in: .whitespacesAndNewlines)
        if !raw.isEmpty && raw.caseInsensitiveCompare("iPhone") != .orderedSame && raw.caseInsensitiveCompare("iPad") != .orderedSame {
            return raw
        }
        return Self.hardwareModelName() ?? (raw.isEmpty ? "iPhone" : raw)
    }
    private var latestSMS: SMSMessage? {
        model.messages.lazy.filter { !$0.isOutgoing && model.unreadMessageIDs.contains($0.id) }
            .max { $0.timestamp < $1.timestamp }
    }
    private var missed: [CallRecord] {
        model.callHistory.filter { $0.missed && model.unseenMissedCallIDs.contains($0.id) }
            .sorted { $0.startedAt > $1.startedAt }
    }
    var body: some View {
        VStack(spacing: 12) {
            bridgeCard
            androidDeviceCard
            Text(dashboardText("SIM Manager", "مدیریت سیم‌کارت"))
                .font(.caption.bold()).foregroundStyle(.secondary)
                .frame(maxWidth: .infinity, alignment: .leading)
            simCards
                .onAppear {
                    if let agent {
                        let live = model.radioSlots(for: agent.id)
                        if !live.isEmpty { cachedSIMSlots = live }
                    }
                }
                .onChange(of: agent.map { model.radioSlots(for: $0.id) } ?? []) { updated in
                    if !updated.isEmpty { cachedSIMSlots = updated }
                }
            Grid(horizontalSpacing: 8) {
                GridRow { smsCard; missedCard }
            }

        }
    }

    private var bridgeCard: some View {
        VStack(spacing: 15) {
            HStack(alignment: .center, spacing: 4) {
                device("BridgeAndroid", androidDeviceName, "", badge: nil, color: .green)
                bridgeAnimation
                device("BridgeiPhone", "iPhone", "", badge: nil, color: .blue)

            }
        }
        .bridgeCard()
        .overlay(alignment: .top) {
            Ellipse().fill(bridgeColor.opacity(0.09)).frame(width: 200, height: 50)
                .blur(radius: 20).allowsHitTesting(false).accessibilityHidden(true)
        }
    }

    private var channelStatusBadge: some View {
        HStack(spacing: 5) {
            Image(systemName: route?.systemImage ?? "wifi.slash")
            Text(route?.title ?? L10n.t("Offline"))
                .lineLimit(1)
        }
        .font(.caption2.monospaced().weight(.semibold))
        .foregroundStyle(route == nil ? Color.secondary : Color.green)
        .fixedSize(horizontal: true, vertical: false)
        .accessibilityElement(children: .combine)
        .accessibilityLabel(dashboardText("Channel status", "وضعیت کانال") + ": " + (route?.title ?? L10n.t("Offline")))
    }

    @ViewBuilder
    private var androidDeviceCard: some View {
        if agent != nil || !PairedAndroidDeviceStore.records().isEmpty || !cachedAndroidName.isEmpty {
            let liveBattery = agent.flatMap { model.androidBattery(for: $0.id) }
            let effectivePercent: Int? = liveBattery?.percent ?? (cachedBatteryPercent >= 0 ? cachedBatteryPercent : nil)
            let effectiveCharging: Bool = liveBattery?.charging ?? cachedBatteryCharging
            let effectiveSymbol: String = liveBattery?.symbol ?? Self.batterySymbol(percent: effectivePercent, charging: effectiveCharging)
            let bleSession = agent.flatMap { model.vobleHub.session(for: $0.id) }
            let bluetoothLevel = bleSession?.bluetoothSignalLevel ?? model.voble.bluetoothSignalLevel ?? 0
            let bluetoothRSSI = bleSession?.bluetoothRSSI ?? model.voble.bluetoothRSSI
            HStack(spacing: 10) {
                DashboardIcon(symbol: "smartphone", color: .green)
                VStack(alignment: .leading, spacing: 3) {
                    Text(androidDeviceName).font(.subheadline.bold())
                        .fixedSize(horizontal: false, vertical: true)
                    Text(dashboardText("Android Bluetooth device", "دستگاه بلوتوث اندروید"))
                        .font(.caption2).foregroundStyle(.secondary)
                }
                Spacer(minLength: 6)
                HStack(spacing: 5) {
                    BluetoothSignalBars(level: bluetoothLevel)
                    if let rssi = bluetoothRSSI {
                        Text("\(rssi) dBm")
                            .font(.caption2.bold())
                            .monospacedDigit()
                            .foregroundStyle(.blue)
                            .environment(\.layoutDirection, .leftToRight)
                    }
                }
                Label {
                    Text(effectivePercent.map { "\($0)%" + (effectiveCharging ? " · " + L10n.t("Charging") : "") }
                        ?? dashboardText("Unavailable", "ناموجود"))
                        .font(.caption.bold()).monospacedDigit()
                        .environment(\.layoutDirection, .leftToRight)
                } icon: {
                    Image(systemName: effectiveSymbol)
                        .foregroundStyle(effectivePercent.map { effectiveCharging ? Color.green : ($0 <= 20 ? .red : .secondary) } ?? .secondary)
                }
                .labelStyle(.titleAndIcon)
            }
            .bridgeCard()
            .onAppear { syncCachedAndroidCard() }
            .onChange(of: agent?.deviceName ?? "") { _ in syncCachedAndroidCard() }
            .onChange(of: liveBattery?.percent ?? -1) { _ in syncCachedAndroidCard() }
            .onChange(of: liveBattery?.charging ?? false) { _ in syncCachedAndroidCard() }
        }
    }

    private func syncCachedAndroidCard() {
        guard let agent else { return }
        let name = agent.deviceName.trimmingCharacters(in: .whitespacesAndNewlines)
        if !name.isEmpty && !Self.genericAndroidNames.contains(name) { cachedAndroidName = name }
        if let battery = model.androidBattery(for: agent.id) {
            cachedBatteryPercent = battery.percent
            cachedBatteryCharging = battery.charging
        }
    }

    private static func batterySymbol(percent: Int?, charging: Bool) -> String {
        if charging { return "battery.100percent.bolt" }
        guard let percent else { return "battery.0percent" }
        switch percent {
        case 88...: return "battery.100percent"
        case 63...: return "battery.75percent"
        case 38...: return "battery.50percent"
        case 13...: return "battery.25percent"
        default: return "battery.0percent"
        }
    }

    private static func hardwareModelName() -> String? {
        var systemInfo = utsname()
        uname(&systemInfo)
        let code = withUnsafePointer(to: &systemInfo.machine) {
            $0.withMemoryRebound(to: CChar.self, capacity: 1) { String(validatingUTF8: $0) }
        } ?? ""
        let map: [String: String] = [
            "iPhone12,1": "iPhone 11", "iPhone12,3": "iPhone 11 Pro", "iPhone12,5": "iPhone 11 Pro Max",
            "iPhone13,1": "iPhone 12 mini", "iPhone13,2": "iPhone 12", "iPhone13,3": "iPhone 12 Pro", "iPhone13,4": "iPhone 12 Pro Max",
            "iPhone14,4": "iPhone 13 mini", "iPhone14,5": "iPhone 13", "iPhone14,2": "iPhone 13 Pro", "iPhone14,3": "iPhone 13 Pro Max",
            "iPhone14,6": "iPhone SE", "iPhone14,7": "iPhone 14", "iPhone14,8": "iPhone 14 Plus",
            "iPhone15,2": "iPhone 14 Pro", "iPhone15,3": "iPhone 14 Pro Max",
            "iPhone15,4": "iPhone 15", "iPhone15,5": "iPhone 15 Plus",
            "iPhone16,1": "iPhone 15 Pro", "iPhone16,2": "iPhone 15 Pro Max",
            "iPhone17,3": "iPhone 16", "iPhone17,4": "iPhone 16 Plus", "iPhone17,1": "iPhone 16 Pro", "iPhone17,2": "iPhone 16 Pro Max", "iPhone17,5": "iPhone 16e",
            "iPhone18,3": "iPhone 17", "iPhone18,4": "iPhone 17 Air", "iPhone18,1": "iPhone 17 Pro", "iPhone18,2": "iPhone 17 Pro Max",
            "iPhone19,3": "iPhone 18", "iPhone19,4": "iPhone 18 Air", "iPhone19,1": "iPhone 18 Pro", "iPhone19,2": "iPhone 18 Pro Max",
        ]
        if let mapped = map[code] { return mapped }
        return code.isEmpty ? nil : code
    }

    private var bridgeAnimation: some View {
        TimelineView(.periodic(from: .now, by: (reduceMotion || !online) ? 1.0 : 1.0 / 24.0)) { timeline in
            let progress = timeline.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 2) / 2
            Canvas { context, size in
                let mid = size.height / 2
                for direction in [CGFloat(-1), CGFloat(1)] {
                    let control = CGPoint(x: size.width / 2, y: mid + direction * 16)
                    let path = Path { path in
                        path.move(to: CGPoint(x: 2, y: mid))
                        path.addQuadCurve(to: CGPoint(x: size.width - 2, y: mid), control: control)
                    }
                    context.stroke(path, with: .color(online ? .blue.opacity(0.7) : .secondary.opacity(0.2)),
                        style: StrokeStyle(lineWidth: 2, lineCap: .round, dash: online ? [5, 5] : [],
                            dashPhase: direction * CGFloat(progress) * 10))
                    if online && !reduceMotion {
                        for particle in 0..<3 {
                            let phase = (progress + Double(particle) / 3).truncatingRemainder(dividingBy: 1)
                            let t = CGFloat(direction < 0 ? 1 - phase : phase)
                            let x = 2 + (size.width - 4) * t
                            let y = mid + 2 * (1 - t) * t * direction * 16
                            let color: Color = direction < 0 ? .green : .blue
                            let halo = CGRect(x: x - 6, y: y - 6, width: 12, height: 12)
                            let core = CGRect(x: x - 3, y: y - 3, width: 6, height: 6)
                            context.fill(Path(ellipseIn: halo), with: .color(color.opacity(0.17)))
                            context.fill(Path(ellipseIn: core), with: .color(color))
                        }
                    }
                }
            }
            .overlay {
                Image(systemName: "arrow.left.arrow.right")
                    .font(.caption.bold())
                    .foregroundStyle(.white)
                    .frame(width: 28, height: 28)
                    .background(online ? Color.teal : Color.gray, in: Circle())
            }
        }
        .drawingGroup()
        .frame(height: 48)
        .accessibilityHidden(true)
    }

    private func device(_ image: String, _ title: String, _ detail: String, badge: String?, color: Color) -> some View {
        VStack(spacing: 4) {
            Image(image).resizable().frame(width: 46, height: 78)
                .overlay(alignment: .bottomTrailing) {
                    if let badge {
                        Text(badge).font(.system(size: 9, weight: .heavy)).foregroundStyle(.white)
                            .padding(4).background(color, in: RoundedRectangle(cornerRadius: 5))
                            .offset(x: 9, y: 3)
                    }
                }
                .padding(.bottom, 3)
                .accessibilityHidden(true)
            Text(title).font(.caption.bold())
                .multilineTextAlignment(.center)
                .fixedSize(horizontal: false, vertical: true)

        }
        .frame(minWidth: 86, maxWidth: .infinity)
    }

    @ViewBuilder
    private var simCards: some View {
        let liveSlots = agent.map { model.radioSlots(for: $0.id) } ?? []
        let slots = liveSlots.isEmpty ? cachedSIMSlots : liveSlots
        if !slots.isEmpty {
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 134), spacing: 10)], spacing: 10) {
                ForEach(slots) { slot in
                    NavigationLink {
                        AndroidSIMNetworkSettings(slot: slot).environmentObject(model)
                    } label: {
                        VStack(alignment: .leading, spacing: 8) {
                            HStack {
                                Label(SIMCustomNameStore.displayName(for: slot), systemImage: "simcard")
                                    .font(.caption.bold()).foregroundStyle(.blue)
                                Spacer(minLength: 4)
                            }
                            HStack(spacing: 8) {
                                CellularSignalBars(level: slot.signalLevel ?? 0)
                                Text(slot.carrierName?.trimmingCharacters(in: CharacterSet(charactersIn: "_ ")).isEmpty == false
                                     ? slot.carrierName!.trimmingCharacters(in: CharacterSet(charactersIn: "_ ")) : "—")
                                    .font(.caption.bold())
                            }
                            Text(slot.networkMode?.isEmpty == false ? slot.networkMode! : "—")
                                .font(.caption2.monospaced()).foregroundStyle(.secondary)
                                .environment(\.layoutDirection, .leftToRight)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .bridgeCard()
                    }
                    .buttonStyle(.plain)
                }
            }
        } else {
            dashboardLabel("No SIM information", "اطلاعات سیم‌کارت در دسترس نیست", icon: "simcard", color: .blue)
                .frame(maxWidth: .infinity, alignment: .leading)
                .bridgeCard()
        }
    }

    private var smsCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                dashboardLabel("Latest SMS", "آخرین پیامک", icon: "message", color: .blue)
            }
            if let message = latestSMS {
                Button { onMessage(message.sender) } label: {
                    VStack(alignment: .leading, spacing: 5) {
                        Text(model.contacts.displayName(for: message.sender)).font(.subheadline.bold())
                        Text([message.simSlot, relativeDate(message.timestamp)].compactMap { $0 }.joined(separator: " · "))
                            .font(.caption2).foregroundStyle(.secondary).lineLimit(1)
                        Text(message.content).font(.footnote).foregroundStyle(.secondary).lineLimit(3)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                if autoCopySMSCode, let code = message.code.flatMap({ $0.isEmpty ? nil : $0 })
                    ?? SMSVerificationCodeExtractor.extract(from: message.content) {
                    let copied = copiedMessageID == message.id
                    Button {
                        UIPasteboard.general.string = code
                        copiedMessageID = message.id
                    } label: {
                        Label(copied ? dashboardText("Code copied", "کد کپی شد") :
                            dashboardText("Copy verification code", "کپی سریع کد تأیید") + " · " + code,
                            systemImage: copied ? "checkmark" : "doc.on.doc")
                            .font(.caption.bold()).foregroundStyle(.blue)
                            .frame(maxWidth: .infinity).padding(9)
                            .background(Color.blue.opacity(0.11), in: RoundedRectangle(cornerRadius: 12))
                    }
                    .buttonStyle(.plain)
                }
            } else {
                Text(dashboardText("No unread Messages", "پیام خوانده‌نشده‌ای نیست"))
                    .font(.footnote).foregroundStyle(.secondary)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .bridgeCard()
    }

    private var missedCard: some View {
        VStack(alignment: .leading, spacing: 9) {
            HStack {
                dashboardLabel("Missed", "بی‌پاسخ", icon: "phone.down", color: .red)
                Spacer(minLength: 4)
                if !missed.isEmpty {
                    Button {
                        model.markMissedCallsSeen(missed)
                    } label: {
                        Text(dashboardText("Clear", "پاک کردن") + " (\(missed.count.formatted(.number.locale(locale))))")
                            .font(.caption.bold()).foregroundStyle(.red)
                            .padding(6).background(Color.red.opacity(0.10), in: Capsule())
                    }
                    .buttonStyle(.plain)
                }
            }
            if missed.isEmpty {
                Text(dashboardText("No new missed calls", "تماس بی‌پاسخ تازه‌ای نیست"))
                    .font(.footnote).foregroundStyle(.secondary)
            }
            ForEach(missed.prefix(2)) { call in
                Divider()
                HStack {
                    VStack(alignment: .leading, spacing: 3) {
                        Button {
                            onRecentCall(RecentCallNotificationDestination(CallNotificationTruth.info(call)))
                        } label: {
                            VStack(alignment: .leading, spacing: 3) {
                                Text(model.contacts.displayName(for: call.number)).font(.footnote.bold())
                                let line = call.slotIndex.map { L10n.t("SIM \($0 + 1)") }
                                Text([call.number, line, relativeDate(call.startedAt)].compactMap { $0 }.joined(separator: " · "))
                                    .font(.caption2).foregroundStyle(.secondary)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                    }
                    Spacer()
                    if let number = call.number, !number.isEmpty {
                        Button {
                            model.markMissedCallsSeen([call])
                            onCall(number)
                        } label: {
                            Image(systemName: "phone.fill")
                                .font(.footnote.bold()).frame(width: 44, height: 44)
                                .foregroundStyle(.green).background(Color.green.opacity(0.13), in: Circle())
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(L10n.t("Call"))
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .bridgeCard()
    }

    private func relativeDate(_ date: Date) -> String {
        let formatter = RelativeDateTimeFormatter()
        formatter.locale = locale
        formatter.unitsStyle = .short
        return formatter.localizedString(for: date, relativeTo: Date())
    }

    private func dashboardLabel(_ english: String, _ persian: String, icon: String, color: Color) -> some View {
        Label {
            Text(dashboardText(english, persian)).font(.caption.bold()).lineLimit(1).minimumScaleFactor(0.78)
        } icon: {
            Image(systemName: icon).foregroundStyle(color)
        }
    }
}

private struct CellularSignalBars: View {
    let level: Int

    private var color: Color {
        switch level {
        case ...1: .red
        case 2: .orange
        default: .green
        }
    }

    var body: some View {
        HStack(alignment: .bottom, spacing: 2) {
            ForEach(0..<4, id: \.self) { bar in
                Capsule().fill(bar < level ? color : color.opacity(0.25))
                    .frame(width: 4, height: CGFloat(4 + 3 * bar))
            }
        }
        .frame(height: 14)
        .accessibilityLabel(dashboardText("Cellular signal", "قدرت آنتن"))
    }
}

private struct BluetoothSignalBars: View {
    let level: Int

    var body: some View {
        HStack(alignment: .bottom, spacing: 1.5) {
            ForEach(0..<4, id: \.self) { bar in
                Capsule().fill(bar < level ? Color.blue : Color.blue.opacity(0.24))
                    .frame(width: 2.5, height: CGFloat(3 + 2 * bar))
            }
        }
        .frame(height: 9)
        .accessibilityLabel(dashboardText("Bluetooth signal", "قدرت سیگنال بلوتوث"))
    }
}

struct DashboardIcon: View {
    let symbol: String
    let color: Color

    var body: some View {
        Image(systemName: symbol)
            .font(.system(size: 14, weight: .semibold))
            .foregroundStyle(color)
            .frame(width: 30, height: 30)
            .background(color.opacity(0.13), in: RoundedRectangle(cornerRadius: 9))
            .accessibilityHidden(true)
    }
}

extension View {
    func bridgeCard(selected: Bool = false) -> some View {
        self.padding(14)
            .background(Color(uiColor: .secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 24))
            .overlay {
                RoundedRectangle(cornerRadius: 24)
                    .strokeBorder(selected ? Color.blue.opacity(0.4) : Color.primary.opacity(0.06),
                        lineWidth: selected ? 2 : 1)
                    .allowsHitTesting(false)
            }
    }
}
