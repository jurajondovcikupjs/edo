package sk.upjs.edo;

import com.mysql.cj.jdbc.MysqlDataSource;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import sk.upjs.edo.availability.MysqlUserAvailabilitySlotDao;
import sk.upjs.edo.availability.UserAvailabilitySlotDao;
import sk.upjs.edo.meeting.MeetingDao;
import sk.upjs.edo.meeting.MysqlMeetingDao;
import sk.upjs.edo.settings.MysqlSettingsDao;
import sk.upjs.edo.settings.SettingsDao;
import sk.upjs.edo.users.MysqlUserDao;
import sk.upjs.edo.users.UserDao;
import sk.upjs.edo.users.UserAuthenticationService;

public enum Factory {
    INSTANCE;

    private UserDao userDao;
    private JdbcOperations jdbcOperations;
    private MeetingDao meetingDao;
    private UserAvailabilitySlotDao userAvailabilitySlotDao;
    private PasswordEncoder passwordEncoder;
    private UserAuthenticationService userAuthenticationService;

    public JdbcOperations getJdbcOperations() {
        if (this.jdbcOperations != null) {
            return this.jdbcOperations;
        }

        var dataSource = new MysqlDataSource();
        dataSource.setUrl(System.getProperty("DB_URL", "jdbc:mysql://localhost:3307/edodb"));
        dataSource.setUser(System.getProperty("DB_USER", "edo"));
        dataSource.setPassword(System.getProperty("DB_PASSWORD", "edoproject"));

        this.jdbcOperations = new JdbcTemplate(dataSource);
        return this.jdbcOperations;
    }

    public UserDao getUserDao() {
        if (userDao == null) {

            userDao = new MysqlUserDao(getJdbcOperations());
        }

        return userDao;
    }

    public PasswordEncoder getPasswordEncoder() {
        if (passwordEncoder == null) {
            passwordEncoder = new BCryptPasswordEncoder();
        }
        return passwordEncoder;
    }

    public UserAuthenticationService getUserAuthenticationService() {
        if (userAuthenticationService == null) {
            userAuthenticationService = new UserAuthenticationService(getUserDao(), getPasswordEncoder());
        }
        return userAuthenticationService;
    }

    public MeetingDao getMeetingDao() {
        if (meetingDao == null) {
            meetingDao = new MysqlMeetingDao(getJdbcOperations());
        }
        return meetingDao;
    }

    public UserAvailabilitySlotDao getUserAvailabilitySlotDao() {
        if (userAvailabilitySlotDao == null) {
            userAvailabilitySlotDao = new MysqlUserAvailabilitySlotDao(getJdbcOperations());
        }
        return userAvailabilitySlotDao;
    }

    public SettingsDao getSettingsDao() {
        return new MysqlSettingsDao(getJdbcOperations());
    }
}
