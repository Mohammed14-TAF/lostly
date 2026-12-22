# Moderators

A moderator can delete any post, for example one with unethical or offensive content. Deleting also removes the
post's secret answer and claims. Moderators cannot edit posts, read secret answers or change anything else.

## Add a moderator

1. Firebase Console → Authentication → Users: copy the person's **User UID**.
2. Firebase Console → Firestore → Data → **Start collection** (or open `admins` if it exists).
3. Collection ID: `admins`. Document ID: the UID from step 1. Add one field, for example `note` = `moderator`.
4. The person closes and reopens a post: "Delete post (moderator)" appears under Save.

## Remove a moderator

Delete their document from `admins` in the Console.

The app can never write to `admins`; firestore.rules only lets each user check their own entry.
