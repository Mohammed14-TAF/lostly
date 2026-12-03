# Firebase setup — free Spark only

No paid services are required by this starter. Do not link a billing account, upgrade to Blaze, enable Cloud Storage, Cloud Functions, or phone authentication.

## Project owner steps

1. Sign in at https://console.firebase.google.com/ with the Google account that should own the university project.
2. Create a Firebase project named Lostly. Keep the Spark plan and disable optional Google Analytics for this starter.
3. Register an Android app with package name `com.lostly.campus`.
4. Download `google-services.json` and place it in `app/`. This file is ignored by Git; share the same configuration privately with teammates. No admin/service-account key belongs in the app.
5. Under Authentication, enable only Email/Password.
6. Create a Cloud Firestore database in production mode, choosing a nearby region the team agrees on (the region is difficult to change later).
7. Publish the contents of the root `firestore.rules` in the Firestore Rules tab. Never switch to permissive test rules to fix a permissions error.
8. Sync Gradle and run the app. The Account tab supports registration, sign-in, and sign-out after configuration. Confirm Firebase Console shows the test user.

The creation of the live Firebase project and publication of rules are separate from committing these files. They have not happened merely because this document exists.

## Verification before team development

- Unauthenticated clients cannot read or write reports.
- User A can create a report with their UID and a server timestamp.
- User B can read it but cannot update, delete, or transfer its ownership.
- User A can edit allowed fields or mark it returned, but cannot change its type or createdAt.
- Extra fields, overly long text, and invalid statuses are rejected.

The Java validation tests run in the Android CI job. These security scenarios must also pass against the Firestore emulator before deployment; use `tests/firestore` for the automated suite.

## Free-plan scope

Email/password authentication and Firestore are the only Firebase SDK products included. Spark quotas still apply: exceeding them may stop requests until quotas reset. Review usage in Firebase Console during testing. Photos and in-app chat are outside this starter.

Official references: https://firebase.google.com/docs/android/setup and https://firebase.google.com/docs/projects/billing/firebase-pricing-plans
