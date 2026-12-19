import FpsPalCore
import SwiftUI

struct FeedbackSheetView: View {
    @EnvironmentObject private var vm: AppViewModel
    @Environment(\.dismiss) private var dismiss

    let preselectedGameId: String
    @State private var category: FeedbackCategory = .gameRequest
    @State private var message: String = ""
    @State private var isSending: Bool = false
    @State private var sent: Bool = false

    var body: some View {
        let lang = vm.resolvedLanguage
        let palette = FpsPalPalette.forTheme(vm.eliteTheme)

        NavigationStack {
            Form {
                Section(L10n.tr("feedback_subtitle", lang: lang)) {
                    Picker("Category", selection: $category) {
                        Text(L10n.tr("feedback_cat_game", lang: lang)).tag(FeedbackCategory.gameRequest)
                        Text(L10n.tr("feedback_cat_tune", lang: lang)).tag(FeedbackCategory.recipeTune)
                        Text(L10n.tr("feedback_cat_bug", lang: lang)).tag(FeedbackCategory.bug)
                        Text(L10n.tr("feedback_cat_idea", lang: lang)).tag(FeedbackCategory.idea)
                    }
                    .pickerStyle(.segmented)

                    TextEditor(text: $message)
                        .frame(minHeight: 120)
                }

                if sent {
                    Section {
                        Label(L10n.tr("feedback_sent", lang: lang), systemImage: "checkmark.circle.fill")
                            .foregroundStyle(palette.accent)
                    }
                }
            }
            .navigationTitle(L10n.tr("feedback_title", lang: lang))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Close") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L10n.tr("feedback_send", lang: lang)) {
                        Task {
                            isSending = true
                            let ok = await vm.submitFeedback(category: category, message: message, gameId: preselectedGameId)
                            isSending = false
                            if ok {
                                sent = true
                                message = ""
                            }
                        }
                    }
                    .disabled(isSending || !FeedbackValidator.isValidMessage(message))
                }
            }
        }
    }
}
