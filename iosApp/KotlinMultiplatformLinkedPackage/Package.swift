// swift-tools-version: 5.9
import PackageDescription
let package = Package(
  name: "KotlinMultiplatformLinkedPackage",
  platforms: [
    .iOS("15.0")
  ],
  products: [
    .library(
      name: "KotlinMultiplatformLinkedPackage",
      type: .none,
      targets: ["KotlinMultiplatformLinkedPackage"]
    )
  ],
  dependencies: [
    .package(
      url: "https://github.com/openid/AppAuth-iOS.git",
      exact: "3.0.0"
    ),
    .package(path: "subpackages/com_posthog_posthog_kmp_1_4_0")
  ],
  targets: [
    .target(
      name: "KotlinMultiplatformLinkedPackage",
      dependencies: [
        .product(
          name: "AppAuth",
          package: "AppAuth-iOS"
        ),
        .product(name: "com_posthog_posthog_kmp_1_4_0", package: "com_posthog_posthog_kmp_1_4_0")
      ]
    )
  ]
)
