package sk.upjs.edo.users;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import sk.upjs.edo.RestOperations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MysqlUserDaoAuthenticationTest {

    private JdbcTemplate jdbcTemplate;
    private MysqlUserDao userDao;
    private BCryptPasswordEncoder passwordEncoder;
    private UserAuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        var dataSource = new DriverManagerDataSource("jdbc:h2:mem:users;DB_CLOSE_DELAY=-1", "sa", "");
        this.jdbcTemplate = new JdbcTemplate(dataSource);
        this.jdbcTemplate.execute("DROP TABLE IF EXISTS user_friends");
        this.jdbcTemplate.execute("DROP TABLE IF EXISTS users");
        this.jdbcTemplate.execute("""
                CREATE TABLE users (
                    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    username VARCHAR(30) NOT NULL UNIQUE,
                    name VARCHAR(100) NOT NULL,
                    email VARCHAR(255) UNIQUE,
                    password_hash VARCHAR(128),
                    created_at DATE NOT NULL,
                    active BOOLEAN NOT NULL,
                    is_group BOOLEAN NOT NULL DEFAULT FALSE
                )
                """);
        this.jdbcTemplate.execute("""
                CREATE TABLE user_friends (
                    user_id BIGINT NOT NULL,
                    friend_user_id BIGINT NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY (user_id, friend_user_id),
                    CHECK (user_id < friend_user_id)
                )
                """);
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
    }

    @Test
    void createsHttpBasicAuthorizationHeader() {
        assertEquals("Basic dXNlcjpwYXNz", RestOperations.encodeBasicAuth("user", "pass"));
    }
}