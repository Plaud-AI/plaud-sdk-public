<h1 align="center">Plaud SDK</h1>

<p align="center">
  <strong>Connect, record, sync, and transcribe with Plaud devices.</strong>
</p>

<p align="center">
  <a href="#quick-start">Quick Start</a> •
  <a href="#template-app">Template App</a> •
  <a href="#sdk-integration-guide">SDK Guide</a> •
  <a href="#transcription-api">Transcription API</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/platform-iOS%2014%2B-blue" alt="iOS 14+">
  <img src="https://img.shields.io/badge/platform-Android%205.0%2B-brightgreen" alt="Android 5.0+">
  <img src="https://img.shields.io/badge/swift-5.0-orange" alt="Swift 5.0">
  <img src="https://img.shields.io/badge/kotlin-2.2-purple" alt="Kotlin 2.2">
  <img src="https://img.shields.io/badge/license-Apache%202.0-green" alt="License">
</p>

---

Plaud SDK enables B2B partners to integrate Plaud recording devices into their own apps. This repository includes:

- **`sdk/`** — Precompiled SDK binaries (iOS `.framework` + Android `.aar`)
- **`ios/`** — A complete iOS reference app demonstrating every SDK feature
- **`android/`** — The Android reference app with full feature parity to iOS

> **Coming soon:** demo video walkthrough.

## Project Structure

```
plaud-sdk-public/
├── sdk/
│   ├── ios/                              # iOS SDK frameworks
│   │   ├── PlaudBleSDK.framework         # BLE communication
│   │   ├── PlaudDeviceBasicSDK.framework # Core device management
│   │   ├── PlaudDeviceBasicSDK.bundle    # SDK resources
│   │   └── PlaudWiFiSDK.framework        # WiFi fast transfer
│   └── android/                          # Android SDK
│       └── plaud-sdk.aar                 # Android AAR package
├── ios/                                  # iOS Template App
│   ├── project.yml                       # Xcodegen config
│   ├── PartnerConfig.xcconfig            # SDK credentials (edit this!)
│   └── PlaudTemplateApp/                 # Source code
├── android/                              # Android Template App
│   ├── app/                              # App module
│   │   └── libs/plaud-sdk.aar            # Bundled Android SDK
│   └── local.properties                  # SDK credentials (create this, gitignored)
├── LICENSE
└── README.md
```

## Quick Start

### iOS

#### Prerequisites

