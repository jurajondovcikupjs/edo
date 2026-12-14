package sk.upjs.edo.users;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.support.MysqlDaoTestSupport;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        assertEquals(creator.user_id(), groupDao.findCreatorId(group.user_id()));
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

    @Test
    void groupMembersCanAddTheirOwnFriendsAndOnlyRemoveThemselves() throws Exception {
        User creator = authenticationService.register("Creator", "creator", "creator@example.com", "12345678");
        User member = authenticationService.register("Member", "member", "member@example.com", "12345678");
        User memberFriend = authenticationService.register(
                "Member Friend", "member_friend", "member-friend@example.com", "12345678");
        friendDao.addFriend(creator.user_id(), member.user_id());
        friendDao.addFriend(member.user_id(), memberFriend.user_id());
        User group = groupDao.createGroup("Hiking Group", "hiking_group", creator.user_id(), List.of(member.user_id()));

        assertTrue(groupDao.addMember(group.user_id(), member.user_id(), memberFriend.user_id()));
        assertFalse(groupDao.addMember(group.user_id(), member.user_id(), memberFriend.user_id()));
        assertThrows(BadRequestException.class,
                () -> groupDao.addMember(group.user_id(), memberFriend.user_id(), creator.user_id()));
        assertEquals(3, groupDao.findMembersByGroupId(group.user_id()).size());

        long meetingId = insertMeeting(group.user_id());
        LocalDateTime start = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
        jdbcTemplate.update("""
                INSERT INTO user_availability_slots (user_id, meeting_id, start_time, end_time, priority, source)
                VALUES (?, ?, ?, ?, 3, 'manual')
                """, group.user_id(), meetingId, start, start.plusHours(1));

        assertThrows(BadRequestException.class,
                () -> groupDao.removeMember(group.user_id(), member.user_id(), creator.user_id()));
        assertTrue(groupDao.removeMember(group.user_id(), member.user_id(), member.user_id()));
        assertEquals(creator.user_id(), groupDao.findCreatorId(group.user_id()));
        assertTrue(groupDao.findGroupsForMember(creator.user_id()).contains(group));
        assertTrue(groupDao.removeMember(group.user_id(), memberFriend.user_id(), memberFriend.user_id()));
        assertEquals(List.of(creator), groupDao.findMembersByGroupId(group.user_id()));
        assertTrue(groupDao.removeMember(group.user_id(), creator.user_id(), creator.user_id()));

        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE user_id = ? AND is_group = TRUE", Integer.class, group.user_id()));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM group_members WHERE group_user_id = ?", Integer.class, group.user_id()));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM meetings WHERE meeting_id = ?", Integer.class, meetingId));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_availability_slots WHERE user_id = ?", Integer.class, group.user_id()));
    }

    @Test
    void removesMembersFromLegacyGroupsWithoutAssignedCreator() throws Exception {
        User creator = authenticationService.register("Creator", "creator", "creator@example.com", "12345678");
        User member = authenticationService.register("Member", "member", "member@example.com", "12345678");
        friendDao.addFriend(creator.user_id(), member.user_id());
        User group = groupDao.createGroup("Hiking Group", "hiking_group", creator.user_id(), List.of(member.user_id()));
        jdbcTemplate.update("UPDATE users SET group_creator_id = NULL WHERE user_id = ?", group.user_id());

        assertTrue(groupDao.removeMember(group.user_id(), creator.user_id(), creator.user_id()));
        assertTrue(groupDao.removeMember(group.user_id(), member.user_id(), member.user_id()));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE user_id = ? AND is_group = TRUE", Integer.class, group.user_id()));
    }

    @Test
    void onlyCreatorCanExplicitlyDeleteGroupAndDeletionCascades() throws Exception {
        User creator = authenticationService.register("Creator", "creator", "creator@example.com", "12345678");
        User friend = authenticationService.register("Friend", "friend", "friend@example.com", "12345678");
        friendDao.addFriend(creator.user_id(), friend.user_id());
        User group = groupDao.createGroup("Hiking Group", "hiking_group", creator.user_id(), List.of(friend.user_id()));

        assertThrows(BadRequestException.class, () -> groupDao.deleteGroup(group.user_id(), friend.user_id()));
        groupDao.deleteGroup(group.user_id(), creator.user_id());

        assertNull(groupDao.findCreatorId(group.user_id()));
        assertTrue(groupDao.findGroupsForMember(friend.user_id()).isEmpty());
    }
}