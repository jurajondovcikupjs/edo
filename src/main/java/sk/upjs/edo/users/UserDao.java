package sk.upjs.edo.users;

import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;

import java.util.List;

public interface UserDao {

    User create(User user, String encodedPassword) throws NotFoundException, BadRequestException;

    User update(User user) throws BadRequestException, NotFoundException;

    User findById(Long id) throws NotFoundException;

    User findByEmail(String email) throws NotFoundException;

    List<User> searchByUsername(String username, Long excludedUserId);

    UserCredentials findCredentialsByEmail(String email) throws NotFoundException;

    void updatePasswordHash(String email, String encodedPassword);

    List<User> findAll();

    void deactivate(Long id);

    User reactivate(Long id) throws NotFoundException;

}
