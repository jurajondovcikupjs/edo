package sk.upjs.edo.users;

public record UserRegistrationRequest(String name, String username, String email, String password) {
}