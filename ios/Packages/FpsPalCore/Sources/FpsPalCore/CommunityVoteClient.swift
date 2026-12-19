import CryptoKit
import Foundation

public enum VoteChoice: String, Codable, Equatable, Sendable {
    case stable = "STABLE"
    case heated = "HEATED"
}

public struct VoteSummaryDto: Codable, Equatable, Sendable {
    public let profileId: String
    public let socKey: String
    public let tier: ComfortTier
    public let socStable: Int
    public let socHeated: Int
    public let tierStable: Int
    public let tierHeated: Int

    public init(
        profileId: String,
        socKey: String,
        tier: ComfortTier,
        socStable: Int = 0,
        socHeated: Int = 0,
        tierStable: Int = 0,
        tierHeated: Int = 0
    ) {
        self.profileId = profileId
        self.socKey = socKey
        self.tier = tier
        self.socStable = socStable
        self.socHeated = socHeated
        self.tierStable = tierStable
        self.tierHeated = tierHeated
    }
}

public struct VoteSubmitRequestDto: Codable, Equatable, Sendable {
    public let profileId: String
    public let socKey: String
    public let tier: ComfortTier
    public let vote: VoteChoice
    public let voterHash: String
    public let appVersion: String

    public init(
        profileId: String,
        socKey: String,
        tier: ComfortTier,
        vote: VoteChoice,
        voterHash: String,
        appVersion: String = "1.0.0"
    ) {
        self.profileId = profileId
        self.socKey = socKey
        self.tier = tier
        self.vote = vote
        self.voterHash = voterHash
        self.appVersion = appVersion
    }
}

public enum VoteDisplayScope: String, Equatable, Sendable {
    case noVotesYet = "NO_VOTES_YET"
    case earlySamplesSoc = "EARLY_SAMPLES_SOC"
    case earlySamplesTier = "EARLY_SAMPLES_TIER"
    case sameSoc = "SAME_SOC"
    case sameTier = "SAME_TIER"
}

public struct CommunityConfidenceReport: Equatable, Sendable {
    public let scope: VoteDisplayScope
    public let stableCount: Int
    public let heatedCount: Int
    public let totalCount: Int
    public let stablePercent: Int?
    public let shouldWarnThermal: Bool
    public let bayesianStablePercent: Int?
    public let isBayesianBlended: Bool

    public init(
        scope: VoteDisplayScope,
        stableCount: Int,
        heatedCount: Int,
        totalCount: Int,
        stablePercent: Int?,
        shouldWarnThermal: Bool,
        bayesianStablePercent: Int?,
        isBayesianBlended: Bool
    ) {
        self.scope = scope
        self.stableCount = stableCount
        self.heatedCount = heatedCount
        self.totalCount = totalCount
        self.stablePercent = stablePercent
        self.shouldWarnThermal = shouldWarnThermal
        self.bayesianStablePercent = bayesianStablePercent
        self.isBayesianBlended = isBayesianBlended
    }
}

public enum DeviceVoteBucketer {
    public static func sanitizeSlug(_ raw: String) -> String {
        let lowered = raw.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        guard !lowered.isEmpty else { return "" }
        let replaced = lowered.replacingOccurrences(of: "[^a-z0-9_-]+", with: "_", options: .regularExpression)
        let collapsed = replaced.replacingOccurrences(of: "_+", with: "_", options: .regularExpression)
        let trimmed = collapsed.trimmingCharacters(in: CharacterSet(charactersIn: "_-"))
        return String(trimmed.prefix(48))
    }

    public static func resolveSocKey(hardware: AppleHardwareSnapshot, classification: DeviceClassification) -> String {
        if let matched = classification.matchedSoc?.id {
            let slug = sanitizeSlug(matched)
            if slug.count >= 2 { return slug }
        }
        let chipSlug = sanitizeSlug(hardware.chipId)
        if chipSlug.count >= 2 { return chipSlug }
        return classification.effectiveTier.rawValue.lowercased()
    }

    public static func computeVoterHash(localSalt: String, profileId: String, socKey: String) -> String {
        let input = "\(localSalt)|\(profileId)|\(socKey)"
        return CatalogUpdateClient.sha256Hex(input)
    }
}

public enum CommunityConfidenceEvaluator {
    public static let minPercentSample = 3
    public static let bayesianTargetSample = 5
    public static let thermalWarnMinSample = 5
    public static let thermalWarnRatioPercent = 40
    public static let bayesianPriorWeight = 5.0
    public static let neutralPriorRate = 0.75
    private static let tierShrinkWeight = 2.0

