import Foundation

public enum CatalogVersionComparator {
    public static func isNewer(_ candidate: String, than current: String) -> Bool {
        compare(candidate, current) > 0
    }

    public static func compare(_ left: String, _ right: String) -> Int {
        let leftParts = left.trimmingCharacters(in: .whitespacesAndNewlines)
            .split(separator: ".")
            .map(String.init)
            .filter { !$0.isEmpty }
        let rightParts = right.trimmingCharacters(in: .whitespacesAndNewlines)
            .split(separator: ".")
            .map(String.init)
            .filter { !$0.isEmpty }
        let maxLen = max(leftParts.count, rightParts.count)

        for i in 0..<maxLen {
            let lPart = i < leftParts.count ? leftParts[i] : "0"
            let rPart = i < rightParts.count ? rightParts[i] : "0"

            if let lNum = Int64(lPart), let rNum = Int64(rPart) {
                if lNum < rNum { return -1 }
                if lNum > rNum { return 1 }
            } else {
                let cmp = lPart.caseInsensitiveCompare(rPart)
                if cmp == .orderedAscending { return -1 }
                if cmp == .orderedDescending { return 1 }
            }
        }
        return 0
    }
}
