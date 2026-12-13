package sk.upjs.edo;

import com.mysql.cj.jdbc.MysqlDataSource;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import sk.upjs.edo.availability.GroupAvailabilityService;
import sk.upjs.edo.availability.MysqlUserAvailabilitySlotDao;
import sk.upjs.edo.availability.UserAvailabilitySlotDao;
import sk.upjs.edo.meeting.MeetingDao;
import sk.upjs.edo.meeting.MysqlMeetingDao;
import sk.upjs.edo.meetup.MysqlScheduledMeetingDao;
import sk.upjs.edo.meetup.ScheduledMeetingDao;
import sk.upjs.edo.settings.MysqlSettingsDao;
import sk.upjs.edo.settings.SettingsDao;
import sk.upjs.edo.users.FriendDao;
import sk.upjs.edo.users.GroupDao;
import sk.upjs.edo.users.MysqlFriendDao;
import sk.upjs.edo.users.MysqlGroupDao;
import sk.upjs.edo.users.MysqlUserDao;
import sk.upjs.edo.users.UserAuthenticationService;
import sk.upjs.edo.users.UserDao;

public enum Factory {
    INSTANCE;

    private UserDao userDao;
    private FriendDao friendDao;
    private GroupDao groupDao;
    private JdbcOperations jdbcOperations;
    private MeetingDao meetingDao;
    private ScheduledMeetingDao scheduledMeetingDao;
    private UserAvailabilitySlotDao userAvailabilitySlotDao;
    private GroupAvailabilityService groupAvailabilityService;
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

    public FriendDao getFriendDao() {
        if (friendDao == null) {
            friendDao = new MysqlFriendDao(getJdbcOperations());
        }
        return friendDao;
    }

    public GroupDao getGroupDao() {
        if (groupDao == null) {
            var dataSource = ((JdbcTemplate) getJdbcOperations()).getDataSource();
            groupDao = new MysqlGroupDao(getJdbcOperations(),
                    new TransactionTemplate(new DataSourceTransactionManager(dataSource)));
        }
        return groupDao;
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

    public ScheduledMeetingDao getScheduledMeetingDao() {
        if (scheduledMeetingDao == null) {
            var dataSource = ((JdbcTemplate) getJdbcOperations()).getDataSource();
            scheduledMeetingDao = new MysqlScheduledMeetingDao(getJdbcOperations(),
                    new TransactionTemplate(new DataSourceTransactionManager(dataSource)));
        }
        return scheduledMeetingDao;
    }

    public UserAvailabilitySlotDao getUserAvailabilitySlotDao() {
        if (userAvailabilitySlotDao == null) {
            userAvailabilitySlotDao = new MysqlUserAvailabilitySlotDao(getJdbcOperations());
        }
        return userAvailabilitySlotDao;
    }

    public GroupAvailabilityService getGroupAvailabilityService() {
        if (groupAvailabilityService == null) {
            groupAvailabilityService = new GroupAvailabilityService(getGroupDao(), getUserAvailabilitySlotDao());
        }
        return groupAvailabilityService;
    }

    public SettingsDao getSettingsDao() {
        return new MysqlSettingsDao(getJdbcOperations());
    }
}
