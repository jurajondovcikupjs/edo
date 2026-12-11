package sk.upjs.edo.users;

import org.springframework.security.crypto.password.PasswordEncoder;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.Locale;

public class UserAuthenticationService {

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_BCRYPT_PASSWORD_BYTES = 72;

    private final UserDao userDao;
    private final PasswordEncoder passwordEncoder;

    public UserAuthenticationService(UserDao userDao, PasswordEncoder passwordEncoder) {
        this.userDao = userDao;
        this.passwordEncoder = passwordEncoder;
    }

    public User register(String name, String username, String email, String password)
            throws BadRequestException, NotFoundException {
        String normalizedName = name == null ? "" : name.trim();
        String normalizedUsername = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        String normalizedEmail = normalizeEmail(email);

        if (normalizedName.isBlank() || normalizedName.length() > 100) {
            throw new BadRequestException("Name must contain between 1 and 100 characters");
        }
        if (!normalizedUsername.matches("^[a-z0-9_]{3,30}$")) {
            throw new BadRequestException("Username must contain 3 to 30 letters, numbers, or underscores");
        }
        if (normalizedEmail.length() > 255 || !normalizedEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new BadRequestException("A valid email address is required");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new BadRequestException("Password must contain at least 8 characters");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_PASSWORD_BYTES) {
            throw new BadRequestException("Password cannot exceed 72 UTF-8 bytes");
        }

        User user = new User(null, normalizedUsername, normalizedName, normalizedEmail, LocalDate.now(), true, false);
        return userDao.create(user, passwordEncoder.encode(password));
    }

    public boolean authenticate(String email, String password) {
        if (email == null || email.isBlank() || password == null) {
            return false;
        }

        try {
            UserCredentials credentials = userDao.findCredentialsByEmail(normalizeEmail(email));
            if (!credentials.active() || credentials.groupAccount()) {
                return false;
            }
            byte[] passwordBytes = password.getBytes(StandardCharsets.UTF_8);
            String storedPassword = credentials.passwordHash();
            if (storedPassword.startsWith("$2")) {
                return passwordEncoder.matches(password, storedPassword);
            }

            if (passwordBytes.length <= MAX_BCRYPT_PASSWORD_BYTES
                    && MessageDigest.isEqual(passwordBytes,
                    storedPassword.getBytes(StandardCharsets.UTF_8))) {
                userDao.updatePasswordHash(credentials.email(), passwordEncoder.encode(password));
                return true;
            }
            return false;
        } catch (NotFoundException e) {
            return false;
        }
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}