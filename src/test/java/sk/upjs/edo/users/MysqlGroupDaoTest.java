package sk.upjs.edo.users;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.support.MysqlDaoTestSupport;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MysqlGroupDaoTest extends MysqlDaoTestSupport {

    private UserAuthenticationService authenticationService;
    private FriendDao friendDao;
    private GroupDao groupDao;

    @BeforeEach
    void setUp() {
        var userDao = new MysqlUserDao(jdbcTemplate);
        authenticationService = new UserAuthenticationService(userDao, new BCryptPasswordEncoder(4));
        friendDao = new MysqlFriendDao(jdbcTemplate);
        groupDao = new MysqlGroupDao(jdbcTemplate, transactionTemplate());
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
        assertEquals(List.of(creator, friend), groupDao.findMembersByGroupId(group.user_id()));
        assertTrue(groupDao.findMembersByGroupId(null).isEmpty());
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