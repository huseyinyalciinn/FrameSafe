import SwiftUI
import WidgetKit

@main
struct FpsPalWidgetsBundle: WidgetBundle {
    var body: some Widget {
        FpsPalGameDockWidget()
        FpsPalSessionLiveActivity()
    }
}
