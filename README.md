<div align="center">
  <img src="docs/assets/logo.svg" alt="Dialog M3E Logo" width="120" height="120" />
  <h1>Dialog M3E</h1>
  <p><strong>Unofficial Material 3 Expressive Android Client</strong></p>
  <p>
    Jetpack Compose · Material 3 Expressive · Material You &amp; Themed Icon · Predictive Back · Widgets &amp; Quick Settings Tile
  </p>
</div>

> [!CAUTION]
> ## ⚠️ IMPORTANT LEGAL DISCLAIMER — READ BEFORE USING
>
> **This is an UNOFFICIAL, independent, open-source project.** It is **NOT** affiliated with, endorsed by, sponsored by, authorized by, or connected in any way to **Dialog Axiata PLC** or the official **MyDialog** application.
>
> - **Use Entirely at Your Own Risk:** This software is provided strictly **"AS IS"**, without warranty of any kind, solely for personal, educational, and interoperability purposes. Using an unofficial third-party client may violate the service provider's Terms of Service, may stop working at any time if upstream APIs change, or could result in session invalidation or account restrictions.
> - **No Liability:** The author(s) and contributor(s) accept **zero responsibility or liability** for any direct or indirect damages, financial losses, failed or duplicate payments, unintended package activations, data charges, or account issues arising from the use of this application.
> - **Trademarks:** *"Dialog"*, *"MyDialog"*, and any related service names or logos are registered trademarks of **Dialog Axiata PLC**. All trademarks belong to their respective owners and are used here strictly for nominative identification of compatibility.
> - **Payments & Sensitive Actions:** Always verify amounts and target numbers carefully before confirming any reload, bill payment, or package activation. Card management is intentionally **not** implemented — use the official MyDialog app to add or manage payment cards.
> - **Rightsholder Notice:** If you represent Dialog Axiata PLC and have concerns regarding this repository, please open a GitHub issue or contact the maintainer directly and it will be addressed promptly.

---

An unofficial, lightweight, native Android client built with **Jetpack Compose** and **Material 3 Expressive** (`material3:1.5.0`) featuring Material You dynamic theming, tactile spring physics, animated Canvas navigation icons, native Android Predictive Back gestures, 5 Material You Home Screen Widgets, and a Quick Settings Data Usage tile.

---

## ⬇️ Download

