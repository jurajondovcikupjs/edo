package sk.upjs.edo.settings;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import sk.upjs.edo.Factory;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;
import sk.upjs.edo.users.UserDao;

import java.sql.SQLException;

@RestController
public class SettingsRestController {

    private final SettingsDao settingsDao = Factory.INSTANCE.getSettingsDao();
    private final UserDao userDao = Factory.INSTANCE.getUserDao();

    @GetMapping("/settings/find-by-user-id/{userId}")
    public Settings findByUserId(@PathVariable Long userId) throws NotFoundException, SQLException {
        userDao.findById(userId);
        try {
            return settingsDao.loadSettings(userId);
        } catch (EmptyResultDataAccessException e) {
            throw new NotFoundException("Settings for user with id " + userId + " not found");
        }
    }

    @PostMapping("/settings/initialize/{userId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Settings initialize(@PathVariable Long userId, @RequestBody Settings settings)
            throws NotFoundException, BadRequestException, SQLException {
        if (settings == null) {
            throw new BadRequestException("Settings cannot be null");
        }
        userDao.findById(userId);
        var userSettings = new Settings(userId, settings.language_id(), settings.theme_mode_id(),
                settings.accent_color_id(), settings.notifications_enabled());
        settingsDao.initialize(userId, userSettings);
        return userSettings;
    }

    @PutMapping("/settings/update/{userId}")
    public Settings update(@PathVariable Long userId, @RequestBody Settings settings)
            throws NotFoundException, BadRequestException, SQLException {
        if (settings == null) {
            throw new BadRequestException("Settings cannot be null");
        }
        userDao.findById(userId);
        settingsDao.updateSettings(userId, settings);
        try {
            return settingsDao.loadSettings(userId);
        } catch (EmptyResultDataAccessException e) {
            throw new NotFoundException("Settings for user with id " + userId + " not found");
        }
    }
}