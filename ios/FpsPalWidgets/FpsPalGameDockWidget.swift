import FpsPalCore
import SwiftUI
import WidgetKit

struct FpsPalDockEntry: TimelineEntry {
    let date: Date
    let snapshot: WidgetCockpitSnapshot
}

struct FpsPalDockProvider: TimelineProvider {
    func placeholder(in context: Context) -> FpsPalDockEntry {
        FpsPalDockEntry(date: Date(), snapshot: .placeholder)
    }

    func getSnapshot(in context: Context, completion: @escaping (FpsPalDockEntry) -> Void) {
        completion(FpsPalDockEntry(date: Date(), snapshot: SharedCockpitStore.loadSnapshot()))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<FpsPalDockEntry>) -> Void) {
        let entry = FpsPalDockEntry(date: Date(), snapshot: SharedCockpitStore.loadSnapshot())
        let nextRefresh = Calendar.current.date(byAdding: .minute, value: 15, to: Date()) ?? Date().addingTimeInterval(900)
        completion(Timeline(entries: [entry], policy: .after(nextRefresh)))
    }
}

struct FpsPalGameDockWidgetView: View {
    @Environment(\.widgetFamily) private var family
    let entry: FpsPalDockEntry

    private var thermal: AppleThermalLevel {
        AppleThermalLevel(rawValue: entry.snapshot.thermalLevelRaw) ?? .nominal
    }

    private var thermalColor: Color {
        switch thermal {
        case .nominal: return Color(red: 0.25, green: 0.78, blue: 0.40)
        case .fair: return Color(red: 0.95, green: 0.72, blue: 0.22)
        case .serious, .critical: return Color(red: 0.95, green: 0.34, blue: 0.30)
        }
    }

    private var thermalLabel: String {
        let lang = entry.snapshot.languageCode
        switch thermal {
        case .nominal: return L10n.tr("thermal_nominal", lang: lang)
        case .fair: return L10n.tr("thermal_fair", lang: lang)
        case .serious: return L10n.tr("thermal_serious", lang: lang)
        case .critical: return L10n.tr("thermal_critical", lang: lang)
        }
    }

    var body: some View {
        switch family {
        case .accessoryRectangular:
            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: 4) {
                    Image(systemName: "shield.lefthalf.filled")
                    Text("FpsPal")
                        .font(.caption.bold())
                }
                Text(thermalLabel)
                    .font(.caption2)
                    .lineLimit(1)
                Text("\(entry.snapshot.chipDisplayName) · \(entry.snapshot.maxRefreshHz)Hz")
                    .font(.caption2)
                    .foregroundStyle(.secondary)
                    .lineLimit(1)
            }
            .containerBackground(.clear, for: .widget)

        case .systemSmall:
            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    Image(systemName: "gamecontroller.fill")
                        .foregroundStyle(thermalColor)
                    Text("FpsPal")
                        .font(.caption.bold())
                        .foregroundStyle(.white)
                    Spacer()
                }
                Text(thermalLabel)
                    .font(.caption2.bold())
                    .padding(.horizontal, 8)
                    .padding(.vertical, 4)
                    .background(thermalColor.opacity(0.18), in: Capsule())
                    .foregroundStyle(thermalColor)
                Spacer()
                if let first = entry.snapshot.topGames.first {
                    Text(first.title)
                        .font(.footnote.bold())
                        .foregroundStyle(.white)
                        .lineLimit(1)
                    Text("\(first.targetFps) FPS · \(entry.snapshot.maxRefreshHz)Hz")
                        .font(.caption2)
                        .foregroundStyle(.gray)
                }
            }
            .padding(12)
            .containerBackground(Color(red: 0.04, green: 0.06, blue: 0.08), for: .widget)

        default:
            VStack(alignment: .leading, spacing: 10) {
                HStack {
                    Label("FpsPal", systemImage: "shield.lefthalf.filled")
                        .font(.caption.bold())
                        .foregroundStyle(.white)
                    Spacer()
                    Text(thermalLabel)
                        .font(.caption2.bold())
                        .padding(.horizontal, 8)
                        .padding(.vertical, 3)
                        .background(thermalColor.opacity(0.18), in: Capsule())
                        .foregroundStyle(thermalColor)
                }
                HStack(spacing: 8) {
                    ForEach(entry.snapshot.topGames.prefix(4)) { slot in
                        VStack(alignment: .leading, spacing: 4) {
                            Image(systemName: "play.circle.fill")
                                .font(.title3)
                                .foregroundStyle(thermalColor)
                            Text(slot.title)
                                .font(.caption2.bold())
                                .foregroundStyle(.white)
                                .lineLimit(1)
                            Text("\(slot.targetFps) FPS")
                                .font(.system(size: 10, weight: .semibold))
                                .foregroundStyle(.gray)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(8)
                        .background(Color.white.opacity(0.06), in: RoundedRectangle(cornerRadius: 10))
                    }
                }
            }
            .padding(12)
            .containerBackground(Color(red: 0.04, green: 0.06, blue: 0.08), for: .widget)
        }
    }
}

struct FpsPalGameDockWidget: Widget {
    let kind: String = "FpsPalGameDockWidget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: FpsPalDockProvider()) { entry in
            FpsPalGameDockWidgetView(entry: entry)
        }
        .configurationDisplayName("FpsPal Game Dock")
        .description("Live Apple thermal readiness and 1-tap quick launch dock.")
        .supportedFamilies([.systemSmall, .systemMedium, .accessoryRectangular])
    }
}
