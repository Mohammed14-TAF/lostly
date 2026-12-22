# Admins and moderators

Two staff roles, stored in `admins/{uid}` with a `role` field:

| Role | Can do |
| --- | --- |
| `admin` | Delete any post. See all users and their roles. Make a user a moderator, and take it back. |
| `moderator` | Delete any post (for example one with unethical or offensive content). |

Deleting also removes the post's secret answer and claims. Staff cannot edit posts or read secret answers.

## Add the first admin (Firebase Console, once)

1. Firebase Console → Authentication → Users: copy your **User UID**.
2. Firestore → Data → **Start collection** (or open `admins` if it exists). Collection ID: `admins`.
3. Document ID: the UID from step 1. Add one string field: `role` = `admin`.
4. Reopen the Account screen: **Users and roles** appears above Sign out.

Admins can only be added or removed in the Console. The app cannot create or remove an admin.

## Make someone a moderator (in the app)

Account → **Users and roles** → find the person → **Make moderator**. **Remove moderator** takes it back.
A user is listed after they open the app at least once with this version (it records their email in `users/{uid}`).

## Rules in short

- Each user reads only their own `admins` and `users` entry. An admin reads all of them.
- A user writes only their own `users` entry: their own sign-in email and the time of the visit.
- An admin may create `admins/{uid}` only with `role: "moderator"`, signed by themselves, for someone else,
  and may delete only moderator entries.
