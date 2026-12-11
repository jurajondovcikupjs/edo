package sk.upjs.edo.users;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import sk.upjs.edo.exceptions.BadRequestException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MysqlGroupDaoTest {

    private JdbcTemplate jdbcTemplate;
    private UserAuthenticationService authenticationService;
    private FriendDao friendDao;
    private GroupDao groupDao;

    @BeforeEach
    void setUp() {
        var dataSource = new DriverManagerDataSource("jdbc:h2:mem:groups;DB_CLOSE_DELAY=-1", "sa", "");
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("DROP TABLE IF EXISTS group_members");
        jdbcTemplate.execute("DROP TABLE IF EXISTS user_friends");
        jdbcTemplate.execute("DROP TABLE IF EXISTS users");
        jdbcTemplate.execute("""
                CREATE TABLE users (
                    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    username VARCHAR(30) NOT NULL UNIQUE,
                    name VARCHAR(100) NOT NULL,
                    email VARCHAR(255) UNIQUE,
                    password_hash VARCHAR(128),
                    created_at DATE NOT NULL,
                    active BOOLEAN NOT NULL DEFAULT TRUE,
                    is_group BOOLEAN NOT NULL DEFAULT FALSE
                )
                """);
        jdbcTemplate.execute("""
                CREATE TABLE user_friends (
                    user_id BIGINT NOT NULL,
                    friend_user_id BIGINT NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY (user_id, friend_user_id),
                    CHECK (user_id < friend_user_id)
                )
                """);
        jdbcTemplate.execute("""
                CREATE TABLE group_members (
                    group_user_id BIGINT NOT NULL,
                    member_user_id BIGINT NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY (group_user_id, member_user_id),
                    CHECK (group_user_id <> member_user_id)
                )
                """);

        var userDao = new MysqlUserDao(jdbcTemplate);
        authenticationService = new UserAuthenticationService(userDao, new BCryptPasswordEncoder(4));
        friendDao = new MysqlFriendDao(jdbcTemplate);
        groupDao = new MysqlGroupDao(jdbcTemplate,
                new TransactionTemplate(new DataSourceTransactionManager(dataSource)));
    }

    @Test
    void createsCredentialFreeGroupUsersForTheirCreatorAndSelectedFriends() throws Exception {
        User creator = authenticationService.register("Creator", "creator", "creator@example.com", "12345678");
        User friend = authenticationService.register("Friend", "friend", "friend@example.com", "12345678");
        friendDao.addFriend(creator.user_id(), friend.user_id());

        User group = groupDao.createGroup("Hiking Group", "Hiking_Group", creator.user_id(), List.of(friend.user_id()));

        assertTrue(group.groupAccount());
        assertEquals("hiking_group", group.username());
        assertNull(group.email());
        assertEquals(2, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM group_members WHERE group_user_id = ?", Integer.class, group.user_id()));
        assertEquals(List.of(group), groupDao.findGroupsForMember(creator.user_id()));
        assertEquals(List.of(group), groupDao.findGroupsForMember(friend.user_id()));
        assertTrue(groupDao.findGroupsForMember(null).isEmpty());
    }

    @Test
    void onlyAllowsActiveFriendsAsGroupMembersAndDoesNotCreatePartialGroup() throws Exception {
        User creator = authenticationService.register("Creator", "creator", "creator@example.com", "12345678");
        User stranger = authenticationService.register("Stranger", "stranger", "stranger@example.com", "12345678");

        assertThrows(BadRequestException.class,
                () -> groupDao.createGroup("Private Group", "private_group", creator.user_id(), List.of(stranger.user_id())));
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users WHERE is_group = TRUE", Integer.class));
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM group_members", Integer.class));
    }
}