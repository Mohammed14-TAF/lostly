# Lostly

A campus lost-and-found Android app, built by a team of three. Java + XML, with Firebase (free Spark plan) for login and data.

## Team

| Member | Who | Works on | Task |
| --- | --- | --- | --- |
| 1 | Mohammed ([@Mohammed14-TAF](https://github.com/Mohammed14-TAF)) — repo & Firebase owner | Login, register, profile, home screen, navigation | [#2](https://github.com/Mohammed14-TAF/lostly/issues/2) |
| 2 | Almouh ([@a-almouh](https://github.com/a-almouh)) | Lost reports: form, list, edit/delete own, mark returned | [#3](https://github.com/Mohammed14-TAF/lostly/issues/3) |
| 3 | Nur ([@itsNur01](https://github.com/itsNur01)) | Found reports, search & filters, item details, contact | [#4](https://github.com/Mohammed14-TAF/lostly/issues/4) |

Your code lives in your own folder under `app/src/main/java/com/lostly/campus/feature/`:

- Mohammed → `account/` and `home/`
- Almouh → `lost/`
- Nur → `found/`

## Getting started (once per person)

1. **Accept the GitHub invitation** (email, or https://github.com/Mohammed14-TAF/lostly/invitations).
2. **Install** [Android Studio](https://developer.android.com/studio) and [Git](https://git-scm.com/). In Android Studio → SDK Manager, install **Android SDK Platform 35**.
3. **Tell Git who you are** (once per computer):

   ```sh
   git config --global user.name "Your Name"
   git config --global user.email "your-github-email@example.com"
   ```

4. **Clone the project:**

   ```sh
   git clone https://github.com/Mohammed14-TAF/lostly.git
   ```

5. **Add the Firebase file.** Mohammed sends you `google-services.json` privately. Put it in `lostly/app/`. Never commit it (Git already ignores it).
6. **Open and run.** Android Studio → File → Open → `lostly`. Wait for Gradle sync, create an emulator (Device Manager → any Pixel, API 26+), press ▶ Run.
7. **Check it works.** In the app's **Account** tab, register a test account and sign in.
8. **Assign yourself** to your issue on GitHub (Assignees → yourself).

The first time you push, Git opens a browser window to sign in to GitHub — accept it.

## Everyday workflow

One small task = one branch = one pull request.

```sh
git switch main
git pull                          # get everyone's latest work
git switch -c feature/lost-form   # name it after your task
# ... write code, run the app, test it ...
git add .
git commit -m "Add lost-report form"
git push -u origin feature/lost-form
```

Then on GitHub:

1. Click **Compare & pull request**. Say what you did; add a screenshot for screens.
2. When the checks are green, click **Merge** yourself. No approval is needed — ask a teammate to look first only if you want a second opinion.
3. Everyone runs `git switch main` and `git pull` to get it.

`main` only accepts changes through pull requests whose checks (build and Firestore rules tests) pass. Approvals are not required.

## Team rules

- Only edit files in **your own folder** (see Team). This avoids merge conflicts.
- **Ask the group first** before changing shared files: `MainActivity`, `data/`, Gradle files, colors/theme, `firestore.rules`.
- **Don't change the report fields alone.** The item model is fixed in [docs/TEAM_PLAN.md](docs/TEAM_PLAN.md); changes are agreed together and update validation, rules and tests in the same PR.
- Keep PRs small — one screen or feature at a time.
- Never commit `google-services.json`, passwords, keystores, or real student data. Never share passwords.

## First team goal

Prove the whole app works end to end before adding more screens:

1. Mohammed: login works.
2. Almouh: a lost report is posted from one phone/emulator.
3. Nur: that report shows up on another device, signed in as a different user.
4. The second user can read it but cannot edit or delete it.

## Using AI (Codex, Claude Code, …)

You can let an AI agent write code, but you must run it, test it, and understand it — nobody else reviews your code before it merges, and you may need to explain it. Run the agent inside your clone of the repo, on your own feature branch, and give it one small step at a time. Example for Almouh:

> Read `README.md` and `docs/TEAM_PLAN.md`. I'm Almouh (Member 2). Implement only the lost-report form from issue #3 in `feature/lost`, using `ItemDraft` and `ItemRepository.create`. Only change files in `feature/lost` and its layouts. Don't change the data model, `firestore.rules` or Gradle files. Explain what you changed.

## What's already built

- Bottom navigation with Home, Lost, Found and Account tabs, each in its own package.
- Register, sign in and sign out (works once `google-services.json` is added).
- A shared, validated report model (`ItemDraft`) and Firestore repository (`ItemRepository`) for create/read/update/delete.
- Firestore security rules (signed-in users can read; only a report's owner can edit or delete it), with automated tests and GitHub CI.

Lost/found forms, lists, search, profile and contact are the team's tasks. Without `google-services.json` the app still builds and opens in starter mode.

## Tech stack

Java 17, XML layouts, Material Components, View Binding, ViewModel/LiveData, Firebase Authentication (email/password), Cloud Firestore. Android 8.0+ (API 26), compile/target API 35. Application ID `com.lostly.campus`. Android Gradle Plugin 8.9.2, Gradle 8.11.1 (wrapper committed).

Firebase project details: [docs/FIREBASE_SETUP.md](docs/FIREBASE_SETUP.md).

## Build and checks

```bat
gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

(macOS/Linux: `./gradlew testDebugUnitTest lintDebug assembleDebug`)

GitHub runs these checks plus the Firestore rules tests on every pull request. To run the rules tests locally, install Node.js 22 and Java 21, then:

```sh
cd tests/firestore
npm ci
npx firebase emulators:exec --config ../../firebase.json --project demo-lostly --only firestore "npm test"
```

## Free-plan limits

Firebase stays on the free Spark plan with no billing account. Use only email/password login and Firestore — no Cloud Storage (photos), Cloud Functions or phone/SMS login. Category icons replace photos for now. Free quotas apply; going over can pause requests until they reset. Contact by email is opt-in: a reporter can share their verified account email in the optional `contactEmail` field — never show account emails automatically.

## License

[MIT](LICENSE).
