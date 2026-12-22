# SnapLedger AI — Android Phone & Tablet App

An AI-powered **Receipt, Invoice & Tax Write-Off Scanner** built natively with **Kotlin + Jetpack Compose + Material 3 Adaptive Layouts**, featuring **on-device ML Kit OCR**, optional **Cloudflare Worker Gemini AI proxy**, **Room local persistence**, **CPA-ready CSV export**, and **Google Play Billing v7** recurring subscriptions.

---

## Option A: Get a Cloud-Compiled APK (No Android Studio Needed!)

This repo includes a free **GitHub Actions cloud compiler** at [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) that compiles your project on Ubuntu runners, runs unit tests, and hands you a downloadable APK.

1. Go to [github.com/new](https://github.com/new) and create a new repository (e.g. `SnapLedgerAI`).
2. Upload the contents of `C:\Users\Admin\AndroidProjects\SnapLedgerAI` (make sure the `.github` folder is included — if using browser upload, GitHub Desktop or `git push` preserves dotfiles reliably).
3. Open the **Actions** tab → click **Cloud Build Android APK** → click **Run workflow**.
   - *(Optional)* Paste your deployed proxy URL (e.g. `https://snapledger-ai-proxy.YOURNAME.workers.dev/extract`) into `ai_api_endpoint`.
4. Wait ~3–5 minutes, click the finished run, and download **`SnapLedgerAI-debug-apk`** under **Artifacts**.
5. Unzip it and install `app-debug.apk` on your Android phone or tablet!

*(Optional security setting)*: Add `AI_API_ENDPOINT` as a GitHub Repository Variable and `AI_APP_TOKEN` as a secret if you enable client token verification on the proxy.

---

## Option B: Deploy the Free Gemini AI Proxy (Cloudflare Workers)

The serverless proxy in [`proxy/`](proxy/) keeps your `GEMINI_API_KEY` **100% hidden on the server** (never inside the APK) and runs on Cloudflare's free tier (100,000 requests/day).

**Deploy via CLI (on any PC with Node.js):**
```bash
cd proxy
npm install
npx wrangler login
npx wrangler secret put GEMINI_API_KEY
npx wrangler deploy
```

**Or deploy straight in the browser:**
1. Create a free account at [dash.cloudflare.com](https://dash.cloudflare.com) → **Workers & Pages** → **Create Worker**.
2. Paste the contents of [`proxy/src/index.js`](proxy/src/index.js) and click **Deploy**.
3. Under **Settings → Variables & Secrets**, add secret `GEMINI_API_KEY` (get a key from Google AI Studio).
4. Optional: add secret `APP_CLIENT_TOKEN` for extra abuse protection.
5. Test it by opening `https://<your-worker>.workers.dev/health` — it should return `{"ok":true,"hasApiKey":true,...}`.
6. Use `https://<your-worker>.workers.dev/extract` as your `AI_API_ENDPOINT` when building the APK!

*(Even without the proxy, the app works 100% offline using on-device ML Kit OCR + `ReceiptParser.kt`!)*

---

## Option C: Build Locally in Android Studio

1. Install **Android Studio** from [developer.android.com/studio](https://developer.android.com/studio).
2. Open `C:\Users\Admin\AndroidProjects\SnapLedgerAI`.
3. Let Gradle sync SDK 35, then press **Run (`Shift+F10`)** on a Phone or Tablet emulator.

---

See [MONETIZATION_PLAYBOOK.md](MONETIZATION_PLAYBOOK.md) for Google Play Console product IDs, pricing math, and growth channels.
