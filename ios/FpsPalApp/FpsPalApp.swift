import FpsPalCore
import SwiftUI

@main
struct FpsPalApp: App {
    @StateObject private var vm = AppViewModel()

    var body: some Scene {
        WindowGroup {
            RootTabView()
                .environmentObject(vm)
                .preferredColorScheme(.dark)
                .task {
                    await vm.bootstrap()
                }
        }
    }
}

struct RootTabView: View {
    @EnvironmentObject private var vm: AppViewModel

    var body: some View {
        let lang = vm.resolvedLanguage
        let palette = FpsPalPalette.forTheme(vm.eliteTheme)

        TabView(selection: $vm.selectedTab) {
            GamesView()
                .tabItem {
                    Label(L10n.tr("tab_games", lang: lang), systemImage: "gamecontroller.fill")
                }
                .tag(AppTab.games)

            DeviceHealthView()
                .tabItem {
                    Label(L10n.tr("tab_health", lang: lang), systemImage: "waveform.path.ecg")
                }
                .tag(AppTab.health)

            EliteClubView()
                .tabItem {
                    Label(L10n.tr("tab_elite", lang: lang), systemImage: "crown.fill")
                }
                .tag(AppTab.elite)

            SettingsView()
                .tabItem {
                    Label(L10n.tr("tab_settings", lang: lang), systemImage: "gearshape.fill")
                }
                .tag(AppTab.settings)
        }
        .tint(palette.accent)
        .sheet(isPresented: $vm.isFeedbackSheetPresented) {
            FeedbackSheetView(preselectedGameId: vm.feedbackContextGameId)
                .environmentObject(vm)
        }
    }
}
