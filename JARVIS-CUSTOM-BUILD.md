# JARVIS — Akshit Custom Build

Custom build of Model-jarvis for Akshit (realme GT 7T), based on
codexwith-raj-sudorm/Model-jarvis (MIT).

## Customizations
- Hindi-first: Hindi Rohan is the default TTS voice; Hinglish system prompt,
  addressed to Akshit (Devanagari in -> Devanagari out).
- Offline-by-default: the web layer is off unless enabled in-app.
- New tools: open app by name, WhatsApp draft, Wi-Fi/Bluetooth,
  battery status, music controls (media keys).
- Package `com.jarvis.assistant`, app name `JARVIS`, MIT license unchanged.

## Build
Every push to `main` builds the debug APK in GitHub Actions
(`jarvis-debug-apk` artifact).

<!-- trigger: post-Actions-verify push, 2026-12-07 15:45 IST -->
<!-- trigger: post-policy-save push, 2026-12-07 16:00 IST -->
