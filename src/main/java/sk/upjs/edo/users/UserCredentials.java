package sk.upjs.edo.users;

public record UserCredentials(String email, String passwordHash, boolean active, boolean groupAccount) {
}