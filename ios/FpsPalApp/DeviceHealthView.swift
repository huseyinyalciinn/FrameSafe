import Charts
import FpsPalCore
import SwiftUI

struct DeviceHealthView: View {
    @EnvironmentObject private var vm: AppViewModel

    var body: some View {
        let lang = vm.resolvedLanguage
        let palette = FpsPalPalette.forTheme(vm.eliteTheme)

        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    hardwareIdentityCard(lang: lang, palette: palette)
                    readinessXRayCard(lang: lang, palette: palette)
                    historyAndChartCard(lang: lang, palette: palette)
                }
                .padding(16)
                .universalReadableWidth()
            }
            .background(palette.background.ignoresSafeArea())
            .navigationTitle(L10n.tr("tab_health", lang: lang))
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        vm.refreshHardware()
                    } label: {
                        Image(systemName: "arrow.clockwise")
                    }
                }
            }
        }
    }

    @ViewBuilder
    private func hardwareIdentityCard(lang: String, palette: FpsPalPalette) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(L10n.tr("health_identity_title", lang: lang))
                .font(.headline)
                .foregroundStyle(palette.textPrimary)

            infoRow("Model", "\(vm.hardware.marketingName) (\(vm.hardware.machineIdentifier))", palette: palette)
            infoRow("Apple Silicon", vm.hardware.chipDisplayName, palette: palette)
            infoRow("Metal GPU", vm.hardware.gpuName, palette: palette)
            infoRow("Memory", String(format: "%.1f GB RAM", vm.hardware.totalRamGiB), palette: palette)
            infoRow("Display", "\(vm.hardware.effectiveRefreshHz) Hz (Native \(vm.hardware.nativeMaxRefreshHz) Hz)", palette: palette)
            infoRow("Free Storage", String(format: "%.1f GB", vm.hardware.freeStorageGiB), palette: palette)
            infoRow("iOS / iPadOS", vm.hardware.osVersion, palette: palette)
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }

    @ViewBuilder
    private func readinessXRayCard(lang: String, palette: FpsPalPalette) -> some View {
        let report = vm.diagnostics
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text(L10n.tr("health_xray_title", lang: lang))
                    .font(.headline)
                    .foregroundStyle(palette.textPrimary)
                Spacer()
                Text(report.isAllClear ? L10n.tr("health_xray_clean", lang: lang) : L10n.tr("health_xray_issues", lang: lang, "\(report.findings.count)"))
                    .font(.caption.bold())
                    .padding(.horizontal, 10)
                    .padding(.vertical, 4)
                    .background((report.isAllClear ? palette.accent : Color.orange).opacity(0.18), in: Capsule())
                    .foregroundStyle(report.isAllClear ? palette.accent : .orange)
            }

            if report.isAllClear {
                Text(L10n.tr("health_xray_all_clear", lang: lang))
                    .font(.subheadline)
                    .foregroundStyle(palette.textSecondary)
            } else {
                ForEach(report.findings) { finding in
                    VStack(alignment: .leading, spacing: 4) {
                        Label(L10n.tr(finding.titleKey, lang: lang), systemImage: "exclamationmark.triangle.fill")
                            .font(.subheadline.bold())
                            .foregroundStyle(finding.severity == .high ? .red : .orange)
                        Text(L10n.tr(finding.descriptionKey, lang: lang))
                            .font(.caption)
                            .foregroundStyle(palette.textSecondary)
                        if let pathKey = finding.settingsPathKey {
                            Text(L10n.tr(pathKey, lang: lang))
                                .font(.caption2.monospaced())
                                .foregroundStyle(palette.accent)
                        }
                    }
                    .padding(10)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(palette.background, in: RoundedRectangle(cornerRadius: 12))
                }
            }
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }

    @ViewBuilder
    private func historyAndChartCard(lang: String, palette: FpsPalPalette) -> some View {
        let items = vm.visibleHistory
        let windowDays = ProPolicy.historyWindowDays(for: vm.membershipTier)

        VStack(alignment: .leading, spacing: 12) {
            Text(L10n.tr("history_title", lang: lang))
                .font(.headline)
                .foregroundStyle(palette.textPrimary)
            Text(L10n.tr("history_window", lang: lang, "\(windowDays)"))
                .font(.caption)
                .foregroundStyle(palette.textSecondary)

            if items.isEmpty {
                Text(L10n.tr("history_empty", lang: lang))
                    .font(.subheadline)
                    .foregroundStyle(palette.textSecondary)
            } else {
                Chart(items.prefix(14).reversed()) { session in
                    BarMark(
                        x: .value("Match", session.gameTitle),
                        y: .value("Thermal", session.peakThermalLevel.severityRank + 1)
                    )
                    .foregroundStyle(FpsPalPalette.thermalColor(session.peakThermalLevel))
                    .cornerRadius(6)
                }
                .chartYScale(domain: 0...4)
                .frame(height: 160)

                ForEach(items.prefix(5)) { session in
                    HStack {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(session.gameTitle)
                                .font(.subheadline.bold())
                                .foregroundStyle(palette.textPrimary)
                            let batteryText = session.batteryDropPercent.map { " · -\($0)% bat" } ?? ""
                            Text("\(session.durationMinutes) min · \(session.targetFps) FPS\(batteryText)")
                                .font(.caption)
                                .foregroundStyle(palette.textSecondary)
                        }
                        Spacer()
                        if session.id == items.first?.id {
                            shareCardButton(for: session, lang: lang, palette: palette)
                        }
                    }
                    .padding(10)
                    .background(palette.background, in: RoundedRectangle(cornerRadius: 12))
                }
            }
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }

    @ViewBuilder
    private func shareCardButton(for session: SessionThermalSummary, lang: String, palette: FpsPalPalette) -> some View {
        let rendered = renderShareImage(session: session, lang: lang, palette: palette)
        if let rendered {
            ShareLink(
                item: Image(uiImage: rendered),
                preview: SharePreview("\(session.gameTitle) · FpsPal", image: Image(uiImage: rendered))
            ) {
                Label(L10n.tr("share_card_cta", lang: lang), systemImage: "square.and.arrow.up")
                    .font(.caption.bold())
            }
            .buttonStyle(.bordered)
            .tint(palette.accent)
        }
    }

    private func renderShareImage(session: SessionThermalSummary, lang: String, palette: FpsPalPalette) -> UIImage? {
        let card = VStack(alignment: .leading, spacing: 24) {
            HStack {
                Text("FpsPal")
                    .font(.system(size: 42, weight: .heavy))
                    .foregroundStyle(.white)
                Spacer()
                Text(vm.hardware.chipDisplayName)
                    .font(.system(size: 28, weight: .bold))
                    .foregroundStyle(palette.accent)
            }
            Text(L10n.tr("share_card_header", lang: lang))
                .font(.system(size: 30, weight: .semibold))
                .foregroundStyle(.gray)
            Text(session.gameTitle)
                .font(.system(size: 56, weight: .black))
                .foregroundStyle(.white)
            HStack(spacing: 32) {
                VStack(alignment: .leading) {
                    Text("TARGET").font(.caption).foregroundStyle(.gray)
                    Text("\(session.targetFps) FPS").font(.system(size: 40, weight: .bold)).foregroundStyle(palette.accent)
                }
                VStack(alignment: .leading) {
                    Text("DURATION").font(.caption).foregroundStyle(.gray)
                    Text("\(session.durationMinutes) min").font(.system(size: 40, weight: .bold)).foregroundStyle(.white)
                }
            }
            Spacer()
            Text("FpsPal · No Ads · Hardware-Matched Game Settings")
                .font(.system(size: 24, weight: .medium))
                .foregroundStyle(.gray)
        }
        .padding(64)
        .frame(width: 1080, height: 1350)
        .background(palette.background)

        let renderer = ImageRenderer(content: card)
        renderer.scale = 1.0
        return renderer.uiImage
    }

    private func infoRow(_ title: String, _ value: String, palette: FpsPalPalette) -> some View {
        HStack {
            Text(title)
                .font(.caption)
                .foregroundStyle(palette.textSecondary)
            Spacer()
            Text(value)
                .font(.caption.bold())
                .foregroundStyle(palette.textPrimary)
        }
    }
}
