package sk.upjs.edo.users;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public record User(
        Long user_id,
        String username,
        String name,
        String email,
        LocalDate createdAt,
        boolean active,
        boolean groupAccount
) {
    public static User fromResultSet(ResultSet rs, String prefix) throws SQLException {
        var id = rs.getLong(prefix + "user_id");
        if (rs.wasNull()) {
            return null;
        }

        return new User(
                id,
                rs.getString(prefix + "username"),
                rs.getString(prefix + "name"),
                rs.getString(prefix + "email"),
                rs.getDate(prefix + "created_at").toLocalDate(),
                rs.getBoolean(prefix + "active"),
                rs.getBoolean(prefix + "is_group")
        );
    }
}
