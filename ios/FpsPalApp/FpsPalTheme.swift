import FpsPalCore
import SwiftUI

struct FpsPalPalette {
    let background: Color
    let surface: Color
    let border: Color
    let accent: Color
    let accentSoft: Color
    let textPrimary: Color
    let textSecondary: Color

    static func forTheme(_ theme: EliteTheme) -> FpsPalPalette {
        switch theme {
        case .classic:
            return FpsPalPalette(
                background: Color(red: 0.035, green: 0.051, blue: 0.071),
                surface: Color(red: 0.075, green: 0.098, blue: 0.133),
                border: Color(red: 0.145, green: 0.188, blue: 0.243),
                accent: Color(red: 0.247, green: 0.725, blue: 0.314),
                accentSoft: Color(red: 0.247, green: 0.725, blue: 0.314).opacity(0.16),
                textPrimary: Color(red: 0.941, green: 0.965, blue: 0.988),
                textSecondary: Color(red: 0.588, green: 0.647, blue: 0.714)
            )
        case .eliteGold:
            return FpsPalPalette(
                background: Color(red: 0.043, green: 0.039, blue: 0.027),
                surface: Color(red: 0.094, green: 0.082, blue: 0.055),
                border: Color(red: 0.341, green: 0.275, blue: 0.118),
                accent: Color(red: 0.949, green: 0.757, blue: 0.227),
                accentSoft: Color(red: 0.949, green: 0.757, blue: 0.227).opacity(0.18),
                textPrimary: Color(red: 0.984, green: 0.969, blue: 0.922),
                textSecondary: Color(red: 0.741, green: 0.686, blue: 0.545)
            )
        case .beastCrimson:
            return FpsPalPalette(
                background: Color(red: 0.055, green: 0.024, blue: 0.031),
                surface: Color(red: 0.114, green: 0.047, blue: 0.063),
                border: Color(red: 0.365, green: 0.125, blue: 0.165),
                accent: Color(red: 0.961, green: 0.294, blue: 0.369),
                accentSoft: Color(red: 0.961, green: 0.294, blue: 0.369).opacity(0.18),
                textPrimary: Color(red: 0.992, green: 0.949, blue: 0.957),
                textSecondary: Color(red: 0.769, green: 0.584, blue: 0.616)
            )
        case .cyberEmerald:
            return FpsPalPalette(
                background: Color(red: 0.020, green: 0.055, blue: 0.055),
                surface: Color(red: 0.043, green: 0.110, blue: 0.110),
                border: Color(red: 0.086, green: 0.275, blue: 0.263),
                accent: Color(red: 0.094, green: 0.902, blue: 0.745),
                accentSoft: Color(red: 0.094, green: 0.902, blue: 0.745).opacity(0.18),
                textPrimary: Color(red: 0.925, green: 0.992, blue: 0.980),
                textSecondary: Color(red: 0.541, green: 0.745, blue: 0.718)
            )
        }
    }

    static func thermalColor(_ level: AppleThermalLevel) -> Color {
        switch level {
        case .nominal: return Color(red: 0.25, green: 0.78, blue: 0.40)
        case .fair: return Color(red: 0.95, green: 0.72, blue: 0.22)
        case .serious, .critical: return Color(red: 0.95, green: 0.34, blue: 0.30)
        }
    }
}

struct UniversalReadableContainer: ViewModifier {
    func body(content: Content) -> some View {
        content
            .frame(maxWidth: 780)
            .frame(maxWidth: .infinity)
    }
}

extension View {
    func universalReadableWidth() -> some View {
        modifier(UniversalReadableContainer())
    }
}
