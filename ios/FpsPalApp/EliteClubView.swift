import FpsPalCore
import StoreKit
import SwiftUI

struct EliteClubView: View {
    @EnvironmentObject private var vm: AppViewModel
    @State private var showManageSubscriptions = false
    @State private var introEligibleIds: Set<String> = []

    private let privacyURL = URL(string: "https://huseyinyalciinn.github.io/FrameSafe/privacy/")!
    private let termsURL = URL(string: "https://huseyinyalciinn.github.io/FrameSafe/terms/")!

    var body: some View {
        let lang = vm.resolvedLanguage
        let palette = FpsPalPalette.forTheme(vm.eliteTheme)

        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    heroHeader(lang: lang, palette: palette)
                    appIconPicker(lang: lang, palette: palette)
                    themePicker(lang: lang, palette: palette)
                    plansSection(lang: lang, palette: palette)
                    legalAndRestoreFooter(lang: lang, palette: palette)
                }
                .padding(16)
                .universalReadableWidth()
            }
            .background(palette.background.ignoresSafeArea())
            .navigationTitle(L10n.tr("tab_elite", lang: lang))
            .manageSubscriptionsSheet(isPresented: $showManageSubscriptions)
            .task(id: vm.storeKit.products.map(\.id)) {
                var eligible: Set<String> = []
                for product in vm.storeKit.products {
                    if let sub = product.subscription,
                       sub.introductoryOffer?.paymentMode == .freeTrial,
                       await sub.isEligibleForIntroOffer {
                        eligible.insert(product.id)
                    }
                }
                introEligibleIds = eligible
            }
        }
    }

    @ViewBuilder
    private func heroHeader(lang: String, palette: FpsPalPalette) -> some View {
        let isVipSanctuary = vm.membershipTier == .beastPro ||
            vm.storeKit.activeSku == IosProPlanCatalog.lifetime.skuId
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Image(systemName: "crown.fill")
                    .font(.title2)
                    .foregroundStyle(palette.accent)
                Text(L10n.tr(isVipSanctuary ? "elite_vip_sanctuary_title" : "elite_title", lang: lang))
                    .font(.title2.bold())
                    .foregroundStyle(palette.textPrimary)
                Spacer()
                if vm.membershipTier.isPaidTier {
                    Text(L10n.tr("elite_active_badge", lang: lang))
                        .font(.caption2.bold())
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(palette.accentSoft, in: Capsule())
                        .foregroundStyle(palette.accent)
                }
            }
            Text(L10n.tr(isVipSanctuary ? "elite_vip_sanctuary_body" : "elite_subtitle", lang: lang))
                .font(.subheadline)
                .foregroundStyle(palette.textSecondary)
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.accent.opacity(0.5), lineWidth: 1))
    }

    @ViewBuilder
    private func appIconPicker(lang: String, palette: FpsPalPalette) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(L10n.tr("elite_icon_studio_title", lang: lang))
                .font(.headline)
                .foregroundStyle(palette.textPrimary)
            HStack(spacing: 8) {
                ForEach(AppLauncherIcon.allCases, id: \.self) { icon in
                    let unlocked = icon.isUnlocked(for: vm.membershipTier)
                    let selected = vm.selectedAppIcon == icon
                    let accent: Color = {
                        switch icon {
                        case .default: return Color(red: 0.25, green: 0.73, blue: 0.31)
                        case .eliteGold: return Color(red: 0.96, green: 0.72, blue: 0.18)
                        case .cyberEmerald: return Color(red: 0.22, green: 0.74, blue: 0.97)
                        case .beastCrimson: return Color(red: 1.0, green: 0.54, blue: 0.17)
                        }
                    }()
                    let title: String = {
                        switch icon {
                        case .default: return L10n.tr("icon_classic", lang: lang)
                        case .eliteGold: return L10n.tr("icon_gold", lang: lang)
                        case .cyberEmerald: return L10n.tr("icon_cyber", lang: lang)
                        case .beastCrimson: return L10n.tr("icon_beast", lang: lang)
                        }
                    }()
                    Button {
                        if unlocked { vm.setAppIcon(icon) }
                    } label: {
                        VStack(spacing: 6) {
                            Image(systemName: unlocked ? "shield.fill" : "lock.fill")
                                .font(.title3)
                                .foregroundStyle(accent)
                                .opacity(unlocked ? 1.0 : 0.45)
                            Text(title)
                                .font(.caption2.bold())
                                .lineLimit(1)
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 10)
                        .background(palette.background, in: RoundedRectangle(cornerRadius: 12))
                        .overlay(RoundedRectangle(cornerRadius: 12).stroke(selected ? accent : palette.border, lineWidth: selected ? 2 : 1))
                        .foregroundStyle(palette.textPrimary)
                    }
                    .buttonStyle(.plain)
                }
            }
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }

    @ViewBuilder
    private func themePicker(lang: String, palette: FpsPalPalette) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(L10n.tr("elite_themes_title", lang: lang))
                .font(.headline)
                .foregroundStyle(palette.textPrimary)
            HStack(spacing: 8) {
                ForEach(EliteTheme.allCases, id: \.self) { theme in
                    let p = FpsPalPalette.forTheme(theme)
                    let selected = vm.eliteTheme == theme
                    let locked = theme != .classic && !vm.membershipTier.isPaidTier
                    Button {
                        if !locked { vm.setEliteTheme(theme) }
                    } label: {
                        VStack(spacing: 6) {
                            Circle()
                                .fill(p.accent)
                                .frame(width: 24, height: 24)
                                .opacity(locked ? 0.45 : 1.0)
                            Text(themeLabel(theme, lang: lang))
                                .font(.caption2.bold())
                                .lineLimit(1)
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 10)
                        .background(p.surface, in: RoundedRectangle(cornerRadius: 12))
                        .overlay(RoundedRectangle(cornerRadius: 12).stroke(selected ? p.accent : p.border, lineWidth: selected ? 2 : 1))
                        .foregroundStyle(p.textPrimary)
                    }
                    .buttonStyle(.plain)
                }
            }
        }
        .padding(16)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(palette.border, lineWidth: 1))
    }

    @ViewBuilder
    private func plansSection(lang: String, palette: FpsPalPalette) -> some View {
        let visiblePlans: [IosProPlanCatalog] = {
            if vm.membershipTier == .beastPro || vm.storeKit.activeSku == IosProPlanCatalog.lifetime.skuId {
                return []
            }
            if vm.membershipTier.isPaidTier {
                if vm.storeKit.activeSku == IosProPlanCatalog.season3m.skuId {
                    return [.lifetime]
                }
                return [.season3m, .lifetime]
            }
            return [.season3m, .monthly, .lifetime]
        }()

        VStack(spacing: 10) {
            if !visiblePlans.isEmpty {
                ForEach(visiblePlans) { plan in
                    let storeProduct = vm.storeKit.products.first(where: { $0.id == plan.skuId })
                    let priceText = storeProduct?.displayPrice ?? plan.fallbackPrice(forLanguageCode: lang)
                    let isHero = plan == .season3m && !vm.membershipTier.isPaidTier
                    Button {
                        let appToken = vm.appleAuth.account.map {
                            ConnectedAppleAccount.deterministicAppAccountToken(forAppleUserId: $0.appleUserId)
                        }
                        Task {
                            await vm.storeKit.purchase(skuId: plan.skuId, appAccountToken: appToken) { tier, sku, jws in
                                vm.membershipTier = tier
                                if tier.isPaidTier { vm.setEliteTheme(.eliteGold) }
                                Task { await vm.syncConnectedAppleAccount() }
                            }
                        }
                    } label: {
                        VStack(alignment: .leading, spacing: 6) {
                            HStack {
                                VStack(alignment: .leading, spacing: 2) {
                                    HStack(spacing: 6) {
                                        Text(planTitle(plan, lang: lang))
                                            .font(.subheadline.bold())
                                            .foregroundStyle(palette.textPrimary)
                                        if plan.isSubscription &&
                                            !vm.membershipTier.isPaidTier &&
                                            introEligibleIds.contains(plan.skuId) {
                                            Text(L10n.tr("elite_trial_badge", lang: lang))
                                                .font(.caption2.bold())
                                                .padding(.horizontal, 6)
                                                .padding(.vertical, 2)
                                                .background(palette.accentSoft, in: Capsule())
                                                .foregroundStyle(palette.accent)
                                        }
                                    }
                                    Text(L10n.tr(plan.isSubscription ? "elite_plan_sub_note" : "elite_plan_lifetime_note", lang: lang))
                                        .font(.caption2)
                                        .foregroundStyle(palette.textSecondary)
                                }
                                Spacer()
                                Text(priceText)
                                    .font(.subheadline.bold())
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 6)
                                    .background(palette.accent, in: Capsule())
                                    .foregroundStyle(.black)
                            }
                            if plan.isSubscription {
                                Text(L10n.tr("elite_cancel_anytime", lang: lang))
                                    .font(.caption2)
                                    .foregroundStyle(palette.textSecondary.opacity(0.85))
                            }
                        }
                        .padding(14)
                        .background(palette.surface, in: RoundedRectangle(cornerRadius: 14))
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(isHero ? palette.accent : palette.border, lineWidth: isHero ? 1.5 : 1))
                    }
                    .buttonStyle(.plain)
                    .disabled(vm.storeKit.isBusy)
                }
            }

            if let msg = vm.storeKit.statusMessage {
                Text(msg)
                    .font(.caption)
                    .foregroundStyle(palette.accent)
            }
        }
    }

    @ViewBuilder
    private func legalAndRestoreFooter(lang: String, palette: FpsPalPalette) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(L10n.tr("elite_legal_note", lang: lang))
                .font(.caption2)
                .foregroundStyle(palette.textSecondary.opacity(0.75))

            HStack(spacing: 14) {
                Button(L10n.tr("elite_restore", lang: lang)) {
                    Task {
                        await vm.storeKit.restorePurchases { tier, _, _ in
                            vm.membershipTier = tier
                            Task { await vm.syncConnectedAppleAccount() }
                        }
                    }
                }
                Link(L10n.tr("settings_privacy", lang: lang), destination: privacyURL)
                Link(L10n.tr("settings_terms", lang: lang), destination: termsURL)
                if vm.membershipTier.isPaidTier {
                    Button(L10n.tr("elite_manage_subs", lang: lang)) {
                        showManageSubscriptions = true
                    }
                }
            }
            .font(.caption2)
            .foregroundStyle(palette.textSecondary)
        }
        .padding(.horizontal, 4)
        .padding(.top, 4)
    }

    private func planTitle(_ plan: IosProPlanCatalog, lang: String) -> String {
        switch plan {
        case .monthly: return L10n.tr("elite_plan_monthly", lang: lang)
        case .season3m: return L10n.tr("elite_plan_season3m", lang: lang)
        case .lifetime: return L10n.tr("elite_plan_lifetime", lang: lang)
        }
    }

    private func themeLabel(_ theme: EliteTheme, lang: String) -> String {
        switch theme {
        case .classic: return L10n.tr("theme_classic", lang: lang)
        case .eliteGold: return L10n.tr("theme_gold", lang: lang)
        case .beastCrimson: return L10n.tr("theme_crimson", lang: lang)
        case .cyberEmerald: return L10n.tr("theme_emerald", lang: lang)
        }
    }
}
