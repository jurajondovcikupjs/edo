package sk.upjs.edo.users;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.Factory;
import sk.upjs.edo.exceptions.NotFoundException;

import java.util.List;

@RestController
public class UserRestController {

    private final UserDao userDao = Factory.INSTANCE.getUserDao();
    private final UserAuthenticationService authenticationService =
            Factory.INSTANCE.getUserAuthenticationService();

    @GetMapping("/users/find-all")
    public List<User> findAll() {
        return userDao.findAll();
    }

    @GetMapping("/users/find-by-id/{id}")
    public User findById(@PathVariable Long id) throws NotFoundException {
        return userDao.findById(id);
    }

    @GetMapping("/users/find-by-email")
    public User findByEmail(@RequestParam String email) throws NotFoundException {
        return userDao.findByEmail(email);
    }

    @PostMapping({"/users/register", "/users/create"})
    @ResponseStatus(HttpStatus.CREATED)
    public User register(@RequestBody UserRegistrationRequest request) throws NotFoundException, BadRequestException {
        if (request == null) {
            throw new BadRequestException("Registration details are required");
        }
        return authenticationService.register(
                request.name(), request.username(), request.email(), request.password());
    }

    @PostMapping("/users/login")
    public User login(Authentication authentication) throws NotFoundException {
        return userDao.findByEmail(authentication.getName());
    }

    @PutMapping("/users/update")
    public User update(@RequestBody User user) throws NotFoundException, BadRequestException {
        return userDao.update(user);
    }

    @PostMapping("/users/deactivate/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable Long id) throws NotFoundException {
        userDao.findById(id); // 404 pre neexistujuceho pouzivatela
        userDao.deactivate(id);
    }

    @PostMapping("/users/reactivate/{id}")
    public User reactivate(@PathVariable Long id) throws NotFoundException {
        return userDao.reactivate(id);
    }
}