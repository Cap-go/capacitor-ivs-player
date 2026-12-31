// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "CapgoCapacitorIvsPlayer",
    platforms: [.iOS(.v16)],
    products: [
        .library(
            name: "CapgoCapacitorIvsPlayer",
            targets: ["CapacitorIvsPlayerPlugin"])
    ],
    dependencies: [
        .package(url: "https://github.com/ionic-team/capacitor.git", from: "9.0.0"),
        .package(url: "https://github.com/Cap-go/capacitor-native-surface.git", from: "9.1.0"), // native-surface (configured by sync hook)
    ],
    targets: [
        .target(
            name: "CapacitorIvsPlayerPlugin",
            dependencies: [
                .product(name: "Capacitor", package: "capacitor"),
                .product(name: "CapgoNativeSurfaceCore", package: "capacitor-native-surface"), // native-surface (configured by sync hook)
                .product(name: "CapgoCapacitorNativeSurface", package: "capacitor-native-surface"), // native-surface (configured by sync hook)
                "AmazonIVSPlayer"
            ],
            path: "ios/Sources/CapacitorIvsPlayerPlugin"),
        .binaryTarget(
            name: "AmazonIVSPlayer",
            url: "https://player.live-video.net/1.46.0/AmazonIVSPlayer.xcframework.zip",
            checksum: "3d7819ce7e04ca37dc6720807e2dd091c411a61b620b6bcc72b2263c929c0165"
        ),
        .testTarget(
            name: "CapacitorIvsPlayerPluginTests",
            dependencies: ["CapacitorIvsPlayerPlugin"],
            path: "ios/Tests/CapacitorIvsPlayerPluginTests")
    ]
)