Prebuilt signed release APKs are published on **[GitHub Releases](https://github.com/Minuga-RC/dialog-m3e/releases/latest)** — ready to install on **Android 9 (API 28)+** with no build setup required.

- Release builds automatically check **GitHub Releases** on launch and notify you when a newer version is available (you can also check manually anytime from **Settings → Check for Updates**).
- Note: GitHub Release APKs include the runtime protocol configuration needed to talk directly to Dialog endpoints; if you prefer to compile from source yourself, see [Building from Source](#-building-from-source) below.

---

## 📸 Screenshots

### Main Pages

| Home Dashboard | Usage Report | Transactions | Packages Catalog |
| :---: | :---: | :---: | :---: |
| ![Home Dashboard](docs/screenshots/home.png) | ![Usage Report](docs/screenshots/usage_report.png) | ![Transactions](docs/screenshots/transactions.png) | ![Packages Catalog](docs/screenshots/packages.png) |
| *Balance/bill hero, quota bento, active packs, offers & Video Quality toggle* | *Daily (30d) & Monthly interactive charts + Top Apps breakdown* | *Filterable credit/debit history grouped by date* | *Sectioned Data, Voice & SMS plans with instant sort* |

| My Offers | Notifications | Reload & Pay | Settings |
| :---: | :---: | :---: | :---: |
| ![My Offers](docs/screenshots/offers.png) | ![Notifications](docs/screenshots/notifications.png) | ![Reload & Pay](docs/screenshots/payment.png) | ![Settings](docs/screenshots/settings.png) |
| *Personalized offers with countdown & full-detail sheets* | *Per-connection filtering, multi-select read & delete sync* | *Multi-account reload/bill pay with Biometric/PIN lock & 3DS* | *Appearance, Dynamic Color, Security, Widgets & Session status* |

### Home Screen Widgets & Quick Settings Tile

| Material You Home Screen Widgets | Quick Settings Data Usage Tile |
| :---: | :---: |
| ![Home Screen Widgets](docs/screenshots/widgets.png) | ![Quick Settings Tile](docs/screenshots/quick_settings_tile.png) |
| *5 resizable widgets: Data, Balance, Voice & SMS, Overview Bento, and Offers* | *Live remaining data right in Android Quick Settings (follows active or pinned line)* |

---

## ✨ Features

### Core Account & Self-Care
- **Multi-Connection Support:** Switch seamlessly between linked Prepaid, Postpaid, Hybrid, and Home Wi-Fi (LTE) lines from the Home switcher pill.
- **Glanceable Home Dashboard:** Hero balance / bill card with quick Reload / Pay Bill CTA, `Data · Voice · SMS` quota bento, smart active-pack sorting, full Data Packs drawer, and `SD / HD` Video Quality toggle (on supported plans).
- **Usage Report & Top Apps:** Interactive 30-day Daily and Monthly bar charts for Data, Voice, and SMS with per-day category breakdowns and Top Apps usage.
- **Transactions History:** Date-grouped credits/debits summary with connected category filters.
- **Packages & Personalized Offers:** Browse and activate Data, Voice, SMS, and personalized offers with insufficient-balance auto-fill into Reload.
- **Notifications:** Filter by unread or per connection, mark read, or delete in sync with your account.
- **Reload & Bill Pay (Saved Cards):** Multi-line reload/bill pay using cards already saved in your official MyDialog account, with 3-D Secure WebView verification and optional **Biometric / Device PIN** protection before payment.

### Material 3 Expressive UX & Motion
- **Material You Dynamic Color & Crimson Fallback:** Adapts automatically to system wallpaper colors (Android 12+) with a custom Dialog-inspired Crimson Red & Warm Gold fallback palette when Dynamic Color is off, plus System / Light / Dark modes and full Android 13+ **Material You Themed Icon** (`<monochrome>`) support.
- **Floating Expressive Navigation Dock:** `HorizontalFloatingToolbar` with a continuous spring-physics sliding/morphing pill, custom multi-part animated Canvas tab icons (Home, Offers, Notifications), and a persistent detached Settings button that morphs squircle ↔ circle with an overturn gear spin.
- **Zero-Recomposition Neighbor-Pushing Physics:** Custom phase-deferred `ExpressiveButtonGroupRow` layout across connected toggle groups, sort bars, and filter strips with differentiated Android native haptics (`SEGMENT_TICK`, `TOGGLE_ON/OFF`, `CONFIRM`, `REJECT`).
- **Native Predictive Back & Real Back Stack:** Full `PredictiveBackHandler` edge-drag previews across tabs and sub-pages with live previous-screen peek, smooth enter/exit transitions, and native Back-to-Home launcher exit from Home.

### Widgets & Quick Settings
- **5 Resizable Material You Widgets:** `Dialog Data` (with scrollable active packs), `Dialog Balance`, `Dialog Voice & SMS`, `Dialog Overview` (4-tile bento), and `Dialog Offers` (scrollable).
- **Conservative Background Sync:** Placed widgets share a single deduplicated hourly `JobScheduler` refresh (only when at least one widget is placed, requiring network and pausing on low battery).
- **Quick Settings Data Tile:** Shows live remaining data in Android's Quick Settings shade, configurable in Settings to follow your active line or stay pinned to a specific connection, with one-tap widget & tile pinning shortcuts.

---

## 🔒 Privacy & Security

- **Direct-to-Dialog Networking:** All requests communicate directly between your device and official Dialog endpoints. There are **no** intermediary servers, no ads, no analytics, and no telemetry.
- **Local-Only Session Storage:** Session tokens and cached account snapshots stay strictly inside app-private storage (`MODE_PRIVATE`, `android:allowBackup="false"`).
- **Standalone Sign-In, Auto-Renewal & Session Backup:** Supports signing in via Dialog ID OAuth2 directly in-app with automatic JWT refresh before expiry, plus **Copy Session** (flagged sensitive on Android 13+ clipboard) / **Export File** (`dialog-m3e-session.json`) in Settings and **Smart Paste** / **Pick File** in Advanced Sign-In.
- **Payment Guard & Privacy Blur:** Optional Biometric / PIN confirmation (`BiometricPrompt`) required both to initiate Quick Pay and to change the security toggle itself, plus a one-tap **Blur Personal Info** mode in Settings that blurs phone numbers, connection nicknames, device IDs, and saved card digits across screens and widgets.
- **No Card Storage / Addition:** Payment cards are never stored locally and cannot be added/edited in this app — manage saved cards exclusively in the official MyDialog app.

---

## 🛠️ Building from Source

> [!NOTE]
> If you just want to use the app, grab the prebuilt APK from **[GitHub Releases](https://github.com/Minuga-RC/dialog-m3e/releases/latest)** — you only need `.env` if you are compiling the project yourself.

### Requirements
- **Android Studio** (Meerkat / Narwhal or newer) or JDK **17**
- **Android SDK** with `compileSdk = 37` (or adjust `compileSdk`/`targetSdk` in [`app/build.gradle.kts`](app/build.gradle.kts) to your installed SDK)
- Minimum Android version: **Android 9 (API 28)**

### Obtaining the `.env` Values (Static Public APK Constants)
None of the 6 fields in [`.env.example`](.env.example) are personal or account-specific — they are static client-wide parameters shipped inside every copy of the official public MyDialog APK (`lk.dialog.mydialog`). They are kept out of this repository so no third-party proprietary constants are redistributed in source form.

To extract them from your own legally obtained copy of the official MyDialog APK (e.g. pulled from your own device via `adb shell pm path lk.dialog.mydialog` and `adb pull`), open the APK in **[JADX](https://github.com/skylot/jadx)** (`jadx-gui`) and search for the following:

| `.env` Variable | What It Is | How to Find It in JADX |
| :--- | :--- | :--- |
| `DIALOG_SSO_DECRYPT_KEY` | 32-char AES-256-CBC key used to decrypt Dialog ID SSO responses | Search for `"AES/CBC/PKCS5Padding"` or `"authProxy/validateAuth"` and inspect the SSO decrypt helper's key constant. |
| `DIALOG_SSO_DECRYPT_IV` | 16-char AES-CBC IV paired with the SSO key above | Located right next to `DIALOG_SSO_DECRYPT_KEY` in the same SSO decrypt helper (`IvParameterSpec`). |
| `DIALOG_APP_KEY` | Client app key sent with API requests and embedded in the request signature | Search for `"app_key"` or `"scapp/authProxy/actualizar"` and inspect the constant passed as `app_key` (also referenced when building the 3rd `_`-separated segment of `cert`). |
| `DIALOG_CERT_PREFIX` | Fixed prefix before the 5-char random salt in the `cert` signature header/param | Search for where the `cert` parameter is assembled (`part0 + "_" + part1 + "_" + part2`) and read the string literal prepended to the 5-character random alphanumeric string. |
| `DIALOG_CERT_SUFFIX` | Fixed suffix after the 5-char random salt in `part0` of `cert` | Read the string literal appended immediately after the 5-character random alphanumeric string in the same `cert` builder. |
| `DIALOG_PAY_RSA_PUBLIC_KEY_B64` | Base64-encoded X.509 4096-bit RSA public key used to encrypt payment amounts | Search for `"RSA/ECB/PKCS1Padding"` or `"tmpPayAmount"` / `"getTmpPayAmount"` and copy the single-line Base64 public key string (without PEM headers/newlines). |

### Build Steps
1. Clone the repository:
   ```bash
   git clone https://github.com/Minuga-RC/dialog-m3e.git
   cd dialog-m3e
   ```
2. Ensure `local.properties` points to your Android SDK (Android Studio creates this automatically):
   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```
3. Copy `.env.example` to `.env` and fill in the 6 `DIALOG_*` values you extracted above (Gradle also accepts them via `local.properties` or OS environment variables):
   ```bash
   cp .env.example .env
   ```
4. Build a debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
5. Build an R8-shrunk release APK:
   - _(Optional)_ Create a git-ignored `keystore.properties` in the project root to sign with your own release keystore (otherwise Gradle falls back to the local debug keystore):
     ```properties
     storeFile=/path/to/your-release.jks
     storePassword=your-store-password
     keyAlias=your-key-alias
     keyPassword=your-key-password
     ```
   - Run:
     ```bash
     ./gradlew assembleRelease
     ```
   - Output APK: `app/build/outputs/apk/release/app-release.apk`

---

## 📄 License

Distributed under the **MIT License**. See [`LICENSE`](LICENSE) for full terms and warranty disclaimers.
