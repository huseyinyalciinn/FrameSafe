import FpsPalCore
import StoreKit
import SwiftUI

@MainActor
final class StoreKitManager: ObservableObject {
    @Published private(set) var products: [Product] = []
    @Published private(set) var activeSku: String?
    @Published private(set) var latestSignedJws: String = ""
    @Published private(set) var statusMessage: String?
    @Published private(set) var isBusy: Bool = false

    private var updatesTask: Task<Void, Never>?

    deinit {
        updatesTask?.cancel()
    }

    func startObserving(onEntitlementChange: @escaping @MainActor (MembershipTier, String, String) -> Void) {
        updatesTask?.cancel()
        updatesTask = Task { [weak self] in
            for await result in Transaction.updates {
                guard let self else { return }
                await self.handle(verificationResult: result, onEntitlementChange: onEntitlementChange)
            }
        }
    }

    func loadProducts() async {
        let ids = IosProPlanCatalog.allCases.map(\.skuId)
        do {
            let loaded = try await Product.products(for: ids)
            self.products = loaded.sorted { $0.price < $1.price }
        } catch {
            self.products = []
        }
    }

    func refreshCurrentEntitlements(onEntitlementChange: @escaping @MainActor (MembershipTier, String, String) -> Void) async {
        var foundSku: String?
        var foundJws = ""
        for await result in Transaction.currentEntitlements {
            if case .verified(let tx) = result,
               tx.revocationDate == nil,
               IosProPlanCatalog(rawValue: tx.productID) != nil {
                foundSku = tx.productID
                foundJws = result.jwsRepresentation
            }
        }
        self.activeSku = foundSku
        self.latestSignedJws = foundJws
        if let foundSku {
            onEntitlementChange(.pro, foundSku, foundJws)
        }
    }

    func purchase(
        skuId: String,
        appAccountToken: UUID?,
        onEntitlementChange: @escaping @MainActor (MembershipTier, String, String) -> Void
    ) async {
        guard let product = products.first(where: { $0.id == skuId }) else {
            statusMessage = "App Store products are loading. Please try again."
            return
        }
        isBusy = true
        defer { isBusy = false }
        do {
            var options: Set<Product.PurchaseOption> = []
            if let token = appAccountToken {
                options.insert(.appAccountToken(token))
            }
            let result = try await product.purchase(options: options)
            switch result {
            case .success(let verification):
                await handle(verificationResult: verification, onEntitlementChange: onEntitlementChange)
            case .userCancelled:
                statusMessage = nil
            case .pending:
                statusMessage = "Purchase pending approval."
            @unknown default:
                break
            }
        } catch {
            statusMessage = error.localizedDescription
        }
    }

    func restorePurchases(onEntitlementChange: @escaping @MainActor (MembershipTier, String, String) -> Void) async {
        isBusy = true
        defer { isBusy = false }
        do {
            try await AppStore.sync()
            await refreshCurrentEntitlements(onEntitlementChange: onEntitlementChange)
            statusMessage = activeSku != nil ? "Purchases restored." : "No previous active purchases found."
        } catch {
            statusMessage = error.localizedDescription
        }
    }

    private func handle(
        verificationResult: VerificationResult<StoreKit.Transaction>,
        onEntitlementChange: @escaping @MainActor (MembershipTier, String, String) -> Void
    ) async {
        switch verificationResult {
        case .verified(let tx):
            guard tx.revocationDate == nil, IosProPlanCatalog(rawValue: tx.productID) != nil else {
                await tx.finish()
                return
            }
            let jws = verificationResult.jwsRepresentation
            self.activeSku = tx.productID
            self.latestSignedJws = jws
            await tx.finish()
            onEntitlementChange(.pro, tx.productID, jws)
        case .unverified:
            statusMessage = "Could not verify App Store receipt."
        }
    }
}
