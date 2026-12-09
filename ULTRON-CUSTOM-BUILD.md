# ULTRON — Custom Build Notes

**Base:** `codexwith-raj-sudorm/model-jarvis` @ `419c2e86` (MIT), the same
base as the offline JARVIS build. This branch (`arena/ultron`) turns it into
**ULTRON** — a new app with an online Gemini brain. The old JARVIS app lives
on `main` and is untouched by this branch.

**Build:** push to this branch triggers `.github/workflows/android-build.yml`
(CI: audit → unit tests → `assembleDebug`) and uploads the
`ultron-debug-apk` artifact (APK + `docs/USER_MANUAL.md`).

## What changed vs the JARVIS build

| Area | JARVIS (main) | ULTRON (this branch) |
|---|---|---|
| App name / package | JARVIS / `com.jarvis.assistant` | ULTRON / `com.ultron.assistant` (applicationId only; internal code package stays `com.jarvis.assistant` so JNI/R/manifest keep working) |
| Brain | llama.cpp GGUF on-device (1–3 GB download) | **Gemini API online** (`gemini-3.5-flash-lite`, verified live 2026-12-09; 2.5-flash is retired → 404) via new `llm/GeminiEngine.kt` (implements `LlmEngine`) |
| API key | — | User's own free key from Google AI Studio, entered in ⬇ LAB, stored only in the app's private prefs — never in code or the repo |
| Prompt template | ChatML (GGUF) | New plain-text `GEMINI` family in `ChatTemplate` (`ChatTemplate.gemini()`) |
| Wake word | "Hey JARVIS" (KWS phonemes + ASR phrases) | **"Hey Ultron"** (KWS `ULTRON @AH1 @L @T @R @AA0 @N`, ASR phrases `hey ultron`/`ultron`) |
| System prompt | JARVIS butler ("modeled on Tony Stark's AI butler") | ULTRON co-pilot persona, Hinglish-first, addresses user as Akshit |
| LAB dialog | GGUF model download list | **Gemini key section** (masked field + SAVE KEY); voice packs + ears unchanged |
| Web toggle | ✈ OFFLINE (nothing leaves the device) | ✈ WEB OFF (web *tools* off; the Gemini brain is online regardless) |
| Tools | 5 custom (open app, WhatsApp draft-only, Wi-Fi/BT panels, battery, music keys) | Same 5, unchanged |
| Voice | Hindi Rohan default, sherpa on-device | Same, unchanged |
| Audit | `audit_fixes.py` checks JARVIS butler line | Entry updated to check the ULTRON persona line |

## Deliberately NOT in this build (phase 2)

- Gmail / Calendar / YouTube / stocks connections (need Google OAuth).
- Token streaming (v1 uses plain `generateContent`; replies arrive whole).
- Removing llama.cpp native code (still ships, unused at runtime — removing
  it risks the CMake/JNI build; the APK stays ~146 MB like JARVIS).

## Honest limits (tell Akshit plainly)

- Debug build from CI, **not tested on his phone** — only badging/signature
  are verified after download.
- **Play Protect will very likely block install again** (same as JARVIS):
  Shizuku + App Manager or `adb install` from a laptop are the routes.
- Chats go to Google's Gemini API — do not share anything he would not
  tell Google. The old offline JARVIS remains the private option.
- Wake-word phonemes for "Ultron" are a best estimate; tune if flaky.
- Free-tier Gemini limits apply (429 when hit — wait and retry).
