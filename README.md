# M10 — Beyond Control (Android)

**M10 — Beyond Control** is the Android half of a unified cross-platform multi-device intelligence and control ecosystem paired with M10 Windows.

## Architecture
- **Clean Architecture + MVVM** (`domain/`, `data/`, `security/`, `service/`, `di/`, `ui/`).
- **Local Persistence:** Room (`M10Database`) for paired devices, activity audit logs, file transfers, and M10 AI history; DataStore (`M10PreferencesStore`) for app preferences; `AndroidKeyStore` AES-256-GCM (`TokenVault`) for encrypted session tokens.
- **Networking & Security:** OkHttp TLS 1.2/1.3 WebSockets (`M10WebSocketSession`) with SHA-256 certificate pinning (`TlsPinningFactory`), exponential-backoff reconnection, multi-device concurrent session routing (`MultiDeviceSessionManager`), and strict QR-only pairing (`QrPairingParser`).
- **M10 AI:** Provider-agnostic `M10AiService` interface backed by Firebase AI Logic (`FirebaseAiM10Service` using `gemini-4-hydrogen` + `gemini-3.5-flash-lite` failover), speech-to-text input, TTS output, and confirmation-gated device commands.

## Build & Installation
1. Ensure JDK 17+ and Android SDK 36 are installed.
2. Build debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
3. Run unit & Robolectric integration tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
4. Output APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Shared Windows Protocol
See [`docs/M10_SHARED_PROTOCOL.md`](docs/M10_SHARED_PROTOCOL.md) for the complete versioned JSON/WebSocket/TLS specification.
