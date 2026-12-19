import AuthenticationServices
import Foundation
import FpsPalCore
import Security

@MainActor
final class AppleAuthManager: ObservableObject {
    @Published private(set) var account: ConnectedAppleAccount?
    @Published private(set) var lastAuthorizationCode: String = ""

    private let keychainService = "com.huseyindev.framesafe.siwa"
    private let keychainKey = "connected_apple_account_v1"

    init() {
        self.account = loadFromKeychain()
    }

    func handleAuthorizationResult(_ result: Result<ASAuthorization, Error>) -> ConnectedAppleAccount? {
        guard case .success(let auth) = result,
              let credential = auth.credential as? ASAuthorizationAppleIDCredential else {
            return nil
        }

        let userId = credential.user
        let existing = loadFromKeychain()
        let rawEmail = credential.email?.trimmingCharacters(in: .whitespacesAndNewlines)
        let resolvedEmail: String
        if let rawEmail, !rawEmail.isEmpty {
            resolvedEmail = rawEmail.lowercased()
        } else if let existing, existing.appleUserId == userId, !existing.email.isEmpty {
            resolvedEmail = existing.email
        } else {
            resolvedEmail = ConnectedAppleAccount.syntheticEmail(forAppleUserId: userId)
        }

        let given = credential.fullName?.givenName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        let family = credential.fullName?.familyName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        let combined = [given, family].filter { !$0.isEmpty }.joined(separator: " ")
        let displayName = !combined.isEmpty
            ? combined
            : (existing?.displayName.isEmpty == false ? existing!.displayName : "Player")

        if let codeData = credential.authorizationCode,
           let code = String(data: codeData, encoding: .utf8) {
            self.lastAuthorizationCode = code
        }

        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let connected = ConnectedAppleAccount(
            appleUserId: userId,
            email: resolvedEmail,
            displayName: displayName,
            connectedAtEpochMs: existing?.connectedAtEpochMs ?? nowMs,
            lastSyncedEpochMs: nowMs,
            welcomeReceiptId: existing?.welcomeReceiptId
        )
        saveToKeychain(connected)
        self.account = connected
        return connected
    }

    func updateSyncedMetadata(displayName: String?, receiptId: String?) {
        guard let current = account else { return }
        let updated = ConnectedAppleAccount(
            appleUserId: current.appleUserId,
            email: current.email,
            displayName: (displayName?.isEmpty == false ? displayName! : current.displayName),
            connectedAtEpochMs: current.connectedAtEpochMs,
            lastSyncedEpochMs: Int64(Date().timeIntervalSince1970 * 1000),
            welcomeReceiptId: receiptId ?? current.welcomeReceiptId
        )
        saveToKeychain(updated)
        self.account = updated
    }

    func clearLocalAccount() {
        deleteFromKeychain()
        self.account = nil
        self.lastAuthorizationCode = ""
    }

    private func saveToKeychain(_ account: ConnectedAppleAccount) {
        guard let data = try? JSONEncoder().encode(account) else { return }
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainKey,
        ]
        SecItemDelete(query as CFDictionary)
        var addQuery = query
        addQuery[kSecValueData as String] = data
        addQuery[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        SecItemAdd(addQuery as CFDictionary, nil)
    }

    private func loadFromKeychain() -> ConnectedAppleAccount? {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainKey,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne,
        ]
        var item: CFTypeRef?
        let status = SecItemCopyMatching(query as CFDictionary, &item)
        guard status == errSecSuccess, let data = item as? Data else { return nil }
        return try? JSONDecoder().decode(ConnectedAppleAccount.self, from: data)
    }

    private func deleteFromKeychain() {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainKey,
        ]
        SecItemDelete(query as CFDictionary)
    }
}
