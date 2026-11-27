package sk.upjs.edo.availability;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

public record UserAvailabilitySlot(
        Long slot_id,
        Long user_id,
        Long meeting_id,
        LocalDateTime start_time,
        LocalDateTime end_time,
        int priority,
        String source
) {
    public static UserAvailabilitySlot fromResultSet(ResultSet rs, String prefix) throws SQLException {
        var id = rs.getLong(prefix + "slot_id");
        if (rs.wasNull()) {
            return null;
        }

        return new UserAvailabilitySlot(
                id,
                rs.getLong(prefix + "user_id"),
                rs.getLong(prefix + "meeting_id"),
                rs.getTimestamp(prefix + "start_time").toLocalDateTime(),
                rs.getTimestamp(prefix + "end_time").toLocalDateTime(),
                rs.getInt(prefix + "priority"),
                rs.getString(prefix + "source")
        );
    }
}