package sk.upjs.edo.users;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import sk.upjs.edo.RestOperations;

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
        this.jdbcTemplate.execute("DROP TABLE IF EXISTS users");
        this.jdbcTemplate.execute("""
                CREATE TABLE users (
                    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    name VARCHAR(100) NOT NULL,
                    email VARCHAR(255) NOT NULL UNIQUE,
                    password_hash VARCHAR(128) NOT NULL,
                    created_at DATE NOT NULL,
                    active BOOLEAN NOT NULL
                )
                """);
        this.userDao = new MysqlUserDao(jdbcTemplate);
        this.passwordEncoder = new BCryptPasswordEncoder(4);
        this.authenticationService = new UserAuthenticationService(userDao, passwordEncoder);
    }

    @Test
    void registrationStoresBcryptHashAndReturnsCredentialFreeUser() throws Exception {
        String password = "A-long-test-password-123";
        User user = authenticationService.register("Test User", "Test@Example.com", password);
        String storedHash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM users WHERE email = ?", String.class, "test@example.com");

        assertNotNull(user.user_id());
        assertNotEquals(password, storedHash);
        assertTrue(passwordEncoder.matches(password, storedHash));
        assertFalse(java.util.Arrays.stream(User.class.getRecordComponents())
                .anyMatch(component -> component.getName().toLowerCase().contains("password")));
    }

    @Test
    void authenticatesCorrectPasswordAndRejectsWrongOrInactiveUsers() throws Exception {
        String password = "A-long-test-password-123";
        User user = authenticationService.register("Test User", "test@example.com", password);

        assertTrue(authenticationService.authenticate("TEST@example.com", password));
        assertFalse(authenticationService.authenticate("test@example.com", "wrong-password"));

        jdbcTemplate.update("UPDATE users SET active = FALSE WHERE user_id = ?", user.user_id());
        assertFalse(authenticationService.authenticate("test@example.com", password));
    }

    @Test
    void upgradesLegacyPlaintextPasswordAfterSuccessfulLogin() {
        String oldPassword = "old-password";
        jdbcTemplate.update("""
                INSERT INTO users (name, email, password_hash, created_at, active)
                VALUES (?, ?, ?, CURRENT_DATE, TRUE)
                """, "Legacy User", "legacy@example.com", oldPassword);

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
                () -> authenticationService.register("Test User", "short@example.com", "1234567"));
        User user = authenticationService.register("Test User", "test@example.com", "12345678");

        assertNotNull(user.user_id());
    }

    @Test
    void createsHttpBasicAuthorizationHeader() {
        assertEquals("Basic dXNlcjpwYXNz", RestOperations.encodeBasicAuth("user", "pass"));
    }
}