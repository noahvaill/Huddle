package ca.mcgill.ecse428.huddle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Unit tests for the per-user view of active sessions, AccountService.getActiveSessions / getActiveDevices (ID012, TID032). */
class AccountServiceActiveSessionsTest {

    private static final User ALICE = new User("Alice Chen");
    private static final User FRANK = new User("Frank Ho");

    private AccountService service;

    @BeforeEach
    void setUp() {
        service = new AccountService();
        // The accounts in the ID012 feature's Background
        service.addAccount(new Account(ALICE, "alice.chen@mail.mcgill.ca", "Racket!2026", Role.STUDENT));
        service.addAccount(new Account(FRANK, "frank.ho@mcgill.ca", "Admin!2026", Role.FACILITY_ADMINISTRATOR));
    }

    private Session logInAlice(String device) {
        return service.logIn("alice.chen@mail.mcgill.ca", "Racket!2026", device);
    }

    private Session logInFrank(String device) {
        return service.logIn("frank.ho@mcgill.ca", "Admin!2026", device);
    }

    @Test
    void devicesAreListedPerUserInStartOrder() {
        logInAlice("Laptop");
        logInFrank("Desktop");
        logInAlice("Phone");

        assertEquals(List.of("Laptop", "Phone"), service.getActiveDevices(ALICE));
        assertEquals(List.of("Desktop"), service.getActiveDevices(FRANK));
    }

    @Test
    void activeSessionsMapToTheExactSessionsThatLogInReturned() {
        Session laptop = logInAlice("Laptop");
        logInFrank("Desktop");
        Session phone = logInAlice("Phone");

        Map<String, Session> sessions = service.getActiveSessions(ALICE);

        assertEquals(2, sessions.size());
        assertSame(laptop, sessions.get("Laptop"));
        assertSame(phone, sessions.get("Phone"));
    }

    @Test
    void loggingOutRemovesTheDevice() {
        logInAlice("Laptop");
        logInAlice("Phone");

        service.logOut("Laptop");

        assertEquals(List.of("Phone"), service.getActiveDevices(ALICE));
    }

    @Test
    void loggingInOnAnothersDeviceMovesItToThatUser() {
        logInAlice("Laptop");

        logInFrank("Laptop");

        assertEquals(List.of(), service.getActiveDevices(ALICE));
        assertEquals(List.of("Laptop"), service.getActiveDevices(FRANK));
    }

    @Test
    void loggingInAgainOnADeviceMovesItLast() {
        logInAlice("Laptop");
        logInAlice("Phone");

        logInAlice("Laptop");

        assertEquals(List.of("Phone", "Laptop"), service.getActiveDevices(ALICE));
    }

    @Test
    void noActiveSessionGivesEmptyResults() {
        assertTrue(service.getActiveSessions(ALICE).isEmpty());
        assertTrue(service.getActiveDevices(ALICE).isEmpty());

        assertTrue(service.getActiveSessions(null).isEmpty());
        assertTrue(service.getActiveDevices(null).isEmpty());
    }

    @Test
    void theReturnedMapAndListAreUnmodifiableSnapshots() {
        Session laptop = logInAlice("Laptop");

        Map<String, Session> sessions = service.getActiveSessions(ALICE);
        List<String> devices = service.getActiveDevices(ALICE);

        assertThrows(UnsupportedOperationException.class, () -> sessions.put("Phone", laptop));
        assertThrows(UnsupportedOperationException.class, () -> devices.add("Phone"));

        // A later log in does not change the snapshots taken before it.
        logInAlice("Phone");
        assertEquals(1, sessions.size());
        assertEquals(List.of("Laptop"), devices);
    }

    @Test
    void renamingTheUserMovesTheSessionsToTheNewName() {
        User renamed = new User("Alice Chen-Roy");
        logInAlice("Laptop");

        service.changeName(ALICE, "Alice Chen-Roy");

        assertEquals(List.of("Laptop"), service.getActiveDevices(renamed));
        assertTrue(service.getActiveDevices(ALICE).isEmpty());
    }

    @Test
    void logInWithoutADeviceUsesTheDefaultDevice() {
        service.logIn("alice.chen@mail.mcgill.ca", "Racket!2026");

        assertEquals(List.of(AccountService.DEFAULT_DEVICE), service.getActiveDevices(ALICE));
    }
}
