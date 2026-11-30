package ca.mcgill.ecse428.huddle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** ID014, TID052: service rules for setting and changing skill levels. */
class AccountServiceSetSkillLevelTest {

    private static final String ALICE_EMAIL = "alice.chen@mail.mcgill.ca";

    private AccountService service;
    private Account alice;
    private Account frank;

    @BeforeEach
    void setUp() {
        service = new AccountService();
        alice = new Account(new User("Alice Chen"), ALICE_EMAIL, "Racket!2026", Role.STUDENT);
        frank = new Account(new User("Frank Ho"), "frank.ho@mcgill.ca", "Admin!2026",
                Role.FACILITY_ADMINISTRATOR);
        service.addAccount(alice);
        service.addAccount(frank);
        alice.setSkillLevel(Sport.BADMINTON, SkillLevel.BEGINNER);
        frank.setSkillLevel(Sport.SQUASH, SkillLevel.ADVANCED);
    }

    @Test
    void newSportIsSavedOnTheRegisteredAccount() {
        Account changed = service.setSkillLevel(new User("Alice Chen"), "Squash", "Intermediate");

        assertSame(alice, changed);
        assertSame(alice, service.findByEmail(ALICE_EMAIL).orElseThrow());
        assertEquals(Map.of(Sport.BADMINTON, SkillLevel.BEGINNER, Sport.SQUASH, SkillLevel.INTERMEDIATE),
                alice.getSkillLevels());
    }

    @Test
    void existingLevelIsReplacedAndOtherSportsAreKept() {
        alice.setSkillLevel(Sport.SQUASH, SkillLevel.INTERMEDIATE);

        service.setSkillLevel(new User("Alice Chen"), "Badminton", "Advanced");

        assertEquals(Map.of(Sport.BADMINTON, SkillLevel.ADVANCED, Sport.SQUASH, SkillLevel.INTERMEDIATE),
                alice.getSkillLevels());
    }

    static Stream<Arguments> offeredSportsAndLevels() {
        return Arrays.stream(Sport.values()).flatMap(sport -> Arrays.stream(SkillLevel.values())
                .map(level -> Arguments.of(sport, level)));
    }

    @ParameterizedTest
    @MethodSource("offeredSportsAndLevels")
    void everyOfferedSportAndLevelCanBeSaved(Sport sport, SkillLevel level) {
        service.setSkillLevel(new User("Alice Chen"), sport.getDisplayName(), level.getDisplayName());

        assertEquals(level, alice.getSkillLevel(sport).orElseThrow());
    }

    @Test
    void namesIgnoreCaseAndSurroundingSpaces() {
        service.setSkillLevel(new User("Alice Chen"), "  sQuAsH \t", " \t iNtErMeDiAtE  ");

        assertEquals(Map.of(Sport.BADMINTON, SkillLevel.BEGINNER, Sport.SQUASH, SkillLevel.INTERMEDIATE),
                alice.getSkillLevels());
    }

    @Test
    void savingTheSameLevelAgainKeepsOneEntryForTheSport() {
        service.setSkillLevel(new User("Alice Chen"), "Badminton", "Beginner");

        assertEquals(Map.of(Sport.BADMINTON, SkillLevel.BEGINNER), alice.getSkillLevels());
    }

    @Test
    void editingSkillsKeepsAccountDetailsSessionAndOtherAccounts() {
        Session session = service.logIn(ALICE_EMAIL, "Racket!2026");
        Map<Sport, SkillLevel> frankBefore = frank.getSkillLevels();

        service.setSkillLevel(new User("Alice Chen"), "Squash", "Intermediate");

        assertEquals(new User("Alice Chen"), alice.getUser());
        assertEquals(ALICE_EMAIL, alice.getEmail());
        assertEquals(Role.STUDENT, alice.getRole());
        assertTrue(alice.passwordMatches("Racket!2026"));
        assertSame(session, service.getActiveSession().orElseThrow());
        assertSame(alice, session.account());
        assertTrue(service.isLoggedIn(new User("Alice Chen")));
        assertEquals(frankBefore, frank.getSkillLevels());
        assertEquals(List.of(alice, frank), service.getAccounts());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "Curling"})
    void invalidSportIsRejectedWithoutChangingAnyLevels(String sportName) {
        Map<Sport, SkillLevel> aliceBefore = alice.getSkillLevels();
        Map<Sport, SkillLevel> frankBefore = frank.getSkillLevels();

        SportNotOfferedException error = assertThrows(SportNotOfferedException.class,
                () -> service.setSkillLevel(new User("Alice Chen"), sportName, "Intermediate"));

        assertEquals("Sport not offered", error.getMessage());
        assertEquals(aliceBefore, alice.getSkillLevels());
        assertEquals(frankBefore, frank.getSkillLevels());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "Expert"})
    void invalidLevelCannotAddASportOrReplaceAnExistingLevel(String levelName) {
        Map<Sport, SkillLevel> aliceBefore = alice.getSkillLevels();
        Map<Sport, SkillLevel> frankBefore = frank.getSkillLevels();

        for (String sportName : List.of("Tennis", "Badminton")) {
            InvalidAccountException error = assertThrows(InvalidAccountException.class,
                    () -> service.setSkillLevel(new User("Alice Chen"), sportName, levelName));

            assertEquals("Skill level not offered", error.getMessage());
            assertEquals(aliceBefore, alice.getSkillLevels());
            assertEquals(frankBefore, frank.getSkillLevels());
        }
    }

    @Test
    void unregisteredUserIsRejectedWithoutChangingRegisteredAccounts() {
        Map<Sport, SkillLevel> aliceBefore = alice.getSkillLevels();
        Map<Sport, SkillLevel> frankBefore = frank.getSkillLevels();

        assertThrows(IllegalArgumentException.class,
                () -> service.setSkillLevel(new User("Dan Lee"), "Squash", "Intermediate"));

        assertEquals(aliceBefore, alice.getSkillLevels());
        assertEquals(frankBefore, frank.getSkillLevels());
        assertEquals(List.of(alice, frank), service.getAccounts());
    }

    @Test
    void confirmationMessageMatchesTheFeatureFile() {
        assertEquals("Skill level saved", AccountService.SKILL_LEVEL_SAVED_MESSAGE);
    }
}
