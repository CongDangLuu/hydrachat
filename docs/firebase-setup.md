# Firebase setup (R5)

Project: **`hydrachat`**, ID **`hydrachat-tuun`**. The proxy code is in [`backend/`](../backend); the app
calls it through `ProxyClient` whenever `app/google-services.json` is present.

## Done (2026-12-08)

- Firebase project created; console language set to English.
- Authentication: **Anonymous** enabled. Auto clean-up stays **off**: it deletes anonymous users after
  30 days, which would reset their AI quota and, later, break the RevenueCat link.
- Firestore: database `(default)`, Standard edition, **`asia-southeast1`** (cannot be changed),
  production mode. The rules in `backend/firestore.rules` replace the default deny-all on the first deploy.
- Android app `com.hydrachat.app` registered ("HydraChat Android").
- `firebase-tools` installed on the work machine.

## Still to do (owner)

1. **Upgrade to the Blaze plan.** Cloud Functions and secrets do not work on Spark.
   Console → bottom-left **Upgrade** → **Blaze (Pay as you go)** → create or pick a Cloud Billing
   account (card required) → set a budget alert (e.g. USD 5; it only emails, it does not stop spending).
   The monthly no-cost tier still applies, so testing costs about USD 0.
2. **Create the Gemini API key** in [Google AI Studio](https://aistudio.google.com) → *Get API key* →
   *Create API key* in the existing project **`hydrachat-tuun`**. Free tier for the closed test (see plan §2).
   Never paste the key into chat, code, a commit or `.env`.

## Machine setup (any new machine, e.g. at home)

Needs Node 22, JDK 17 and the Android SDK (see the plan for versions).

```bash
git clone <repo> && cd hydrachat && git checkout <working branch>
npm install -g firebase-tools
firebase login                                   # Google sign-in in the browser
cd backend
firebase use --add                               # pick hydrachat-tuun, alias: default (writes .firebaserc, git-ignored)
firebase apps:sdkconfig android -o ../app/google-services.json   # git-ignored; never commit it
firebase functions:secrets:set GEMINI_API_KEY    # after Blaze; type the key at the hidden prompt
```

`app/google-services.json` is ignored only at that path; do not leave a copy in the repository root.

## Deploy and test (next, R5)

```bash
cd backend/functions && npm ci && npm test && cd ..
firebase deploy --only functions,firestore:rules
firebase functions:artifacts:setpolicy           # delete old function images; avoids storage fees
```

- **App Check:** the functions use `enforceAppCheck: true`.
  - Debug builds use the debug provider: run the app once, copy the debug token from logcat
    (`DebugAppCheckProvider`), then Console → App Check → Apps → HydraChat Android → *Manage debug
    tokens* → add it.
  - Release builds use Play Integrity: register it with the **App Signing** key SHA-256 from Play
    Console once the app exists there.
- **Check end to end** on the emulator, with no personal key in Settings: a reminder shows a line labelled
  "✨ Tạo bởi AI", and a chat message gets an AI reply. Function logs: `firebase functions:log`.

Then continue R5 in [`implementation-plan.md`](implementation-plan.md): separate chat quota (Free 5/day),
the nightly shared pack per persona, thinking off, and removing bring-your-own-key.
