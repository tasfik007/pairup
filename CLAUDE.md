# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Session handoffs (DO THIS FIRST, EVERY SESSION)

This project keeps session handoff notes in [.claude/sessions/](.claude/sessions/), named `N. <session-name>.md` with an incrementing serial number (e.g. `1. kmp-scaffold-and-android-run.md`).

- **At the start of every session:** read the **highest-numbered** file in `.claude/sessions/`, and open your first reply by telling the user which handoff file you're picking up — e.g. `📂 Picking up from session: "1. kmp-scaffold-and-android-run.md"` — followed by a one-line recap of where things left off. Do this before anything else.
- **At the end of a work session, or whenever the user asks to hand off:** write a new file with the next serial number summarizing what was done, the current state, gotchas, and next steps. Follow the format of the existing files. The **`/handoff`** command automates this.

## What this is

`pairup` is a cross-platform mobile app targeting **Android and iPhone** from a single Kotlin codebase, built with **Kotlin Multiplatform (KMP)** and **Compose Multiplatform** for shared UI.

## Toolchain (verified building)

Gradle 8.11.1 (wrapper) · Kotlin 2.1.21 · Compose Multiplatform 1.8.2 · AGP 8.7.3 · compileSdk/targetSdk 35 · minSdk 24. Versions are centralized in [gradle/libs.versions.toml](gradle/libs.versions.toml).

**Build with a JDK 17–21.** The Android build fails on newer JDKs (e.g. 26). This machine has Corretto 21; the wrapper picks it up when `java` on PATH is 21, or set it explicitly:

```bash
export JAVA_HOME="/Users/tasfik/Library/Java/JavaVirtualMachines/corretto-21.0.10/Contents/Home"
```

## Architecture

Single shared module (`composeApp`) with per-platform source sets, plus a deferred iOS host:

```
composeApp/
  src/
    commonMain/kotlin/com/pairup/   shared code — App.kt (UI), Greeting.kt, Platform.kt (expect)
    androidMain/kotlin/com/pairup/  MainActivity.kt, Platform.android.kt (actual) + AndroidManifest.xml
    iosMain/kotlin/com/pairup/      MainViewController.kt, Platform.ios.kt (actual)
iosApp/                            SwiftUI host — Xcode project NOT generated yet (see below)
```

Package is `com.pairup` throughout; Android `applicationId` is also `com.pairup`.

### The load-bearing convention

The value of KMP is that `commonMain` runs on both platforms. To keep it that way:

- **Put shared logic and UI in `commonMain`** using multiplatform libraries — Compose Multiplatform, and (when added) Ktor, kotlinx-serialization, SQLDelight, Coroutines.
- **Do not** put Android-only libraries (Retrofit, Room, raw `android.*`) in `commonMain`; they force iOS rework. Keep platform code in `androidMain`/`iosMain` behind the `expect`/`actual` pattern — `Platform.kt` declares `expect fun getPlatform()`, each platform provides the `actual`.

## Build & run (verified)

Always use the wrapper (`./gradlew`) — no global Gradle/Kotlin needed.

```bash
./gradlew :composeApp:assembleDebug     # build debug APK → composeApp/build/outputs/apk/debug/composeApp-debug.apk
./gradlew :composeApp:installDebug      # install on a running emulator/device
./gradlew :composeApp:compileDebugKotlinAndroid   # fast Kotlin-only compile check
```

Tests: no test source set exists yet. When you add one at `composeApp/src/commonTest`, run it with:

```bash
./gradlew :composeApp:testDebugUnitTest                                    # all shared unit tests (Android variant)
./gradlew :composeApp:testDebugUnitTest --tests "com.pairup.SomeTest.case" # a single test
```

## iOS is deferred (intentionally)

Only Xcode **Command Line Tools** are installed — **full Xcode is missing**, so `iosApp` cannot be built and there is no `.xcodeproj` yet. This does not affect Android work: KMP targets build independently, and the `iosX64/iosArm64/iosSimulatorArm64` targets in [composeApp/build.gradle.kts](composeApp/build.gradle.kts) only compile when an iOS/native task runs.

To enable iOS later, follow [iosApp/README.md](iosApp/README.md): install Xcode → `sudo xcode-select -s /Applications/Xcode.app` → `brew install cocoapods` → create/attach the Xcode project linking the `ComposeApp` framework. When developing shared UI, occasionally compile the iOS target to catch platform issues early:

```bash
./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
```

## Machine notes

macOS on Apple Silicon (arm64). Android SDK at `~/Library/Android/sdk`, wired via `local.properties` (gitignored). `ANDROID_HOME`/`JAVA_HOME` are not set globally — the build works without them, but export `JAVA_HOME` as above if the default `java` is not JDK 17–21.
