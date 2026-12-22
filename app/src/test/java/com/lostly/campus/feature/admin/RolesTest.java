package com.lostly.campus.feature.admin;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RolesTest {
    @Test
    public void noStaffEntryIsAStudent() {
        assertEquals(Roles.Role.STUDENT, Roles.of(false, null));
        assertEquals(Roles.Role.STUDENT, Roles.of(false, "admin"));
    }

    @Test
    public void staffEntryIsAdminOnlyWithTheAdminRole() {
        assertEquals(Roles.Role.ADMIN, Roles.of(true, "admin"));
        assertEquals(Roles.Role.MODERATOR, Roles.of(true, "moderator"));
        assertEquals(Roles.Role.MODERATOR, Roles.of(true, null));
        assertEquals(Roles.Role.MODERATOR, Roles.of(true, "Admin"));
    }

    @Test
    public void adminPromotesStudentsAndDemotesModerators() {
        Roles.Person student = new Roles.Person("s", "s@example.com", Roles.Role.STUDENT);
        Roles.Person moderator = new Roles.Person("m", "m@example.com", Roles.Role.MODERATOR);
        Roles.Person otherAdmin = new Roles.Person("o", "o@example.com", Roles.Role.ADMIN);
        assertEquals(Roles.Action.PROMOTE, Roles.actionFor(Roles.Role.ADMIN, "a", student));
        assertEquals(Roles.Action.DEMOTE, Roles.actionFor(Roles.Role.ADMIN, "a", moderator));
        assertEquals(Roles.Action.NONE, Roles.actionFor(Roles.Role.ADMIN, "a", otherAdmin));
    }

    @Test
    public void nobodyActsOnThemselvesAndOnlyAdminsAct() {
        Roles.Person me = new Roles.Person("a", "a@example.com", Roles.Role.ADMIN);
        Roles.Person student = new Roles.Person("s", "s@example.com", Roles.Role.STUDENT);
        assertEquals(Roles.Action.NONE, Roles.actionFor(Roles.Role.ADMIN, "a", me));
        assertEquals(Roles.Action.NONE, Roles.actionFor(Roles.Role.MODERATOR, "m", student));
        assertEquals(Roles.Action.NONE, Roles.actionFor(Roles.Role.STUDENT, "x", student));
    }

    @Test
    public void missingEmailBecomesEmpty() {
        assertEquals("", new Roles.Person("u", null, Roles.Role.STUDENT).email);
    }
}
