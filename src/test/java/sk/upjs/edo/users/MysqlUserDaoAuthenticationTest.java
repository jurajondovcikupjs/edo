package sk.upjs.edo.users;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import sk.upjs.edo.RestOperations;
import sk.upjs.edo.support.MysqlDaoTestSupport;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MysqlUserDaoAuthenticationTest extends MysqlDaoTestSupport {

    private MysqlUserDao userDao;
    private BCryptPasswordEncoder passwordEncoder;
    private UserAuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        this.userDao = new MysqlUserDao(jdbcTemplate);
        this.passwordEncoder = new BCryptPasswordEncoder(4);
        this.authenticationService = new UserAuthenticationService(userDao, passwordEncoder);
    }

    @Test
    void registrationStoresBcryptHashAndReturnsCredentialFreeUser() throws Exception {
        String password = "A-long-test-password-123";
        User user = authenticationService.register("Test User", "TestUser", "Test@Example.com", password);
        String storedHash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM users WHERE email = ?", String.class, "test@example.com");

        assertNotNull(user.user_id());
        assertEquals("testuser", user.username());
        assertNotEquals(password, storedHash);
        assertTrue(passwordEncoder.matches(password, storedHash));
        assertFalse(java.util.Arrays.stream(User.class.getRecordComponents())
                .anyMatch(component -> component.getName().toLowerCase().contains("password")));
    }

    @Test
    void authenticatesCorrectPasswordAndRejectsWrongOrInactiveUsers() throws Exception {
        String password = "A-long-test-password-123";
        User user = authenticationService.register("Test User", "testuser", "test@example.com", password);

        assertTrue(authenticationService.authenticate("TEST@example.com", password));
        assertFalse(authenticationService.authenticate("test@example.com", "wrong-password"));

        jdbcTemplate.update("UPDATE users SET active = FALSE WHERE user_id = ?", user.user_id());
        assertFalse(authenticationService.authenticate("test@example.com", password));
    }

    @Test
    void rejectsAuthenticationForGroupAccountsEvenWhenCredentialsExist() {
        String encodedPassword = passwordEncoder.encode("12345678");
        jdbcTemplate.update("""
                INSERT INTO users (username, name, email, password_hash, created_at, active, is_group)
                VALUES (?, ?, ?, ?, CURRENT_DATE, TRUE, TRUE)
                """, "hidden_group", "Hidden Group", "hidden-group@example.com", encodedPassword);

        assertFalse(authenticationService.authenticate("hidden-group@example.com", "12345678"));
    }

    @Test
    void upgradesLegacyPlaintextPasswordAfterSuccessfulLogin() {
        String oldPassword = "old-password";
        jdbcTemplate.update("""
                INSERT INTO users (username, name, email, password_hash, created_at, active)
                VALUES (?, ?, ?, ?, CURRENT_DATE, TRUE)
                """, "legacyuser", "Legacy User", "legacy@example.com", oldPassword);

        assertTrue(authenticationService.authenticate("legacy@example.com", oldPassword));
        String upgradedHash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM users WHERE email = ?", String.class, "legacy@example.com");
        assertNotEquals(oldPassword, upgradedHash);
        assertTrue(passwordEncoder.matches(oldPassword, upgradedHash));
    }

    @Test
    void acceptsEightCharacterPasswordsAndRejectsShorterPasswords() throws Exception {
        assertThrows(
                sk.upjs.edo.exceptions.BadRequestException.class,
                () -> authenticationService.register("Test User", "testuser", "short@example.com", "1234567"));
        User user = authenticationService.register("Test User", "testuser", "test@example.com", "12345678");

        assertNotNull(user.user_id());
    }

    @Test
    void rejectsInvalidUsernames() {
        assertThrows(
                sk.upjs.edo.exceptions.BadRequestException.class,
                () -> authenticationService.register("Test User", "bad-name", "test@example.com", "12345678"));
    }

    @Test
    void searchesByUsernameAndStoresSymmetricFriendships() throws Exception {
        User currentUser = authenticationService.register(
                "Current User", "currentuser", "current@example.com", "12345678");
        User friend = authenticationService.register(
                "Alice Smith", "alice_smith", "alice@example.com", "12345678");
        User inactive = authenticationService.register(
                "Inactive User", "alice_inactive", "inactive@example.com", "12345678");
        jdbcTemplate.update("UPDATE users SET active = FALSE WHERE user_id = ?", inactive.user_id());

        assertEquals(List.of(friend), userDao.searchByUsername("ALI", currentUser.user_id()));
        assertTrue(userDao.searchByUsername("current", currentUser.user_id()).isEmpty());

        FriendDao friendDao = new MysqlFriendDao(jdbcTemplate);
        assertTrue(friendDao.addFriend(currentUser.user_id(), friend.user_id()));
        assertEquals(List.of(friend), friendDao.findFriends(currentUser.user_id()));
        assertEquals(List.of(currentUser), friendDao.findFriends(friend.user_id()));
        assertFalse(friendDao.addFriend(friend.user_id(), currentUser.user_id()));
        assertThrows(
                sk.upjs.edo.exceptions.BadRequestException.class,
                () -> friendDao.addFriend(currentUser.user_id(), currentUser.user_id()));
        assertThrows(
                sk.upjs.edo.exceptions.NotFoundException.class,
                () -> friendDao.addFriend(currentUser.user_id(), inactive.user_id()));

        assertTrue(friendDao.removeFriend(friend.user_id(), currentUser.user_id()));
        assertTrue(friendDao.findFriends(currentUser.user_id()).isEmpty());
        assertTrue(friendDao.findFriends(friend.user_id()).isEmpty());
        assertFalse(friendDao.removeFriend(currentUser.user_id(), friend.user_id()));
        assertThrows(
                sk.upjs.edo.exceptions.BadRequestException.class,
                () -> friendDao.removeFriend(currentUser.user_id(), currentUser.user_id()));
    }

    @Test
    void usernameSearchTreatsWildcardsLiterallyAndExcludesGroupAccounts() throws Exception {
        User currentUser = authenticationService.register(
                "Current User", "currentuser", "current@example.com", "12345678");
        jdbcTemplate.update("""
                INSERT INTO users (username, name, email, password_hash, created_at, active, is_group)
                VALUES (?, ?, NULL, NULL, CURRENT_TIMESTAMP, TRUE, TRUE)
                """, "group_schedule", "Group Schedule");
        jdbcTemplate.update("""
                INSERT INTO users (username, name, email, password_hash, created_at, active, is_group)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, TRUE, FALSE)
                """, "literal%_handle", "Literal Handle", "literal@example.com", "not-used");
        jdbcTemplate.update("""
                INSERT INTO users (username, name, email, password_hash, created_at, active, is_group)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, TRUE, FALSE)
                """, "literalXXhandle", "Wildcard Decoy", "decoy@example.com", "not-used");

        assertEquals(List.of(userDao.findByEmail("literal@example.com")),
                userDao.searchByUsername("%_", currentUser.user_id()));
        assertTrue(userDao.searchByUsername("group", currentUser.user_id()).isEmpty());
    }

    @Test
    void readsUpdatesDeactivatesAndReactivatesUsers() throws Exception {
        User created = authenticationService.register(
                "Original Name", "original_user", "original@example.com", "12345678");
        assertEquals(created, userDao.findById(created.user_id()));
        assertEquals(created, userDao.findByEmail("original@example.com"));
        assertEquals(List.of(created), userDao.findAll());

        User updated = new User(created.user_id(), "updated_user", "Updated Name", "updated@example.com",
                LocalDate.now().plusDays(1), true, false);
        assertEquals(updated, userDao.update(updated));
        assertEquals(updated, userDao.findByEmail("updated@example.com"));

        userDao.updatePasswordHash(updated.email(), "updated-password-hash");
        assertEquals("updated-password-hash", userDao.findCredentialsByEmail(updated.email()).passwordHash());

        userDao.deactivate(updated.user_id());
        assertFalse(userDao.findById(updated.user_id()).active());
        assertEquals(updated, userDao.reactivate(updated.user_id()));
    }

    @Test
    void createsHttpBasicAuthorizationHeader() {
        assertEquals("Basic dXNlcjpwYXNz", RestOperations.encodeBasicAuth("user", "pass"));
    }
}