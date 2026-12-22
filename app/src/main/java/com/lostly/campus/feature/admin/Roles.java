package com.lostly.campus.feature.admin;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Roles and what an admin may do with each. Plain Java, so it runs in unit tests. */
public final class Roles {
    private Roles() { }

    public enum Role { ADMIN, MODERATOR, STUDENT }

    /** What the admin screen can do for one user. */
    public enum Action { PROMOTE, DEMOTE, NONE }

    /** One row of the admin screen. */
    public static final class Person {
        @NonNull public final String uid;
        @NonNull public final String email;
        @NonNull public final Role role;

        public Person(@NonNull String uid, @Nullable String email, @NonNull Role role) {
            this.uid = uid;
            this.email = email == null ? "" : email;
            this.role = role;
        }
    }

    /** The role from admins/{uid}: no document is a student; any other role than "admin" is a moderator. */
    @NonNull
    public static Role of(boolean staffEntryExists, @Nullable String role) {
        if (!staffEntryExists) return Role.STUDENT;
        return "admin".equals(role) ? Role.ADMIN : Role.MODERATOR;
    }

    /**
     * Admins promote students and demote moderators. Nobody acts on themselves or on another admin,
     * the same limits firestore.rules enforces.
     */
    @NonNull
    public static Action actionFor(@NonNull Role viewer, @NonNull String viewerUid, @NonNull Person person) {
        if (viewer != Role.ADMIN || viewerUid.equals(person.uid)) return Action.NONE;
        if (person.role == Role.STUDENT) return Action.PROMOTE;
        if (person.role == Role.MODERATOR) return Action.DEMOTE;
        return Action.NONE;
    }
}
