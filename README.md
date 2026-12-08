# edo
Edo is an app that lets users calculate the best time to meet. Written in Java.

## Authentication

New accounts are registered with `POST /users/register` using JSON fields `name`, `email`, and `password`. Passwords must be at least 15 characters and fit within BCrypt's 72-byte input limit; only salted BCrypt hashes are stored. Non-registration user routes require stateless HTTP Basic authentication with the account email as the username, including `POST /users/login` (no request body). Existing plaintext password values are upgraded to BCrypt after a successful login.

HTTP Basic sends credentials with each request, so use HTTPS whenever the REST API is accessed over a network. The JavaFX login and registration screens authenticate against the same user store directly.
