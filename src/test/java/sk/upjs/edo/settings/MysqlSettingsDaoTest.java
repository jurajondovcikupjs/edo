package sk.upjs.edo.settings;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.EmptyResultDataAccessException;
import sk.upjs.edo.support.MysqlDaoTestSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MysqlSettingsDaoTest extends MysqlDaoTestSupport {

    private SettingsDao settingsDao;
    private long userId;

    @BeforeEach
    void setUp() {
        settingsDao = new MysqlSettingsDao(jdbcTemplate);
        userId = insertPersonalUser("settings_owner");
    }

    @Test
    void initializesLoadsAndUpdatesPersistedPreferences() throws Exception {
        Settings initial = new Settings(userId, "en", "dark", "purple", false);

        assertEquals(initial, settingsDao.initialize(userId, initial));
        assertEquals(initial, settingsDao.loadSettings(userId));

        Settings changed = new Settings(userId, "de", "light", "green", true);
        assertTrue(settingsDao.updateSettings(userId, changed));
        assertEquals(changed, settingsDao.loadSettings(userId));
    }

    @Test
    void returnsFalseForUserWithoutSettingsAndFailsToLoadMissingSettings() throws Exception {
        Settings settings = new Settings(userId, "sk", "system", "blue", true);

        assertFalse(settingsDao.updateSettings(userId, settings));
        assertThrows(EmptyResultDataAccessException.class, () -> settingsDao.loadSettings(userId));
    }
}