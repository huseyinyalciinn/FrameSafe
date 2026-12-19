import ActivityKit
import AppIntents
import FpsPalCore
import SwiftUI
import WidgetKit

struct FpsPalSessionLiveActivity: Widget {
    private func thermalColor(_ raw: String) -> Color {
        switch AppleThermalLevel(rawValue: raw) ?? .nominal {
        case .nominal: return Color(red: 0.25, green: 0.78, blue: 0.40)
        case .fair: return Color(red: 0.95, green: 0.72, blue: 0.22)
        case .serious, .critical: return Color(red: 0.95, green: 0.34, blue: 0.30)
        }
    }

    private func modeShortLabel(_ raw: String) -> String {
        switch ComfortMode(rawValue: raw) ?? .balanced {
        case .coolBattery: return "Cool"
        case .balanced: return "Balanced"
        case .maxStable: return "Max FPS"
        }
    }

    var body: some WidgetConfiguration {
        ActivityConfiguration(for: FpsPalSessionAttributes.self) { context in
            // Lock Screen / Notification Center Live Activity Banner
            VStack(alignment: .leading, spacing: 10) {
                HStack {
                    Image(systemName: "gamecontroller.fill")
                        .foregroundStyle(thermalColor(context.state.thermalLevelRaw))
                    Text(context.attributes.gameTitle)
                        .font(.subheadline.bold())
                        .foregroundStyle(.white)
                    Spacer()
                    Text("\(context.state.targetFps) FPS")
                        .font(.caption.bold())
                        .padding(.horizontal, 8)
                        .padding(.vertical, 3)
                        .background(thermalColor(context.state.thermalLevelRaw).opacity(0.2), in: Capsule())
                        .foregroundStyle(thermalColor(context.state.thermalLevelRaw))
                }
                HStack(spacing: 8) {
                    Button(intent: SwitchComfortModeIntent(mode: .coolBattery)) {
                        Text("Cool")
                            .font(.caption2.bold())
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.bordered)
                    .tint(context.state.comfortModeRaw == ComfortMode.coolBattery.rawValue ? .green : .gray)

                    Button(intent: SwitchComfortModeIntent(mode: .balanced)) {
                        Text("Balanced")
                            .font(.caption2.bold())
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.bordered)
                    .tint(context.state.comfortModeRaw == ComfortMode.balanced.rawValue ? .blue : .gray)

                    Button(intent: SwitchComfortModeIntent(mode: .maxStable)) {
                        Text("Max FPS")
                            .font(.caption2.bold())
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.bordered)
                    .tint(context.state.comfortModeRaw == ComfortMode.maxStable.rawValue ? .orange : .gray)

                    Button(intent: EndGameSessionIntent()) {
                        Image(systemName: "stop.circle.fill")
                    }
                    .buttonStyle(.bordered)
                    .tint(.red)
                }
            }
            .padding(14)
            .activityBackgroundTint(Color(red: 0.05, green: 0.07, blue: 0.10))
            .activitySystemActionForegroundColor(.white)
        } dynamicIsland: { context in
            DynamicIsland {
                DynamicIslandExpandedRegion(.leading) {
                    Label(context.attributes.gameTitle, systemImage: "gamecontroller.fill")
                        .font(.caption.bold())
                        .lineLimit(1)
                }
                DynamicIslandExpandedRegion(.trailing) {
                    Text("\(context.state.targetFps) FPS")
                        .font(.caption.bold())
                        .foregroundStyle(thermalColor(context.state.thermalLevelRaw))
                }
                DynamicIslandExpandedRegion(.bottom) {
                    HStack(spacing: 6) {
                        Button(intent: SwitchComfortModeIntent(mode: .coolBattery)) {
                            Text("Cool").font(.caption2.bold())
                        }
                        .buttonStyle(.bordered)
                        .tint(context.state.comfortModeRaw == ComfortMode.coolBattery.rawValue ? .green : .gray)

                        Button(intent: SwitchComfortModeIntent(mode: .balanced)) {
                            Text("Balanced").font(.caption2.bold())
                        }
                        .buttonStyle(.bordered)
                        .tint(context.state.comfortModeRaw == ComfortMode.balanced.rawValue ? .blue : .gray)

                        Button(intent: SwitchComfortModeIntent(mode: .maxStable)) {
                            Text("Max").font(.caption2.bold())
                        }
                        .buttonStyle(.bordered)
                        .tint(context.state.comfortModeRaw == ComfortMode.maxStable.rawValue ? .orange : .gray)

                        Spacer()

                        Button(intent: EndGameSessionIntent()) {
                            Image(systemName: "stop.circle.fill")
                        }
                        .buttonStyle(.bordered)
                        .tint(.red)
                    }
                }
            } compactLeading: {
                Image(systemName: "gamecontroller.fill")
                    .foregroundStyle(thermalColor(context.state.thermalLevelRaw))
            } compactTrailing: {
                Text("\(context.state.targetFps)")
                    .font(.caption2.bold())
                    .foregroundStyle(thermalColor(context.state.thermalLevelRaw))
            } minimal: {
                Image(systemName: "shield.lefthalf.filled")
                    .foregroundStyle(thermalColor(context.state.thermalLevelRaw))
            }
            .keylineTint(thermalColor(context.state.thermalLevelRaw))
        }
    }
}
