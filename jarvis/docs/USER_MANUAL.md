# ULTRON — User Manual

> *A voice-first personal AI assistant for Android. Say "Hey Ultron", ask
> anything, and get a spoken answer — with a Gemini brain online, and ears
> and voice on your phone.*
>
> **Built from [model-jarvis](https://github.com/codexwith-raj-sudorm/Model-jarvis)
> (MIT) — ULTRON is a new app, not the old JARVIS build.**

---

## 1. What you're installing

ULTRON is a personal assistant. It listens for its name, hears your
question, and answers out loud. Three important things to know up front:

1. **The thinking happens online, on Google Gemini.** Your chats are sent
   to Google's Gemini API (model `gemini-3.5-flash-lite`) — that's what
   makes the answers smart and fast. There is NO big model to download.
2. **Your ears and voice stay on your phone.** With local voice packs
   installed, speech recognition and speech run on-device. Until you
   install them, ULTRON uses your phone's system speech engines — which
   *may* send audio to the cloud — and it tells you so (red banner).
3. **It may fetch facts from the internet** (weather, Wikipedia, news, web
   search) — only from free, key-less sources, and only the URL goes out.
   You can flip the web tools off with one tap, and every URL it has
   fetched this session is visible in the 🛰 log.

## 2. Installing the app

1. Grab the APK from the latest **Android build** in the project's
   GitHub Actions tab:
   *Actions → latest "Android build" run → Artifacts → `ultron-debug-apk` →
   download*. The zip contains the APK **and this manual**.
2. Tap the APK and allow *"Install unknown apps"* for your file manager when
   Android asks.
3. **Play Protect may block the install** ("App blocked to protect your
   device") because this is a debug build, not a Play Store app. If that
   happens, install it with Shizuku + App Manager (phone-only) or with
   `adb install` from a laptop instead — do not sideload from anywhere
   except the APK you downloaded from the Actions tab.
4. Launch **ULTRON**. Grant the permissions it requests:
   - **Microphone** — hearing you (essential).
   - **Notifications** (Android 13+) — the wake-word foreground service.
   - **Alarms & reminders** — only if you use the alarm tool.
   - **Flashlight** (camera) — only if you use the flashlight tool.

## 3. Giving ULTRON a brain (one time, free — no download)

ULTRON's brain is Google Gemini, so there is no 1–3 GB model to download.
It needs your own **free Gemini API key** instead:

1. On any browser, open **Google AI Studio** (aistudio.google.com), sign in
   with your Google account, tap **Get API key → Create API key**. It is
   free and needs no card.
2. In the app, tap **⬇ LAB**. The **ULTRON LAB** dialog opens. (If no key
   is saved yet, a red line says "NO API KEY — TAP TO ADD KEY" — tap it
   and the same dialog opens.)
3. Paste the key into the **GEMINI BRAIN — ONLINE** box and tap
   **SAVE KEY**. The line turns green: "● KEY SAVED — brain online".
4. The key is stored **only on this phone**, in the app's private storage.
   It is never in the app's code and is never uploaded anywhere except to
   Google's Gemini API when you chat.

> If the key is wrong or missing, ULTRON says so instead of staying quiet:
> *"I need a Gemini API key, sir. Open ⬇ LAB and paste your free key…"*

## 4. Getting offline voice (recommended, ~150 MB total)

Same dialog, two more sections:

- **VOICE MATRIX** — the voice (TTS packs, e.g. Hindi `Rohan`). Without
  one, ULTRON falls back to your system's text-to-speech.
- **EAR MATRIX** — speech-recognition packs (STT/"ears"). The default is
  English; an **Ears** pack adds proper offline recognition for that
  language. The active pack shows on the telemetry line as `EAR:…`.

Without any voice packs ULTRON still works — but **not silently**: a red
"SYSTEM VOICE IN USE — may run on the cloud" banner appears (tap **FIX →**
to open the lab), and the telemetry line reads `STT:SYS·NET`. Install both a
voice pack and an ears pack and it reads `STT:LOCAL · TTS:LOCAL`.

## 5. Talking to ULTRON

Four ways to summon:

| Way | How |
|---|---|
| **In-app mic** | Open ULTRON and tap the **mic** button (bottom-right). |
| **Wake word** | Tap **👂** (top bar) to arm it, then say **"Hey Ultron"** from anywhere. A short vibration confirms it heard you. Arm it again after reboot unless you enabled boot auto-start. |
| **System Assistant** | Settings → Apps → Default apps → Digital assistant → **ULTRON**, or tap ⚙ in the app. Then a home-button swipe / power-hold summons the voice overlay. |
| **Quick Settings tile** | Add the **ULTRON** tile to your notification shade and tap it. |

The status badge next to **U.L.T.R.O.N** tells you the state:
**ONLINE** (ready) · **LISTENING** (mic open) · **THINKING** (generating).

### The conversation loop

1. Speak your question (or type it in the *"Ask ULTRON…"* box).
2. ULTRON answers **out loud** and shows the text, with source chips
   (*"via weather, web_search"*) when it used the web.
3. With **🎧 HANDS-FREE** on, the mic re-opens automatically after it speaks —
   a continuous conversation. Tap the red **stop** to cut in at any time
   (barge-in).

### Things to try

- *"What's the weather in Mumbai?"*
- *"Latest news on the election?"*
- *"Who is CV Raman?"*
- *"Set an alarm for 6:30"*
- *"Start a 5 minute timer"* / *"Turn on the flashlight"*
- *"What day is it? What time?"*
- *"Open YouTube Music"* / *"Battery kitni hai?"*
- *"Remember that I'm vegetarian"* — stored in on-device memory
- Hinglish works too: *"aaj ka mausam kaisa hai?"*, *"latest khabar do"*

## 6. The controls

| Control | What it does |
|---|---|
| 🌐 **WEB TOOLS** / ✈ **WEB OFF** chip | On = ULTRON may fetch live facts (every fetch is logged). Off = no web tools (the Gemini brain still answers from its own knowledge). **Off by default.** |
| 🎧 **HANDS-FREE** chip | Auto-reopen the mic after each spoken answer. |
| 👂 **WAKE** chip | Arm/disarm the "Hey Ultron" wake word (battery-friendly by default — arming is deliberate). |
| **⬇ LAB** (top bar) | Opens ULTRON LAB — paste the Gemini API key, download VOICE MATRIX and EAR MATRIX packs. |
| **Brain status line** | Red "⚠ NO API KEY — TAP TO ADD KEY" when no key is saved (tap it); red "⚠ BRAIN OFFLINE — TAP TO RETRY" when Gemini can't be reached (tap it). |
| **Voice banner** (red, when it appears) | "🌐 SYSTEM VOICE IN USE — may run on the cloud" + a **FIX →** button that opens the lab so you can install local ears/voice. |
| 🛰 | The **fetch log** — every URL ULTRON retrieved this session. The visible half of the privacy contract. |
| ■ (red, while THINKING) | Stop generating. |
| ■ (while LISTENING) | Stop listening without sending. |
| 🎤 | Open the mic. |
| ➤ | Send the typed text. |
| Telemetry line under the chips | Live status: engine · **STT** · **TTS** · active Ears pack. STT/TTS show **LOCAL** when the on-device sherpa engines are driving, or **SYS·NET** when they've fallen back to the phone's (possibly cloud) system speech. |

## 7. Daily briefing

The first summon of the morning (or a *"good morning"*) triggers a spoken
briefing: today's date, your home-weather, and the top three headlines. It
degrades gracefully offline (skips whatever it can't get).

## 8. Memory

*"Remember that …"* / *"Forget that …"* store and delete **facts** in a
local SQLite database on your phone. ULTRON can also answer *"what do you
remember about …?"*. Chat history likewise stays on-device (`jarvis.db`).

## 9. Troubleshooting

| Symptom | Fix |
|---|---|
| *"I need a Gemini API key, sir"* | Paste your free key in ⬇ LAB (Section 3). |
| *"Gemini API error 400/401/403"* | The key is wrong, revoked, or restricted. Make a fresh key in Google AI Studio and paste it again. |
| *"Gemini API error 404"* | The model name is outdated — this build pins a model verified live on 2026-12-09. Tell Bhai; it is a one-line fix. |
| *"Gemini API error 429"* | Free-tier limit hit for the minute/day. Wait a bit and try again. |
| No answer / silence | Look at the **brain status line** (Section 6) — it tells you why. |
| First reply is slow (10–30 s) | The first Gemini call can be slow on a cold connection; later replies are faster. |
| Wake word doesn't fire | Arm 👂; grant **notifications**; the KWS driver needs the wake model — if flaky, it uses the heavier ASR fallback (more battery). If "Hey Ultron" is missed often, the phoneme spelling in the app may need tuning. |
| Voice sounds robotic / system voice | Install a **VOICE MATRIX** pack (Section 4). |
| Recognition misses you | Install an **EAR MATRIX** pack for your language (default is English). |
| Download stuck / failed | Tap **LOAD** again — downloads resume from where they stopped. |
| Mic permission denied | Settings → Apps → ULTRON → Permissions → Microphone → Allow. |
| Battery drain with wake armed | Expected for the ASR fallback driver; the KWS driver (with the wake model) is much lighter. Disarm 👂 when not needed. |
| ULTRON answers with stale facts | Gemini only knows its training data — that's why the web layer exists; make sure 🌐 is on. |
| Web answer seems off | Open 🛰 to see exactly which pages it read; the search endpoint is unofficial and can wobble. |

## 10. Privacy — the short version

- **Your chats go to Google's Gemini API.** That is the whole point of
  ULTRON's online brain — and the difference from the old offline JARVIS.
  Do not tell ULTRON anything you would not tell Google.
- The Gemini API key lives only in this app's private storage on your phone.
- Web-tool fetches contain **no personal data** — just the request URL.
- STT, TTS and wake word are on-device once voice packs are installed;
  **voice is never uploaded** by the app itself.
- All memory lives in `jarvis.db` on your phone. Uninstalling removes it.

## 11. Requirements

| | |
|---|---|
| Android | 10+ (SDK 35 target) |
| RAM | 4 GB minimum (6 GB+ recommended) |
| Storage | ~500 MB free for the app + ~150 MB for voice packs (no 1–3 GB model) |
| Architecture | arm64-v8a, armeabi-v7a, x86_64 (debug build includes all) |
| Internet | Required — the Gemini brain is online |
| Gemini API key | Free from Google AI Studio (Section 3) |

## 12. What ULTRON does NOT do (v1)

- Gmail, Calendar, YouTube and stocks are **phase 2** — not in this build.
- No autonomous in-app tapping (it cannot operate WhatsApp/Instagram from
  inside). WhatsApp messages open as a draft for your one-tap send.
- The wake-word phonemes for "Ultron" are a best estimate — if "Hey Ultron"
  is missed often, tell Bhai and the spelling/threshold will be tuned.

## 13. Credits

- **Master Raj Thakur** — Administrator & Developer of the model-jarvis
  base. [GitHub](https://github.com/codexwith-raj-sudorm)
- ULTRON custom build for Akshit by Bhai (Muse). Powered by open source:
  [llama.cpp](https://github.com/ggml-org/llama.cpp) (ships unused in v1),
  [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx), [Piper
  TTS](https://github.com/rhasspy/piper) and Google Gemini.

*Questions, bug reports and feature requests: tell Bhai in chat.*
