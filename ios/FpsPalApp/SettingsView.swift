import AuthenticationServices
import FpsPalCore
import SwiftUI

struct SettingsView: View {
    @EnvironmentObject private var vm: AppViewModel
    @State private var showDeleteConfirm = false
    @State private var deleteFeedback: String?

    private let privacyURL = URL(string: "https://huseyinyalciinn.github.io/FrameSafe/privacy/")!
    private let termsURL = URL(string: "https://huseyinyalciinn.github.io/FrameSafe/terms/")!
    private let supportURL = URL(string: "https://huseyinyalciinn.github.io/FrameSafe/support/")!

    var body: some View {
        let lang = vm.resolvedLanguage
        let palette = FpsPalPalette.forTheme(vm.eliteTheme)

        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    languageCard(lang: lang, palette: palette)
                    accountCard(lang: lang, palette: palette)
                    catalogCard(lang: lang, palette: palette)
                    legalLinksCard(lang: lang, palette: palette)

                    Text(L10n.tr("settings_footer", lang: lang))
                        .font(.caption)
                        .foregroundStyle(palette.textSecondary)
                        .frame(maxWidth: .infinity, alignment: .center)
                        .padding(.top, 8)
                }
                .padding(16)
                .universalReadableWidth()
            }
            .background(palette.background.ignoresSafeArea())
            .navigationTitle(L10n.tr("tab_settings", lang: lang))
            .confirmationDialog(
                L10n.tr("settings_delete_account", lang: lang),
                isPresented: $showDeleteConfirm,
                titleVisibility: .visible
            ) {
                Button(L10n.tr("settings_delete_confirm", lang: lang), role: .destructive) {
                    Task {
                        let ok = await vm.deleteConnectedAppleAccount()
                        deleteFeedback = L10n.tr(ok ? "settings_delete_done_cloud" : "settings_delete_done_local", lang: lang)
                    }
                }
                Button(L10n.tr("common_cancel", lang: lang), role: .cancel) {}
            }
        }
    }

    @ViewBuilder
    private func languageCard(lang: String, palette: FpsPalPalette) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(L10n.tr("settings_language", lang: lang))
                .font(.headline)
                .foregroundStyle(palette.textPrimary)

            LazyVGrid(columns: [GridItem(.adaptive(minimum: 110))], spacing: 8) {
                ForEach(AppLanguage.allCases) { option in
                    let isSelected = vm.appLanguage == option
                    Button(option.displayName) {
                        vm.setLanguage(option)
                    }
                    .font(.caption.bold())
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
                    .background(isSelected ? palette.accent : palette.background, in: RoundedRectangle(cornerRadius: 10))
                    .foregroundStyle(isSelected ? .black : palette.textPrimary)
                }
            }
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }

    @ViewBuilder
    private func accountCard(lang: String, palette: FpsPalPalette) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(L10n.tr("settings_account_title", lang: lang))
                .font(.headline)
                .foregroundStyle(palette.textPrimary)
            Text(L10n.tr("settings_account_body", lang: lang))
                .font(.caption)
                .foregroundStyle(palette.textSecondary)

            if let acct = vm.appleAuth.account {
                VStack(alignment: .leading, spacing: 6) {
                    Text(acct.displayName)
                        .font(.subheadline.bold())
                        .foregroundStyle(palette.textPrimary)
                    Text(acct.email)
                        .font(.caption)
                        .foregroundStyle(palette.textSecondary)
                    HStack(spacing: 8) {
                        Button(L10n.tr("settings_sync_now", lang: lang)) {
                            Task { await vm.syncConnectedAppleAccount() }
                        }
                        .font(.caption.bold())
                        .buttonStyle(.borderedProminent)
                        .tint(palette.accent)

                        Button(L10n.tr("settings_delete_account", lang: lang), role: .destructive) {
                            showDeleteConfirm = true
                        }
                        .font(.caption.bold())
                        .buttonStyle(.bordered)
                    }
                }
            } else {
                SignInWithAppleButton(.signIn) { request in
                    request.requestedScopes = [.fullName, .email]
                } onCompletion: { result in
                    if vm.appleAuth.handleAuthorizationResult(result) != nil {
                        Task { await vm.syncConnectedAppleAccount() }
                    }
                }
                .signInWithAppleButtonStyle(.white)
                .frame(height: 46)
                .clipShape(RoundedRectangle(cornerRadius: 12))
            }

            if let deleteFeedback {
                Text(deleteFeedback)
                    .font(.caption)
                    .foregroundStyle(palette.accent)
            }
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }

    @ViewBuilder
    private func catalogCard(lang: String, palette: FpsPalPalette) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(L10n.tr("settings_catalog_title", lang: lang))
                .font(.headline)
                .foregroundStyle(palette.textPrimary)
            Text("v\(vm.catalog.catalogVersion) · \(vm.catalog.games.count) games · \(vm.catalogSource.rawValue)")
                .font(.caption)
                .foregroundStyle(palette.textSecondary)
            if let status = vm.catalogUpdateStatus {
                Text(status)
                    .font(.caption)
                    .foregroundStyle(palette.accent)
            }
            Button(L10n.tr("settings_check_updates", lang: lang)) {
                Task { await vm.checkForCatalogUpdates() }
            }
            .font(.caption.bold())
            .buttonStyle(.bordered)
            .tint(palette.accent)
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }

    @ViewBuilder
    private func legalLinksCard(lang: String, palette: FpsPalPalette) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Link(destination: privacyURL) {
                HStack {
                    Label(L10n.tr("settings_privacy", lang: lang), systemImage: "hand.raised.fill")
                    Spacer()
                    Image(systemName: "arrow.up.right")
                }
            }
            Divider()
            Link(destination: termsURL) {
                HStack {
                    Label(L10n.tr("settings_terms", lang: lang), systemImage: "doc.text.fill")
                    Spacer()
                    Image(systemName: "arrow.up.right")
                }
            }
            Divider()
            Link(destination: supportURL) {
                HStack {
                    Label(L10n.tr("settings_support", lang: lang), systemImage: "questionmark.circle.fill")
                    Spacer()
                    Image(systemName: "arrow.up.right")
                }
            }
        }
        .font(.subheadline.bold())
        .foregroundStyle(palette.textPrimary)
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }
}
