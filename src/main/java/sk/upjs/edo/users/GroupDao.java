package sk.upjs.edo.users;

import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;

import java.util.List;

public interface GroupDao {

    User createGroup(String name, String username, Long creatorId, List<Long> memberIds)
            throws BadRequestException, NotFoundException;

    List<User> findGroupsForMember(Long memberId);

    List<User> findMembersByGroupId(Long groupId);

    Long findCreatorId(Long groupId);

    boolean addMember(Long groupId, Long actingMemberId, Long memberId)
            throws BadRequestException, NotFoundException;

    boolean removeMember(Long groupId, Long actingMemberId, Long memberId)
            throws BadRequestException, NotFoundException;

    void deleteGroup(Long groupId, Long actingMemberId) throws BadRequestException, NotFoundException;
}