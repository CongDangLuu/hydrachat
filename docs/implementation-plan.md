# HydraChat — Implementation Plan

Companion to the product/design doc [`Nhắc uống nước.md`](Nh%E1%BA%AFc%20u%E1%BB%91ng%20n%C6%B0%E1%BB%9Bc.md).

**Goal: release HydraChat on Google Play and the Apple App Store**, with Free and Premium tiers, from one
Kotlin Multiplatform (KMP) + Compose Multiplatform codebase. The Android MVP exists; the foundation work
(phases 1–4) is done; the release work (phases R1–R7) is next.

**Reviewed on 2026-12-08** (AI cost model in R5 and the phase order); the decisions are recorded in §2,
R5 and the phase order at the end of §4.

## 1. Current status (as of commit `0062682`, branch `feature/natural-offline-lines`)

| Area | Status | Where |
|---|---|---|
| Conversational onboarding: persona → typed weight → age → wake-up → bedtime → cup → permissions | Done (Android) | `ui/OnboardingScreen.kt` |
| Eight personas: Bestie cà khịa, Đồng nghiệp bàn bên, Người lạ vibe chill, Người yêu hay dỗi, Anh người yêu gia trưởng, Bé người yêu dễ thương, Mèo Hoàng Thượng, Bé Mầm Cây | Done | `domain/Persona.kt` |
| Daily target from weight and age (35 ml/kg under 55, 30 ml/kg from 55), clamped to 1,500–3,000 ml | Done | `domain/HydrationMath.kt`, `reports/` |
| Reminders from wake-up until 2 h before bedtime; exact alarms with inexact fallback; re-armed after reboot and when the exact-alarm permission is granted; a logged drink pushes the next reminder back by one interval | Done (Android) | `reminder/` |
| Floating chat head + mini chat panel: quick replies (cup / sip / snooze 20 min) and a text box | Done (Android) | `bubble/` |
| Without the overlay permission: conversation notification + Android system bubble | Done (Android) | `bubble/BubbleActivity.kt`, `reminder/ReminderNotifier.kt` |
| While the app is open: no bubble; the reminder goes into the chat room | Done | `reminder/ReminderReceiver.kt` |
| Anti-annoyance: Do Not Disturb, landscape, user-selected apps in foreground → defer 10 min | Done (Android) | `reminder/ContextDetector.kt` |
| Gemini (`gemini-3.5-flash-lite`): reminder line + praise prefetched; in-character chat replies; drinks mentioned in chat are logged; AI lines labelled "✨ Tạo bởi AI" (the vendor is not named in the UI). Shared guardrails, per-persona prompts (voice, pronouns, do/don't, examples) and task rules live in one file used by the app and the backend | Done (Android); chat path and new prompts not yet tested with a key | `ai/`, `assets/prompts.json` |
| Gemini proxy: callables `generateNudge` + `chatReply`, App Check, anonymous auth, 30 calls/day per user | Code done, not deployed | `backend/functions` |
| Offline library: 8 personas × (30 lines, 6 quick replies, 8 praise lines), 2 packs × 20 | Done | `assets/offline_lines.json` |
| Tabs: chat room & plant / daily quests & store / stats & settings | Done (Android) | `ui/*Screen.kt` |
| Tests | 13 Android unit tests, 13 backend tests | `app/src/test`, `backend/functions/src` |
| iOS app | Not started | — |
| Store readiness | targetSdk 36 done; signing, R8, store declarations not done; `versionName` still `0.1.0` | — |

Removed since the first plan: the "Sếp khó tính" persona, mini-quests (stretch tasks), work-hour
scheduling (replaced by the wake/bed window) and the onboarding welcome bubble. "Crush ngọt ngào" became
"Người yêu hay dỗi" and "Gen Z bắt trend" became "Bestie cà khịa"; both keep their ids (`crush`, `genz`), so
stored settings carry over.

## 2. Decisions

| Topic | Decision |
|---|---|
| Release targets | Google Play **and** Apple App Store, **Android first** (see the phase order at the end of §4) |
| Cross-platform approach | Kotlin Multiplatform + Compose Multiplatform; platform-specific code only where the OS differs (reminders, overlays, App Check) |
| iOS build machine | No Mac available → iOS is built, tested and signed on **GitHub Actions macOS runners** |
| Android toolchain | Upgrade to Gradle 9.x + AGP 9.5 (built-in Kotlin) + Kotlin 2.4 + targetSdk 36 (phase R1). The earlier "stay on Gradle 8.11.1" decision was only for the foundation phases |
| Backend for the Gemini key | Firebase Cloud Functions (2nd gen callable) + Firebase App Check (Play Integrity on Android, App Attest on iOS) |
| Bring-your-own-key | **Dropped (2026-12-08).** Remove the personal-key setting and the direct Gemini path in R5, once the proxy is deployed; until then it is the only way to test Gemini |
| Launch market | **Vietnam first**: Vietnamese UI only, Play availability limited to Vietnam at launch |
| Backend location | `backend/` in this repository |
| iOS AI lines: local prefetch vs. server push | **Open** — decide in R4 (see §3.3) |
| Monetization | Free and Premium tiers, sold through **RevenueCat** (Google Play Billing / App Store purchases underneath). See R7 |
| Free tier | Reminder lines from the shared daily pack (below); **5 chat messages a day**; the eight built-in personas |
| Gemini billing tier | **Decided (2026-12-08):** free tier only for the closed test; **paid tier before the public launch**. Free-tier prompts, including users' chat messages, may be used by Google to improve its products, and its rate limits are shared by every user of the project |
| Reminder lines from AI | **Decided (2026-12-08):** a **shared daily pack per persona**, generated nightly by the backend and read by every user of that persona (see R5). Replaces one call per reminder and the per-user pack |
| AI vendor in the UI | **Not named (2026-12-08).** User-facing text says "AI" ("✨ Tạo bởi AI"); the label that the line is AI-generated stays. The privacy policy still discloses that data goes to a third-party AI provider |
| Ads (e.g. rewarded ads to unlock extra chat) | **Open.** The review doc currently tells users there are no ads; adding AdMob changes the Data safety form, the privacy policy and collects the advertising ID |
| Premium tier | Stronger model; custom personas (personality, tone, pronouns); custom chat background; custom image on the bubble |

## 3. Target architecture

```
hydrachat/
├─ shared/              KMP module: domain, data, AI client, Compose UI, ViewModels
│   ├─ commonMain/
│   ├─ androidMain/
│   └─ iosMain/
├─ androidApp/          Android-only: MainActivity, overlay chat head, system bubble,
│                       AlarmManager/WorkManager, ContextDetector, Firebase + App Check
├─ iosApp/              Xcode project: hosts the shared Compose UI, local notifications,
│                       Notification Content Extension (Swift), Firebase iOS + App Check
├─ backend/             Firebase Cloud Functions (unchanged; App Check for both platforms)
└─ .github/workflows/   Linux job (Android + backend) and macOS job (iOS)
```

AGP 9 does not allow `com.android.application` and `org.jetbrains.kotlin.multiplatform` in the same
module, so the shared code must live in its own module using
`com.android.kotlin.multiplatform.library`.

### 3.1 What is shared and what is not

| Component | `shared` (commonMain) | Android | iOS |
|---|---|---|---|
| Hydration math, personas, store, quests | Yes | | |
| Database (Room KMP), settings (DataStore) | Yes | | |
| Gemini / proxy HTTP calls (Ktor) | Yes | App Check token via Play Integrity | App Check token via App Attest |
| Onboarding and the three tabs | Yes (Compose Multiplatform) | | |
| Reminder surface | | Chat head overlay, system bubble, notification | Actionable notification + Notification Content Extension |
| Scheduling | | AlarmManager + WorkManager | `UNUserNotificationCenter` local notifications |
| Anti-annoyance | | DND, landscape, hidden apps | System Focus modes only |

### 3.2 Code moves required by KMP
- `java.time` → `kotlinx-datetime`
- `HttpURLConnection` → Ktor client
- `SharedPreferences` (`SettingsStore`) → DataStore (KMP)
- `assets/offline_lines.json` → Compose Multiplatform resources
- `AndroidViewModel` → KMP `ViewModel` with injected dependencies

### 3.3 iOS constraints (accepted product limits)
- **No chat heads over other apps on iOS.** The iOS reminder is an actionable notification with the
  same quick replies (drink a cup / sip / in a meeting), as already planned in design doc §2.2.
- **Notification content is fixed when it is scheduled**, and iOS keeps at most 64 pending local
  notifications. AI lines must be prefetched while the app runs (or in a best-effort background
  refresh); otherwise offline lines are used. Fresh AI lines for every reminder would need server
  push (FCM → APNs with a Notification Service Extension). Decision deferred to R4.
- **No "hide when app X is open" on iOS** — there is no public API to read the foreground app.

## 4. Phases

### Foundation (done)

| Phase | Commit | Summary |
|---|---|---|
| 1 — Stable build | — | Reverted an uncommitted Gradle 9.7.1 wrapper bump that did not match AGP 8.7.3 |
| 2 — Background-start crash guard | `fd4adfa` | `BubbleService.show()` catches foreground-service start refusals and falls back to the notification |
| 3 — System bubbles | `143fdae` | Conversation notification with `BubbleMetadata`; `BubbleActivity` reuses `ChatPanel` |
| 4 — Gemini proxy | `5821173` | Firebase callable `generateNudge` with App Check and input allowlist; Android client wiring |

### Release

Every phase ends with green builds and tests on CI (once R3 exists) and a regression pass on the
Android emulator.

#### R1 — Android toolchain and targetSdk 36
Google Play requires new apps and updates to target Android 16 (API 36) since 2026-08-31, and KMP +
Compose Multiplatform need a current Kotlin.
- Gradle 9.9.1 (AGP 9.5 needs ≥ 9.6.0), AGP 9.5.1, Kotlin 2.4.21, KSP 2.3.14, JDK 17.
- AGP 9 built-in Kotlin: remove `org.jetbrains.kotlin.android`, replace `kotlinOptions` (JVM target
  follows `compileOptions`). AGP 9.5 pulls KGP 2.2.10 / KSP 2.2.10-2.0.2 by default; the versions
  declared in the root `build.gradle.kts` win conflict resolution (check with `./gradlew buildEnvironment`).
- `targetSdk` 36, `compileSdk` 37 (androidx.core 1.19 requires it); upgrade AndroidX, Compose BoM,
  Room, WorkManager, Firebase BoM 35.2.0.
- Review Android 16 behavior changes against the app (edge-to-edge, predictive back, large-screen
  orientation rules, 16 KB native library alignment).

Outcome: done. Android 16 review found no required code change; the only deprecation surfaced by
compileSdk 37 (`AppOpsManager.unsafeCheckOpNoThrow`) was replaced with `checkOpNoThrow`. Bundled
native libraries (`libandroidx.graphics.path.so`, `libdatastore_shared_counter.so`) are 16 KB aligned.
Still to check on an Android 16 device: `BubbleActivity` under enforced edge-to-edge.

#### R2 — KMP restructure (Android only)
- Create `shared`; move domain, data, AI client, UI and ViewModels into it (see §3.2).
- Rename `app/` → `androidApp/`; it keeps only Android-specific code.
- **Android must behave exactly as before.** Before moving code, add tests for `HydraRepository`,
  `ReminderScheduler` logic and the nudge source selection; finish with an emulator regression pass.

#### R3 — Continuous integration
- GitHub Actions, Linux job: `assembleDebug`, unit tests, lint, backend `npm test`.
- GitHub Actions, macOS job: compile `shared` for iOS (simulator target) and run its tests.
- Must exist before R4, because iOS code cannot be built locally.

#### R4 — iOS app
- `iosApp` Xcode project hosting the shared Compose UI.
- Local notifications with an actionable category (cup / sip / snooze), handled without opening the
  app; rolling scheduling window under the 64-notification limit.
- Notification Content Extension (Swift) for the persona look.
- Firebase iOS SDK + App Check (App Attest); Gemini only through the proxy.
- Decide local prefetch vs. server push for AI lines (§3.3).
- Simulator tests on the macOS CI job.

#### R5 — Backend production (can run in parallel)
- Firebase project on the Blaze plan; deploy the functions. Right after the first deploy, set an
  Artifact Registry cleanup policy (`firebase functions:artifacts:setpolicy`) so old function images do
  not accrue storage fees.
- App Check registration: Android with the **App Signing** key SHA-256 from Play Console (not the
  upload key); iOS App Attest with the Apple Team ID. Enforce App Check on the functions and on Firestore.
- Billing: budget alerts in Cloud Billing (alerts only notify; the per-user quotas below are what caps
  spending), function monitoring. Gemini tier: see §2.
- Remove bring-your-own-key: the API key setting, "Thử Gemini" with a personal key, and the direct calls in
  `GeminiClient`/`GeminiChat`; every AI call goes through the backend.

**Shared daily pack per persona** (replaces one call per reminder):
- A scheduled function runs once a night (Asia/Ho_Chi_Minh) and, for each of the 8 personas, asks Gemini
  for one structured pack: about 40 reminder lines and 12 praise lines, each tagged with a time slot
  (morning / noon / afternoon / evening) and a progress band (behind / on track / near the goal).
- Lines carry no ml figures and no user data, so one pack serves every user of that persona and stays
  true whenever a line is shown. The prompt still uses the shared guardrails in `prompts.json`; the
  function rejects a pack that fails the schema or the banned-content checks and keeps the previous day's.
- Packs are stored in Firestore (`dailyPacks/{date}_{personaId}`), readable by signed-in users with a
  valid App Check token. The app fetches today's pack once a day before the first reminder (WorkManager)
  and again when the persona changes, keeps it in Room, and picks an unused line by slot and band at
  reminder time; it falls back to the offline library when the pack is missing.
- Each user picks lines at random from the pack, so users of the same persona rarely see the same line at
  the same moment.
- Start with a plain synchronous call each night. The **Gemini Batch API** (50 % cheaper, results within
  24 h) saves about USD 1 a month at 8 calls a day, so it waits until there are more packs (e.g. custom
  personas) and is not worth an extra failure mode now.
- **Gemini cost no longer grows with users for reminders**: 8 calls a day in total. Per-user AI calls
  remain only for chat, which has its own daily quota kept in Firestore: 5 messages a day for Free, higher
  for Premium. When the quota runs out, the persona answers with a fixed offline line.
- Premium custom personas (R7) have no shared pack: generate a per-user pack when the persona is saved
  and once a day after that, counted against the Premium quota.

**Model settings:**
- Turn thinking off or to the minimum for reminder packs and chat; on `gemini-3.5-flash-lite` thinking
  tokens are billed as output. Check the model's default.
- Set `maxOutputTokens` per call type: tight for a chat reply, large enough for a full pack (a too-small
  limit truncates the JSON).
- Evaluate `gemini-3.1-flash-lite` (GA, retirement no earlier than 2027-05) against
  `gemini-3.5-flash-lite` for Vietnamese persona voice; switch only if the copy quality holds. Model names
  live in backend config, not in the app.

**Estimated Gemini cost** (paid tier, `gemini-3.5-flash-lite` at USD 0.30 / 2.50 per 1M input / output
tokens, list price on 2026-12-08; rough token counts):

| Item | Assumption | Per month |
|---|---|---|
| Shared packs | 8 personas × 1 call/day, ~2k input + ~3k output tokens | ~USD 2 |
| Chat | per message ~1.5k input + ~150 output tokens ≈ USD 0.0008 | ~USD 25 per 1,000 users sending 1 message a day; at most ~USD 125 per 1,000 Free users if all use their 5 |
| Firestore | 1 pack read per user per day + quota reads/writes for chat | Within the free daily quota up to a few thousand users |

Chat is the cost driver, so the Free chat quota is the main lever (R7).

**Later, optional:** a larger offline library (pre-generated, then reviewed like the current lines) and
weekly "trend" lines through Firebase Remote Config (free, cached on the device). Remote Config reaches
every device without an app update, so lines must pass the same copy review before they are published.

**Review answers (2026-12-08):** shared pack per persona accepted, with the 30-line offline library kept
as the fallback; packs in Firestore; synchronous nightly call first, Batch API later; Free chat quota
5 messages a day.

#### R6 — Store submission
- **Google Play:** upload key + Play App Signing (keystore never in the repo), R8 enabled and tested,
  foreground service `specialUse` declaration with demo video, Data safety form, privacy policy URL,
  in-app reporting for AI-generated content, closed test (personal accounts: 12 testers for 14 days),
  real-device testing on Xiaomi / Oppo / Samsung.
- **Compliance items found with the [app-store-compliance](https://github.com/mjmirza/app-store-compliance)
  rule set (2026-12-08):**
  - R8: `isMinifyEnabled` is still `false`; Play requires an optimised release build from February 2027.
  - `SYSTEM_ALERT_WINDOW` is treated as a tapjacking signal: justify the chat head in the listing and the
    review notes, and never pair it with an AccessibilityService.
  - AI content: a consent screen describing the third-party AI provider and the data sent before the
    first AI call (whether Vietnamese law, Decree 13/2023, requires naming the provider is unconfirmed), an in-app
    report button on AI lines, and self-harm / crisis safeguards for the companion personas (prompt
    guardrail plus a fixed reply with a Vietnamese hotline).
  - Data safety form matching every SDK (Firebase Auth, App Check, Functions) and the chat data sent to Gemini.
  - Before upload, run the guard by hand once (`agent-os/hooks/app-store-compliance-guard.sh <app dir>`);
    do not install its global agent hook.
- **App Store:** signing certificates and profiles managed on CI (fastlane match), App Store Connect
  listing, privacy nutrition labels + `PrivacyInfo.xcprivacy`, TestFlight, App Review.

#### R7 — Free and Premium (RevenueCat)
- RevenueCat project; monthly and yearly products granting one entitlement, `premium_access`; paywall and
  Restore Purchases; terms of use and privacy policy links in the app and the listing.
- **The backend decides the tier**: it verifies the entitlement with RevenueCat (REST API or webhooks),
  picks the model and the daily quota, and ignores any model or tier the app sends. Model names and quotas
  live in backend config, not in the app.
- Free: reminder lines from the shared daily pack, a low chat quota, offline lines when either is missing.
- Premium: stronger model for chat, higher chat quota, plus:
  - **Custom persona**: the user writes the personality, tone and pronouns. The shared guardrails in
    `prompts.json` still wrap it; length-limit and filter the user's text, which is prompt input.
    A custom persona has no offline library, so generate a batch of lines when it is saved and cache them.
  - **Custom chat background and bubble image**: picked with the Android Photo Picker (no storage
    permission), kept in app-private storage, never uploaded.

**Order (decided 2026-12-08): Android first, in four stages.**
1. **Android MVP + proxy:** merge `feature/natural-offline-lines` into `main`, finish the copy review of
   [`hardcoded-lines-for-review.md`](hardcoded-lines-for-review.md), then R5 (proxy deployed with App
   Check and quotas, shared daily pack, bring-your-own-key removed). Test the proxy and chat end to end on
   a real device.
2. **Google Play closed test (R6, Android only):** R8, release build tests, compliance items, then the
   14-day closed test with at least 12 testers. Start the 14 days only once the proxy works, so testers
   give feedback on the real AI.
3. **Premium on Android (R7):** Gemini paid tier before the public launch, RevenueCat, backend-verified
   entitlement, the ads decision.
4. **KMP and iOS (R2 → R3 → R4 → R6 for the App Store):** only once Android shows retention and the
   prompts and flows are stable, so they are not reworked on two platforms.

## 5. Verification

- Android: `./gradlew assembleDebug compileReleaseKotlin testDebugUnitTest lintDebug`, with and without
  `app/google-services.json`.
- Backend: `cd backend/functions && npm ci && npm test`; optionally `firebase emulators:start --only functions`.
- On an API 35/36 emulator (`./run-emulator.sh --fresh`):
  - **Background-start guard**: deny exact alarms (`adb shell appops set com.hydrachat.app SCHEDULE_EXACT_ALARM deny`),
    set the reminder interval to 30 min, send the app to the background, wait for the alarm → no crash;
    logcat shows the notification fallback if the service was blocked.
  - **System bubbles**: revoke the overlay permission, enable bubbles
    (`adb shell cmd notification set_bubbles com.hydrachat.app 1`), tap "🫧 Thử" → bubble appears;
    open it, tap drink → today's total increases and the bubble closes after 1.5 s.
  - **Proxy**: with Firebase configured and no personal key, prefetch goes through the proxy (logcat);
    without Firebase, the app keeps using the offline library and does not crash.
- iOS (from R3/R4): macOS CI job green; simulator tests for scheduling and notification actions.

## 6. One-time setup and accounts

| Item | Cost | Needed before |
|---|---|---|
| Firebase project on the Blaze plan | Pay as you go; card required. Monthly no-cost tier: 2M function invocations, 50k Firestore reads / 20k writes per day. New billing accounts may get USD 300 credit for 90 days (whether it covers Gemini API usage is unconfirmed) | R5 |
| Google Play developer account | USD 25 once | R6 |
| Apple Developer Program | USD 99 / year | R4 (signing); simulator-only work can start earlier |
| GitHub Actions macOS minutes | Private repos bill macOS at 10× Linux minutes | R3 |
| RevenueCat | Free up to USD 2,500 monthly tracked revenue, then 1 % | R7 |
| Gemini API paid tier | Pay per token; see the R5 estimate | Before the public launch (closed test may use the free tier) |

Firebase steps: register `com.hydrachat.app` (and the iOS bundle ID in R4), put `google-services.json`
in the Android app module, enable App Check, enable **Anonymous** sign-in (Authentication) and create
the Firestore database in `asia-southeast1` (the location cannot be changed later; the proxy keeps a per-user daily quota of 30 nudges in `nudgeQuota/{uid}`),
`firebase functions:secrets:set GEMINI_API_KEY`, `firebase use --add`,
`firebase deploy --only functions,firestore:rules`.

## 7. Progress

| Phase | Status | Verified on device |
|---|---|---|
| 1–4 Foundation | Done | Phase 3 on API 35 emulator; phases 2 and 4 not yet (see §5) |
| R1 Android toolchain | Done | API 35 emulator: app starts, existing Room data opens, system bubble posts. API 36 emulator (2026-12-08): overlay bubble shows from a reminder |
| v1.0 product changes (tag `v1.0`) | Done | API 35 emulator: age-based target (35/30 ml/kg, clamped 1,500–3,000 ml), Gemini label, Gemini praise after a drink, no bubble while the app is open, mini-quests removed |
| Chat input + reminder window (`feature/chat-input`) | Done, not merged | API 35 emulator: typed messages in chat room and overlay bubble, offline reply, Back closes the panel, typed weight/age in onboarding, wake-to-bedtime window. Not verified: Gemini chat replies and drink logging from chat (no key on the test device), full soft keyboard over the bubble panel |
| Natural offline lines + persona change (`feature/natural-offline-lines`) | Done, not merged | Offline lines rewritten to read like real chat; boss persona replaced; onboarding welcome bubble dropped |
| Eight personas + shared prompt file (`feature/natural-offline-lines`) | Done, not merged | Unit tests only (prompt coverage, offline library coverage, backend system instruction). Not yet checked in the app UI or with a Gemini key |
| Copy review of offline lines and onboarding (`feature/natural-offline-lines`) | Done, not merged | Unit tests only. Hardcoded lines listed in [`hardcoded-lines-for-review.md`](hardcoded-lines-for-review.md) for further review |
| Reminder and chat fixes (`feature/natural-offline-lines`, 2026-12-08) | Done, not merged | API 36 emulator: a logged drink reschedules the next reminder (app button, notification action; reaching the target moves it to tomorrow); granting exact alarms re-arms the pending alarm as exact and allows the bubble's foreground service |
| R2 KMP restructure | Not started | — |
| R3 CI | Not started | — |
| R4 iOS app | Not started | — |
| R5 Backend production | Not started | — |
| R6 Store submission | Not started | — |
| R7 Free and Premium | Not started | — |

## 8. Risks and follow-ups

**Risks**
1. No Mac: every iOS change is a CI round trip, and Notification Extension debugging is hard. Borrow
   or rent a Mac at least for R4.
2. R2 is a large refactor and can regress Android features; mitigated by tests written before moving code.
3. Play may reject the `specialUse` foreground service; fallback is the system bubble path, which needs no FGS.
4. Gemini quota and cost grow with users. Mitigated by the shared daily pack (reminder cost is flat); chat cost still grows and is capped by the per-user chat quota.
5. **Gemini free tier:** its rate limits are per project, so all users share one key's daily limit;
   Google may use free-tier prompts (including chat messages) to improve its products, and it does not
   allow serving users in the EEA, UK and Switzerland from it. Hence the proposal in §2: free tier for the
   closed test only. Check the current Gemini API terms before the launch.
6. Custom personas turn user text into prompt input: prompt injection and objectionable output need the
   guardrails, input limits and the in-app AI content report from R6.

**Follow-ups**
- Chat replies share the proxy's 30-call daily quota with reminders; fixed by the shared daily pack and
  a separate chat quota (R5).
- Prompts are shared through `app/src/main/assets/prompts.json` (the backend build copies it), but the
  response schemas are still duplicated in `GeminiClient.kt`/`GeminiChat.kt` and `nudge.ts`/`chat.ts`.
- Prompt changes reach users through two paths: an app update (personal-key users) and a backend
  deploy (proxy users).
- Typed chat messages (and the last 8 messages) are sent to Gemini; the privacy policy for R6 must say so.
- Android logs "Bubbles work best with icons of TYPE_URI or TYPE_URI_ADAPTIVE_BITMAP"; switch the
  persona icon to a `content://` URI (FileProvider) before Android requires it.
- Pre-existing warnings: `BootReceiver` exported without a permission check, `allowBackup`
  deprecation, redundant `Json` instance in `OfflineLines.kt`.
