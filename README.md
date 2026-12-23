# Lostly

A campus lost-and-found Android app for Atatürk University, built by a team of four. Java + XML, with Firebase (free Spark plan) for login and shared data and Room for the copy on the phone.

**Download the app:** [latest release](https://github.com/Mohammed14-TAF/lostly/releases/latest) (APK, Android 8.0+)

## Features

- **Accounts:** register, verify the email, sign in, reset the password.
- **Lost and found reports:** post, list, edit, delete and mark as returned. Only the owner can change a report.
- **Possible matches:** a lost and a found report with the same category and dates up to 7 days apart are matched, and the phone shows a notification.
- **Secret question:** the finder asks something only the real owner knows, then accepts or rejects each answer.
- **Contact by choice:** email and WhatsApp are shown only if the user adds them, and are removed when the item is returned.
- **Campus places:** faculties and other places to choose from, in three languages.
- **Search, filters, saved items with notes, recent searches and statistics.**
- **Sharing** a report without its contact details.
- **Roles:** an admin sees the users and picks moderators; both can delete an unsuitable report.
- **English, Turkish and Arabic,** with light and dark themes.

## Team

| Member | Who | Worked on |
| --- | --- | --- |
| 1 | Mohammed ([@Mohammed14-TAF](https://github.com/Mohammed14-TAF)), repo and Firebase owner | Accounts, home, navigation, Room and matches, settings, roles, contact on lost reports, notifications, releases |
| 2 | Almouh ([@a-almouh](https://github.com/a-almouh)) | Lost reports, translations, campus places, secret question, badges, sharing |
| 3 | Nur ([@itsNur01](https://github.com/itsNur01)) | Found reports, search and filters, contact, saved items, recent searches, statistics, drop-off points |
| 4 | Mahmoud (work pushed from Almouh's account) | User interface: colours, theme, icons and screen layout |

## Where the code is

Everything is under `app/src/main/java/com/lostly/campus/`:

| Folder | What it holds |
| --- | --- |
| `feature/` | One package per feature: `account`, `admin`, `claims`, `found`, `home`, `lost`, `matches`, `saved`, `share`, `stats` |
| `data/` | The report model and the Firestore repositories |
| `data/local/` | The Room database: tables, queries and the sync from Firestore |
| `ui/` | Views shared by several screens |

The access rules are in `firestore.rules`, and their tests in `tests/firestore`.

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

- Only edit files in **your own feature folder**. This avoids merge conflicts.
- **Ask the group first** before changing shared files: `MainActivity`, `data/`, Gradle files, colors/theme, `firestore.rules`.
- **Don't change the report fields alone.** The item model is fixed in [docs/TEAM_PLAN.md](docs/TEAM_PLAN.md); changes are agreed together and update validation, rules and tests in the same PR.
- Keep PRs small — one screen or feature at a time.
- Never commit `google-services.json`, passwords, keystores, or real student data. Never share passwords.

## Using AI (Codex, Claude Code, …)

Much of the code, tests and translations was written with Claude; the commits name it as co-author.

You can let an AI agent write code, but you must run it, test it, and understand it — nobody else reviews your code before it merges, and you may need to explain it. Run the agent inside your clone of the repo, on your own feature branch, and give it one small step at a time. Example from the start of the project:

> Read `README.md` and `docs/TEAM_PLAN.md`. I'm Almouh (Member 2). Implement only the lost-report form from issue #3 in `feature/lost`, using `ItemDraft` and `ItemRepository.create`. Only change files in `feature/lost` and its layouts. Don't change the data model, `firestore.rules` or Gradle files. Explain what you changed.

## Tech stack

Java 17, XML layouts, Material Components, View Binding, ViewModel/LiveData, Room (SQLite), JobScheduler, Firebase Authentication (email/password), Cloud Firestore. Android 8.0+ (API 26), compile/target API 35. Application ID `com.lostly.campus`. Android Gradle Plugin 8.9.2, Gradle 8.11.1 (wrapper committed).

Without `google-services.json` the app still builds and opens, but sign-in and reports do not work.

More: [Firebase setup](docs/FIREBASE_SETUP.md), [roles](docs/ADMIN.md), [releases](docs/RELEASE.md).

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

Firebase stays on the free Spark plan with no billing account. Use only email/password login and Firestore — no Cloud Storage (photos), Cloud Functions or phone/SMS login. Category icons replace photos. Free quotas apply; going over can pause requests until they reset. Contact is opt-in: a reporter can share their verified account email (`contactEmail`) or a WhatsApp number (`contactWhatsapp`) — never show account emails automatically.

## License

[MIT](LICENSE).
