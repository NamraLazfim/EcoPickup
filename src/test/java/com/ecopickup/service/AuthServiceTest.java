package com.ecopickup.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ecopickup.model.Collector;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Registration, sign-in and password rules.
 */
class AuthServiceTest {

    // UT-44
    @Test
    void register_validDetails_createsResidentWithHashedPassword() {
        AuthService auth = new AuthService();
        Account account = auth.register("  Aiman H.  ", "  Aiman@Mail.COM ", null, "password1", "password1");

        assertAll(
                () -> assertEquals("Aiman H.", account.name()),
                () -> assertEquals("aiman@mail.com", account.email()),
                () -> assertEquals("", account.homeAddress()),
                () -> assertEquals(Role.RESIDENT, account.role()),
                () -> assertEquals("Resident", account.role().getLabel()),
                () -> assertEquals("Resident", account.user().getRole()),
                () -> assertTrue(account.user().getId().startsWith("R-")),
                () -> assertNotEquals("password1", account.passwordHash()),
                () -> assertEquals(account, auth.authenticate("AIMAN@mail.com", "password1"))
        );
    }

    // UT-45 (aiman), UT-46 (aiman@mail), UT-47 (@mail.com), UT-48 (aiman @mail.com)
    @ParameterizedTest
    @ValueSource(strings = {"aiman", "aiman@mail", "@mail.com", "aiman @mail.com"})
    void register_invalidEmail_throwsIllegalArgument(String email) {
        AuthService auth = new AuthService();
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> auth.register("Aiman H.", email, "", "password1", "password1"));
        assertEquals("Enter a valid email, for example name@mail.com.", error.getMessage());
    }

    // UT-49
    @Test
    void register_passwordTooShort_throwsIllegalArgument() {
        AuthService auth = new AuthService();
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> auth.register("Aiman H.", "aiman@mail.com", "", "short", "short"));
        assertEquals("Password must be at least 8 characters.", error.getMessage());
    }

    // UT-50
    @Test
    void register_duplicateEmailIgnoringCase_throwsIllegalArgument() {
        AuthService auth = new AuthService();
        auth.register("Aiman H.", "aiman@mail.com", "", "password1", "password1");
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> auth.register("Aiman Two", "AIMAN@mail.com", "", "password1", "password1"));
        assertEquals("An account with this email already exists.", error.getMessage());
    }

    // UT-51
    @Test
    void authenticate_wrongPassword_throwsIllegalArgument() {
        AuthService auth = new AuthService();
        auth.register("Aiman H.", "aiman@mail.com", "SS2", "password1", "password1");
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> auth.authenticate("aiman@mail.com", "wrong-password"));
        assertEquals("Email or password is incorrect.", error.getMessage());
    }

    // UT-52
    @Test
    void changePassword_correctCurrent_rejectsTheOldPassword() {
        AuthService auth = new AuthService();
        Account account = auth.register("Aiman H.", "aiman@mail.com", "", "password1", "password1");
        assertThrows(IllegalArgumentException.class,
                () -> auth.changePassword(account.email(), "wrong-password", "newpassword", "newpassword"));

        Account updated = auth.changePassword(account.email(), "password1", "newpassword", "newpassword");
        assertNotEquals(account.passwordHash(), updated.passwordHash());
        assertThrows(IllegalArgumentException.class, () -> auth.authenticate(account.email(), "password1"));
        assertEquals(updated, auth.authenticate(account.email(), "newpassword"));
    }

    // UT-53
    @Test
    void createCollector_validDetails_storesZoneAndRole() {
        AuthService auth = new AuthService();
        Account account = auth.createCollector("  Ravi K. ", " Ravi@Mail.com ", "  PJU 3 ", "password1");
        Collector collector = (Collector) account.user();

        assertAll(
                () -> assertEquals("Ravi K.", collector.getName()),
                () -> assertEquals("ravi@mail.com", collector.getEmail()),
                () -> assertEquals("PJU 3", collector.getServiceZone()),
                () -> assertEquals("Collector", collector.getRole()),
                () -> assertEquals("Collector", account.role().getLabel()),
                () -> assertEquals(List.of(collector), auth.getCollectors()),
                () -> assertEquals(List.of(account), auth.getAccounts(Role.COLLECTOR))
        );
    }
}
