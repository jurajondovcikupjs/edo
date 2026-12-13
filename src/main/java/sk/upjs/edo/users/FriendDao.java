package sk.upjs.edo.users;

import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;

import java.util.List;

public interface FriendDao {

    List<User> findFriends(Long userId);

    boolean addFriend(Long userId, Long friendId) throws BadRequestException, NotFoundException;

    boolean removeFriend(Long userId, Long friendId) throws BadRequestException, NotFoundException;
}