- Xcode 16.0+ (SDK built with Swift 6.0.3, compatible with Xcode 16+)
- iOS 14.0+ deployment target
- [Xcodegen](https://github.com/yonaskolb/XcodeGen) (`brew install xcodegen`)
- A Plaud partner account with User Access Token

#### 1. Configure Credentials

Edit `ios/PartnerConfig.xcconfig`:

```xcconfig
# Required for SDK initialization
USER_ACCESS_TOKEN = your-jwt-token

# Required for Transcription API (optional, not needed for device features)
PLAUD_CLIENT_ID = your-client-id
PLAUD_API_KEY = your-api-key
```

> **Tip:** Create `ios/PartnerConfig.local.xcconfig` with your real credentials — it's gitignored and will override the placeholder values.
>
> **Where to get these:**
> - `USER_ACCESS_TOKEN`: Your backend calls `POST /open/partner/users/access-token` to obtain this per-user JWT.
> - `PLAUD_CLIENT_ID` + `PLAUD_API_KEY`: Create in the [Plaud Developer Portal](https://platform.plaud.ai/developer/portal). See the QUICKSTART guide for details.

#### 2. Update Project Settings

Edit `ios/project.yml`:
- Change `bundleIdPrefix: com.plaud` to your own Bundle ID prefix (e.g., `com.yourcompany`)
- Xcode will auto-assign your Development Team on first build

#### 3. Generate Xcode Project

```bash
cd ios
xcodegen generate
```

#### 4. Build & Run

Open `ios/PlaudTemplateApp.xcodeproj` in Xcode, select your physical device, and run.

> **Note:** SDK frameworks are compiled for `arm64` (physical devices only). Simulator is not supported.

### Android

#### Prerequisites

- Android Studio (JDK 17)
- minSdk 21 (Android 5.0+), compileSdk 35
- A Plaud partner account with User Access Token

#### 1. Configure Credentials

Create `android/local.properties` (gitignored) and add:

```properties
sdk.dir=/path/to/your/Android/sdk

# Required for SDK initialization
PLAUD_USER_ACCESS_TOKEN=your-jwt-token

# Required for Transcription API (optional, not needed for device features)
PLAUD_CLIENT_ID=your-client-id
PLAUD_API_KEY=your-api-key
```

The values are injected into `BuildConfig` at build time. Credentials come from the same sources as iOS (see above).

#### 2. Build & Run

```bash
cd android
./gradlew assembleDebug
```

Or open `android/` in Android Studio and run on a physical device.

> **Note:** The Android SDK supports `arm64-v8a` only, with both 4 KB and 16 KB memory pages. Use a physical device to test Bluetooth features.

### Server Environment

The app connects to **Production** (`platform-us.plaud.ai`), where your user access tokens are issued — no change needed. The **Settings → Server Environment** switch is for Plaud internal testing; a token only works on the environment that issued it. To change the default domain, edit `activeServerDomain` in `RecordingStore` (`ios/PlaudTemplateApp/Storage/RecordingStore.swift`, `android/app/src/main/java/com/plaud/template/storage/RecordingStore.kt`).

> **Token lifetime:** user access tokens expire after 10 minutes unless you pass `expires_in` (up to `86400`) to `POST /open/partner/users/access-token`. Settings shows the expiry, and you can replace the token there without rebuilding.

If connecting fails with **Server verification failed**, check that Settings → Server Environment shows Production and that the token hasn't expired. The app offers device recovery only when the device itself rejects a valid connection (it may still be locked by a previous account).

## Template App

The Template App is a fully functional app demonstrating every SDK capability — available on both platforms with identical features and UI. Use it as a reference for your own integration.

### Features

| Feature | Description |
|---------|-------------|
| 🔗 **Device Connection** | BLE scanning, pairing, and auto-reconnect |
| 📱 **Multi-Device** | Pair multiple devices, switch between them |
| 🎙️ **Recording** | Real-time recording with live PCM waveform |
| 📥 **File Sync** | BLE sync with auto-download on connect |
| ⚡ **WiFi Fast Transfer** | ~10x faster than BLE |
| 🔄 **Firmware Update** | OTA upgrade with progress UI |
| 📡 **Background Wake-up** | iOS: iBeacon wakes the app to reconnect and sync when a paired device comes back in range |
| 📝 **Transcription** | Speech-to-text via S3 upload + API |
| 🔊 **Audio Playback** | MP3 playback with floating player |

### Architecture

| Layer | iOS | Android |
|-------|-----|---------|
| Language | Swift | Kotlin |
| UI | UIKit (programmatic, no Storyboard) | Views + ViewBinding (no Compose) |
| Pattern | MVVM + Combine | MVVM + StateFlow / Coroutines |
| Build | Xcodegen (`project.yml` → `.xcodeproj`) | Gradle |
| Min Target | iOS 14.0 | Android 5.0 (API 21) |

### App Structure

```
PlaudTemplateApp/
├── App/                   # SceneDelegate (launch routing)
├── Common/                # PlaudTheme, PlaudToggle, Extensions
├── Managers/
│   ├── DeviceManager      # SDK wrapper: scan/connect/OTA/multi-device
│   ├── RecordingManager   # Recording state + PCM waveform
│   ├── SyncManager        # File sync (BLE + WiFi fast transfer)
│   ├── TranscriptionManager # S3 upload + transcription polling
│   ├── PlaudAPIService    # HTTP API client (upload, transcription)
│   └── Mock/              # Mock implementations for UI development
├── Models/                # PlaudDevice, RecordingFile, SyncState, etc.
├── Storage/               # RecordingStore (local persistence)
└── UI/
    ├── Onboarding/        # Welcome → Scanning → Connect → Success
    ├── Main/              # MainTabBarController (floating capsule tab bar)
    ├── Home/              # DeviceCard + RecordingTrigger + RecentFiles
    ├── Recording/         # Full-screen recording with waveform
    ├── Files/             # File list grouped by date
    ├── FileDetail/        # Transcript + audio player
    └── Settings/          # Firmware update + Sign out
```

The Android app mirrors this structure 1:1 under `android/app/src/main/java/com/plaud/template/`:

```
com.plaud.template/
├── common/                # PlaudTheme, PlaudToggle, JwtUtils, AppLog
├── managers/              # DeviceManager / RecordingManager / SyncManager /
│                          # TranscriptionManager (+ mock/ implementations)
├── models/                # PlaudDevice, RecordingFile, SyncState, etc.
├── storage/               # RecordingStore (local persistence)
└── ui/                    # onboarding / main / home / recording /
                           # files / filedetail / settings
```

### Key Implementation Details

<details>
<summary><strong>Launch Routing</strong></summary>

- Has paired devices + userId → `MainTabBarController` (auto-reconnect in background)
- No paired devices → `WelcomeViewController`
</details>

<details>
<summary><strong>Auto-Reconnect</strong></summary>

- `sceneDidBecomeActive` triggers scan after 2-second delay (BLE power-on time)
- `bleScanResult` matches `activeDeviceSN` → auto-connect
- `startAutoReconnect`: 30-second interval timer, max 10 attempts
</details>

<details>
<summary><strong>Multi-Device</strong></summary>

- `RecordingStore.pairedDeviceSNs`: array of paired device SNs
- `RecordingStore.activeDeviceSN`: currently active device
- BLE only supports one connection at a time; switching disconnects current, scans for target
- SDK handles per-device sn-sign caching internally
</details>

<details>
<summary><strong>Recording & Waveform</strong></summary>

- `syncFile(sessionId:start:end:)` enables PCM decode stream
- `blePcmData` delivers decoded PCM (640 bytes, 16kHz mono)
- `JXRecordVolumer.shared.averageVolume(pcmData)` → dB volume
- 100ms timer for smooth waveform rendering (decoupled from BLE jitter)
</details>

<details>
<summary><strong>File Sync</strong></summary>

- On connect: `getFileList()` → `exportAudio(format:)` (or `exportAudioViaWiFi(format:)` during WiFi Fast Transfer) → `deleteFile()`
- Configurable in **Settings → Audio Export Format** (`MP3` default, plus `WAV`, `OPUS`, `PCM`, matching SDK `AudioExportFormat`); takes effect immediately for subsequent BLE and WiFi syncs
- **MP3** (recommended): playable in the built-in player and accepted by the cloud transcription API; **WAV** plays locally but cannot be transcribed by the cloud API; **OPUS** / **PCM** are exported for external sharing (not playable in the built-in player)
- Files belong to the phone after sync and are deleted from the device; **Export Audio** in File Detail shares the synced local file directly (even while disconnected)
</details>

<details>
<summary><strong>Firmware Update</strong></summary>

- `checkFirmwareUpdate()` on device connect
- `FirmwareUpdateSheetViewController`: bottom sheet with segmented progress bar
- `isOTAInProgress` flag prevents auto-reconnect interference during OTA
- Sheet waits for device restart + reconnect before dismissing
</details>

<details>
<summary><strong>Background Wake-up (iOS)</strong></summary>

- `activateBeaconMonitoring()` runs synchronously in `didFinishLaunching` — a background relaunch delivers its region event during launch
- `updateBeaconMonitoredDevices` after every bind/unpair: active device first, then the most recently paired, capped at 4 (each takes 5 of the 20 iOS region slots)
- `bleIBeaconWakeupTriggered` → `connectBySN`; a background relaunch has no Home screen, so file sync starts once the device binds
- Device panel switch is shown when `isBeaconWakeupSupported` (NotePro firmware 1.7.0+) and reads on only when the device flag and the Always permission are both set
</details>

<details>
<summary><strong>Transcription</strong></summary>

- `TranscriptionManager`: upload → submit → poll workflow
- S3 multipart upload: `generatePresignedURLs` → PUT parts → `completeUpload`
- Submit: `POST /open/partner/ai/transcriptions/`
- Poll every 5 seconds (up to 20 min) until `status == "SUCCESS"`
</details>

### Supported Devices

The SDK exposes the `PlaudDeviceModel` enum to configure which Plaud hardware models your app accepts during scanning and connecting. When `supportedModels` is omitted in `initSDK`, the SDK defaults to **Plaud NotePro** and **Plaud NotePin S** only — all other models that are not included in the active whitelist (including other existing models and future hardware models) are automatically filtered out by the SDK during scanning and connecting. Passing `supportedModels` explicitly in `initSDK` **overrides (replaces)** this default set rather than appending to it.

| Device | iOS (`PlaudDeviceModel`) | Android (`sdk.PlaudDeviceModel`) | Cloud Type | Default |
|--------|--------------------------|----------------------------------|------------|---------|
| Plaud NotePro | `.notePro` | `PlaudDeviceModel.NOTE_PRO` | `notepro` | Yes |
| Plaud NotePin S | `.notePinS` | `PlaudDeviceModel.NOTE_PIN_S` | `notepins` | Yes |
| Plaud Note | `.note` | `PlaudDeviceModel.NOTE` | `note` | Opt-in |
| Plaud NotePin | `.notePin` | `PlaudDeviceModel.NOTE_PIN` | `notepin` | Opt-in |
| Plaud One | `.plaudOne` | `PlaudDeviceModel.PLAUD_ONE` | `plaudone` | Opt-in |

> You do not need to filter serial number prefixes manually in your app — omit `supportedModels` to keep the default whitelist (`NotePro` + `NotePin S`), or pass `supportedModels` to `initSDK` to replace it with the exact models your app supports, and let `PlaudDeviceAgent` automatically filter out all unselected models during scan and connect. The cloud registry is keyed by `(type, sn)` — keep the device type consistent across cloud API calls for the same device.

### Credential Configuration

**iOS** (`PartnerConfig.xcconfig` → Info.plist):

| xcconfig Key | Info.plist Key | Usage |
|-------------|---------------|-------|
| `USER_ACCESS_TOKEN` | `UserAccessToken` | SDK initialization (required) |
| `PLAUD_CLIENT_ID` | `PlaudClientId` | Transcription API (`X-Client-Id` header) |
| `PLAUD_API_KEY` | `PlaudApiKey` | Transcription API (`X-Client-Api-Key` header) |

**Android** (`local.properties` → `BuildConfig`):

| Property | BuildConfig Field | Usage |
|----------|-------------------|-------|
| `PLAUD_USER_ACCESS_TOKEN` | `USER_ACCESS_TOKEN` | SDK initialization (required) |
| `PLAUD_CLIENT_ID` | `PLAUD_CLIENT_ID` | Transcription API (`X-Client-Id` header) |
| `PLAUD_API_KEY` | `PLAUD_API_KEY` | Transcription API (`X-Client-Api-Key` header) |

At runtime the Settings screen also lets you replace the user access token and the API key without rebuilding; the `X-Client-Id` is automatically derived from the active token's JWT `client_id` claim.

---

## SDK Integration Guide

If you're building your own app from scratch (not using the Template App), follow this guide.

### iOS

#### Framework Setup

| Framework | Action |
|-----------|--------|
| `PlaudBleSDK.framework` | Embed & Sign |
| `PlaudWiFiSDK.framework` | Embed & Sign |
| `PlaudDeviceBasicSDK.framework` | Embed & Sign |
| `PlaudDeviceBasicSDK.bundle` | Copy Bundle Resources |

#### Initialization

```swift
import PlaudDeviceBasicSDK

// 1. Omit supportedModels to use the default whitelist:
//    PlaudDeviceAgent.defaultSupportedModels ([.notePro, .notePinS])
PlaudDeviceAgent.shared.initSDK(
    userAccessToken: "your-jwt-token",
    customDomain: "platform-us.plaud.ai"  // domain only, no https://
)

// 2. Pass supportedModels to override (replace) the default whitelist.
//    Example A — restrict to Plaud NotePro only (excludes NotePin S):
PlaudDeviceAgent.shared.initSDK(
    userAccessToken: "your-jwt-token",
    customDomain: "platform-us.plaud.ai",
    supportedModels: [.notePro]
)

//    Example B — expand to include Plaud Note alongside the default models:
PlaudDeviceAgent.shared.initSDK(
    userAccessToken: "your-jwt-token",
    customDomain: "platform-us.plaud.ai",
    supportedModels: [.notePro, .notePinS, .note]
)
```

| Parameter | Required | Description |
|-----------|----------|-------------|
| `userAccessToken` | Yes | JWT token for device authentication. Handshake token is auto-parsed from the `sub` field. |
| `customDomain` | Yes | Server domain without `https://` prefix. |
| `extra` | No | Optional `[String: String]` metadata (defaults to `[:]`). |
| `supportedModels` | No | `Set<PlaudDeviceModel>` accepted during scanning and connecting. Overrides the default set (`PlaudDeviceAgent.defaultSupportedModels`, i.e., `[.notePro, .notePinS]`); omitting this parameter keeps the default. |

You can inspect the active whitelist and resolve models without hardcoding serial number prefixes:

```swift
let activeModels: Set<PlaudDeviceModel> = PlaudDeviceAgent.shared.supportedModels
let isAllowedBySN = PlaudDeviceAgent.isSupportedDevice(sn: serialNumber)
let isAllowedDevice = PlaudDeviceAgent.isSupportedDevice(bleDevice)
let displayName = PlaudDeviceModel.from(serialNumber: serialNumber)?.displayName
```

#### Dynamic Token Refresh

```swift
PlaudDeviceAgent.shared.setUserAccessToken(newToken)
```

#### Device Connection

```swift
PlaudDeviceAgent.shared.delegate = self
PlaudDeviceAgent.shared.startScan()
PlaudDeviceAgent.shared.connectBleDevice(bleDevice: device)
```

##### Key Callbacks (`PlaudDeviceAgentProtocol`)

| Callback | Description |
|----------|-------------|
| `bleScanResult(bleDevices:)` | Scan results updated |
| `bleConnectState(state:)` | 1=connected, 0=disconnected |
| `bleBind(sn:status:...)` | Device bound successfully |
| `blePenState(state:...)` | Handshake complete |

#### File Synchronization

```swift
PlaudDeviceAgent.shared.getFileList(startSessionId: 0)

PlaudDeviceAgent.shared.exportAudio(
    sessionId: sessionId,
    outputDir: outputDir,
    format: .mp3,    // MP3: playable + uploadable for transcription
    channels: 1,
    callback: self
)

PlaudDeviceAgent.shared.deleteFile(sessionId: sessionId)
```

#### WiFi Fast Transfer

~10x faster than BLE. Requires `Hotspot Configuration` entitlement.

```swift
PlaudDeviceAgent.shared.setDeviceWiFi(open: true)
// In bleWiFiOpen callback:
PlaudWiFiAgent.shared.bleDevice = BleAgent.shared.bleDevice
PlaudWiFiAgent.shared.connectWifi(ssid, password, 60)
// After wifiHandshake(status: 0):
PlaudWiFiAgent.shared.exportAudioViaWiFi(...)
```

#### Firmware Update (OTA)

SDK handles the full flow: version check → download → verify → push → restart → reconnect.

```swift
// Check for update
PlaudDeviceAgent.shared.checkFirmwareUpdate { result in
    guard result.hasUpdate else { return }
}

// One-call update
PlaudDeviceAgent.shared.startFirmwareUpdate(
    progress: { phase, percentage in
        // .downloading / .installing / .restarting / .complete
    },
    completion: { result in
        print(result.success ? "Updated to \(result.version)" : "Failed: \(result.errorMessage ?? "")")
    }
)
```

#### Background Wake-up (iBeacon)

A disconnected device keeps advertising an iBeacon; when it comes back in range, iOS relaunches the app in the background (even after it was killed) and the SDK reconnects. Requires NotePro on the latest firmware and the user's **Always** location permission.

Info.plist: add `location` to `UIBackgroundModes` (next to `bluetooth-central`) — the SDK asserts at runtime without it — plus `NSLocationWhenInUseUsageDescription` and `NSLocationAlwaysAndWhenInUseUsageDescription`.

```swift
// application(_:didFinishLaunchingWithOptions:) — call synchronously, not inside a Task
PlaudDeviceAgent.shared.activateBeaconMonitoring()

// After pairing or unpairing (up to 4 devices; safe to call before Always is granted)
PlaudDeviceAgent.shared.updateBeaconMonitoredDevices(serialNumbers: pairedSNs)

// Settings switch — show it only when the connected device supports it
if PlaudDeviceAgent.shared.isBeaconWakeupSupported {
    if PlaudDeviceAgent.shared.isBeaconLocationAlwaysGranted {
        PlaudDeviceAgent.shared.setIBeaconWakeupEnabled(value: 1)    // 0 = off, 1 = on
    } else if PlaudDeviceAgent.shared.canRequestBeaconLocationAlwaysUpgrade {
        PlaudDeviceAgent.shared.requestBeaconLocationAlwaysPermission { granted in
            if granted { PlaudDeviceAgent.shared.setIBeaconWakeupEnabled(value: 1) }
        }
    } else {
        // The one-time upgrade prompt was already used — send the user to Settings
    }
}

// PlaudDeviceAgentProtocol
func bleIBeaconWakeupTriggered(sn: String) {
    PlaudDeviceAgent.shared.connectBySN(sn)    // scan → match → connect, 30 s timeout
}
func bleIBeaconWakeupEnabled(value: Int) { /* switch state; reads and writes both report here */ }
func bleBeaconLocationAlwaysGrantedChanged(granted: Bool) {
    // Always was revoked: turn the switch off, send setIBeaconWakeupEnabled(value: 0) if connected,
    // then call markBeaconLocationAlwaysDecisionResolved()
}
```

The background scan filter defaults to NotePro's service UUID; other models need `setBeaconScanServiceFilter([...])`.

### Android

#### Library Setup

Copy `sdk/android/plaud-sdk.aar` into your app module's `libs/` directory:

```groovy
dependencies {
    implementation files('libs/plaud-sdk.aar')
}
```

#### Initialization

```kotlin
import sdk.PlaudDeviceAgent
import sdk.PlaudDeviceModel

// 1. Omit supportedModels to use the default whitelist:
//    PlaudDeviceAgent.DEFAULT_SUPPORTED_MODELS (NOTE_PRO, NOTE_PIN_S)
PlaudDeviceAgent.initSDK(
    context = applicationContext,
    userAccessToken = "your-jwt-token",
    customDomain = "platform-us.plaud.ai"  // domain only, no https://
)

// 2. Pass supportedModels to override (replace) the default whitelist.
//    Example A — restrict to Plaud NotePro only (excludes NotePin S):
PlaudDeviceAgent.initSDK(
    context = applicationContext,
    userAccessToken = "your-jwt-token",
    customDomain = "platform-us.plaud.ai",
    supportedModels = setOf(PlaudDeviceModel.NOTE_PRO)
)

//    Example B — expand to include Plaud Note alongside the default models:
PlaudDeviceAgent.initSDK(
    context = applicationContext,
    userAccessToken = "your-jwt-token",
    customDomain = "platform-us.plaud.ai",
    supportedModels = setOf(PlaudDeviceModel.NOTE_PRO, PlaudDeviceModel.NOTE_PIN_S, PlaudDeviceModel.NOTE)
)
```

| Parameter | Required | Description |
|-----------|----------|-------------|
| `context` | Yes | Application `Context`. |
| `userAccessToken` | Yes | JWT token for device authentication. Handshake token is auto-parsed from the `sub` field. |
| `customDomain` | Yes | Server domain without `https://` prefix. |
| `extra` | No | Optional `Map<String, String>` metadata (defaults to `emptyMap()`). |
| `supportedModels` | No | `Collection<PlaudDeviceModel>` accepted during scanning and connecting. Overrides the default set (`PlaudDeviceAgent.DEFAULT_SUPPORTED_MODELS`, i.e., `setOf(PlaudDeviceModel.NOTE_PRO, PlaudDeviceModel.NOTE_PIN_S)`); omitting this parameter keeps the default. |

You can inspect the active whitelist and resolve models without hardcoding serial number prefixes:

```kotlin
val activeModels: Set<PlaudDeviceModel> = PlaudDeviceAgent.supportedModels
val isAllowedBySN = PlaudDeviceAgent.isSupportedDevice(serialNumber)
val isAllowedDevice = PlaudDeviceAgent.isSupportedDevice(bleDevice)
val displayName = PlaudDeviceModel.fromSerialNumber(serialNumber)?.displayName
```

#### Device Connection

```kotlin
PlaudDeviceAgent.listener = object : PlaudDeviceAgentListener {
    override fun bleScanResult(devices: List<BleDevice>) { /* scan results */ }
    override fun bleConnectState(state: Int) { /* 1=connected, 0=disconnected */ }
    override fun bleBind(sn: String?, status: Int, protVersion: Int, timezone: Int) { /* bound */ }
    override fun blePenState(state: Int, privacy: Int, keyState: Int, uDisk: Int) { /* handshake complete */ }
    // ... recording / file-list / battery / storage callbacks
}

PlaudDeviceAgent.startScan()
PlaudDeviceAgent.connectBleDevice(bleDevice)
```

#### File Synchronization

```kotlin
PlaudDeviceAgent.getFileList()

PlaudDeviceAgent.exportAudio(
    sessionId = sessionId,
    outputDir = outputDir,
    format = AudioExportFormat.MP3,   // MP3: playable + uploadable for transcription
    channels = 1,
    callback = object : AudioExporter.ExportCallback { /* progress / complete */ }
)

PlaudDeviceAgent.deleteFile(sessionId)
```

#### WiFi Fast Transfer

```kotlin
PlaudDeviceAgent.startWifiTransfer(userId, object : IWifiTransferAgent.WifiTransferCallback {
    // onConnectionStateChanged / onFileListReceived / onBatchDownloadStarted /
    // onBatchDownloadProgress / onBatchDownloadCompleted / onFileDeleteCompleted / onError
})
```

#### Firmware Update (OTA)

```kotlin
PlaudDeviceAgent.checkFirmwareUpdate(callback)          // version check
PlaudDeviceAgent.downloadFirmware(updateInfo, callback)  // download + MD5 verify
PlaudDeviceAgent.installFirmware(file, updateInfo, callback) // BLE push + restart
```

#### Device State and Diagnostics

```kotlin
// Push the phone's time and timezone to the device; result on bleTimeSync.
PlaudDeviceAgent.syncTime()

// Ask the device for its current recording state — use it after connecting to
// correct drift (device stopped recording while the app was away, or vice
// versa). Result arrives on bleRecordStateRefreshed.
PlaudDeviceAgent.refreshRecordState()

// Firmware version of the connected device, e.g. "V66055" (null when disconnected).
val version = PlaudDeviceAgent.getConnectedDeviceVersion()

// Signature for the connected device's serial number, stored during the
// connection handshake — required by the X-Device-Signature header on the
// firmware and metadata endpoints.
val signature = PlaudDeviceAgent.getSnSignature()

// BLE log verbosity, same levels as android.util.Log. INFO keeps connection and
// state logs while silencing per-packet transfer spam (~200 lines/s during OTA).
PlaudDeviceAgent.setBleLogLevel(Log.INFO)
```

```kotlin
override fun bleTimeSync(timezone: Int, stamp: Long) { /* time sync done */ }
override fun bleRecordStateRefreshed(isRecording: Boolean, sessionId: Long) { /* align UI */ }
```

#### Public API Surface

Integrate through these types only:

| Type | Role |
|---|---|
| `sdk.PlaudDeviceAgent` | Every device operation |
| `sdk.PlaudDeviceAgentListener` | Every device callback |
| `sdk.PlaudDeviceModel` | Hardware model enum for `supportedModels` whitelist and display names |
| `BleDevice` / `BleFile` | Data carried by those callbacks |

Everything else in the aar is internal implementation: it is obfuscated, and its
names and signatures change between releases. If a capability you need is missing
from the facade, open an issue rather than reaching into the internals.

> See `android/app/src/main/java/com/plaud/template/managers/` for complete working examples of every flow above.

---

## Transcription API

These APIs are called directly by the application, not through the SDK.

### Authentication

Uses `X-Client-Id` + `X-Client-Api-Key` headers. Configure `PLAUD_CLIENT_ID` and `PLAUD_API_KEY` in `PartnerConfig.xcconfig` (iOS) or `local.properties` (Android). These are separate from the `USER_ACCESS_TOKEN` used for SDK initialization.

API keys can be created in the [Plaud Developer Portal](https://platform.plaud.ai/developer/portal) under your application's API Keys panel.

### Workflow

```
1. Upload audio  →  generate-presigned-urls  →  PUT parts  →  complete-upload
2. Submit         →  POST /open/partner/ai/transcriptions/
3. Poll           →  GET  /open/partner/ai/transcriptions/{id}
```

### API Reference

Base URL: `https://platform-us.plaud.ai/developer/api`

| Endpoint | Method | Auth | Description |
|----------|--------|------|-------------|
| `/open/partner/files/upload/generate-presigned-urls` | POST | Bearer user token | Get S3 upload URLs |
| `/open/partner/files/upload/complete-upload` | POST | Bearer user token | Complete multipart upload |
| `/open/partner/ai/transcriptions/` | POST | X-Client-Id + X-Client-Api-Key | Submit transcription |
| `/open/partner/ai/transcriptions/{id}` | GET | X-Client-Id + X-Client-Api-Key | Get transcription result |

---

## License

Apache License 2.0 — see [LICENSE](LICENSE) for details.

The Plaud SDK binaries in the `sdk/` directory (iOS frameworks and Android AAR) are proprietary and distributed under a separate license.
