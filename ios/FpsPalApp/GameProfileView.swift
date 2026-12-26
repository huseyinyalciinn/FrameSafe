import FpsPalCore
import SwiftUI

struct GameProfileView: View {
    @EnvironmentObject private var vm: AppViewModel
    let game: GameCatalogEntry
    @State private var selectedSection: Int = 0

    var body: some View {
        let lang = vm.resolvedLanguage
        let palette = FpsPalPalette.forTheme(vm.eliteTheme)
        let mode = vm.selectedMode(for: game.id)
        let resolved = vm.resolveProfile(for: game.id, mode: mode)

        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                modePicker(mode: mode, recommended: resolved?.recommendedMode ?? .balanced, lang: lang, palette: palette)

                if let resolved {
                    summaryHero(resolved: resolved, lang: lang, palette: palette)
                    if !resolved.adjustments.isEmpty {
                        adjustmentsCard(resolved.adjustments, lang: lang, palette: palette)
                    }

                    Picker(L10n.tr("recipe_title", lang: lang), selection: $selectedSection) {
                        Text(L10n.tr("recipe_title", lang: lang)).tag(0)
                        Text(L10n.tr("preflight_title", lang: lang)).tag(1)
                        Text(L10n.tr("community_title", lang: lang)).tag(2)
                    }
                    .pickerStyle(.segmented)
                    .labelsHidden()

                    if selectedSection == 0 {
                        checklistCard(profile: resolved.profile, lang: lang, palette: palette)
                    } else if selectedSection == 1 {
                        preFlightCard(lang: lang, palette: palette)
                        shortcutsCard(lang: lang, palette: palette)
                        tipsCard(tips: resolved.profile.tips.resolve(languageCode: lang), lang: lang, palette: palette)
                    } else {
                        communityVoteCard(profileId: resolved.profile.profileId, lang: lang, palette: palette)
                    }
                }
            }
            .padding(16)
            .universalReadableWidth()
        }
        .safeAreaInset(edge: .bottom) {
            HStack(spacing: 10) {
                Button {
                    vm.launchGame(game)
                } label: {
                    Label(L10n.tr("action_play", lang: lang), systemImage: "play.fill")
                        .font(.headline)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 12)
                }
                .buttonStyle(.borderedProminent)
                .tint(palette.accent)

                if let storeURL = game.appStoreURL {
                    Link(destination: storeURL) {
                        Label(L10n.tr("open_app_store", lang: lang), systemImage: "arrow.up.right.square")
                            .font(.subheadline.bold())
                            .padding(.vertical, 12)
                    }
                    .buttonStyle(.bordered)
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            .background(palette.surface.opacity(0.96))
        }
        .background(palette.background.ignoresSafeArea())
        .navigationTitle(game.title)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    vm.feedbackContextGameId = game.id
                    vm.isFeedbackSheetPresented = true
                } label: {
                    Image(systemName: "flag.fill")
                        .foregroundStyle(.yellow)
                        .accessibilityLabel(L10n.tr("feedback_title", lang: lang))
                }
            }
        }
        .task(id: resolved?.profile.profileId) {
            if let pid = resolved?.profile.profileId {
                await vm.loadCommunityVotes(for: pid)
            }
        }
    }

    @ViewBuilder
    private func modePicker(mode: ComfortMode, recommended: ComfortMode, lang: String, palette: FpsPalPalette) -> some View {
        HStack(spacing: 8) {
            ForEach(ComfortMode.allCases, id: \.self) { candidate in
                let isSelected = mode == candidate
                Button {
                    vm.setMode(candidate, for: game.id)
                } label: {
                    VStack(spacing: 3) {
                        Text(modeShortLabel(candidate, lang: lang))
                            .font(.caption.bold())
                        if candidate == recommended {
                            Text(L10n.tr("mode_recommended", lang: lang))
                                .font(.system(size: 9, weight: .semibold))
                                .opacity(0.85)
                        }
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
                    .background(isSelected ? palette.accent : palette.surface, in: RoundedRectangle(cornerRadius: 12))
                    .foregroundStyle(isSelected ? .black : palette.textPrimary)
                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(isSelected ? palette.accent : palette.border, lineWidth: 1))
                }
                .buttonStyle(.plain)
            }
        }
    }

    @ViewBuilder
    private func summaryHero(resolved: ResolvedGameProfile, lang: String, palette: FpsPalPalette) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text("\(resolved.effectiveTargetFps) FPS")
                    .font(.title2.bold())
                    .foregroundStyle(palette.accent)
                Spacer()
                Text(resolved.classification.effectiveTier.rawValue.replacingOccurrences(of: "_", with: " "))
                    .font(.caption.bold())
                    .padding(.horizontal, 10)
                    .padding(.vertical, 4)
                    .background(palette.accentSoft, in: Capsule())
                    .foregroundStyle(palette.accent)
            }
            Text(resolved.profile.summary.resolve(languageCode: lang))
                .font(.subheadline)
                .foregroundStyle(palette.textPrimary)
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }

    @ViewBuilder
    private func adjustmentsCard(_ adjustments: [RuntimeAdjustment], lang: String, palette: FpsPalPalette) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(L10n.tr("adjustments_title", lang: lang))
                .font(.subheadline.bold())
                .foregroundStyle(.orange)
            ForEach(adjustments.indices, id: \.self) { idx in
                Label(adjustments[idx].message.resolve(languageCode: lang), systemImage: "info.circle.fill")
                    .font(.caption)
                    .foregroundStyle(palette.textPrimary)
            }
        }
        .padding(14)
        .background(Color.orange.opacity(0.12), in: RoundedRectangle(cornerRadius: 14))
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.orange.opacity(0.4), lineWidth: 1))
    }

    @ViewBuilder
    private func checklistCard(profile: GameComfortProfile, lang: String, palette: FpsPalPalette) -> some View {
        let validKeys = Set(profile.settings.map(\.key))
        let checked = (vm.checkedSettingsByProfile[profile.profileId] ?? []).intersection(validKeys)
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text(L10n.tr("recipe_title", lang: lang))
                    .font(.headline)
                    .foregroundStyle(palette.textPrimary)
                Spacer()
                Text(L10n.tr("checklist_progress", lang: lang, "\(checked.count)", "\(profile.settings.count)"))
                    .font(.caption.bold())
                    .foregroundStyle(palette.accent)
                if !checked.isEmpty {
                    Button(L10n.tr("checklist_reset", lang: lang)) {
                        vm.resetChecklist(profileId: profile.profileId)
                    }
                    .font(.caption)
                }
            }
            ProgressView(value: Double(checked.count), total: Double(max(1, profile.settings.count)))
                .tint(palette.accent)

            ForEach(profile.settings) { item in
                let isDone = checked.contains(item.key)
                Button {
                    vm.toggleChecklistItem(profileId: profile.profileId, key: item.key)
                } label: {
                    HStack(alignment: .top, spacing: 10) {
                        Image(systemName: isDone ? "checkmark.circle.fill" : "circle")
                            .foregroundStyle(isDone ? palette.accent : palette.textSecondary)
                            .font(.title3)
                        VStack(alignment: .leading, spacing: 3) {
                            HStack {
                                Text(item.label.resolve(languageCode: lang))
                                    .font(.subheadline.bold())
                                    .foregroundStyle(palette.textPrimary)
                                Spacer()
                                Text(item.value.resolve(languageCode: lang))
                                    .font(.subheadline.bold())
                                    .foregroundStyle(palette.accent)
                            }
                            Text(item.reason.resolve(languageCode: lang))
                                .font(.caption)
                                .foregroundStyle(palette.textSecondary)
                        }
                    }
                    .padding(10)
                    .background(palette.background, in: RoundedRectangle(cornerRadius: 12))
                }
                .buttonStyle(.plain)
            }
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }

    @ViewBuilder
    private func preFlightCard(lang: String, palette: FpsPalPalette) -> some View {
        let diag = vm.diagnostics
        VStack(alignment: .leading, spacing: 8) {
            Text(L10n.tr("preflight_title", lang: lang))
                .font(.headline)
                .foregroundStyle(palette.textPrimary)
            if diag.isAllClear {
                Label(L10n.tr("preflight_all_clear", lang: lang), systemImage: "checkmark.shield.fill")
                    .font(.subheadline)
                    .foregroundStyle(palette.accent)
            } else {
                ForEach(diag.findings) { finding in
                    Label(L10n.tr(finding.titleKey, lang: lang), systemImage: "exclamationmark.triangle.fill")
                        .font(.caption.bold())
                        .foregroundStyle(finding.severity == .high ? .red : .orange)
                }
            }
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }

    @ViewBuilder
    private func shortcutsCard(lang: String, palette: FpsPalPalette) -> some View {
        HStack(spacing: 12) {
            Image(systemName: "moon.stars.fill")
                .font(.title2)
                .foregroundStyle(.indigo)
            VStack(alignment: .leading, spacing: 3) {
                Text(L10n.tr("shortcuts_card_title", lang: lang))
                    .font(.subheadline.bold())
                    .foregroundStyle(palette.textPrimary)
                Text(L10n.tr("shortcuts_card_body", lang: lang))
                    .font(.caption)
                    .foregroundStyle(palette.textSecondary)
            }
        }
        .padding(14)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 14))
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.indigo.opacity(0.45), lineWidth: 1))
    }

    @ViewBuilder
    private func communityVoteCard(profileId: String, lang: String, palette: FpsPalPalette) -> some View {
        let summary = vm.voteSummaryByProfile[profileId]
        let report = summary.map(CommunityConfidenceEvaluator.evaluate)
        let myVote = vm.userVoteByProfile[profileId]

        VStack(alignment: .leading, spacing: 10) {
            Text(L10n.tr("community_title", lang: lang))
                .font(.headline)
                .foregroundStyle(palette.textPrimary)

            if let report, report.totalCount > 0 {
                if let pct = report.stablePercent {
                    Text(L10n.tr("community_percent", lang: lang, "\(pct)", "\(report.totalCount)"))
                        .font(.subheadline.bold())
                        .foregroundStyle(palette.accent)
                } else {
                    Text(L10n.tr("community_early", lang: lang, "\(report.stableCount)", "\(report.heatedCount)"))
                        .font(.subheadline)
                        .foregroundStyle(palette.textPrimary)
                }
            } else {
                Text(L10n.tr("community_empty", lang: lang))
                    .font(.caption)
                    .foregroundStyle(palette.textSecondary)
            }

            HStack(spacing: 10) {
                Button {
                    Task { await vm.submitCommunityVote(profileId: profileId, choice: .stable) }
                } label: {
                    Label(L10n.tr("community_btn_smooth", lang: lang), systemImage: "hand.thumbsup.fill")
                        .font(.caption.bold())
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 8)
                }
                .buttonStyle(.borderedProminent)
                .tint(myVote == .stable ? palette.accent : .gray.opacity(0.35))

                Button {
                    Task { await vm.submitCommunityVote(profileId: profileId, choice: .heated) }
                } label: {
                    Label(L10n.tr("community_btn_hot", lang: lang), systemImage: "flame.fill")
                        .font(.caption.bold())
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 8)
                }
                .buttonStyle(.borderedProminent)
                .tint(myVote == .heated ? .orange : .gray.opacity(0.35))
            }

            Text(L10n.tr("community_privacy", lang: lang))
                .font(.caption2)
                .foregroundStyle(palette.textSecondary)
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }

    @ViewBuilder
    private func tipsCard(tips: [String], lang: String, palette: FpsPalPalette) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(L10n.tr("tips_title", lang: lang))
                .font(.headline)
                .foregroundStyle(palette.textPrimary)
            ForEach(tips, id: \.self) { tip in
                HStack(alignment: .top, spacing: 8) {
                    Text("•")
                        .foregroundStyle(palette.accent)
                    Text(tip)
                        .font(.caption)
                        .foregroundStyle(palette.textSecondary)
                }
            }
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }

    private func modeShortLabel(_ mode: ComfortMode, lang: String) -> String {
        switch mode {
        case .coolBattery: return L10n.tr("mode_short_cool", lang: lang)
        case .balanced: return L10n.tr("mode_short_balanced", lang: lang)
        case .maxStable: return L10n.tr("mode_short_max", lang: lang)
        }
    }
}
