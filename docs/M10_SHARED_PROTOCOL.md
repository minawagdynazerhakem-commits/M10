# M10 Ecosystem Shared Communication Protocol (`v1.0`)

This document defines the versioned JSON/WebSocket/TLS contract shared between **M10 Android** and **M10 Windows**.

## 1. Transport & Security Requirements
- **Transport:** WebSocket over TLS 1.2+ (`wss://` only; `ws://` is rejected by Android).
- **Certificate Pinning:** Android extracts `tlsCertSha256` from the scanned QR code and configures `OkHttp CertificatePinner` against the endpoint host.
- **No Secrets in QR:** QR payloads carry only a short-lived, single-use `pairingToken` (`expiresAtEpochMs`) and anti-replay `nonce`. After handshake, Windows issues a rotatable `sessionToken` via `AUTH_CHALLENGE`, which Android encrypts using `AndroidKeyStore` AES-256-GCM.

---

## 2. QR Code Pairing Payload (`Windows -> Android`)
```json
{
  "ecosystem": "M10",
  "protocolVersion": "1.0",
  "deviceId": "win-workstation-01",
  "deviceName": "M10 Windows Studio",
  "platform": "WINDOWS",
  "wsEndpoint": "wss://192.168.1.42:9443/m10/v1/ws",
  "pairingToken": "m10_once_19b8c7a_9a7f4c2b11d0",
  "tlsCertSha256": "sha256/47DEQpj8HBSa+/TImW+5JCeuQeRkm5NMpJWZG3hSuFU=",
  "expiresAtEpochMs": 1797530000000,
  "nonce": "nc_8812f9a1",
  "capabilities": [
    "TELEMETRY",
    "COMMANDS",
    "FILE_TRANSFER",
    "SCREEN_SHARE",
    "CAMERA_STREAM",
    "CLIPBOARD_SYNC",
    "REMOTE_ASSIST"
  ]
}
```

---

## 3. Versioned WebSocket Message Envelope
All WebSocket text frames use this top-level envelope:
```json
{
  "ecosystem": "M10",
  "protocolVersion": "1.0",
  "messageId": "uuid-v4",
  "type": "COMMAND_REQUEST | COMMAND_RESPONSE | AUTH_VERIFY | AUTH_CHALLENGE | TELEMETRY_UPDATE | FILE_OFFER | FILE_CHUNK | FILE_ACK | MEDIA_OFFER | MEDIA_STOP | HEARTBEAT_PING | HEARTBEAT_PONG | ERROR",
  "sourceDeviceId": "android-Pixel9",
  "targetDeviceId": "win-workstation-01",
  "timestampMs": 1797529000123,
  "payload": {}
}
```

### 3.1 Authentication Handshake
**`AUTH_VERIFY` (Android -> Windows):**
```json
{
  "deviceName": "Pixel 9 Pro",
  "platform": "ANDROID",
  "pairingToken": "m10_once_...",
  "requestedCapabilities": ["TELEMETRY", "COMMANDS", "FILE_TRANSFER", "SCREEN_SHARE", "CAMERA_STREAM"]
}
```
*(Subsequent reconnects send `"sessionToken"` instead of `"pairingToken"`.)*

**`AUTH_CHALLENGE` (Windows -> Android):**
```json
{
  "sessionToken": "m10_sess_rotatable_token",
  "expiresAtEpochMs": 1797615400000
}
```

### 3.2 Command Request & Response
**`COMMAND_REQUEST`:**
```json
{
  "requestId": "req-uuid",
  "command": "system.lock",
  "params": {},
  "issuedBy": "android-control",
  "requiredCapability": "COMMANDS",
  "summary": "Human-readable consent description"
}
```
Supported command constants:
- `system.lock`, `system.sleep`, `system.ping`
- `media.play_pause`, `media.next`, `media.previous`
- `audio.volume_up`, `audio.volume_down`, `audio.mute_toggle`
- `telemetry.refresh`, `clipboard.push`, `shell.open_url`
- `media.screen_share.start`, `media.screen_share.stop`
- `media.camera.start`, `media.camera.stop`, `media.camera.snapshot`

**`COMMAND_RESPONSE`:**
```json
{
  "requestId": "req-uuid",
  "success": true,
  "message": "Workstation locked.",
  "errorCode": "OK",
  "data": {}
}
```

### 3.3 Telemetry (`TELEMETRY_UPDATE`)
```json
{
  "batteryPercent": 88,
  "isCharging": true,
  "cpuUsagePercent": 24,
  "memoryUsedGb": 11.4,
  "memoryTotalGb": 32.0,
  "storageFreeGb": 412.5,
  "storageTotalGb": 1000.0,
  "networkType": "Wi-Fi",
  "networkName": "Studio-5G",
  "latencyMs": 7,
  "osVersion": "Windows 11 Pro 24H2",
  "uptimeLabel": "4h 19m"
}
```

### 3.4 File Transfer (`FILE_OFFER` / `FILE_CHUNK` / `FILE_ACK`)
1. Sender emits `FILE_OFFER`: `{ "transferId", "fileName", "mimeType", "sizeBytes", "sha256", "totalChunks" }`.
2. Sender streams `FILE_CHUNK`: `{ "transferId", "chunkIndex", "totalChunks", "dataBase64" }`.
3. Receiver verifies SHA-256 and replies with `FILE_ACK`.

### 3.5 Media Signaling (`MEDIA_OFFER` / `MEDIA_STOP`)
- Used for WebRTC SDP/ICE or chunked frame negotiation for camera streaming and screen sharing.
- On Android, `MEDIA_OFFER` for screen capture is gated behind `MediaProjection` consent (`M10ScreenShareService`), and camera requests require both Android `CAMERA` runtime permission and per-device policy approval.

---

## 4. Standardized Error Codes
| Code | Meaning |
| :--- | :--- |
| `OK` | Operation succeeded |
| `M10_401_UNAUTHORIZED` | Invalid or rejected credential |
| `M10_401_SESSION_EXPIRED` | Session expired; re-pair via QR |
| `M10_403_PERMISSION_DENIED` | Blocked by user or per-device policy |
| `M10_400_UNSUPPORTED` | Command not supported on target OS |
| `M10_503_DEVICE_OFFLINE` | Target node has no active WSS link |
| `M10_495_TLS_PIN_MISMATCH` | Server certificate failed SHA-256 pin |
| `M10_400_INVALID_PAYLOAD` | Malformed JSON envelope or parameters |
| `M10_504_TIMEOUT` | Peer did not respond within timeout |
