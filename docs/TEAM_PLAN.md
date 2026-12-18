# Three-person implementation plan

The repository contains a shared starter, not the finished application. The owner invites teammates as collaborators. Each member owns Java logic, XML screens, integration, and tests for their feature.

| Member | Owned package | First PR | Follow-up work |
| --- | --- | --- | --- |
| 1 — Mohammed | `feature/account`, `feature/home` | Complete login/registration validation, loading/error handling, and profile design | Password reset, logout behavior, navigation integration |
| 2 — Almouh | `feature/lost` | Lost-report form using `ItemDraft` and `ItemRepository.create` | Lost list, edit/delete own reports, returned status |
| 3 — Nur | `feature/found` | Found-report form and found list using the same repository | Search/filter, item details, email contact |

## Shared contract

Firestore collection: `items`. Document ID is the report ID, not a duplicated field.

| Field | Contract |
| --- | --- |
| ownerId | Firebase UID, assigned by repository and immutable |
| type | `lost` or `found`, immutable |
| title | Trimmed text, 1–100 characters |
| description | Trimmed text, 1–2000 characters |
| category | Text, 1–50 characters; agree on a shared category list |
| location | Text, 1–120 characters |
| eventDate | Real calendar date, `YYYY-MM-DD`, validated by app |
| status | `open` or `returned`; creation starts open |
| createdAt | Server timestamp, immutable |
| contactEmail | Optional, opt-in. Set only by `ItemRepository` from the verified account email (rules require it to equal the token email and `email_verified`); the owner can remove it at any time. Absent means no email is shared |

Do not add fields independently: agree on the model and update validation, rules, and tests in the same PR. The current rules enforce date formatting; real calendar validity is checked in Java. There is no photo storage. Email sharing is opt-in through `contactEmail`; never expose account emails automatically. Use `create(draft, true)` or `setEmailShared(id, share)`; `update(id, draft)` never touches `contactEmail`.

`ItemRepository.latest()` returns at most 50 recent reports. For the first demo, filter that bounded set locally and label the scope. Full-history search and pagination are later tasks. Remove Firestore snapshot listeners when screens stop; avoid unbounded listeners and repeated full queries.

## First integration milestone

1. All three clone and run the same starter.
2. ~~Connect one Spark Firebase project and deploy its rules.~~ Done: `lostly-72eb3`, rules published (see [Firebase setup](FIREBASE_SETUP.md)). Each member gets `google-services.json` from the owner.
3. Member 1 signs in on device A.
4. Member 2 submits a lost report on device A.
5. Member 3 displays that report on device B signed in as a different user.
6. Confirm user B can read but cannot edit/delete user A's report.

## Helpers from Member 1 (use them, don't copy them)

- **Who is signed in:** `Session.isSignedIn(requireContext())` (package `feature.account`) before showing a post or edit form; `Session.user(requireContext()).observe(getViewLifecycleOwner(), user -> ...)` to react when someone signs in or out.
- **Send someone to another tab:** `Tabs.open(this, R.id.nav_account)` (package `feature.home`), e.g. a "Sign in to post" button. No `MainActivity` edits needed.
- **Display text for a report:** `ReportLabels.category("bags")` → "Bags", `ReportLabels.date("2026-12-05", Locale.getDefault())` → "5 Dec 2026", `ReportLabels.join(...)` → "Lost · Bags · Library".
- **Categories:** use `Categories.KEYS` (package `data`) for every category picker and filter, and `Categories.isKnown(key)` to check input. It is the one agreed list; change it only after the team agrees.
- Put your own screen text in your own file (`strings_lost.xml`, `strings_found.xml`), like `strings_account.xml`, so `strings.xml` never causes merge conflicts.

## Local database (Room / SQLite)

The phone also keeps a local SQLite database through Room, in `data/local` (owned by Member 1). Firestore stays the shared source of reports; Room holds a read copy plus per-phone data, so we can use SQL joins and show lists offline. It is free and needs no Firebase change.

| Table | Columns | Links |
| --- | --- | --- |
| `categories` | `key` (PK), `name_en`, `name_tr`, `name_ar`, `icon`, `sort_order` | filled from `Categories.KEYS` every time the database opens |
| `reports` | `id` (PK = Firestore id), `owner_id`, `type`, `title`, `description`, `category_key`, `location`, `event_date`, `status`, `created_at` | `category_key` → `categories.key`; unknown categories are stored as `other` |
| `saved_reports` | `report_id` (PK), `saved_at`, `note` | `report_id` → `reports.id`, deleted with the report |
| `search_history` | `id` (PK), `query`, `category_key`, `searched_at` | `category_key` → `categories.key`, set to null if the category goes |

- Get the database with `LostlyDatabase.get(context)`; run writes on `LostlyDatabase.WRITE_EXECUTOR`, never on the main thread. Queries that return `LiveData` can be observed from a screen.
- New queries go in a DAO interface in `data/local` (for example `SavedReportDao`), added to `LostlyDatabase` with one abstract getter. Ask Member 1 before changing a table: that needs a new database `version` and a Migration.
- `reports` fills itself: `ReportSync` (started by `MainActivity` while the app is on screen and someone is signed in) copies the 50 newest reports and the student's own reports from Firestore. Read it with your own DAO queries; never write to it yourself — post, edit and delete through `ItemRepository`, and the sync follows.
- Possible matches: `MatchDao.forOwner(uid, MatchDao.DEFAULT_DAYS, MatchDao.LIMIT)` — a SELF JOIN of my open lost reports with other students' open found reports in the same category, at most 7 days apart. Shown under "Possible matches" in the profile.
- On sign-out `ReportSync` clears `reports`, `saved_reports` and `search_history` (`UserDataDao.clearAll`), so screens don't need to.
- Never store `contactEmail` or other account data locally.
- DAO tests go in `app/src/androidTest/java/com/lostly/campus/data/local/` and run on a real SQLite: copy the setup of `LocalDatabaseTest` (`LostlyDatabase.inMemory(...)`, `InstantTaskExecutorRule`, `LiveDataTestUtil.getOrAwaitValue(...)`). Run them in Android Studio with the emulator open (right-click `androidTest` → Run). On GitHub, the `android-tests` check runs them on an emulator; it is not required for merging.

## Branches and review

One branch per small task, based on current `main`: `feature/login-validation`, `feature/lost-form`, `feature/found-list`. The starter is merged into `main`. Do not create long-lived personal copies of the application.

Open a PR, describe what you did and how you tested it, and merge it yourself once the checks pass. Reviews are optional. `main` is protected in GitHub: changes need a pull request with passing checks, but no approval. Shared files (`MainActivity`, `data`, Gradle, theme, rules) need coordination before editing.

Each member uses their own Firebase/GitHub account. The owner invites teammates as collaborators; never share passwords.