    public static func evaluate(_ summary: VoteSummaryDto) -> CommunityConfidenceReport {
        let socStable = max(0, summary.socStable)
        let socHeated = max(0, summary.socHeated)
        let socTotal = socStable + socHeated

        let tierStable = max(0, summary.tierStable)
        let tierHeated = max(0, summary.tierHeated)
        let tierTotal = tierStable + tierHeated

        let scope: VoteDisplayScope
        let stable: Int
        let heated: Int
        if socTotal >= minPercentSample {
            (scope, stable, heated) = (.sameSoc, socStable, socHeated)
        } else if tierTotal >= minPercentSample {
            (scope, stable, heated) = (.sameTier, tierStable, tierHeated)
        } else if socTotal > 0 {
            (scope, stable, heated) = (.earlySamplesSoc, socStable, socHeated)
        } else if tierTotal > 0 {
            (scope, stable, heated) = (.earlySamplesTier, tierStable, tierHeated)
        } else {
            (scope, stable, heated) = (.noVotesYet, 0, 0)
        }

        let total = stable + heated
        let stablePercent: Int? = total >= minPercentSample
            ? min(100, max(0, Int(((Double(stable) * 100.0) / Double(total)).rounded())))
            : nil

        let bayesianStablePercent: Int?
        let isBayesianBlended: Bool
        if socTotal == 0 && tierTotal == 0 {
            bayesianStablePercent = nil
            isBayesianBlended = false
        } else if socTotal >= bayesianTargetSample {
            bayesianStablePercent = min(100, max(0, Int(((Double(socStable) * 100.0) / Double(socTotal)).rounded())))
            isBayesianBlended = false
        } else {
            let otherTierTotal = max(0, tierTotal - socTotal)
            let otherTierStable = max(0, tierStable - socStable)
            let tierPriorRate: Double
            if otherTierTotal > 0 {
                tierPriorRate = (Double(otherTierStable) + tierShrinkWeight * neutralPriorRate) /
                    (Double(otherTierTotal) + tierShrinkWeight)
            } else {
                tierPriorRate = neutralPriorRate
            }
            let blended = (Double(socStable) + bayesianPriorWeight * tierPriorRate) /
                (Double(socTotal) + bayesianPriorWeight)
            bayesianStablePercent = min(100, max(0, Int((blended * 100.0).rounded())))
            isBayesianBlended = true
        }

        let shouldWarnThermal = total >= thermalWarnMinSample && (heated * 100) >= (total * thermalWarnRatioPercent)

        return CommunityConfidenceReport(
            scope: scope,
            stableCount: stable,
            heatedCount: heated,
            totalCount: total,
            stablePercent: stablePercent,
            shouldWarnThermal: shouldWarnThermal,
            bayesianStablePercent: bayesianStablePercent,
            isBayesianBlended: isBayesianBlended
        )
    }
}

public struct CommunityVoteClient: Sendable {
    public static let defaultBaseURL = "https://framesafe-api.huseyinyalciinn.workers.dev"
    private let baseURL: String
    private let userAgent: String

    public init(baseURL: String = Self.defaultBaseURL, userAgent: String = "FpsPal-iOS/1.0.0") {
        self.baseURL = baseURL
        self.userAgent = userAgent
    }

    public func fetchSummary(profileId: String, socKey: String, tier: ComfortTier) async -> VoteSummaryDto? {
        guard var components = URLComponents(string: "\(baseURL)/v1/votes"),
              components.scheme?.lowercased() == "https" else {
            return nil
        }
        components.queryItems = [
            URLQueryItem(name: "profileId", value: profileId),
            URLQueryItem(name: "socKey", value: socKey),
            URLQueryItem(name: "tier", value: tier.rawValue),
        ]
        guard let url = components.url else { return nil }
        var req = URLRequest(url: url)
        req.timeoutInterval = 8
        req.setValue(userAgent, forHTTPHeaderField: "User-Agent")
        do {
            let (data, response) = try await URLSession.shared.data(for: req)
            guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
                return nil
            }
            return try JSONDecoder().decode(VoteSummaryDto.self, from: data)
        } catch {
            return nil
        }
    }

    public func submitVote(_ payload: VoteSubmitRequestDto) async -> VoteSummaryDto? {
        guard let url = URL(string: "\(baseURL)/v1/votes"),
              url.scheme?.lowercased() == "https" else {
            return nil
        }
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.timeoutInterval = 8
        req.setValue("application/json; charset=utf-8", forHTTPHeaderField: "Content-Type")
        req.setValue(userAgent, forHTTPHeaderField: "User-Agent")
        do {
            req.httpBody = try JSONEncoder().encode(payload)
            let (data, response) = try await URLSession.shared.data(for: req)
            guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
                return nil
            }
            return try JSONDecoder().decode(VoteSummaryDto.self, from: data)
        } catch {
            return nil
        }
    }
}
