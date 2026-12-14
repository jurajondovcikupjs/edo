# edo
Edo is an app that lets users calculate the best time to meet. Written in Java.

## Authentication

New accounts are registered with `POST /users/register` using JSON fields `name`, `email`, and `password`. Passwords must be at least 15 characters and fit within BCrypt's 72-byte input limit; only salted BCrypt hashes are stored. Non-registration user routes require stateless HTTP Basic authentication with the account email as the username, including `POST /users/login` (no request body). Existing plaintext password values are upgraded to BCrypt after a successful login.

HTTP Basic sends credentials with each request, so use HTTPS whenever the REST API is accessed over a network. The JavaFX login and registration screens authenticate against the same user store directly.

## Scheduled meetups

Fresh databases include the `meetup_events` table in `init.sql`. For an existing database, apply `upgrade_scheduled_meetups.sql` before opening the meetup screens. Requests can be created without selecting availability; when a participant has a matching free slot, acceptance reserves the booked interval while preserving time before or after it. Meetings can still be confirmed without matching slots, in which case availability is unchanged. Confirmed meetings appear on both home calendars, and either participant can cancel; any reserved interval is restored.

## Group scheduling

For an existing database with group scheduling already installed, apply `upgrade_group_creator.sql` to add group creator tracking. For a database that has not yet been upgraded for group scheduling, apply `upgrade_group_scheduling.sql` first, then `upgrade_group_creator.sql`.
