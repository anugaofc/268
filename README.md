# Trade Riders Signals

Premium Android cryptocurrency signal, live market telemetry, and testnet-first trading bot application (`com.anugaofc.fastxtrade`).

© Developed & Designed by Anuga Senithu.

---

## Architecture Overview

- **Android Client**: Kotlin + Jetpack Compose + Material 3 + Navigation Compose (`app/src/main/java/com/example/`)
- **Authentication**: Google Sign-In via Jetpack Credential Manager (`GetSignInWithGoogleOption`) + Firebase Authentication
- **Database & Security**: Cloud Firestore (Enterprise named database) with zero-trust `firestore.rules` and automated unit tests (`firestore.test.js`)
- **Live Market Telemetry**: Real-time public REST integration with **Binance** (`api.binance.com`) and **Bybit** (`api.bybit.com`)
- **Backend Cloud Functions**: `functions/index.js` (role-isolated FCM notification fanout and AES-256-GCM encrypted exchange credential vault)
- **CI/CD**: `.github/workflows/android.yml` (`actions/setup-java@v5` JDK 21, Gradle unit tests, Debug APK, Release APK/AAB, `apksigner` signature verification, and automatic publishing to GitHub Releases)

---

## Role-Based Access Control (RBAC)

- **Main Admin**: `anugaofficial@gmail.com` (bootstrapped via verified Google email; supports atomic Main Admin ownership transfer to an existing administrator, removing the prior owner's Main Admin privileges so two Main Admins can never exist simultaneously).
- **Administrator**: Authorized by the Main Admin (`admins/{uid}` or `admin_invites/{email}`). Can create/edit/delete signals, mark TP1–TP6 achieved, manage VIP keys, and manage VIP users.
- **VIP User**: Activated atomically via unique `vip_keys/{keyCode}` redemption or admin grant. Unlocks VIP signals, trading bot configuration, and execution history.
- **FREE User**: Default role upon Google Sign-In. Accesses FREE signals, live markets, and personal profile.

---

## Security & Trading Bot Guardrails

- Exchange API secrets are **never** stored in `SharedPreferences`, local files, or plaintext client logs.
- Trade-only permissions and explicit no-withdrawal confirmation are enforced before registering an exchange connection.
- Testnet/Sandbox mode is enabled by default for initial verification, with a one-tap **Emergency Stop** to disarm all bots immediately.

---

## Building & Releasing via GitHub Actions

1. Push this repository to GitHub — `.github/workflows/android.yml` builds **Debug APK**, **Signed Release APK**, and **Signed Release AAB** automatically using `app/google-services.json` and `debug.keystore.base64` with zero manual secret setup required, and publishes all three files to **GitHub Releases** as well as **Actions Artifacts**.
2. If you want to override `app/google-services.json` or use your own persistent upload keystore for Play Store updates, optionally add these secrets under **Settings → Secrets and variables → Actions**:
   - `GOOGLE_SERVICES_JSON`: Contents of `app/google-services.json` (raw JSON or Base64-encoded)
   - `RELEASE_KEYSTORE_BASE64`: Base64-encoded `.jks` upload keystore
   - `STORE_PASSWORD`: Keystore password
   - `KEY_ALIAS`: Key alias (e.g. `upload`)
   - `KEY_PASSWORD`: Key password
3. Never commit `.jks`, `.keystore`, or `.env` files to version control.
4. For Google Play Console submission, enroll in **Play App Signing** and upload the signed `.aab` published by `.github/workflows/android.yml`.

---

## Local Verification Commands

- **Firestore Security Rules Tests** (port `8085`):
  ```bash
  FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
  ```
- **Android Unit & Robolectric Tests**:
  ```bash
  gradle :app:testDebugUnitTest
  ```
- **Compile & Assemble Debug APK**:
  ```bash
  gradle :app:assembleDebug
  ```
