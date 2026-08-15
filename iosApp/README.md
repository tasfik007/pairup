# iosApp

SwiftUI host for the shared Compose UI (`ComposeApp` framework from `:composeApp`).

**The Xcode project is intentionally not generated yet** — iOS is deferred until
full Xcode is installed on this machine (only Command Line Tools are present).
The Swift sources here (`iOSApp.swift`, `ContentView.swift`, `Info.plist`) are the
app entry point and are ready to drop into an Xcode project.

## Enabling iOS later

1. Install **Xcode** from the App Store, then:
   ```bash
   sudo xcode-select -s /Applications/Xcode.app
   ```
2. Create the Xcode project/workspace here (`iosApp.xcodeproj`) — the fastest path
   is to regenerate the app from the JetBrains Kotlin Multiplatform wizard with the
   same package (`com.pairup`) and copy its `iosApp.xcodeproj` in, or generate one
   and add a "Run Script" build phase that calls:
   ```
   cd "$SRCROOT/.." && ./gradlew :composeApp:embedAndSignAppleFrameworkForXcode
   ```
   with the `ComposeApp` framework linked under **Frameworks, Libraries, and
   Embedded Content**.
3. Open the project in Xcode and run on a simulator, or build the shared framework
   directly:
   ```bash
   ./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
   ```
