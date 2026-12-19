// swift-tools-version: 5.10
import PackageDescription

let package = Package(
    name: "FpsPalCore",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v17),
        .macOS(.v14),
    ],
    products: [
        .library(
            name: "FpsPalCore",
            targets: ["FpsPalCore"]
        ),
    ],
    targets: [
        .target(
            name: "FpsPalCore",
            resources: [
                .process("Resources/profiles_v1.json"),
            ]
        ),
        .testTarget(
            name: "FpsPalCoreTests",
            dependencies: ["FpsPalCore"]
        ),
    ]
)
