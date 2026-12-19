import Foundation

public enum FeedbackCategory: String, Codable, CaseIterable, Equatable, Sendable {
    case gameRequest = "GAME_REQUEST"
    case recipeTune = "RECIPE_TUNE"
    case bug = "BUG"
    case idea = "IDEA"
}

public struct FeedbackSubmitRequestDto: Codable, Equatable, Sendable {
    public let category: FeedbackCategory
    public let message: String
    public let gameId: String
    public let socKey: String
    public let tier: String
    public let deviceModel: String
    public let appVersion: String
    public let locale: String

    public init(
        category: FeedbackCategory,
        message: String,
        gameId: String = "",
        socKey: String = "",
        tier: String = "",
        deviceModel: String = "",
        appVersion: String = "1.0.0",
        locale: String = "en"
    ) {
        self.category = category
        self.message = message
        self.gameId = gameId
        self.socKey = socKey
        self.tier = tier
        self.deviceModel = deviceModel
        self.appVersion = appVersion
        self.locale = locale
    }
}

public struct FeedbackSubmitResponseDto: Codable, Equatable, Sendable {
    public let status: String
    public let feedbackId: String
}

public enum FeedbackValidator {
    public static let minMessageChars = 3
    public static let maxMessageChars = 1000

    public static func sanitizeMessage(_ raw: String) -> String {
        let cleaned = raw.replacingOccurrences(of: "\u{0000}", with: "")
            .trimmingCharacters(in: .whitespacesAndNewlines)
        return String(cleaned.prefix(maxMessageChars))
    }

    public static func isValidMessage(_ raw: String) -> Bool {
        sanitizeMessage(raw).count >= minMessageChars
    }
}

public struct FeedbackClient: Sendable {
    public static let defaultBaseURL = "https://framesafe-api.huseyinyalciinn.workers.dev"
    private let baseURL: String
    private let userAgent: String

    public init(baseURL: String = Self.defaultBaseURL, userAgent: String = "FpsPal-iOS/1.0.0") {
        self.baseURL = baseURL
        self.userAgent = userAgent
    }

    public func submit(_ request: FeedbackSubmitRequestDto) async -> FeedbackSubmitResponseDto? {
        guard FeedbackValidator.isValidMessage(request.message),
              let url = URL(string: "\(baseURL)/v1/feedback"),
              url.scheme?.lowercased() == "https" else {
            return nil
        }
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.timeoutInterval = 8
        req.setValue("application/json; charset=utf-8", forHTTPHeaderField: "Content-Type")
        req.setValue(userAgent, forHTTPHeaderField: "User-Agent")
        do {
            req.httpBody = try JSONEncoder().encode(request)
            let (data, response) = try await URLSession.shared.data(for: req)
            guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
                return nil
            }
            return try JSONDecoder().decode(FeedbackSubmitResponseDto.self, from: data)
        } catch {
            return nil
        }
    }
}
