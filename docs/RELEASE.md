# Releasing the APK

GitHub builds a signed release APK and publishes it as a GitHub Release (`.github/workflows/release.yml`).
Anyone can then download `lostly-v1.0.0.apk` from the repository's **Releases** page and install it.

## One-time setup (owner only)

The signing key and the Firebase config never go into the repository. They live in five repository
secrets: **Settings → Secrets and variables → Actions → New repository secret**.

1. **Create the signing key** (PowerShell, any folder outside the repository). It asks for a password and a few
   name questions; remember the password.

   ```powershell
   & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore "$HOME\lostly-release.jks" -alias lostly -keyalg RSA -keysize 2048 -validity 10000
   ```

   Keep `lostly-release.jks` and its password somewhere safe (not in the repository). Every future update of the
   app must be signed with this same key.

2. **Add the five secrets.** Each PowerShell line copies a value to the clipboard; paste it as the secret's value.

   | Secret name | Value |
   | --- | --- |
   | `LOSTLY_KEYSTORE_BASE64` | `[Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\lostly-release.jks")) \| Set-Clipboard` |
   | `GOOGLE_SERVICES_JSON_BASE64` | `[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\Users\AL-OFQ\StudioProjects\lostly\app\google-services.json")) \| Set-Clipboard` |
   | `LOSTLY_KEY_ALIAS` | `lostly` |
   | `LOSTLY_KEYSTORE_PASSWORD` | the password from step 1 |
   | `LOSTLY_KEY_PASSWORD` | the same password |

## Publishing a version

1. Make sure `main` is final: all PRs merged, checks green, test data cleaned up.
2. Raise `versionCode` and `versionName` in `app/build.gradle` for every new version after `1.0.0`.
3. **Actions → Release APK → Run workflow**, tag `v1.0.0` (or push a tag `v1.0.0`).
4. After about 5 minutes the release appears under **Releases** with the APK attached.

The workflow stops with a clear error if a secret is missing, so nothing half-signed is ever published.

## Installing on a phone

Open the release on the phone, download the APK, and allow "Install unknown apps" for the browser when Android asks.
