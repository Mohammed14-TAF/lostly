# Lostly

A Java/XML Android starter for a three-person campus lost-and-found project.

## What works in this starter

- Home, Lost, Found, and Account navigation with separate feature packages.
- Registration, sign-in, and sign-out wiring, enabled after Firebase configuration.
- A shared validated report draft and Firestore repository for create/read/update/delete.
- Owner-only write rules, automated rules tests, Java validation tests, and Android CI.

Lost/found forms, report lists, search, profile, and contact screens are team tasks, not completed features. Without Firebase configuration, the app opens in a clearly labeled starter mode. The team's live Firebase project is described in [Firebase setup](docs/FIREBASE_SETUP.md); no paid services or photo uploads are used.

## Stack

Java 17, XML layouts, Material Components, View Binding, ViewModel/LiveData, Firebase Authentication (email/password), and Cloud Firestore on the free Spark plan. Android 8.0+ (API 26), compile/target API 35. Application ID: `com.lostly.campus`.

Build baseline: Android Gradle Plugin 8.9.2 and Gradle 8.11.1. Versions are pinned for reproducibility, not claimed to be the latest. No Kotlin or Compose source is required.

## Run the shared project

1. Install Android Studio with Android SDK Platform 35 and Build Tools 35.0.0. Use JDK 17 for Gradle.
2. Clone the repository and open its root directory in Android Studio:

```sh
git clone https://github.com/Mohammed14-TAF/lostly.git
cd lostly
```

3. Get the team's `google-services.json` privately from the project owner and put it in the `app/` folder. It is ignored by Git — never commit it. Without it the app still builds and opens in starter mode.
4. Let Gradle sync, select an Android 8.0+ emulator/device, and run `app`.
5. Open the Account tab, register a test account, and confirm the owner sees it in Firebase Console → Authentication → Users. See [Firebase setup](docs/FIREBASE_SETUP.md).

The Gradle wrapper is committed and its distribution is checksum-pinned. Initial sync downloads build dependencies. Android Studio writes the local SDK path to ignored `local.properties`.

## Build and check

Windows:

```bat
gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

macOS/Linux:

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

The Android GitHub Actions job runs these checks and retains the debug APK for three days. It does not need Firebase credentials. The separate Firestore job uses a local emulator with the fake project ID `demo-lostly`; no live database or billing is involved.

To run rules tests locally, install Node.js 22 and Java 21, then:

```sh
cd tests/firestore
npm ci
npx firebase emulators:exec --config ../../firebase.json --project demo-lostly --only firestore "npm test"
```

## Divide the work

| Member | Ownership | First task |
| --- | --- | --- |
| 1 | Accounts, profile, home, navigation | Finish account flow and error handling |
| 2 | Lost reports, lost list, own-report editing/returned status | Build lost-report form |
| 3 | Found reports, search, filters, details/contact | Build found-report form and list |

See [the complete task plan and shared data contract](docs/TEAM_PLAN.md). Agree on shared-file changes before editing them. Each member implements and tests their own feature end to end.

## Branch and PR workflow

Create one small issue and one short-lived branch per task:

```sh
git switch main
git pull --ff-only origin main
git switch -c feature/lost-form
```

Commit only intended files, push the branch, and open a PR into `main`. Include screenshots and testing evidence. A different member reviews; merge after review and passing checks. `main` is protected in GitHub: changes reach it only through a pull request with one approving review and passing checks.

The owner invites each teammate as a collaborator. Accept the invitation (GitHub email or https://github.com/Mohammed14-TAF/lostly/invitations), then push feature branches to this repository. Anyone can clone; pushing requires collaborator access. No teammate passwords should be shared.

## Free-plan boundary

Keep Firebase on Spark with no billing account. Use email/password Auth and Firestore only. No Cloud Storage, Cloud Functions, phone/SMS authentication, or paid extensions. Category icons replace photos in the first version. Free quotas apply and can interrupt requests when exceeded. Email contact is a later opt-in feature; do not expose account emails automatically.

Never commit signing keys, passwords, admin credentials, real student data, or local configuration. The ignored Firebase app configuration must be supplied separately by the owner.

## License

[MIT](LICENSE).
