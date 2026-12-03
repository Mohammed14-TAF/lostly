# Three-person implementation plan

The repository contains a shared starter, not the finished application. The owner invites teammates as collaborators. Each member owns Java logic, XML screens, integration, and tests for their feature.

| Member | Owned package | First PR | Follow-up work | Reviewer |
| --- | --- | --- | --- | --- |
| 1 | `feature/account`, `feature/home` | Complete login/registration validation, loading/error handling, and profile design | Password reset, logout behavior, navigation integration | Member 2 |
| 2 | `feature/lost` | Lost-report form using `ItemDraft` and `ItemRepository.create` | Lost list, edit/delete own reports, returned status | Member 3 |
| 3 | `feature/found` | Found-report form and found list using the same repository | Search/filter, item details, email contact | Member 1 |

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

Do not add fields independently: agree on the model and update validation, rules, and tests in the same PR. The current rules enforce date formatting; real calendar validity is checked in Java. There is no photo storage. Contact/email sharing needs an explicit opt-in design and rules update before implementation; do not expose account emails automatically.

`ItemRepository.latest()` returns at most 50 recent reports. For the first demo, filter that bounded set locally and label the scope. Full-history search and pagination are later tasks. Remove Firestore snapshot listeners when screens stop; avoid unbounded listeners and repeated full queries.

## First integration milestone

1. All three clone and run the same starter.
2. ~~Connect one Spark Firebase project and deploy its rules.~~ Done: `lostly-72eb3`, rules published (see [Firebase setup](FIREBASE_SETUP.md)). Each member gets `google-services.json` from the owner.
3. Member 1 signs in on device A.
4. Member 2 submits a lost report on device A.
5. Member 3 displays that report on device B signed in as a different user.
6. Confirm user B can read but cannot edit/delete user A's report.

## Branches and review

One branch per small task, based on current `main`: `feature/login-validation`, `feature/lost-form`, `feature/found-list`. The starter is merged into `main`. Do not create long-lived personal copies of the application.

Open a PR, describe acceptance criteria and testing, and request the reviewer in the table. Merge only after review and the Android check passes. `main` is protected in GitHub: pull request, one approving review, and passing checks. Shared files (`MainActivity`, `data`, Gradle, theme, rules) need coordination before editing.

Each member uses their own Firebase/GitHub account. The owner invites teammates as collaborators; never share passwords.
