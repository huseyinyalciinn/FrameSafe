import FpsPalCore
import SwiftUI

struct GamesView: View {
    @EnvironmentObject private var vm: AppViewModel
    @State private var showPinSheet = false
    @State private var pinTitle = ""
    @State private var pinScheme = ""

    var body: some View {
        let lang = vm.resolvedLanguage
        let palette = FpsPalPalette.forTheme(vm.eliteTheme)

        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    hardwareHeroCard(lang: lang, palette: palette)

                    if let active = vm.activeSession {
                        activeSessionBanner(active, lang: lang, palette: palette)
                    }

                    quickLaunchSection(lang: lang, palette: palette)
                    catalogSection(lang: lang, palette: palette)
                    feedbackBanner(lang: lang, palette: palette)
                }
                .padding(16)
                .universalReadableWidth()
            }
            .background(palette.background.ignoresSafeArea())
            .navigationTitle("FpsPal")
            .navigationBarTitleDisplayMode(.large)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        vm.feedbackContextGameId = ""
                        vm.isFeedbackSheetPresented = true
                    } label: {
                        Image(systemName: "flag.fill")
                            .foregroundStyle(.yellow)
                    }
                    .accessibilityLabel(L10n.tr("feedback_title", lang: lang))
                }
            }
            .navigationDestination(item: $vm.selectedGameForNavigation) { game in
                GameProfileView(game: game)
                    .environmentObject(vm)
            }
            .sheet(isPresented: $showPinSheet) {
                pinGameSheet(lang: lang, palette: palette)
            }
        }
    }

    @ViewBuilder
    private func hardwareHeroCard(lang: String, palette: FpsPalPalette) -> some View {
        let thermalColor = FpsPalPalette.thermalColor(vm.hardware.thermalLevel)
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(vm.hardware.marketingName)
                        .font(.headline)
                        .foregroundStyle(palette.textPrimary)
                    Text("\(vm.hardware.chipDisplayName) · \(vm.hardware.effectiveRefreshHz) Hz")
                        .font(.subheadline)
                        .foregroundStyle(palette.textSecondary)
                }
                Spacer()
                Text(thermalLabel(vm.hardware.thermalLevel, lang: lang))
                    .font(.caption.bold())
                    .padding(.horizontal, 10)
                    .padding(.vertical, 6)
                    .background(thermalColor.opacity(0.18), in: Capsule())
                    .foregroundStyle(thermalColor)
            }

            HStack(spacing: 8) {
                pill(vm.classification.effectiveTier.rawValue.replacingOccurrences(of: "_", with: " "), color: palette.accent)
                pill(String(format: "%.1f GB RAM", vm.hardware.totalRamGiB), color: .blue)
                if vm.hardware.isProMotionCapable {
                    pill(vm.hardware.isLowPowerModeEnabled ? "60Hz (LPM)" : "120Hz ProMotion", color: vm.hardware.isLowPowerModeEnabled ? .orange : .purple)
                }
            }
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }

    @ViewBuilder
    private func activeSessionBanner(_ active: ActiveGameSession, lang: String, palette: FpsPalPalette) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Image(systemName: "waveform.circle.fill")
                    .foregroundStyle(palette.accent)
                Text(L10n.tr("active_session_label", lang: lang, active.gameTitle))
                    .font(.subheadline.bold())
                    .foregroundStyle(palette.textPrimary)
                Spacer()
                Button(L10n.tr("action_end_match", lang: lang)) {
                    vm.endActiveSession(allowShortForDemo: true)
                }
                .font(.caption.bold())
                .buttonStyle(.borderedProminent)
                .tint(.red)
            }
            HStack(spacing: 8) {
                ForEach(ComfortMode.allCases, id: \.self) { mode in
                    Button(modeShortLabel(mode, lang: lang)) {
                        vm.setMode(mode, for: active.gameId)
                    }
                    .font(.caption.bold())
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
                    .background(
                        active.comfortMode == mode ? palette.accent : palette.background,
                        in: RoundedRectangle(cornerRadius: 10)
                    )
                    .foregroundStyle(active.comfortMode == mode ? .black : palette.textPrimary)
                }
            }
        }
        .padding(14)
        .background(palette.accentSoft, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.accent.opacity(0.6), lineWidth: 1))
    }

    @ViewBuilder
    private func quickLaunchSection(lang: String, palette: FpsPalPalette) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(L10n.tr("quick_launch_title", lang: lang))
                        .font(.title3.bold())
                        .foregroundStyle(palette.textPrimary)
                    Text(L10n.tr("quick_launch_subtitle", lang: lang))
                        .font(.caption)
                        .foregroundStyle(palette.textSecondary)
                }
                Spacer()
                Button(L10n.tr("action_pin_game", lang: lang)) {
                    showPinSheet = true
                }
                .font(.caption.bold())
                .buttonStyle(.bordered)
                .tint(palette.accent)
            }

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 12) {
                    ForEach(vm.catalog.games.prefix(5)) { game in
                        let mode = vm.selectedMode(for: game.id)
                        let fps = vm.resolveProfile(for: game.id, mode: mode)?.effectiveTargetFps ?? 60
                        VStack(alignment: .leading, spacing: 8) {
                            Text(game.title)
                                .font(.subheadline.bold())
                                .foregroundStyle(palette.textPrimary)
                                .lineLimit(1)
                            Text("\(fps) FPS · \(modeShortLabel(mode, lang: lang))")
                                .font(.caption)
                                .foregroundStyle(palette.accent)
                            HStack(spacing: 6) {
                                Button {
                                    vm.launchGame(game)
                                } label: {
                                    Label(L10n.tr("action_play", lang: lang), systemImage: "play.fill")
                                        .font(.caption.bold())
                                        .frame(maxWidth: .infinity)
                                }
                                .buttonStyle(.borderedProminent)
                                .tint(palette.accent)

                                Button {
                                    vm.selectedGameForNavigation = game
                                } label: {
                                    Image(systemName: "slider.horizontal.3")
                                }
                                .buttonStyle(.bordered)
                                .tint(palette.textSecondary)
                            }
                        }
                        .frame(width: 196)
                        .padding(12)
                        .background(palette.surface, in: RoundedRectangle(cornerRadius: 14))
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(palette.border, lineWidth: 1))
                    }
                }
            }
        }
    }

    @ViewBuilder
    private func catalogSection(lang: String, palette: FpsPalPalette) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(L10n.tr("section_catalog", lang: lang))
                .font(.headline)
                .foregroundStyle(palette.textPrimary)

            LazyVStack(spacing: 10) {
                ForEach(vm.catalog.games) { game in
                    let mode = vm.selectedMode(for: game.id)
                    let resolved = vm.resolveProfile(for: game.id, mode: mode)
                    Button {
                        vm.selectedGameForNavigation = game
                    } label: {
                        HStack(spacing: 12) {
                            Image(systemName: "gamecontroller.fill")
                                .font(.title3)
                                .foregroundStyle(palette.accent)
                                .frame(width: 40, height: 40)
                                .background(palette.accentSoft, in: RoundedRectangle(cornerRadius: 10))
                            VStack(alignment: .leading, spacing: 3) {
                                Text(game.title)
                                    .font(.subheadline.bold())
                                    .foregroundStyle(palette.textPrimary)
                                Text(game.genre)
                                    .font(.caption)
                                    .foregroundStyle(palette.textSecondary)
                            }
                            Spacer()
                            if let fps = resolved?.effectiveTargetFps {
                                Text("\(fps) FPS")
                                    .font(.caption.bold())
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 4)
                                    .background(palette.accentSoft, in: Capsule())
                                    .foregroundStyle(palette.accent)
                            }
                            Image(systemName: "chevron.right")
                                .font(.caption)
                                .foregroundStyle(palette.textSecondary)
                        }
                        .padding(12)
                        .background(palette.surface, in: RoundedRectangle(cornerRadius: 14))
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(palette.border, lineWidth: 1))
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }

    @ViewBuilder
    private func feedbackBanner(lang: String, palette: FpsPalPalette) -> some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(L10n.tr("feedback_banner_title", lang: lang))
                    .font(.subheadline.bold())
                    .foregroundStyle(palette.textPrimary)
                Text(L10n.tr("feedback_subtitle", lang: lang))
                    .font(.caption)
                    .foregroundStyle(palette.textSecondary)
            }
            Spacer()
            Button(L10n.tr("feedback_banner_cta", lang: lang)) {
                vm.feedbackContextGameId = ""
                vm.isFeedbackSheetPresented = true
            }
            .font(.caption.bold())
            .buttonStyle(.borderedProminent)
            .tint(.yellow)
            .foregroundStyle(.black)
        }
        .padding(14)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 14))
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.yellow.opacity(0.35), lineWidth: 1))
    }

    @ViewBuilder
    private func pinGameSheet(lang: String, palette: FpsPalPalette) -> some View {
        NavigationStack {
            Form {
                Section(L10n.tr("action_pin_game", lang: lang)) {
                    TextField("Game Name", text: $pinTitle)
                    TextField("URL Scheme (optional, e.g. roblox)", text: $pinScheme)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                }
            }
            .navigationTitle(L10n.tr("action_pin_game", lang: lang))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { showPinSheet = false }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        vm.addPinnedGame(title: pinTitle, urlScheme: pinScheme)
                        pinTitle = ""
                        pinScheme = ""
                        showPinSheet = false
                    }
                    .disabled(pinTitle.trimmingCharacters(in: .whitespaces).isEmpty)
                }
            }
        }
    }

    private func pill(_ text: String, color: Color) -> some View {
        Text(text)
            .font(.caption2.bold())
            .padding(.horizontal, 8)
            .padding(.vertical, 4)
            .background(color.opacity(0.16), in: Capsule())
            .foregroundStyle(color)
    }

    private func thermalLabel(_ level: AppleThermalLevel, lang: String) -> String {
        switch level {
        case .nominal: return L10n.tr("thermal_nominal", lang: lang)
        case .fair: return L10n.tr("thermal_fair", lang: lang)
        case .serious: return L10n.tr("thermal_serious", lang: lang)
        case .critical: return L10n.tr("thermal_critical", lang: lang)
        }
    }

    private func modeShortLabel(_ mode: ComfortMode, lang: String) -> String {
        switch mode {
        case .coolBattery: return L10n.tr("mode_short_cool", lang: lang)
        case .balanced: return L10n.tr("mode_short_balanced", lang: lang)
        case .maxStable: return L10n.tr("mode_short_max", lang: lang)
        }
    }
}
