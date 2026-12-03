# Lostly

Lostly is a planned Android app that helps students report, find, and recover lost belongings on their university campus. Built collaboratively by a three-person team.

## Project status

Planning and repository setup only. There is no runnable Android app yet.

| Decision | Status |
| --- | --- |
| Language: Java or Kotlin | Undecided |
| UI: XML or Jetpack Compose | Undecided |
| Database, authentication, and photo storage | Undecided |
| Minimum Android version and application ID | Undecided |

The team must confirm these choices before generating the shared Android Studio project.

## Planned first version

- Account registration and sign-in.
- Report lost or found items with a description, category, location, date, and optional photo.
- Browse reports and search or filter items.
- View item details and contact the reporter through a method agreed by the team.
- Edit or remove your own reports and mark items as returned.

## Three-person task plan

Each member owns their feature from screen design through implementation and testing, once the stack is agreed. Names will be assigned when collaborators join.

| Member | Feature ownership | Example task branch | Reviewer |
| --- | --- | --- | --- |
| 1 | Accounts, home, navigation, profile | feature/accounts-navigation | Member 2 |
| 2 | Lost-item reporting, photos, lost list, own-report editing | feature/lost-reports | Member 3 |
| 3 | Found-item reporting, search, filters, details, contact and return flow | feature/found-search | Member 1 |

Shared responsibilities: agree on the item model and data access contracts, review each other's work, integrate features, test the complete journey, and prepare the demo. Split larger features into small tasks and rebalance work at each team check-in. Coordinate changes to shared navigation and models before editing them.

## Clone the repository

```sh
git clone https://github.com/Mohammed14-TAF/lostly.git
cd lostly
```

Alternatively, clone this URL through Android Studio's version-control project option. Until the Android project is added, this is a documentation repository and cannot be built or run.

Collaborator invitations are deferred. Everyone can clone this public repository; direct pushes require collaborator access. Until invited, contributors can fork the repository and open pull requests from their fork.

## Branch and pull-request workflow

1. Agree on one small task and record its owner and acceptance criteria in a GitHub issue.
2. Start from an up-to-date `main` and create a short-lived task branch:

```sh
git switch main
git pull --ff-only origin main
git switch -c feature/lost-report-form
```

3. Make focused changes, review the diff, and test the affected behavior. Stage only intended files, then commit and push:

```sh
git add <changed-files>
git commit -m "Add lost report form"
git push -u origin feature/lost-report-form
```

Replace `<changed-files>` with the actual file paths. The push example assumes collaborator access.

4. Open a pull request into `main`. Describe the problem, changes, linked issue, testing performed, and screenshots for UI changes.
5. Another member reviews it. Resolve comments and any conflicts on the feature branch, then rerun relevant checks.
6. Merge after approval and successful checks; everyone updates their local `main` before starting another task.

Keep `main` stable. Use one branch per task rather than permanent personal branches. Do not force-push shared branches. This is the team's agreed workflow; automated branch protection and CI are not configured yet.

## First milestones

1. Confirm the technical stack, basic screen flow, item fields, and ownership rules together.
2. Have one member generate a single Android Studio project on a setup branch and open a PR; the other members review it.
3. After merging, all three pull the same project and verify it runs locally. Record exact setup and build instructions here.
4. Implement a small end-to-end reporting and browsing flow, then add the remaining features in reviewed PRs.
5. Test integration, prepare demo data, and document the final presentation.

## Repository hygiene

The Android `.gitignore` excludes generated files and local machine configuration. Keep signing keys, passwords, private service credentials, and real student data out of the repository. Commit the Gradle wrapper when the Android project is created.

## License

MIT. See [LICENSE](LICENSE).
